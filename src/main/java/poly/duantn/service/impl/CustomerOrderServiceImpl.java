package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.*;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.DeliveryShiftStatus;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.*;
import poly.duantn.service.CustomerOrderService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.OrderDeliveryReportBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class CustomerOrderServiceImpl implements CustomerOrderService {

    private final CustomerOrderRepository customerOrderRepository;
    private final CustomerRepository customerRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final NotificationService notificationService;
    private final OrderDeliveryReportBuilder deliveryReportBuilder;

    @Override
    public List<CustomerOrderResponse> getOrders(
            CustomerOrderStatus status,
            UUID customerId,
            UUID employeeId,
            String currentUsername,
            boolean isStaff
    ) {
        List<CustomerOrderEntity> orders;

        if (!isStaff) {
            Customer selfCustomer = resolveSelfCustomer(currentUsername);
            orders = customerOrderRepository.findByCustomerIdOrderByCreatedAtDesc(selfCustomer.getId());
        } else if (customerId != null) {
            orders = customerOrderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        } else if (employeeId != null) {
            orders = customerOrderRepository.findByAssignedEmployeeIdOrderByCreatedAtDesc(employeeId);
        } else if (status != null) {
            orders = customerOrderRepository.findByStatusOrderByCreatedAtDesc(status);
        } else {
            orders = customerOrderRepository.findAllByOrderByCreatedAtDesc();
        }

        if (status != null) {
            orders = orders.stream()
                    .filter(o -> o.getStatus() == status)
                    .collect(Collectors.toList());
        }

        return orders.stream()
                .map(CustomerOrderResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public CustomerOrderResponse getOrderById(UUID id, String currentUsername, boolean isStaff) {
        CustomerOrderEntity order = customerOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", id));
        verifyOrderAccess(order, currentUsername, isStaff);
        return CustomerOrderResponse.fromEntity(order);
    }

    @Override
    @Transactional
    public CustomerOrderResponse createOrder(CustomerOrderRequest request, String currentUsername, boolean isStaff) {
        Customer customer = resolveTargetCustomer(request.getCustomerId(), currentUsername, isStaff);

        User assignedEmployee = null;
        if (isStaff && request.getAssignedEmployeeId() != null) {
            assignedEmployee = resolveAssignableStaff(request.getAssignedEmployeeId());
        }

        // Khách hàng đặt online → QUOTE_REQUESTED (chờ admin báo giá)
        // Nhân viên tạo đơn → PENDING (có sẵn giá)
        CustomerOrderStatus initialStatus;
        if (!isStaff) {
            initialStatus = CustomerOrderStatus.QUOTE_REQUESTED;
        } else if (assignedEmployee != null) {
            initialStatus = CustomerOrderStatus.ASSIGNED;
        } else {
            initialStatus = CustomerOrderStatus.PENDING;
        }

        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .orderCode(generateUniqueOrderCode())
                .customer(customer)
                .assignedEmployee(assignedEmployee)
                .deliveryAddress(request.getDeliveryAddress().trim())
                .latitude(request.getLatitude() != null ? request.getLatitude() : customer.getLatitude())
                .longitude(request.getLongitude() != null ? request.getLongitude() : customer.getLongitude())
                .status(initialStatus)
                .notes(request.getNotes())
                .build();

        buildOrderItems(order, request.getItems(), customer, isStaff);
        order.recalculateTotalAmount();

        CustomerOrderEntity saved = customerOrderRepository.save(order);
        log.info("Đã tạo đơn đặt gas {} cho khách '{}' (trạng thái: {}, tổng tiền: {})",
                saved.getOrderCode(), customer.getName(), saved.getStatus(), saved.getTotalAmount());

        // Thông báo cho admin khi khách gửi yêu cầu báo giá
        if (!isStaff) {
            notifyAdminNewQuoteRequest(saved);
        }

        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public CustomerOrderResponse updateOrder(UUID id, CustomerOrderRequest request, String currentUsername, boolean isStaff) {
        CustomerOrderEntity order = customerOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", id));
        verifyOrderAccess(order, currentUsername, isStaff);

        if (order.getStatus() != CustomerOrderStatus.QUOTE_REQUESTED
                && order.getStatus() != CustomerOrderStatus.PENDING) {
            throw new BadRequestException("Chỉ có thể chỉnh sửa đơn hàng khi ở trạng thái Chờ báo giá hoặc Chờ xác nhận");
        }

        if (request.getDeliveryAddress() != null && !request.getDeliveryAddress().isBlank()) {
            order.setDeliveryAddress(request.getDeliveryAddress().trim());
        }
        if (request.getLatitude() != null) {
            order.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            order.setLongitude(request.getLongitude());
        }
        if (request.getNotes() != null) {
            order.setNotes(request.getNotes());
        }
        if (isStaff && request.getAssignedEmployeeId() != null) {
            User employee = resolveAssignableStaff(request.getAssignedEmployeeId());
            order.setAssignedEmployee(employee);
            if (order.getStatus() == CustomerOrderStatus.PENDING) {
                order.setStatus(CustomerOrderStatus.ASSIGNED);
            }
        }

        if (request.getItems() != null && !request.getItems().isEmpty()) {
            order.getItems().clear();
            buildOrderItems(order, request.getItems(), order.getCustomer(), isStaff);
        }
        order.recalculateTotalAmount();

        CustomerOrderEntity saved = customerOrderRepository.save(order);
        log.info("Đã cập nhật đơn đặt gas {}", saved.getOrderCode());
        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public CustomerOrderResponse updateOrderStatus(UUID id, CustomerOrderStatusRequest request) {
        CustomerOrderEntity order = customerOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", id));

        CustomerOrderStatus currentStatus = order.getStatus();
        CustomerOrderStatus nextStatus = request.getStatus();

        if (currentStatus != null && currentStatus.isTerminal()) {
            throw new BadRequestException("Đơn hàng đã ở trạng thái cuối (" + currentStatus.getLabel() + "), không thể thay đổi thêm");
        }

        if (currentStatus == null || !currentStatus.canTransitionTo(nextStatus)) {
            throw new BadRequestException(
                    "Không thể chuyển trạng thái đơn hàng từ '"
                    + (currentStatus != null ? currentStatus.getLabel() : "Không xác định")
                    + "' sang '" + nextStatus.getLabel() + "'"
            );
        }

        // Kết quả giao hàng (thành công / thất bại) chỉ được ghi nhận bởi shipper thông qua
        // các API giao hàng chuyên dụng để đảm bảo tạo phiếu báo cáo và cập nhật tồn kho đúng
        if (nextStatus == CustomerOrderStatus.COMPLETED || nextStatus == CustomerOrderStatus.FAILED) {
            throw new BadRequestException("Vui lòng sử dụng chức năng giao hàng của shipper để cập nhật kết quả giao hàng");
        }

        // Đơn đã nằm trong ca giao hàng: không cho đổi shipper hoặc tự chuyển sang Đang giao
        DeliveryShift shift = order.getDeliveryShift();
        if (shift != null) {
            if (nextStatus == CustomerOrderStatus.DELIVERING) {
                throw new BadRequestException("Đơn hàng thuộc ca giao " + shift.getCode()
                        + ". Shipper cần xác nhận nhận ca và nhận đơn trên trang công việc");
            }
            if (request.getAssignedEmployeeId() != null && shift.getShipper() != null
                    && !shift.getShipper().getId().equals(request.getAssignedEmployeeId())) {
                throw new BadRequestException("Không thể đổi shipper cho đơn hàng đã thuộc ca giao "
                        + shift.getCode() + ". Vui lòng hủy đơn khỏi ca nếu cần phân công lại");
            }
        }

        if (nextStatus == CustomerOrderStatus.CANCELLED) {
            if (request.getCancelReason() == null || request.getCancelReason().isBlank()) {
                throw new BadRequestException("Vui lòng nhập lý do hủy đơn hàng");
            }
            order.setCancelReason(request.getCancelReason().trim());
        } else {
            if (request.getAssignedEmployeeId() != null) {
                User employee = resolveAssignableStaff(request.getAssignedEmployeeId());
                order.setAssignedEmployee(employee);
            } else if (nextStatus == CustomerOrderStatus.ASSIGNED && order.getAssignedEmployee() == null) {
                throw new BadRequestException("Vui lòng chọn nhân viên giao hàng (assignedEmployeeId) khi chuyển sang trạng thái Đã phân công");
            }
        }

        // Chốt đơn: trừ tồn bình đầy, cộng vỏ rỗng thu về và ghi nhật ký kho
        if (nextStatus == CustomerOrderStatus.COMPLETED) {
            applyCompletionToInventory(order);
        }

        order.setStatus(nextStatus);
        CustomerOrderEntity saved = customerOrderRepository.save(order);
        log.info("Đã chuyển trạng thái đơn {} từ {} -> {}", saved.getOrderCode(), currentStatus, nextStatus);
        notifyStatusChange(saved, nextStatus);
        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public CustomerOrderResponse submitQuote(UUID orderId, QuoteRequest request) {
        CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));

        if (order.getStatus() != CustomerOrderStatus.QUOTE_REQUESTED) {
            throw new BadRequestException("Chỉ có thể báo giá khi đơn hàng đang ở trạng thái Chờ báo giá");
        }

        // Map inventoryId → unitPrice từ request
        Map<UUID, Double> priceMap = new HashMap<>();
        for (QuoteItemRequest item : request.getItems()) {
            priceMap.put(item.getInventoryId(), item.getUnitPrice());
        }

        // Cập nhật đơn giá cho từng dòng sản phẩm
        boolean matchedAny = false;
        for (CustomerOrderItemEntity orderItem : order.getItems()) {
            UUID invId = orderItem.getInventory().getId();
            Double quotedPrice = priceMap.get(invId);
            if (quotedPrice != null) {
                orderItem.setUnitPrice(quotedPrice);
                orderItem.calculateSubtotal();
                matchedAny = true;
            }
        }

        if (!matchedAny) {
            throw new BadRequestException("Không tìm thấy dòng sản phẩm nào khớp để báo giá");
        }

        order.recalculateTotalAmount();
        order.setStatus(CustomerOrderStatus.QUOTED);

        CustomerOrderEntity saved = customerOrderRepository.save(order);
        log.info("Đã báo giá đơn {} (tổng: {} ₫)", saved.getOrderCode(), saved.getTotalAmount());
        notifyStatusChange(saved, CustomerOrderStatus.QUOTED);
        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public CustomerOrderResponse confirmOrRejectQuote(UUID orderId, String currentUsername, boolean accepted) {
        CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));

        // Chỉ khách hàng sở hữu đơn mới được xác nhận/từ chối
        verifyOrderAccess(order, currentUsername, false);

        if (order.getStatus() != CustomerOrderStatus.QUOTED) {
            throw new BadRequestException("Chỉ có thể xác nhận hoặc từ chối khi đơn hàng đang ở trạng thái Đã báo giá");
        }

        if (accepted) {
            // Kiểm tra tồn kho trước khi xác nhận
            validateStockAvailability(order);
            order.setStatus(CustomerOrderStatus.PENDING);
            log.info("Khách hàng đã xác nhận báo giá đơn {}", order.getOrderCode());
        } else {
            order.setStatus(CustomerOrderStatus.REJECTED);
            log.info("Khách hàng đã từ chối báo giá đơn {}", order.getOrderCode());
        }

        CustomerOrderEntity saved = customerOrderRepository.save(order);
        notifyStatusChange(saved, saved.getStatus());
        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void deleteOrder(UUID id, String currentUsername, boolean isStaff) {
        CustomerOrderEntity order = customerOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", id));
        verifyOrderAccess(order, currentUsername, isStaff);

        if (order.getStatus() != CustomerOrderStatus.QUOTE_REQUESTED
                && order.getStatus() != CustomerOrderStatus.PENDING
                && order.getStatus() != CustomerOrderStatus.CANCELLED
                && order.getStatus() != CustomerOrderStatus.REJECTED) {
            throw new BadRequestException("Chỉ có thể xóa đơn hàng ở trạng thái Chờ báo giá, Chờ xác nhận, Đã hủy hoặc Đã từ chối");
        }

        customerOrderRepository.delete(order);
        log.info("Đã xóa đơn đặt gas {}", order.getOrderCode());
    }

    @Override
    @Transactional
    public CustomerOrderResponse acceptOrder(UUID orderId, String currentUsername) {
        CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));

        if (order.getStatus() != CustomerOrderStatus.ASSIGNED) {
            throw new BadRequestException("Chỉ có thể nhận đơn khi đơn đang ở trạng thái Đã phân công");
        }

        // Kiểm tra shipper đúng người được phân công
        User shipper = resolveEmployeeByUsername(currentUsername);
        if (order.getAssignedEmployee() == null || !order.getAssignedEmployee().getId().equals(shipper.getId())) {
            throw new BadRequestException("Bạn không phải là shipper được phân công cho đơn hàng này");
        }

        // Đơn thuộc ca giao hàng: shipper phải xác nhận nhận ca trước khi bắt đầu giao
        requireShiftInProgressForOrder(order, "nhận đơn");

        order.setStatus(CustomerOrderStatus.DELIVERING);
        CustomerOrderEntity saved = customerOrderRepository.save(order);
        log.info("Shipper {} đã nhận đơn {}", shipper.getName(), saved.getOrderCode());

        // Thông báo cho admin biết shipper đã nhận đơn
        notifyAdminShipperAccepted(saved);
        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public DeliveryReportResponse completeOrder(UUID orderId, CompleteOrderRequest request, String currentUsername) {
        CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));

        if (order.getStatus() != CustomerOrderStatus.DELIVERING) {
            throw new BadRequestException("Chỉ có thể hoàn thành đơn khi đơn đang ở trạng thái Đang giao hàng");
        }

        // Kiểm tra shipper đúng người được phân công
        User shipper = resolveEmployeeByUsername(currentUsername);
        if (order.getAssignedEmployee() == null || !order.getAssignedEmployee().getId().equals(shipper.getId())) {
            throw new BadRequestException("Bạn không phải là shipper được phân công cho đơn hàng này");
        }

        // Đơn thuộc ca giao hàng: chỉ được hoàn thành khi ca đang giao
        requireShiftInProgressForOrder(order, "hoàn thành đơn");

        if (order.getItems() == null || order.getItems().isEmpty()) {
            throw new BadRequestException("Đơn hàng không có sản phẩm, không thể tạo báo cáo giao gas");
        }

        // Đơn trong ca đã trừ bình đầy lúc lập phiếu bàn giao → không trừ lần nữa
        boolean deductFullStock = order.getDeliveryShift() == null;
        DeliveryReport primaryReport = deliveryReportBuilder.buildAndSaveReports(order, shipper, request, deductFullStock);

        // Chuyển đơn sang COMPLETED
        order.setStatus(CustomerOrderStatus.COMPLETED);
        customerOrderRepository.save(order);
        log.info("Đơn {} đã chuyển sang COMPLETED", order.getOrderCode());
        notifyStatusChange(order, CustomerOrderStatus.COMPLETED);

        return primaryReport != null ? DeliveryReportResponse.fromEntity(primaryReport) : null;
    }

    @Override
    @Transactional
    public CustomerOrderResponse failOrder(UUID orderId, FailOrderRequest request, String currentUsername) {
        CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));

        if (order.getStatus() != CustomerOrderStatus.DELIVERING) {
            throw new BadRequestException("Chỉ có thể đánh dấu giao thất bại khi đơn đang ở trạng thái Đang giao hàng");
        }

        if (request == null || request.getReason() == null || request.getReason().isBlank()) {
            throw new BadRequestException("Vui lòng nhập lý do giao hàng thất bại");
        }

        // Kiểm tra shipper đúng người được phân công
        User shipper = resolveEmployeeByUsername(currentUsername);
        if (order.getAssignedEmployee() == null || !order.getAssignedEmployee().getId().equals(shipper.getId())) {
            throw new BadRequestException("Bạn không phải là shipper được phân công cho đơn hàng này");
        }

        requireShiftInProgressForOrder(order, "cập nhật kết quả giao hàng");

        // Giữ nguyên tồn kho khi giao thất bại; phần bình chưa giao sẽ được hoàn lại khi admin duyệt báo cáo ca
        order.setFailureReason(request.getReason().trim());
        order.setStatus(CustomerOrderStatus.FAILED);
        CustomerOrderEntity saved = customerOrderRepository.save(order);
        log.info("Shipper {} đánh dấu đơn {} giao thất bại: {}", shipper.getName(), saved.getOrderCode(), saved.getFailureReason());
        notifyStatusChange(saved, CustomerOrderStatus.FAILED);
        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    public CustomerOrderResponse getShipperOrderById(UUID id, String currentUsername) {
        User shipper = resolveEmployeeByUsername(currentUsername);
        CustomerOrderEntity order = customerOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", id));
        if (order.getAssignedEmployee() == null || !order.getAssignedEmployee().getId().equals(shipper.getId())) {
            throw new org.springframework.security.access.AccessDeniedException("Bạn chỉ được xem đơn hàng được phân công cho mình");
        }
        return CustomerOrderResponse.fromEntity(order);
    }

    @Override
    public List<CustomerOrderResponse> getShipperOrders(CustomerOrderStatus status, String currentUsername) {
        User shipper = resolveEmployeeByUsername(currentUsername);
        List<CustomerOrderEntity> orders = customerOrderRepository.findByAssignedEmployeeIdOrderByCreatedAtDesc(shipper.getId());

        if (status != null) {
            orders = orders.stream()
                    .filter(o -> o.getStatus() == status)
                    .collect(Collectors.toList());
        }

        return orders.stream()
                .map(CustomerOrderResponse::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Kiểm tra tồn kho đủ để đáp ứng đơn hàng (gọi khi khách xác nhận báo giá)
     */
    private void validateStockAvailability(CustomerOrderEntity order) {
        if (order.getItems() == null || order.getItems().isEmpty()) {
            return;
        }

        Map<UUID, Integer> totalByInventory = new HashMap<>();
        for (CustomerOrderItemEntity item : order.getItems()) {
            Inventory inv = item.getInventory();
            if (inv == null) continue;
            totalByInventory.merge(inv.getId(), item.getQuantity() != null ? item.getQuantity() : 0, Integer::sum);
        }

        for (Map.Entry<UUID, Integer> entry : totalByInventory.entrySet()) {
            Inventory inv = inventoryRepository.findById(entry.getKey()).orElse(null);
            if (inv == null) continue;
            int available = inv.getFullQuantity() != null ? inv.getFullQuantity() : 0;
            int requested = entry.getValue();
            if (available < requested) {
                throw new BadRequestException(
                        "Số lượng bình '" + inv.getContainerType() + "' trong kho (" + available
                                + ") không đủ cho số lượng đặt (" + requested + ")"
                );
            }
        }
    }

    /**
     * Chốt đơn khách hàng sang COMPLETED: đồng bộ tồn kho và ghi nhật ký kho.
     * Mỗi bình giao đi trừ 1 bình đầy và cộng 1 vỏ rỗng thu về.
     * Nếu đơn đã có phiếu giao gas thì phiếu đó đã trừ tồn — bỏ qua để tránh trừ hai lần.
     */
    private void applyCompletionToInventory(CustomerOrderEntity order) {
        if (order.getItems() == null || order.getItems().isEmpty()) {
            return;
        }

        if (deliveryReportRepository.existsByCustomerOrderId(order.getId())) {
            log.info("Đơn {} đã có phiếu giao gas, bỏ qua trừ tồn kho khi chốt đơn", order.getOrderCode());
            return;
        }

        for (CustomerOrderItemEntity item : order.getItems()) {
            Inventory inventory = item.getInventory();
            if (inventory == null) {
                continue;
            }

            int quantity = item.getQuantity() != null ? item.getQuantity() : 0;
            if (quantity <= 0) {
                continue;
            }

            int fullBefore = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
            int emptyBefore = inventory.getEmptyQuantity() != null ? inventory.getEmptyQuantity() : 0;

            if (fullBefore < quantity) {
                throw new BadRequestException("Số lượng bình '" + inventory.getContainerType()
                        + "' trong kho (" + fullBefore + ") không đủ để chốt đơn " + order.getOrderCode());
            }

            int fullAfter = fullBefore - quantity;
            int emptyAfter = emptyBefore + quantity;

            inventory.setFullQuantity(fullAfter);
            inventory.setEmptyQuantity(emptyAfter);
            inventory.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(inventory);

            log.info("Chốt đơn {}: kho {} -{} bình đầy, +{} vỏ rỗng",
                    order.getOrderCode(), inventory.getContainerType(), quantity, quantity);
        }
    }

    private void buildOrderItems(
            CustomerOrderEntity order,
            List<CustomerOrderItemRequest> itemRequests,
            Customer customer,
            boolean isStaff
    ) {
        // Gộp số lượng theo inventoryId để kiểm tra tồn kho
        Map<UUID, Integer> totalRequestedByInventory = new HashMap<>();
        Map<UUID, Inventory> inventoryCache = new HashMap<>();

        for (CustomerOrderItemRequest reqItem : itemRequests) {
            Inventory inv = inventoryCache.computeIfAbsent(
                    reqItem.getInventoryId(),
                    invId -> inventoryRepository.findById(invId)
                            .orElseThrow(() -> new ResourceNotFoundException("Loại bình gas", "id", invId))
            );
            totalRequestedByInventory.merge(inv.getId(), reqItem.getQuantity(), Integer::sum);
        }

        // Staff tạo đơn → kiểm tra tồn ngay; Customer đặt → chỉ kiểm tra khi xác nhận báo giá
        if (isStaff) {
            for (Map.Entry<UUID, Integer> entry : totalRequestedByInventory.entrySet()) {
                Inventory inv = inventoryCache.get(entry.getKey());
                int requested = entry.getValue();
                int available = inv.getFullQuantity() != null ? inv.getFullQuantity() : 0;
                if (available < requested) {
                    throw new BadRequestException(
                            "Số lượng bình '" + inv.getContainerType() + "' trong kho (" + available + ") không đủ cho số lượng đặt (" + requested + ")"
                    );
                }
            }
        }

        for (CustomerOrderItemRequest reqItem : itemRequests) {
            Inventory inv = inventoryCache.get(reqItem.getInventoryId());

            // Khách hàng đặt → unitPrice = 0 (chờ admin báo giá)
            // Staff tạo đơn → dùng giá được truyền vào hoặc giá mặc định
            Double resolvedPrice;
            if (!isStaff) {
                resolvedPrice = 0.0;
            } else if (reqItem.getUnitPrice() != null) {
                resolvedPrice = reqItem.getUnitPrice();
            } else {
                resolvedPrice = inv.getDefaultMinPrice() != null ? inv.getDefaultMinPrice() : 0.0;
            }

            CustomerOrderItemEntity orderItem = CustomerOrderItemEntity.builder()
                    .inventory(inv)
                    .quantity(reqItem.getQuantity())
                    .unitPrice(resolvedPrice)
                    .build();
            orderItem.calculateSubtotal();
            order.addItem(orderItem);
        }
    }

    private Customer resolveSelfCustomer(String currentUsername) {
        if (currentUsername == null || currentUsername.isBlank()) {
            throw new BadRequestException("Không xác định được tài khoản đang đăng nhập");
        }
        return customerRepository.findByUserUsername(currentUsername)
                .orElseThrow(() -> new ResourceNotFoundException("Hồ sơ khách hàng cho tài khoản '" + currentUsername + "'"));
    }

    private Customer resolveTargetCustomer(UUID requestedCustomerId, String currentUsername, boolean isStaff) {
        if (!isStaff) {
            Customer self = resolveSelfCustomer(currentUsername);
            if (requestedCustomerId != null && !self.getId().equals(requestedCustomerId)) {
                throw new BadRequestException("Bạn không có quyền đặt đơn cho khách hàng khác");
            }
            return self;
        }

        if (requestedCustomerId != null) {
            return customerRepository.findById(requestedCustomerId)
                    .orElseThrow(() -> new ResourceNotFoundException("Khách hàng", "id", requestedCustomerId));
        }
        return resolveSelfCustomer(currentUsername);
    }

    private void verifyOrderAccess(CustomerOrderEntity order, String currentUsername, boolean isStaff) {
        if (isStaff) {
            return;
        }
        Customer self = resolveSelfCustomer(currentUsername);
        if (order.getCustomer() == null || !self.getId().equals(order.getCustomer().getId())) {
            throw new BadRequestException("Bạn không có quyền truy cập đơn hàng của khách hàng khác");
        }
    }

    private User resolveAssignableStaff(UUID employeeId) {
        User employee = userRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên giao hàng", "id", employeeId));
        if (employee.getRole() != Role.EMPLOYEE && employee.getRole() != Role.ADMIN) {
            throw new BadRequestException("Chỉ có thể phân công cho tài khoản nhân viên (EMPLOYEE) hoặc quản trị viên (ADMIN)");
        }
        if (employee.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("Không thể phân công đơn hàng cho tài khoản đang ngừng hoạt động (INACTIVE)");
        }
        return employee;
    }

    private String generateUniqueOrderCode() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        for (int i = 0; i < 10; i++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String code = "ORD-" + datePart + "-" + suffix;
            if (!customerOrderRepository.existsByOrderCode(code)) {
                return code;
            }
        }
        return "ORD-" + System.currentTimeMillis();
    }

    // ===== NOTIFICATIONS =====

    /**
     * Gửi thông báo cho khách hàng (và shipper nếu có) khi đơn đổi trạng thái.
     * Lỗi gửi thông báo không được làm hỏng luồng đổi trạng thái.
     */
    private void notifyStatusChange(CustomerOrderEntity order, CustomerOrderStatus status) {
        if (order == null || status == null) {
            return;
        }
        notifyCustomer(order, status);
        notifyAssignedEmployee(order, status);
        // Khi khách xác nhận → thông báo cho admin
        if (status == CustomerOrderStatus.PENDING) {
            notifyAdminOrderConfirmed(order);
        }
        // Khi khách từ chối → thông báo cho admin
        if (status == CustomerOrderStatus.REJECTED) {
            notifyAdminOrderRejected(order);
        }
        // Khi shipper giao thất bại → thông báo cho admin
        if (status == CustomerOrderStatus.FAILED) {
            notifyAdminOrderFailed(order);
        }
    }

    /**
     * Đơn hàng thuộc ca giao hàng chỉ được thao tác khi ca đang ở trạng thái IN_PROGRESS.
     */
    private void requireShiftInProgressForOrder(CustomerOrderEntity order, String action) {
        DeliveryShift shift = order.getDeliveryShift();
        if (shift == null) {
            return;
        }
        if (shift.getStatus() == DeliveryShiftStatus.WAITING_CONFIRM) {
            throw new BadRequestException("Vui lòng xác nhận nhận ca giao hàng " + shift.getCode()
                    + " trước khi " + action);
        }
        if (shift.getStatus() != DeliveryShiftStatus.IN_PROGRESS) {
            throw new BadRequestException("Ca giao hàng " + shift.getCode() + " đang ở trạng thái '"
                    + shift.getStatus().getLabel() + "', không thể " + action);
        }
    }

    private void notifyCustomer(CustomerOrderEntity order, CustomerOrderStatus status) {
        try {
            if (order.getCustomer() == null || order.getCustomer().getUser() == null) {
                return;
            }
            String code = order.getOrderCode();
            String title = "Đơn " + code + ": " + status.getLabel();
            String message = switch (status) {
                case QUOTED -> {
                    double total = order.getTotalAmount() != null ? order.getTotalAmount() : 0.0;
                    yield "PolyGas đã báo giá đơn " + code + " với tổng tiền " + String.format("%,.0f".replace(",", "."), total) + " ₫. Vui lòng xác nhận hoặc từ chối.";
                }
                case PENDING -> "Cảm ơn bạn đã xác nhận báo giá đơn " + code + ". PolyGas sẽ sớm phân công shipper giao hàng.";
                case ASSIGNED -> "Đơn " + code + " đã được phân công cho nhân viên giao hàng. Vui lòng chú ý điện thoại.";
                case DELIVERING -> "Nhân viên đang trên đường giao gas cho đơn " + code + ". Vui lòng giữ liên lạc.";
                case COMPLETED -> "Đơn " + code + " đã giao thành công. Cảm ơn bạn đã sử dụng PolyGas!";
                case FAILED -> "Đơn " + code + " giao không thành công"
                        + (order.getFailureReason() != null && !order.getFailureReason().isBlank()
                            ? ". Lý do: " + order.getFailureReason()
                            : ".") + " PolyGas sẽ liên hệ hỗ trợ bạn.";
                case CANCELLED -> "Đơn " + code + " đã bị hủy"
                        + (order.getCancelReason() != null && !order.getCancelReason().isBlank()
                            ? ". Lý do: " + order.getCancelReason()
                            : ".");
                default -> "Đơn " + code + " đã chuyển sang trạng thái: " + status.getLabel();
            };
            notificationService.notifyUser(
                    order.getCustomer().getUser().getId(),
                    title,
                    message,
                    "ORDER",
                    order.getId() != null ? order.getId().toString() : null
            );
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo cho khách của đơn {}: {}", order.getOrderCode(), ex.getMessage());
        }
    }

    private void notifyAssignedEmployee(CustomerOrderEntity order, CustomerOrderStatus status) {
        try {
            if (status != CustomerOrderStatus.ASSIGNED || order.getAssignedEmployee() == null) {
                return;
            }
            String code = order.getOrderCode();
            String customerName = order.getCustomer() != null ? order.getCustomer().getName() : "khách hàng";
            String address = order.getDeliveryAddress() != null ? order.getDeliveryAddress() : "địa chỉ ghi trong đơn";
            notificationService.notifyUser(
                    order.getAssignedEmployee().getId(),
                    "Bạn được phân công đơn " + code,
                    "Giao gas cho " + customerName + " tại " + address + ". Mở mục Đơn Hàng để xem chi tiết.",
                    "ORDER_ASSIGNED",
                    order.getId() != null ? order.getId().toString() : null
            );
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo cho shipper của đơn {}: {}", order.getOrderCode(), ex.getMessage());
        }
    }

    private void notifyAdminNewQuoteRequest(CustomerOrderEntity order) {
        try {
            String customerName = order.getCustomer() != null ? order.getCustomer().getName() : "Khách hàng";
            String code = order.getOrderCode();
            List<User> admins = userRepository.findByRole(Role.ADMIN);
            for (User admin : admins) {
                notificationService.notifyUser(
                        admin.getId(),
                        "Yêu cầu báo giá mới: " + code,
                        customerName + " đã gửi yêu cầu đặt gas. Vui lòng báo giá cho đơn " + code + ".",
                        "ORDER",
                        order.getId() != null ? order.getId().toString() : null
                );
            }
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo yêu cầu báo giá cho admin: {}", ex.getMessage());
        }
    }

    private void notifyAdminOrderConfirmed(CustomerOrderEntity order) {
        try {
            String customerName = order.getCustomer() != null ? order.getCustomer().getName() : "Khách hàng";
            String code = order.getOrderCode();
            List<User> admins = userRepository.findByRole(Role.ADMIN);
            for (User admin : admins) {
                notificationService.notifyUser(
                        admin.getId(),
                        "Đơn " + code + ": Khách đã xác nhận",
                        customerName + " đã xác nhận báo giá đơn " + code + ". Sẵn sàng phân công shipper.",
                        "ORDER",
                        order.getId() != null ? order.getId().toString() : null
                );
            }
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo xác nhận cho admin: {}", ex.getMessage());
        }
    }

    private void notifyAdminOrderRejected(CustomerOrderEntity order) {
        try {
            String customerName = order.getCustomer() != null ? order.getCustomer().getName() : "Khách hàng";
            String code = order.getOrderCode();
            List<User> admins = userRepository.findByRole(Role.ADMIN);
            for (User admin : admins) {
                notificationService.notifyUser(
                        admin.getId(),
                        "Đơn " + code + ": Khách từ chối báo giá",
                        customerName + " đã từ chối báo giá đơn " + code + ".",
                        "ORDER",
                        order.getId() != null ? order.getId().toString() : null
                );
            }
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo từ chối cho admin: {}", ex.getMessage());
        }
    }

    private void notifyAdminShipperAccepted(CustomerOrderEntity order) {
        try {
            String code = order.getOrderCode();
            String shipperName = order.getAssignedEmployee() != null ? order.getAssignedEmployee().getName() : "Shipper";
            List<User> admins = userRepository.findByRole(Role.ADMIN);
            for (User admin : admins) {
                notificationService.notifyUser(
                        admin.getId(),
                        "Đơn " + code + ": Shipper đã nhận",
                        shipperName + " đã nhận đơn " + code + " và đang trên đường giao hàng.",
                        "ORDER",
                        order.getId() != null ? order.getId().toString() : null
                );
            }
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo shipper nhận đơn cho admin: {}", ex.getMessage());
        }
    }

    private void notifyAdminOrderFailed(CustomerOrderEntity order) {
        try {
            String code = order.getOrderCode();
            String shipperName = order.getAssignedEmployee() != null ? order.getAssignedEmployee().getName() : "Shipper";
            List<User> admins = userRepository.findByRole(Role.ADMIN);
            for (User admin : admins) {
                notificationService.notifyUser(
                        admin.getId(),
                        "Đơn " + code + ": Giao thất bại",
                        shipperName + " báo giao thất bại đơn " + code + ". Lý do: "
                                + (order.getFailureReason() != null ? order.getFailureReason() : "Không rõ"),
                        "ORDER_FAILED",
                        order.getId() != null ? order.getId().toString() : null
                );
            }
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo giao thất bại cho admin: {}", ex.getMessage());
        }
    }

    /**
     * Tìm nhân viên theo username đăng nhập
     */
    private User resolveEmployeeByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new BadRequestException("Không xác định được tài khoản đang đăng nhập");
        }
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BadRequestException("Không tìm thấy tài khoản '" + username + "'"));
    }
}
