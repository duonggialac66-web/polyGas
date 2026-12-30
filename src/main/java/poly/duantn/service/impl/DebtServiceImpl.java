package poly.duantn.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.DebtResponse;
import poly.duantn.dto.PayDebtRequest;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.CustomerOrderHistory;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.DataScope;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerOrderHistoryRepository;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.DebtService;
import poly.duantn.service.DataScopeService;
import poly.duantn.service.PaymentService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cài đặt nghiệp vụ Sổ nợ
 */
@Service
@Slf4j
public class DebtServiceImpl implements DebtService {

    private final DeliveryReportRepository deliveryReportRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final PaymentService paymentService;
    private final UserRepository userRepository;
    private final CustomerOrderHistoryRepository customerOrderHistoryRepository;
    private final DataScopeService dataScopeService;

    public DebtServiceImpl(DeliveryReportRepository deliveryReportRepository,
                           CustomerOrderRepository customerOrderRepository) {
        this(deliveryReportRepository, customerOrderRepository, null, null, null, null);
    }

    @Autowired
    public DebtServiceImpl(DeliveryReportRepository deliveryReportRepository,
                           CustomerOrderRepository customerOrderRepository,
                           PaymentService paymentService,
                           UserRepository userRepository,
                           CustomerOrderHistoryRepository customerOrderHistoryRepository,
                           DataScopeService dataScopeService) {
        this.deliveryReportRepository = deliveryReportRepository;
        this.customerOrderRepository = customerOrderRepository;
        this.paymentService = paymentService;
        this.userRepository = userRepository;
        this.customerOrderHistoryRepository = customerOrderHistoryRepository;
        this.dataScopeService = dataScopeService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<DebtResponse> getDebts(String customer, UUID employeeId) {
        log.info("Lấy danh sách sổ nợ với filter: customer='{}', employeeId={}", customer, employeeId);

        // Chuyển khoản chưa được xác nhận cũng là khoản phải thu cho đến khi đủ tiền.
        List<DeliveryReport> debtReports = deliveryReportRepository.findByPaymentStatusIn(
                List.of(PaymentStatus.DEBT, PaymentStatus.TRANSFER));
        DataScope scope = currentDebtScope();
        UUID scopedEmployeeId = employeeId;
        if (isAssignedDebtScope(scope)) {
            scopedEmployeeId = dataScopeService.currentUserId();
            if (scopedEmployeeId == null) {
                return List.of();
            }
        }
        UUID effectiveEmployeeId = scopedEmployeeId;

        List<DeliveryReport> filteredReports = debtReports.stream()
                .filter(report -> {
                    double total = report.getTotal() != null ? report.getTotal() : 0.0;
                    double actualReceived = report.getActualReceived() != null ? report.getActualReceived() : 0.0;
                    return total > actualReceived;
                })
                // Shipper chỉ xem công nợ phát sinh từ phiếu giao của chính mình.
                .filter(report -> {
                    if (effectiveEmployeeId == null) return true;
                    return report.getEmployee() != null
                            && effectiveEmployeeId.equals(report.getEmployee().getId());
                })
                // Lọc theo từ khóa khách hàng (tên hoặc số điện thoại)
                .filter(report -> {
                    if (customer == null || customer.trim().isEmpty()) return true;
                    String kw = customer.trim().toLowerCase();

                    boolean matchName = report.getCustomerName() != null 
                            && report.getCustomerName().toLowerCase().contains(kw);

                    boolean matchPhone = report.getCustomer() != null 
                            && report.getCustomer().getPhone() != null 
                            && report.getCustomer().getPhone().contains(kw);

                    return matchName || matchPhone;
                })
                // Sắp xếp ngày báo cáo mới nhất lên trước
                .sorted((r1, r2) -> {
                    if (r1.getReportDate() != null && r2.getReportDate() != null) {
                        int dateCmp = r2.getReportDate().compareTo(r1.getReportDate());
                        if (dateCmp != 0) return dateCmp;
                    }
                    if (r1.getCreatedAt() != null && r2.getCreatedAt() != null) {
                        return r2.getCreatedAt().compareTo(r1.getCreatedAt());
                    }
                    return 0;
                })
                .collect(Collectors.toList());

        List<UUID> orderIds = filteredReports.stream()
                .map(DeliveryReport::getCustomerOrderId)
                .filter(id -> id != null)
                .distinct()
                .collect(Collectors.toList());
        Map<UUID, String> orderCodes = orderIds.isEmpty()
                ? Map.of()
                : customerOrderRepository.findAllById(orderIds).stream()
                        .collect(Collectors.toMap(CustomerOrderEntity::getId, CustomerOrderEntity::getOrderCode));

        return filteredReports.stream()
                .map(report -> DebtResponse.fromEntity(
                        report,
                        report.getCustomerOrderId() == null
                                ? null
                                : orderCodes.get(report.getCustomerOrderId())))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public DebtResponse payDebt(UUID reportId, PayDebtRequest request) {
        if (request == null || request.getAmountPaid() == null || request.getAmountPaid() <= 0) {
            throw new BadRequestException("Số tiền thanh toán phải lớn hơn 0");
        }

        DeliveryReport report = deliveryReportRepository.findById(reportId)
                .orElseThrow(() -> new ResourceNotFoundException("Phiếu giao gas", "reportId", reportId));

        if (isAssignedDebtScope(currentDebtScope())) {
            UUID currentUserId = dataScopeService.currentUserId();
            UUID reportEmployeeId = report.getEmployee() != null ? report.getEmployee().getId() : null;
            if (currentUserId == null || !currentUserId.equals(reportEmployeeId)) {
                throw new BadRequestException("Bạn chỉ được thu nợ từ phiếu giao của chính mình");
            }
        }

        double total = (report.getTotal() != null) ? report.getTotal() : 0.0;
        double currentActual = (report.getActualReceived() != null) ? report.getActualReceived() : 0.0;
        double remainingBefore = Math.max(0.0, total - currentActual);

        if (remainingBefore <= 0.01) {
            throw new BadRequestException("Đơn hàng này đã được thanh toán đủ, không còn nợ.");
        }

        double amountPaid = request.getAmountPaid();
        if (amountPaid > remainingBefore + 0.01) {
            throw new BadRequestException(String.format(
                    "Số tiền thanh toán (%,.0f đ) vượt quá số nợ còn lại (%,.0f đ)",
                    amountPaid, remainingBefore));
        }
        double effectivePaid = Math.min(amountPaid, remainingBefore);
        double newActual = currentActual + effectivePaid;
        if (total - newActual < 0.01) {
            newActual = total;
        }
        report.setActualReceived(newActual);

        // Chưa có tách tiền mặt/chuyển khoản (dữ liệu cũ) thì suy ra từ trạng thái trước khi cộng thêm.
        double oldCash;
        double oldTransfer;
        if (report.getCashReceived() != null || report.getTransferReceived() != null) {
            oldCash = report.getCashReceived() != null ? report.getCashReceived() : 0.0;
            oldTransfer = report.getTransferReceived() != null ? report.getTransferReceived() : 0.0;
        } else if (report.getPaymentStatus() == PaymentStatus.TRANSFER) {
            oldCash = 0.0;
            oldTransfer = currentActual;
        } else {
            oldCash = currentActual;
            oldTransfer = 0.0;
        }
        boolean isTransfer = request.getPaymentMethod() == PaymentMethod.TRANSFER;
        if (isTransfer) {
            report.setCashReceived(oldCash);
            report.setTransferReceived(oldTransfer + effectivePaid);
        } else {
            report.setCashReceived(oldCash + effectivePaid);
            report.setTransferReceived(oldTransfer);
        }

        // Logic cốt lõi: Nếu actualReceived >= total thì tự động đổi payment_status sang PaymentStatus.PAID
        if (newActual >= total) {
            report.setPaymentStatus(PaymentStatus.PAID);
            log.info("Đơn {} đã hoàn tất thanh toán (Đã thu {} / Tổng {}). Trạng thái chuyển sang PAID.",
                    reportId, newActual, total);
        } else {
            log.info("Thu nợ đơn {}: Thu thêm {}, đã thu lũy kế {} / Tổng {}, còn nợ {}",
                    reportId, effectivePaid, newActual, total, (total - newActual));
        }

        User collector = resolveCurrentCollector();
        String collectorName = collector != null && collector.getName() != null
                ? collector.getName()
                : (collector != null ? collector.getUsername() : null);

        // Bổ sung ghi chú thu nợ kèm người thu để quy trách nhiệm
        String methodLabel = isTransfer ? "CK" : "TM";
        if (request.getNotes() != null && !request.getNotes().trim().isEmpty()) {
            String existingNotes = (report.getNotes() != null && !report.getNotes().trim().isEmpty())
                    ? report.getNotes() + " | "
                    : "";
            String byPart = collectorName != null ? " - Thu bởi " + collectorName : "";
            report.setNotes(existingNotes + "Thu nợ (" + methodLabel + "): "
                    + String.format("%,.0f đ", effectivePaid) + " (" + request.getNotes().trim() + ")" + byPart);
        } else if (collectorName != null) {
            String existingNotes = (report.getNotes() != null && !report.getNotes().trim().isEmpty())
                    ? report.getNotes() + " | "
                    : "";
            report.setNotes(existingNotes + "Thu nợ (" + methodLabel + "): "
                    + String.format("%,.0f đ", effectivePaid) + " - Thu bởi " + collectorName);
        }

        DeliveryReport saved = deliveryReportRepository.save(report);
        CustomerOrderEntity linkedOrder = saved.getCustomerOrderId() == null
                ? null
                : customerOrderRepository.findById(saved.getCustomerOrderId()).orElse(null);
        String orderCode = linkedOrder != null ? linkedOrder.getOrderCode() : null;

        // Nếu thu nợ bằng tiền mặt cho đơn đặt hàng và có đăng nhập -> ghi sổ thu COD cho người thu (shipper)
        if (!isTransfer && paymentService != null && saved.getCustomerOrderId() != null && collector != null) {
            try {
                paymentService.recordCollection(
                        saved.getCustomerOrderId(),
                        effectivePaid,
                        PaymentMethod.CASH,
                        null,
                        "Thu nợ đơn " + (orderCode != null ? orderCode : saved.getCustomerOrderId())
                                + (request.getNotes() != null && !request.getNotes().isBlank()
                                    ? " - " + request.getNotes().trim() : ""),
                        collector.getUsername(),
                        "PAYMENT:DEBT:" + reportId + ":" + UUID.randomUUID()
                );
            } catch (Exception ex) {
                log.warn("Không ghi được giao dịch COD khi thu nợ {}: {}", reportId, ex.getMessage());
            }
        }

        // Ghi vết vào lịch sử đơn đặt hàng nếu phiếu nợ gắn với đơn đặt
        if (customerOrderHistoryRepository != null && linkedOrder != null) {
            LocalDateTime now = LocalDateTime.now();
            double remainingAfter = Math.max(0.0, total - newActual);
            customerOrderHistoryRepository.save(CustomerOrderHistory.builder()
                    .customerOrder(linkedOrder)
                    .action("DEBT_COLLECTED")
                    .previousStatus(linkedOrder.getStatus() != null ? linkedOrder.getStatus().name() : null)
                    .newStatus(linkedOrder.getStatus() != null ? linkedOrder.getStatus().name() : null)
                    .performedById(collector != null ? collector.getId() : null)
                    .performedByName(collectorName != null ? collectorName : "Nhân viên")
                    .performedByRole(collector != null && collector.getRole() != null ? collector.getRole().name() : "STAFF")
                    .occurredAt(now)
                    .confirmedAt(now)
                    .reason(request.getNotes())
                    .newDataJson(String.format(
                            "{\"collected\":%.0f,\"method\":\"%s\",\"remainingDebt\":%.0f}",
                            effectivePaid, methodLabel, remainingAfter))
                    .note(String.format("Thu nợ %,.0f đ (%s), còn nợ %,.0f đ", effectivePaid, methodLabel, remainingAfter))
                    .build());
        }

        return DebtResponse.fromEntity(saved, orderCode);
    }

    private DataScope currentDebtScope() {
        if (dataScopeService == null) {
            return DataScope.STORE_ALL;
        }
        DataScope scope = dataScopeService.currentScope(PermissionCode.CUSTOMER_CREDIT_VIEW);
        return scope != null ? scope : DataScope.STORE_ALL;
    }

    private boolean isAssignedDebtScope(DataScope scope) {
        return scope == DataScope.ASSIGNED_RECORDS || scope == DataScope.OWN_CREATED;
    }

    private User resolveCurrentCollector() {
        if (userRepository == null) {
            return null;
        }
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || auth.getName() == null || "anonymousUser".equals(auth.getName())) {
                return null;
            }
            return userRepository.findByUsername(auth.getName()).orElse(null);
        } catch (Exception ignored) {
            return null;
        }
    }
}
