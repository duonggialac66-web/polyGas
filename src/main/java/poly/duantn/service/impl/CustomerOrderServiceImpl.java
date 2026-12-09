package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.CustomerOrderItemRequest;
import poly.duantn.dto.CustomerOrderRequest;
import poly.duantn.dto.CustomerOrderResponse;
import poly.duantn.dto.CustomerOrderStatusRequest;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.StockQuantityType;
import poly.duantn.entity.enums.StockTransactionType;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.*;
import poly.duantn.service.CustomerOrderService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.StockTransactionService;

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
    private final CustomerPriceRepository customerPriceRepository;
    private final UserRepository userRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final NotificationService notificationService;
    private final StockTransactionService stockTransactionService;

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

        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .orderCode(generateUniqueOrderCode())
                .customer(customer)
                .assignedEmployee(assignedEmployee)
                .deliveryAddress(request.getDeliveryAddress().trim())
                .latitude(request.getLatitude() != null ? request.getLatitude() : customer.getLatitude())
                .longitude(request.getLongitude() != null ? request.getLongitude() : customer.getLongitude())
                .status(assignedEmployee != null ? CustomerOrderStatus.ASSIGNED : CustomerOrderStatus.PENDING)
                .notes(request.getNotes())
                .build();

        buildOrderItems(order, request.getItems(), customer, isStaff);
        order.recalculateTotalAmount();

        CustomerOrderEntity saved = customerOrderRepository.save(order);
        log.info("Đã tạo đơn đặt gas {} cho khách '{}' (tổng tiền: {})", saved.getOrderCode(), customer.getName(), saved.getTotalAmount());
        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public CustomerOrderResponse updateOrder(UUID id, CustomerOrderRequest request, String currentUsername, boolean isStaff) {
        CustomerOrderEntity order = customerOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", id));
        verifyOrderAccess(order, currentUsername, isStaff);

        if (order.getStatus() != CustomerOrderStatus.PENDING && order.getStatus() != CustomerOrderStatus.CONFIRMED) {
            throw new BadRequestException("Chỉ có thể chỉnh sửa đơn hàng khi ở trạng thái Chờ xác nhận hoặc Đã xác nhận");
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
            if (order.getStatus() == CustomerOrderStatus.PENDING || order.getStatus() == CustomerOrderStatus.CONFIRMED) {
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
    public void deleteOrder(UUID id, String currentUsername, boolean isStaff) {
        CustomerOrderEntity order = customerOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", id));
        verifyOrderAccess(order, currentUsername, isStaff);

        if (order.getStatus() != CustomerOrderStatus.PENDING && order.getStatus() != CustomerOrderStatus.CANCELLED) {
            throw new BadRequestException("Chỉ có thể xóa đơn hàng ở trạng thái Chờ xác nhận hoặc Đã hủy");
        }

        customerOrderRepository.delete(order);
        log.info("Đã xóa đơn đặt gas {}", order.getOrderCode());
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

            stockTransactionService.recordChange(inventory, StockTransactionType.SALE, StockQuantityType.FULL,
                    fullBefore, fullAfter, order.getOrderCode(), "Xuất bán theo đơn " + order.getOrderCode());
            stockTransactionService.recordChange(inventory, StockTransactionType.SALE, StockQuantityType.EMPTY,
                    emptyBefore, emptyAfter, order.getOrderCode(), "Thu vỏ theo đơn " + order.getOrderCode());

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

        for (CustomerOrderItemRequest reqItem : itemRequests) {
            Inventory inv = inventoryCache.get(reqItem.getInventoryId());
            Double customPrice = customerPriceRepository
                    .findByCustomerIdAndInventoryId(customer.getId(), inv.getId())
                    .map(CustomerPriceEntity::getCurrentPrice)
                    .orElse(null);

            Double resolvedPrice = resolveEffectiveUnitPrice(inv, customPrice, reqItem.getUnitPrice(), isStaff);

            CustomerOrderItemEntity orderItem = CustomerOrderItemEntity.builder()
                    .inventory(inv)
                    .quantity(reqItem.getQuantity())
                    .unitPrice(resolvedPrice)
                    .build();
            orderItem.calculateSubtotal();
            order.addItem(orderItem);
        }
    }

    private Double resolveEffectiveUnitPrice(Inventory inventory, Double customPrice, Double requestedPrice, boolean isStaff) {
        if (isStaff && requestedPrice != null) {
            return requestedPrice;
        }
        if (customPrice != null) {
            return customPrice;
        }
        return inventory.getDefaultMinPrice() != null ? inventory.getDefaultMinPrice() : 0.0;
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
    }

    private void notifyCustomer(CustomerOrderEntity order, CustomerOrderStatus status) {
        try {
            if (order.getCustomer() == null || order.getCustomer().getUser() == null) {
                return;
            }
            String code = order.getOrderCode();
            String title = "Đơn " + code + ": " + status.getLabel();
            String message = switch (status) {
                case CONFIRMED -> "PolyGas đã xác nhận đơn hàng " + code + ". Chúng tôi sẽ sớm phân công nhân viên giao gas.";
                case ASSIGNED -> "Đơn " + code + " đã được phân công cho nhân viên giao hàng. Vui lòng chú ý điện thoại.";
                case DELIVERING -> "Nhân viên đang trên đường giao gas cho đơn " + code + ". Vui lòng giữ liên lạc.";
                case COMPLETED -> "Đơn " + code + " đã giao thành công. Cảm ơn bạn đã sử dụng PolyGas!";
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
                    "Giao gas cho " + customerName + " tại " + address + ". Mở màn Giao Hàng để xem chi tiết.",
                    "ORDER",
                    order.getId() != null ? order.getId().toString() : null
            );
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo cho shipper của đơn {}: {}", order.getOrderCode(), ex.getMessage());
        }
    }
}
