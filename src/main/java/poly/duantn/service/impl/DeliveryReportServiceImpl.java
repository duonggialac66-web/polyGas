package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.entity.Customer;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.DeliveryReportShellReturn;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.CylinderService;
import poly.duantn.service.DeliveryReportService;
import poly.duantn.service.InventoryService;
import poly.duantn.service.PaymentService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class DeliveryReportServiceImpl implements DeliveryReportService {

    private final DeliveryReportRepository deliveryReportRepository;
    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService; // ✅ P0-2: Inject InventoryService
    private final PaymentService paymentService;
    private final CylinderService cylinderService;

    @Override
    @Transactional
    public DeliveryReportResponse createReport(DeliveryReportRequest request, String employeeUsername) {
        User employee = userRepository.findByUsername(employeeUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên không tồn tại: " + employeeUsername));

        // Khách hàng có thể chọn từ hệ thống hoặc là khách vãng lai (nhập tay tên)
        Customer customer = null;
        if (request.getCustomerId() != null) {
            customer = customerRepository.findById(request.getCustomerId())
                    .orElseThrow(() -> new ResourceNotFoundException("Khách hàng không tồn tại"));
        }

        String customerDisplayName = request.getCustomerName() != null && !request.getCustomerName().isBlank()
                ? request.getCustomerName().trim()
                : (customer != null ? customer.getName() : null);
        if (customerDisplayName == null) {
            throw new BadRequestException("Vui lòng chọn khách hàng hoặc nhập tên khách vãng lai");
        }

        Inventory inventory = inventoryRepository.findById(request.getInventoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình không tồn tại"));

        // ✅ P1-2: Trừ tồn bình đầy với logging
        String containerType = inventory.getContainerType();
        Integer quantity = request.getQuantity();
        Integer emptyReturned = request.getEmptyReturnedQty() != null ? request.getEmptyReturnedQty() : 0;

        ShellReturnSupport.ShellAggregate shells;
        if (request.getShellReturns() != null && !request.getShellReturns().isEmpty()) {
            shells = ShellReturnSupport.aggregateShellReturns(request.getShellReturns());
        } else {
            shells = new ShellReturnSupport.ShellAggregate();
            if (emptyReturned > 0) {
                shells.goodByInventory.put(inventory.getId(), emptyReturned);
                shells.totalGoodShells = emptyReturned;
            }
        }
        ShellReturnSupport.buildShellReturnEntities(shells, inventoryRepository);

        double total = request.getTotal() != null ? request.getTotal() : (request.getQuantity() * request.getUnitPrice());
        double legacyActualReceived = request.getActualReceived() != null ? request.getActualReceived() : 0.0;
        PaymentStatus requestedStatus = request.getPaymentStatus() != null
                ? PaymentStatus.valueOf(request.getPaymentStatus())
                : null;
        boolean splitInput = request.getCashReceived() != null || request.getTransferReceived() != null;

        double cashInput;
        double transferReceived;
        boolean legacyTransfer = false;
        if (splitInput) {
            cashInput = request.getCashReceived() != null ? request.getCashReceived() : 0.0;
            transferReceived = request.getTransferReceived() != null ? request.getTransferReceived() : 0.0;
            if (cashInput < 0 || transferReceived < 0) {
                throw new BadRequestException("Số tiền thực nhận không được là số âm");
            }
        } else if (requestedStatus == PaymentStatus.TRANSFER) {
            // Dữ liệu cũ: chọn chuyển khoản thì actualReceived là số tiền chuyển khoản.
            legacyTransfer = true;
            cashInput = 0.0;
            transferReceived = legacyActualReceived;
        } else {
            cashInput = legacyActualReceived;
            transferReceived = 0.0;
        }

        if (cashInput + transferReceived > total + 0.01) {
            throw new BadRequestException("Số tiền thực nhận không được lớn hơn thành tiền");
        }
        boolean requiresReceipt = transferReceived > 0 || legacyTransfer;
        if (requiresReceipt && (request.getReceiptUrl() == null || request.getReceiptUrl().isBlank())) {
            throw new BadRequestException("Chuyển khoản bắt buộc phải upload biên lai chuyển khoản");
        }

        // Tiền bù vỏ lạ là tiền mặt thực thu shipper giữ trong ca
        double totalCashCollected = cashInput + shells.foreignExtraAmount;
        double actualReceived = totalCashCollected + transferReceived;

        PaymentStatus paymentStatus;
        if (transferReceived > 0 || legacyTransfer) {
            paymentStatus = PaymentStatus.TRANSFER;
        } else {
            paymentStatus = actualReceived >= total ? PaymentStatus.PAID : PaymentStatus.DEBT;
        }

        // ✅ P0-2/P1-3: Sinh trước ID phiếu để idempotency key gắn đúng từng phiếu.
        // Trước đây key cố định theo inventoryId khiến phiếu thứ 2 trở đi bị coi là trùng -> không trừ tồn.
        UUID reportId = UUID.randomUUID();
        String idempotencyKey = String.format("DELIVERY_REPORT:%s:%s:OUT",
                reportId, inventory.getId());

        // Trừ tồn bình đầy với logging. Thiếu tồn -> ném lỗi, không lưu phiếu.
        inventoryService.decreaseStock(
                containerType,
                quantity,
                InventoryTransactionType.EXPORT,
                InventoryReferenceType.DELIVERY_REPORT,
                reportId.toString(),
                idempotencyKey,
                "Giao hàng cho khách: " + customerDisplayName,
                employee.getId()
        );

        DeliveryReport report = DeliveryReport.builder()
                .id(reportId)
                .employee(employee)
                .customer(customer)
                .customerName(customerDisplayName)
                .inventory(inventory)
                .quantity(request.getQuantity())
                .emptyReturnedQty(shells.totalGoodShells)
                .damagedEmptyQty(shells.totalDamagedShells)
                .unitPrice(request.getUnitPrice())
                .total(total)
                .actualReceived(actualReceived)
                .cashReceived(totalCashCollected)
                .transferReceived(transferReceived)
                .paymentStatus(paymentStatus)
                .reportDate(request.getReportDate() != null ? request.getReportDate() : LocalDate.now())
                .notes(request.getNotes())
                .receiptUrl(request.getReceiptUrl())
                .build();

        for (DeliveryReportShellReturn sr : shells.entities) {
            sr.setDeliveryReport(report);
        }
        report.getShellReturns().addAll(shells.entities);

        DeliveryReport saved = deliveryReportRepository.save(report);

        // BUG-SHP-03: Đồng bộ ghi sổ Payment (tách CASH / TRANSFER kèm idempotency key)
        if (totalCashCollected > 0) {
            String cashNote = "Thu tiền mặt phiếu giao " + saved.getId()
                    + (transferReceived > 0 ? String.format(" (kèm chuyển khoản %,.0f đ)", transferReceived) : "");
            paymentService.recordDeliveryReportCollection(
                    saved,
                    totalCashCollected,
                    PaymentMethod.CASH,
                    null,
                    cashNote,
                    employeeUsername,
                    "PAYMENT:DELIVERY_REPORT:" + saved.getId() + ":CASH"
            );
        }
        if (transferReceived > 0) {
            paymentService.recordDeliveryReportCollection(
                    saved,
                    transferReceived,
                    PaymentMethod.TRANSFER,
                    request.getReceiptUrl(),
                    "Thu chuyển khoản phiếu giao " + saved.getId(),
                    employeeUsername,
                    "PAYMENT:DELIVERY_REPORT:" + saved.getId() + ":TRANSFER"
            );
        }

        // BUG-SHP-03: Đồng bộ sổ vỏ bình & công nợ vỏ (hoặc cộng thẳng vỏ rỗng nếu khách vãng lai chưa có Customer)
        if (customer != null && customer.getId() != null) {
            String cylinderKeyPrefix = "CYLINDER:DR:" + saved.getId();
            cylinderService.recordGiveOut(
                    customer.getId(),
                    null,
                    inventory.getId(),
                    containerType,
                    quantity,
                    0.0,
                    employeeUsername,
                    cylinderKeyPrefix + ":" + inventory.getId() + ":GIVE_OUT"
            );
            ShellReturnSupport.recordCylinderReturns(
                    customer.getId(),
                    null,
                    cylinderKeyPrefix,
                    shells,
                    inventoryRepository,
                    cylinderService,
                    employeeUsername
            );
        } else {
            for (Map.Entry<UUID, Integer> entry : shells.goodByInventory.entrySet()) {
                int returnedQty = entry.getValue();
                if (returnedQty <= 0) {
                    continue;
                }
                Inventory shellInv = inventoryRepository.findById(entry.getKey()).orElse(inventory);
                inventoryService.increaseEmptyQuantity(
                        shellInv.getContainerType(), returnedQty, "Thu vỏ từ khách: " + customerDisplayName);
                log.info("[DeliveryReport] Cộng vỏ rỗng khách vãng lai: {} +{}",
                        shellInv.getContainerType(), returnedQty);
            }
        }

        log.info("Shipper {} tạo báo cáo giao gas cho khách {}: {} bình {} (tồn đã trừ)",
                employeeUsername, customerDisplayName, request.getQuantity(), containerType);

        return DeliveryReportResponse.fromEntity(saved);
    }

    @Override
    public List<DeliveryReportResponse> getMyReports(String employeeUsername) {
        User employee = userRepository.findByUsername(employeeUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên không tồn tại: " + employeeUsername));

        List<DeliveryReport> reports = deliveryReportRepository.findByEmployeeOrderByReportDateDesc(employee);
        return reports.stream().map(DeliveryReportResponse::fromEntity).toList();
    }

    @Override
    public DeliveryReportResponse getReportById(UUID reportId) {
        DeliveryReport report = deliveryReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Báo cáo giao gas không tồn tại"));
        User scopedShipper = resolveScopedShipperOrNull();
        if (scopedShipper != null && (report.getEmployee() == null
                || !scopedShipper.getId().equals(report.getEmployee().getId()))) {
            throw new AccessDeniedException("Bạn chỉ được xem phiếu giao gas của chính mình");
        }
        return DeliveryReportResponse.fromEntity(report);
    }

    @Override
    public List<DeliveryReportResponse> getAllReportsFiltered(UUID employeeId, LocalDate reportDate, LocalDate fromDate, LocalDate toDate) {
        User scopedShipper = resolveScopedShipperOrNull();
        if (scopedShipper != null) {
            if (employeeId != null && !scopedShipper.getId().equals(employeeId)) {
                throw new AccessDeniedException("Bạn chỉ được xem danh sách phiếu giao gas của chính mình");
            }
            employeeId = scopedShipper.getId();
        }
        List<DeliveryReport> reports;

        // Nếu có reportDate cụ thể, ưu tiên lọc theo ngày đó
        if (reportDate != null) {
            if (employeeId != null) {
                reports = deliveryReportRepository.findByEmployeeIdAndReportDate(employeeId, reportDate);
            } else {
                reports = deliveryReportRepository.findAllByReportDateWithDetails(reportDate);
            }
        }
        // Nếu có khoảng thời gian
        else if (fromDate != null && toDate != null) {
            if (employeeId != null) {
                reports = deliveryReportRepository.findByEmployeeIdAndReportDateBetweenWithDetails(employeeId, fromDate, toDate);
            } else {
                reports = deliveryReportRepository.findAllByReportDateBetweenWithDetails(fromDate, toDate);
            }
        }
        // Nếu chỉ có nhân viên mà không có ngày -> lấy tất cả báo cáo của nhân viên đó
        else if (employeeId != null) {
            User employee = userRepository.findById(employeeId)
                    .orElseThrow(() -> new ResourceNotFoundException("Nhân viên không tồn tại"));
            reports = deliveryReportRepository.findByEmployeeOrderByReportDateDesc(employee);
        }
        // Không có filter gì -> lấy tất cả
        else {
            reports = deliveryReportRepository.findAllWithDetails();
        }

        return reports.stream()
                .map(DeliveryReportResponse::fromEntity)
                .toList();
    }

    @Override
    public List<DeliveryReportResponse> getReportsByOrder(UUID orderId) {
        if (orderId == null) {
            throw new BadRequestException("Mã đơn đặt hàng không được để trống");
        }
        User scopedShipper = resolveScopedShipperOrNull();
        return deliveryReportRepository.findByCustomerOrderId(orderId).stream()
                .filter(r -> scopedShipper == null || (r.getEmployee() != null
                        && scopedShipper.getId().equals(r.getEmployee().getId())))
                .sorted((a, b) -> {
                    if (a.getCreatedAt() == null) return 1;
                    if (b.getCreatedAt() == null) return -1;
                    return b.getCreatedAt().compareTo(a.getCreatedAt());
                })
                .map(DeliveryReportResponse::fromEntity)
                .toList();
    }

    /**
     * Trả về User hiện tại nếu người gọi chỉ có phạm vi SHIPPER (không có quyền xem toàn cửa hàng).
     */
    private User resolveScopedShipperOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        boolean canViewAll = auth.getAuthorities().stream().anyMatch(a -> {
            String code = a.getAuthority();
            return "ROLE_OWNER".equals(code)
                    || "ROLE_ADMIN".equals(code)
                    || "ROLE_CSKH".equals(code)
                    || "ROLE_ACCOUNTANT".equals(code)
                    || PermissionCode.SALES_ORDER_VIEW.authority().equals(code)
                    || PermissionCode.COD_RECONCILE.authority().equals(code)
                    || PermissionCode.FINANCIAL_DASHBOARD_VIEW.authority().equals(code);
        });
        if (canViewAll) {
            return null;
        }
        return userRepository.findByUsername(auth.getName()).orElse(null);
    }

}
