package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.*;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.DataScope;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.*;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.CustomerOrderService;
import poly.duantn.service.DataScopeService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.OrderCompletionService;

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

    /** Mã vai trò nhân viên giao hàng (bảng vai_tro_he_thong). */
    private static final String SHIPPER_ROLE_CODE = "SHIPPER";

    /** Đơn giá tối thiểu khi admin cập nhật giá đơn (đồng). */
    private static final double MIN_QUOTE_UNIT_PRICE = 1000.0;

    private final CustomerOrderRepository customerOrderRepository;
    private final CustomerRepository customerRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final UserRoleRepository userRoleRepository;
    private final NotificationService notificationService;
    private final OrderCompletionService orderCompletionService;
    private final DataScopeService dataScopeService;
    private final AuthorizationService authorizationService;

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
            requireCustomerScope(customerId);
            orders = customerOrderRepository.findByCustomerIdOrderByCreatedAtDesc(customerId);
        } else if (employeeId != null) {
            requireEmployeeScope(employeeId);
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

        if (isStaff) {
            orders = applyDataScope(orders);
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
        if (isStaff) {
            verifyStaffDataScope(order);
        }
        return CustomerOrderResponse.fromEntity(order);
    }

    @Override
    @Transactional
    public CustomerOrderResponse createOrder(CustomerOrderRequest request, String currentUsername, boolean isStaff) {
        Customer customer = resolveTargetCustomer(request.getCustomerId(), currentUsername, isStaff);
        if (isStaff) {
            requireCustomerScope(customer.getId());
        }

        User assignedEmployee = null;
        if (isStaff && request.getAssignedEmployeeId() != null) {
            assignedEmployee = resolveAssignableStaff(request.getAssignedEmployeeId());
            requireEmployeeScope(assignedEmployee.getId());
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
        if (isStaff) {
            verifyStaffDataScope(order);
            requireCustomerScope(order.getCustomer() != null ? order.getCustomer().getId() : null);
        }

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
        verifyStaffDataScope(order);

        CustomerOrderStatus currentStatus = order.getStatus();
        CustomerOrderStatus nextStatus = request.getStatus();

        // P0-3: bắt đầu giao (DELIVERING) và chốt đơn (COMPLETED/FAILED) chỉ đi qua luồng Shipper (accept / complete)
        if (nextStatus == CustomerOrderStatus.DELIVERING) {
            throw new BadRequestException(
                    "Không thể bắt đầu giao qua API đổi trạng thái. Chỉ nhân viên giao hàng được phân công mới được phép bắt đầu giao."
            );
        }
        if (nextStatus == CustomerOrderStatus.COMPLETED
                || nextStatus == CustomerOrderStatus.FAILED) {
            throw new BadRequestException(
                    "Không thể chốt đơn qua API đổi trạng thái. Vui lòng dùng chức năng hoàn thành đơn hàng của shipper."
            );
        }
        if (currentStatus == CustomerOrderStatus.DELIVERING
                && nextStatus == CustomerOrderStatus.CANCELLED) {
            throw new BadRequestException(
                    "Đơn hàng đang được shipper giao, không thể hủy ở trạng thái này"
            );
        }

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
        verifyStaffDataScope(order);

        // Cho phép nhập giá lần đầu (chờ cập nhật giá) hoặc chỉnh lại giá (chờ phân công)
        if (order.getStatus() != CustomerOrderStatus.QUOTE_REQUESTED
                && order.getStatus() != CustomerOrderStatus.PENDING) {
            throw new BadRequestException(
                    "Chỉ có thể cập nhật giá khi đơn hàng đang chờ cập nhật giá hoặc chờ phân công");
        }

        // Map inventoryId → unitPrice từ request (chặn giá âm hoặc dưới 1.000 ₫)
        Map<UUID, Double> priceMap = new HashMap<>();
        for (QuoteItemRequest item : request.getItems()) {
            Double unitPrice = item.getUnitPrice();
            if (unitPrice == null || unitPrice < MIN_QUOTE_UNIT_PRICE) {
                throw new BadRequestException("Đơn giá phải là số không âm và từ 1.000 ₫ trở lên");
            }
            priceMap.put(item.getInventoryId(), unitPrice);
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
            throw new BadRequestException("Không tìm thấy dòng sản phẩm nào khớp để cập nhật giá");
        }

        // Kiểm tra tồn kho đủ trước khi chốt giá
        validateStockAvailability(order);

        order.recalculateTotalAmount();
        // Khách đã xác nhận qua điện thoại → đơn tự động sang "Chờ phân công",
        // giá mới hiển thị ngay trên trang khách hàng, không cần khách xác nhận lại.
        order.setStatus(CustomerOrderStatus.PENDING);

        CustomerOrderEntity saved = customerOrderRepository.save(order);
        log.info("Đã cập nhật giá đơn {} (tổng: {} ₫)", saved.getOrderCode(), saved.getTotalAmount());
        notifyStatusChange(saved, CustomerOrderStatus.PENDING);
        return CustomerOrderResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void deleteOrder(UUID id, String currentUsername, boolean isStaff) {
        if (isStaff) {
            throw new AccessDeniedException("Quản trị viên và nhân viên không được phép xóa đơn đặt gas của khách hàng ở bất kỳ trạng thái nào");
        }
        CustomerOrderEntity order = customerOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", id));
        verifyOrderAccess(order, currentUsername, false);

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
        // P0-3: chỉ còn MỘT đường hoàn thành đơn duy nhất
        return orderCompletionService.complete(orderId, request, currentUsername);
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

    @Override
    public List<UserResponse> getAssignableShippers() {
        // Lọc theo mã vai trò (role code) SHIPPER đang còn hiệu lực
        Set<UUID> shipperIds = new HashSet<>(
                userRoleRepository.findActiveUserIdsByRoleCode(SHIPPER_ROLE_CODE, LocalDateTime.now()));
        return userRepository.findAll().stream()
                .filter(u -> shipperIds.contains(u.getId()))
                .filter(u -> u.getStatus() == UserStatus.ACTIVE)
                .sorted(Comparator.comparing(User::getName, Comparator.nullsLast(String::compareToIgnoreCase)))
                .map(UserResponse::fromEntity)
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

    private List<CustomerOrderEntity> applyDataScope(List<CustomerOrderEntity> orders) {
        UUID currentId = dataScopeService.currentUserId();

        // 1) Nhân viên có quyền quản lý/điều phối đơn → áp dụng phạm vi dữ liệu đã cấu hình
        if (authorizationService.has(currentId, PermissionCode.SALES_ORDER_VIEW)) {
            DataScope scope = dataScopeService.currentScope(PermissionCode.SALES_ORDER_VIEW);
            if (scope == DataScope.ASSIGNED_RECORDS || scope == DataScope.OWN_CREATED) {
                return filterAssignedTo(orders, currentId);
            }
            if (scope == DataScope.CUSTOMER_PORTFOLIO) {
                return orders.stream()
                        .filter(o -> o.getCustomer() != null
                                && dataScopeService.canAccessCustomer(
                                        o.getCustomer().getId(), PermissionCode.SALES_ORDER_VIEW))
                        .collect(Collectors.toList());
            }
            return orders;
        }

        // 2) Tài xế giao hàng (không có quyền quản lý đơn) → chỉ thấy đơn được phân công cho chính mình
        if (authorizationService.has(currentId, PermissionCode.DRIVER_OWN_DELIVERIES_VIEW)) {
            return filterAssignedTo(orders, currentId);
        }

        // 3) Vai trò khác → giữ nguyên phạm vi mặc định (toàn cửa hàng)
        return orders;
    }

    /** Chỉ giữ các đơn được phân công cho chính người dùng hiện tại. */
    private List<CustomerOrderEntity> filterAssignedTo(List<CustomerOrderEntity> orders, UUID currentId) {
        if (currentId == null) {
            return List.of();
        }
        return orders.stream()
                .filter(o -> o.getAssignedEmployee() != null
                        && currentId.equals(o.getAssignedEmployee().getId()))
                .collect(Collectors.toList());
    }

    private void verifyStaffDataScope(CustomerOrderEntity order) {
        UUID currentId = dataScopeService.currentUserId();

        // 1) Nhân viên có quyền quản lý/điều phối đơn → theo phạm vi dữ liệu đã cấu hình
        if (authorizationService.has(currentId, PermissionCode.SALES_ORDER_VIEW)) {
            DataScope scope = dataScopeService.currentScope(PermissionCode.SALES_ORDER_VIEW);
            if (scope == DataScope.ASSIGNED_RECORDS || scope == DataScope.OWN_CREATED) {
                requireAssignedToCurrent(order, currentId);
            } else if (scope == DataScope.CUSTOMER_PORTFOLIO) {
                UUID customerId = order.getCustomer() != null ? order.getCustomer().getId() : null;
                if (!dataScopeService.canAccessCustomer(customerId, PermissionCode.SALES_ORDER_VIEW)) {
                    throw new BadRequestException("Đơn hàng thuộc khách hàng ngoài danh mục bạn phụ trách");
                }
            }
            return;
        }

        // 2) Tài xế (không có quyền quản lý đơn) → chỉ truy cập đơn được phân công cho chính mình
        if (authorizationService.has(currentId, PermissionCode.DRIVER_OWN_DELIVERIES_VIEW)) {
            requireAssignedToCurrent(order, currentId);
        }
    }

    private void requireAssignedToCurrent(CustomerOrderEntity order, UUID currentId) {
        if (order.getAssignedEmployee() == null || currentId == null
                || !currentId.equals(order.getAssignedEmployee().getId())) {
            throw new BadRequestException("Bạn chỉ được truy cập đơn hàng được phân công cho chính mình");
        }
    }

    private void requireCustomerScope(UUID customerId) {
        if (!dataScopeService.canAccessCustomer(customerId, PermissionCode.SALES_ORDER_VIEW)) {
            throw new BadRequestException("Khách hàng nằm ngoài phạm vi dữ liệu bạn được phép truy cập");
        }
    }

    private void requireEmployeeScope(UUID employeeId) {
        if (!dataScopeService.canAccessAssignedRecord(employeeId, PermissionCode.SALES_ORDER_VIEW)) {
            throw new BadRequestException("Chỉ được thao tác trên đơn hàng được phân công cho chính mình");
        }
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
        if (employee.getRole() == Role.CUSTOMER) {
            throw new BadRequestException("Không thể phân công đơn hàng cho tài khoản khách hàng (CUSTOMER)");
        }
        if (employee.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("Không thể phân công đơn hàng cho tài khoản đang ngừng hoạt động (INACTIVE)");
        }
        // Chỉ phân công cho nhân viên đang giữ vai trò SHIPPER
        if (!hasActiveRole(employee.getId(), SHIPPER_ROLE_CODE)) {
            throw new BadRequestException("Nhân viên '" + employee.getName()
                    + "' không có vai trò giao hàng (SHIPPER), không thể phân công");
        }
        return employee;
    }

    /** Kiểm tra người dùng đang giữ vai trò còn hiệu lực theo mã vai trò. */
    private boolean hasActiveRole(UUID userId, String roleCode) {
        return userRoleRepository.findActiveByUserId(userId, LocalDateTime.now()).stream()
                .anyMatch(ur -> roleCode.equalsIgnoreCase(ur.getRole().getCode()));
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
        // Khi đơn bị từ chối → thông báo cho admin
        if (status == CustomerOrderStatus.REJECTED) {
            notifyAdminOrderRejected(order);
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
                case PENDING -> {
                    double total = order.getTotalAmount() != null ? order.getTotalAmount() : 0.0;
                    yield "PolyGas đã cập nhật giá đơn " + code + ": tổng tiền "
                            + String.format("%,.0f".replace(",", "."), total)
                            + " ₫. Đơn sẽ sớm được phân công giao hàng.";
                }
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
                        "Đơn đặt gas mới: " + code,
                        customerName + " đã gửi yêu cầu đặt gas. Vui lòng gọi xác nhận và cập nhật giá cho đơn " + code + ".",
                        "ORDER",
                        order.getId() != null ? order.getId().toString() : null
                );
            }
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo đơn mới cho admin: {}", ex.getMessage());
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
