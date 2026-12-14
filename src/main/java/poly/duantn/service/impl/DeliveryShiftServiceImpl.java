package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.AdjustShiftRequest;
import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.CustomerOrderResponse;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.dto.DeliveryShiftRequest;
import poly.duantn.dto.DeliveryShiftResponse;
import poly.duantn.dto.ShiftHandoverItemRequest;
import poly.duantn.dto.ShiftHandoverItemResponse;
import poly.duantn.dto.ShiftReportRequest;
import poly.duantn.dto.ShipperSummaryResponse;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.CustomerOrderItemEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.DeliveryReportShellReturn;
import poly.duantn.entity.DeliveryShift;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.ShiftHandoverItem;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.DeliveryShiftStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.DeliveryShiftRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.DeliveryShiftService;
import poly.duantn.service.InventoryLedgerService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.OrderDeliveryReportBuilder;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Triển khai nghiệp vụ ca giao hàng của shipper.
 *
 * Quy ước tồn kho (tránh trừ / cộng hai lần):
 * - Lập phiếu bàn giao: trừ tồn bình đầy theo số lượng bàn giao (hàng đã xuất khỏi kho).
 * - Giao thành công đơn thuộc ca: KHÔNG trừ bình đầy nữa (đã trừ khi bàn giao),
 *   chỉ cộng vỏ rỗng thu về và ghi nhận tiền thực thu qua phiếu báo cáo giao gas.
 * - Giao thất bại: không thay đổi tồn kho.
 * - Admin duyệt báo cáo: hoàn lại tồn bình đầy chưa giao (bàn giao - đã giao).
 * - Admin yêu cầu điều chỉnh: shipper điều chỉnh đơn đã giao thành công, hoàn tác tồn vỏ cũ
 *   rồi tạo lại phiếu báo cáo mới trong cùng transaction.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class DeliveryShiftServiceImpl implements DeliveryShiftService {

    private static final Set<DeliveryShiftStatus> OPEN_STATUSES = EnumSet.of(
            DeliveryShiftStatus.WAITING_CONFIRM,
            DeliveryShiftStatus.IN_PROGRESS,
            DeliveryShiftStatus.SUBMITTED,
            DeliveryShiftStatus.ADJUSTMENT_REQUESTED
    );

    private static final Set<CustomerOrderStatus> UNFINISHED_ORDER_STATUSES = EnumSet.of(
            CustomerOrderStatus.QUOTE_REQUESTED,
            CustomerOrderStatus.QUOTED,
            CustomerOrderStatus.PENDING,
            CustomerOrderStatus.ASSIGNED,
            CustomerOrderStatus.DELIVERING
    );

    private final DeliveryShiftRepository deliveryShiftRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final OrderDeliveryReportBuilder deliveryReportBuilder;
    private final InventoryLedgerService inventoryLedgerService;

    // ==================== ADMIN ====================

    @Override
    public List<DeliveryShiftResponse> getShifts(DeliveryShiftStatus status, UUID shipperId,
                                                 LocalDate fromDate, LocalDate toDate) {
        List<DeliveryShift> shifts;
        if (shipperId != null) {
            shifts = deliveryShiftRepository.findByShipperIdOrderByCreatedAtDesc(shipperId);
        } else if (fromDate != null || toDate != null) {
            LocalDate start = fromDate != null ? fromDate : LocalDate.of(2000, 1, 1);
            LocalDate end = toDate != null ? toDate : LocalDate.now().plusYears(10);
            if (start.isAfter(end)) {
                throw new BadRequestException("Ngày bắt đầu phải nhỏ hơn hoặc bằng ngày kết thúc");
            }
            shifts = deliveryShiftRepository.findByDeliveryDateBetweenOrderByCreatedAtDesc(start, end);
        } else if (status != null) {
            shifts = deliveryShiftRepository.findByStatusOrderByCreatedAtDesc(status);
        } else {
            shifts = deliveryShiftRepository.findAllByOrderByCreatedAtDesc();
        }

        return shifts.stream()
                .filter(s -> status == null || s.getStatus() == status)
                .filter(s -> shipperId == null || (s.getShipper() != null && shipperId.equals(s.getShipper().getId())))
                .filter(s -> fromDate == null || (s.getDeliveryDate() != null && !s.getDeliveryDate().isBefore(fromDate)))
                .filter(s -> toDate == null || (s.getDeliveryDate() != null && !s.getDeliveryDate().isAfter(toDate)))
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public DeliveryShiftResponse getShiftById(UUID id) {
        return toResponse(getShiftEntity(id));
    }

    @Override
    @Transactional
    public DeliveryShiftResponse createShift(DeliveryShiftRequest request, String adminUsername) {
        if (request == null || request.getShipperId() == null) {
            throw new BadRequestException("Vui lòng chọn shipper nhận bàn giao");
        }
        if (request.getOrderIds() == null || request.getOrderIds().isEmpty()) {
            throw new BadRequestException("Vui lòng chọn ít nhất một đơn hàng để phân công");
        }
        if (request.getItems() == null || request.getItems().isEmpty()) {
            throw new BadRequestException("Phiếu bàn giao phải có ít nhất một loại bình gas");
        }

        User admin = resolveUser(adminUsername, "Không tìm thấy tài khoản quản trị");
        User shipper = userRepository.findById(request.getShipperId())
                .orElseThrow(() -> new ResourceNotFoundException("Shipper", "id", request.getShipperId()));
        if (shipper.getRole() != Role.EMPLOYEE) {
            throw new BadRequestException("Chỉ có thể bàn giao ca giao hàng cho tài khoản nhân viên giao hàng (EMPLOYEE)");
        }
        if (shipper.getStatus() != UserStatus.ACTIVE) {
            throw new BadRequestException("Không thể bàn giao ca cho tài khoản đang ngừng hoạt động (INACTIVE)");
        }

        // Mỗi shipper chỉ có tối đa 1 ca đang mở
        Optional<DeliveryShift> openShift = deliveryShiftRepository
                .findFirstByShipperIdAndStatusInOrderByCreatedAtDesc(shipper.getId(), OPEN_STATUSES);
        if (openShift.isPresent()) {
            DeliveryShift os = openShift.get();
            throw new BadRequestException("Shipper " + shipper.getName() + " đang có ca giao hàng " + os.getCode()
                    + " ở trạng thái '" + os.getStatus().getLabel()
                    + "'. Vui lòng hoàn tất và duyệt ca này trước khi bàn giao ca mới");
        }

        // Nạp và kiểm tra các đơn hàng được chọn
        LinkedHashSet<UUID> distinctOrderIds = new LinkedHashSet<>(request.getOrderIds());
        if (distinctOrderIds.contains(null)) {
            throw new BadRequestException("Danh sách đơn hàng không hợp lệ");
        }
        List<CustomerOrderEntity> orders = new ArrayList<>();
        for (UUID orderId : distinctOrderIds) {
            CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                    .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));
            if (order.getDeliveryShift() != null) {
                throw new BadRequestException("Đơn hàng " + order.getOrderCode()
                        + " đã thuộc ca giao hàng " + order.getDeliveryShift().getCode());
            }
            if (order.getStatus() != CustomerOrderStatus.PENDING && order.getStatus() != CustomerOrderStatus.ASSIGNED) {
                throw new BadRequestException("Đơn hàng " + order.getOrderCode() + " đang ở trạng thái '"
                        + (order.getStatus() != null ? order.getStatus().getLabel() : "Không xác định")
                        + "', chỉ có thể phân công đơn Chờ xác nhận hoặc Đã phân công");
            }
            orders.add(order);
        }

        // Kiểm tra phiếu bàn giao
        Map<UUID, Integer> handoverByInventory = new LinkedHashMap<>();
        for (ShiftHandoverItemRequest item : request.getItems()) {
            if (item == null || item.getInventoryId() == null) {
                throw new BadRequestException("Vui lòng chọn loại bình gas bàn giao");
            }
            int qty = item.getQuantity() != null ? item.getQuantity() : 0;
            if (qty < 1) {
                throw new BadRequestException("Số lượng bàn giao phải lớn hơn 0");
            }
            if (handoverByInventory.containsKey(item.getInventoryId())) {
                throw new BadRequestException("Loại bình gas bị trùng trong phiếu bàn giao");
            }
            handoverByInventory.put(item.getInventoryId(), qty);
        }

        // Tổng hợp số lượng cần giao theo loại bình từ các đơn đã chọn
        Map<UUID, Integer> requiredByInventory = new LinkedHashMap<>();
        Map<UUID, String> inventoryLabel = new HashMap<>();
        for (CustomerOrderEntity order : orders) {
            if (order.getItems() == null) {
                continue;
            }
            for (CustomerOrderItemEntity oi : order.getItems()) {
                if (oi.getInventory() == null || oi.getQuantity() == null || oi.getQuantity() <= 0) {
                    continue;
                }
                UUID invId = oi.getInventory().getId();
                requiredByInventory.merge(invId, oi.getQuantity(), Integer::sum);
                inventoryLabel.putIfAbsent(invId, oi.getInventory().getContainerType());
            }
        }
        for (Map.Entry<UUID, Integer> e : requiredByInventory.entrySet()) {
            String label = inventoryLabel.getOrDefault(e.getKey(), "Không xác định");
            Integer handover = handoverByInventory.get(e.getKey());
            if (handover == null) {
                throw new BadRequestException("Phiếu bàn giao thiếu loại bình '" + label
                        + "' (cần " + e.getValue() + " bình cho các đơn đã chọn)");
            }
            if (handover < e.getValue()) {
                throw new BadRequestException("Số lượng bàn giao loại bình '" + label + "' (" + handover
                        + ") nhỏ hơn tổng số lượng các đơn cần giao (" + e.getValue() + ")");
            }
        }

        // Khóa tồn kho theo thứ tự cố định để tránh deadlock, kiểm tra và trừ bình đầy
        String shiftCode = generateUniqueShiftCode();
        List<UUID> sortedInventoryIds = new ArrayList<>(handoverByInventory.keySet());
        sortedInventoryIds.sort(Comparator.comparing(UUID::toString));
        Map<UUID, Inventory> lockedInventories = new LinkedHashMap<>();
        for (UUID invId : sortedInventoryIds) {
            Inventory inv = inventoryRepository.findByIdWithLock(invId)
                    .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "id", invId));
            int qty = handoverByInventory.get(invId);
            int full = nvl(inv.getFullQuantity());
            if (full < qty) {
                throw new BadRequestException("Tồn kho bình '" + inv.getContainerType() + "' (" + full
                        + ") không đủ để bàn giao " + qty + " bình");
            }
            inv.setFullQuantity(full - qty);
            inv.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(inv);
            inventoryLedgerService.record(inv, admin, InventoryLedgerService.TYPE_SHIFT_HANDOVER,
                    InventoryLedgerService.SIDE_FULL, -qty, full, full - qty, shiftCode,
                    "Bàn giao ca " + shiftCode + " cho shipper " + shipper.getName());
            lockedInventories.put(invId, inv);
            log.info("Bàn giao ca cho shipper {}: kho {} -{} bình đầy",
                    shipper.getUsername(), inv.getContainerType(), qty);
        }

        // Tạo ca giao hàng + phiếu bàn giao
        DeliveryShift shift = DeliveryShift.builder()
                .code(shiftCode)
                .shipper(shipper)
                .createdBy(admin)
                .deliveryDate(request.getDeliveryDate() != null ? request.getDeliveryDate() : LocalDate.now())
                .status(DeliveryShiftStatus.WAITING_CONFIRM)
                .notes(request.getNotes() != null && !request.getNotes().isBlank() ? request.getNotes().trim() : null)
                .build();
        for (Map.Entry<UUID, Integer> e : handoverByInventory.entrySet()) {
            Inventory inv = lockedInventories.get(e.getKey());
            ShiftHandoverItem hi = ShiftHandoverItem.builder()
                    .inventory(inv)
                    .handoverQuantity(e.getValue())
                    .build();
            shift.addHandoverItem(hi);
        }
        DeliveryShift savedShift = deliveryShiftRepository.save(shift);

        // Phân công đơn hàng cho shipper và gắn vào ca
        for (CustomerOrderEntity order : orders) {
            order.setAssignedEmployee(shipper);
            order.setStatus(CustomerOrderStatus.ASSIGNED);
            order.setDeliveryShift(savedShift);
        }
        customerOrderRepository.saveAll(orders);

        // Thông báo (best-effort)
        try {
            notificationService.notifyUser(
                    shipper.getId(),
                    "Bạn được giao ca " + savedShift.getCode(),
                    "Admin đã lập phiếu bàn giao " + savedShift.getHandoverItems().size()
                            + " loại bình cho " + orders.size() + " đơn hàng ngày " + savedShift.getDeliveryDate()
                            + ". Vui lòng vào trang Công việc để xác nhận nhận ca.",
                    "SHIFT",
                    savedShift.getId().toString()
            );
            for (CustomerOrderEntity order : orders) {
                if (order.getCustomer() != null && order.getCustomer().getUser() != null) {
                    notificationService.notifyUser(
                            order.getCustomer().getUser().getId(),
                            "Đơn " + order.getOrderCode() + ": Đã phân công",
                            "Đơn " + order.getOrderCode() + " đã được phân công cho nhân viên giao hàng "
                                    + shipper.getName() + ". Vui lòng chú ý điện thoại.",
                            "ORDER",
                            order.getId() != null ? order.getId().toString() : null
                    );
                }
            }
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo bàn giao ca {}: {}", savedShift.getCode(), ex.getMessage());
        }

        log.info("Admin {} lập ca {} bàn giao cho shipper {} ({} đơn)",
                admin.getUsername(), savedShift.getCode(), shipper.getUsername(), orders.size());
        return toResponse(savedShift);
    }

    @Override
    @Transactional
    public DeliveryShiftResponse approveShift(UUID id, String adminUsername) {
        DeliveryShift shift = getShiftEntity(id);
        User admin = resolveUser(adminUsername, "Không tìm thấy tài khoản quản trị");
        if (shift.getStatus() != DeliveryShiftStatus.SUBMITTED) {
            throw new BadRequestException("Chỉ có thể duyệt báo cáo ca đang ở trạng thái 'Chờ admin duyệt báo cáo'"
                    + " (ca hiện tại: '" + shift.getStatus().getLabel() + "')");
        }

        // Hoàn lại tồn bình đầy chưa giao (số lượng bàn giao - số lượng đã giao thành công)
        Map<UUID, Integer> deliveredByInventory = deliveredQuantityByInventory(id);
        if (shift.getHandoverItems() != null) {
            List<ShiftHandoverItem> sortedItems = new ArrayList<>(shift.getHandoverItems());
            sortedItems.sort(Comparator.comparing(hi -> hi.getInventory() != null && hi.getInventory().getId() != null
                    ? hi.getInventory().getId().toString() : ""));
            for (ShiftHandoverItem hi : sortedItems) {
                if (hi.getInventory() == null) {
                    continue;
                }
                UUID invId = hi.getInventory().getId();
                int handover = nvl(hi.getHandoverQuantity());
                int delivered = deliveredByInventory.getOrDefault(invId, 0);
                int remaining = Math.max(0, handover - delivered);
                if (remaining > 0) {
                    Inventory locked = inventoryRepository.findByIdWithLock(invId)
                            .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "id", invId));
                    int fullBefore = nvl(locked.getFullQuantity());
                    locked.setFullQuantity(fullBefore + remaining);
                    locked.setUpdatedAt(LocalDateTime.now());
                    inventoryRepository.save(locked);
                    inventoryLedgerService.record(locked, admin, InventoryLedgerService.TYPE_SHIFT_RETURN,
                            InventoryLedgerService.SIDE_FULL, remaining, fullBefore, fullBefore + remaining,
                            shift.getCode(), "Duyệt ca " + shift.getCode() + ": hoàn lại bình đầy chưa giao");
                    log.info("Duyệt ca {}: hoàn {} bình '{}' chưa giao về kho",
                            shift.getCode(), remaining, locked.getContainerType());
                }
            }
        }

        shift.setStatus(DeliveryShiftStatus.APPROVED);
        shift.setApprovedAt(LocalDateTime.now());
        shift.setApprovedBy(admin);
        DeliveryShift saved = deliveryShiftRepository.save(shift);

        User shipper = saved.getShipper();
        if (shipper != null) {
            notifyUserSafe(
                    shipper.getId(),
                    "Báo cáo ca " + saved.getCode() + " đã được duyệt",
                    "Admin " + admin.getName() + " đã kiểm tra và xác nhận báo cáo ca " + saved.getCode() + ".",
                    "SHIFT",
                    saved.getId().toString()
            );
        }
        log.info("Admin {} duyệt báo cáo ca {}", admin.getUsername(), saved.getCode());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryShiftResponse requestAdjustment(UUID id, AdjustShiftRequest request, String adminUsername) {
        DeliveryShift shift = getShiftEntity(id);
        if (request == null || request.getReason() == null || request.getReason().isBlank()) {
            throw new BadRequestException("Vui lòng nhập lý do yêu cầu điều chỉnh");
        }
        if (shift.getStatus() != DeliveryShiftStatus.SUBMITTED) {
            throw new BadRequestException("Chỉ có thể yêu cầu điều chỉnh báo cáo ca đang chờ duyệt"
                    + " (ca hiện tại: '" + shift.getStatus().getLabel() + "')");
        }

        shift.setStatus(DeliveryShiftStatus.ADJUSTMENT_REQUESTED);
        shift.setAdjustmentReason(request.getReason().trim());
        DeliveryShift saved = deliveryShiftRepository.save(shift);

        User shipper = saved.getShipper();
        if (shipper != null) {
            notifyUserSafe(
                    shipper.getId(),
                    "Yêu cầu điều chỉnh báo cáo ca " + saved.getCode(),
                    "Admin yêu cầu điều chỉnh báo cáo ca " + saved.getCode() + ". Lý do: " + saved.getAdjustmentReason(),
                    "SHIFT",
                    saved.getId().toString()
            );
        }
        log.info("Admin {} yêu cầu điều chỉnh báo cáo ca {}: {}",
                adminUsername, saved.getCode(), saved.getAdjustmentReason());
        return toResponse(saved);
    }

    @Override
    public List<ShipperSummaryResponse> getShipperSummaries() {
        List<User> shippers = userRepository.findByRole(Role.EMPLOYEE);
        List<ShipperSummaryResponse> result = new ArrayList<>();
        for (User shipper : shippers) {
            Optional<DeliveryShift> activeShift = deliveryShiftRepository
                    .findFirstByShipperIdAndStatusInOrderByCreatedAtDesc(shipper.getId(), OPEN_STATUSES);
            List<CustomerOrderEntity> orders = customerOrderRepository
                    .findByAssignedEmployeeIdOrderByCreatedAtDesc(shipper.getId());
            long assigned = orders.stream().filter(o -> o.getStatus() == CustomerOrderStatus.ASSIGNED).count();
            long delivering = orders.stream().filter(o -> o.getStatus() == CustomerOrderStatus.DELIVERING).count();
            long completed = orders.stream().filter(o -> o.getStatus() == CustomerOrderStatus.COMPLETED).count();
            long failed = orders.stream().filter(o -> o.getStatus() == CustomerOrderStatus.FAILED).count();

            List<DeliveryReport> reports = deliveryReportRepository.findByEmployeeOrderByReportDateDesc(shipper);
            long deliveredCylinders = 0;
            double moneyCollected = 0.0;
            for (DeliveryReport report : reports) {
                deliveredCylinders += nvl(report.getQuantity());
                moneyCollected += report.getActualReceived() != null ? report.getActualReceived() : 0.0;
            }
            long totalShifts = deliveryShiftRepository.findByShipperIdOrderByCreatedAtDesc(shipper.getId()).size();

            ShipperSummaryResponse.ShipperSummaryResponseBuilder builder = ShipperSummaryResponse.builder()
                    .id(shipper.getId())
                    .name(shipper.getName())
                    .username(shipper.getUsername())
                    .phone(shipper.getPhone())
                    .status(shipper.getStatus() != null ? shipper.getStatus().name() : null)
                    .avatarUrl(shipper.getAvatarUrl())
                    .assignedOrderCount(assigned)
                    .deliveringOrderCount(delivering)
                    .completedOrderCount(completed)
                    .failedOrderCount(failed)
                    .totalShiftCount(totalShifts)
                    .deliveredCylinderCount(deliveredCylinders)
                    .totalMoneyCollected(moneyCollected);

            activeShift.ifPresent(s -> builder
                    .activeShiftId(s.getId())
                    .activeShiftCode(s.getCode())
                    .activeShiftStatus(s.getStatus())
                    .activeShiftStatusLabel(s.getStatus().getLabel())
                    .activeShiftDate(s.getDeliveryDate()));

            result.add(builder.build());
        }
        result.sort(Comparator.comparing(ShipperSummaryResponse::getName,
                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return result;
    }

    // ==================== SHIPPER ====================

    @Override
    public List<DeliveryShiftResponse> getMyShifts(String shipperUsername) {
        User shipper = resolveUser(shipperUsername, "Không tìm thấy tài khoản shipper");
        return deliveryShiftRepository.findByShipperIdOrderByCreatedAtDesc(shipper.getId())
                .stream()
                .map(this::toResponse)
                .collect(Collectors.toList());
    }

    @Override
    public DeliveryShiftResponse getMyShiftById(UUID id, String shipperUsername) {
        DeliveryShift shift = getShiftEntity(id);
        resolveShipperOwner(shift, shipperUsername);
        return toResponse(shift);
    }

    @Override
    @Transactional
    public DeliveryShiftResponse confirmShift(UUID id, String shipperUsername) {
        DeliveryShift shift = getShiftEntity(id);
        User shipper = resolveShipperOwner(shift, shipperUsername);
        if (shift.getStatus() != DeliveryShiftStatus.WAITING_CONFIRM) {
            throw new BadRequestException("Chỉ có thể xác nhận ca đang ở trạng thái 'Chờ shipper xác nhận'"
                    + " (ca hiện tại: '" + shift.getStatus().getLabel() + "')");
        }

        shift.setStatus(DeliveryShiftStatus.IN_PROGRESS);
        shift.setConfirmedAt(LocalDateTime.now());
        DeliveryShift saved = deliveryShiftRepository.save(shift);

        notifyAdmins(
                "Shipper " + shipper.getName() + " đã nhận ca " + saved.getCode(),
                "Shipper " + shipper.getName() + " đã xác nhận nhận ca giao hàng " + saved.getCode()
                        + " và bắt đầu đi giao.",
                "SHIFT",
                saved.getId().toString()
        );
        log.info("Shipper {} xác nhận nhận ca {}", shipper.getUsername(), saved.getCode());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryShiftResponse submitReport(UUID id, ShiftReportRequest request, String shipperUsername) {
        DeliveryShift shift = getShiftEntity(id);
        User shipper = resolveShipperOwner(shift, shipperUsername);
        if (shift.getStatus() != DeliveryShiftStatus.IN_PROGRESS
                && shift.getStatus() != DeliveryShiftStatus.ADJUSTMENT_REQUESTED) {
            throw new BadRequestException("Không thể gửi báo cáo ca ở trạng thái '"
                    + shift.getStatus().getLabel() + "'");
        }
        if (customerOrderRepository.existsByDeliveryShiftIdAndStatusIn(id, UNFINISHED_ORDER_STATUSES)) {
            throw new BadRequestException("Vẫn còn đơn hàng chưa cập nhật kết quả giao hàng."
                    + " Vui lòng hoàn tất tất cả các đơn trước khi gửi báo cáo cuối ca");
        }

        shift.setStatus(DeliveryShiftStatus.SUBMITTED);
        shift.setReportedAt(LocalDateTime.now());
        shift.setReportNote(request != null && request.getNote() != null && !request.getNote().isBlank()
                ? request.getNote().trim() : null);
        DeliveryShift saved = deliveryShiftRepository.save(shift);

        notifyAdmins(
                "Báo cáo ca " + saved.getCode() + " chờ duyệt",
                "Shipper " + shipper.getName() + " đã kết thúc ca " + saved.getCode()
                        + " và gửi báo cáo. Vui lòng kiểm tra và duyệt.",
                "SHIFT",
                saved.getId().toString()
        );
        log.info("Shipper {} gửi báo cáo ca {}", shipper.getUsername(), saved.getCode());
        return toResponse(saved);
    }

    @Override
    @Transactional
    public DeliveryReportResponse adjustOrderDelivery(UUID shiftId, UUID orderId, CompleteOrderRequest request,
                                                      String shipperUsername) {
        if (request == null) {
            throw new BadRequestException("Thiếu dữ liệu điều chỉnh báo cáo giao hàng");
        }
        DeliveryShift shift = getShiftEntity(shiftId);
        User shipper = resolveShipperOwner(shift, shipperUsername);
        if (shift.getStatus() != DeliveryShiftStatus.ADJUSTMENT_REQUESTED) {
            throw new BadRequestException("Chỉ có thể điều chỉnh báo cáo khi admin yêu cầu điều chỉnh"
                    + " (ca hiện tại: '" + shift.getStatus().getLabel() + "')");
        }

        CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));
        if (order.getDeliveryShift() == null || !order.getDeliveryShift().getId().equals(shiftId)) {
            throw new BadRequestException("Đơn hàng không thuộc ca giao hàng " + shift.getCode());
        }
        if (order.getStatus() != CustomerOrderStatus.COMPLETED) {
            throw new BadRequestException("Chỉ có thể điều chỉnh đơn đã giao thành công (đơn hiện tại: '"
                    + (order.getStatus() != null ? order.getStatus().getLabel() : "Không xác định") + "')");
        }

        List<DeliveryReport> oldReports = deliveryReportRepository.findByCustomerOrderId(orderId);

        // Hoàn tác tồn vỏ rỗng đã cộng từ báo cáo cũ trước khi tạo báo cáo mới
        Map<UUID, Integer> revertByInventory = new LinkedHashMap<>();
        for (DeliveryReport report : oldReports) {
            if (report.getShellReturns() == null) {
                continue;
            }
            for (DeliveryReportShellReturn sr : report.getShellReturns()) {
                if (Boolean.TRUE.equals(sr.getIsForeign()) || sr.getInventory() == null) {
                    continue;
                }
                int goodQty = nvl(sr.getGoodQuantity());
                if (goodQty > 0) {
                    revertByInventory.merge(sr.getInventory().getId(), goodQty, Integer::sum);
                }
            }
        }
        List<UUID> sortedInvIds = new ArrayList<>(revertByInventory.keySet());
        sortedInvIds.sort(Comparator.comparing(UUID::toString));
        for (UUID invId : sortedInvIds) {
            int revertQty = revertByInventory.get(invId);
            Inventory locked = inventoryRepository.findByIdWithLock(invId)
                    .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "id", invId));
            int emptyBefore = nvl(locked.getEmptyQuantity());
            if (emptyBefore < revertQty) {
                throw new BadRequestException("Tồn vỏ rỗng loại bình '" + locked.getContainerType() + "' ("
                        + emptyBefore + ") không đủ để hoàn tác báo cáo cũ (" + revertQty + ")");
            }
            locked.setEmptyQuantity(emptyBefore - revertQty);
            locked.setUpdatedAt(LocalDateTime.now());
            inventoryRepository.save(locked);
            inventoryLedgerService.record(locked, shipper, InventoryLedgerService.TYPE_SHIFT_ADJUST,
                    InventoryLedgerService.SIDE_EMPTY, -revertQty, emptyBefore, emptyBefore - revertQty,
                    order.getOrderCode(), "Hoàn tác vỏ thu hồi báo cáo cũ đơn " + order.getOrderCode()
                            + " (ca " + shift.getCode() + ")");
        }

        if (!oldReports.isEmpty()) {
            deliveryReportRepository.deleteAll(oldReports);
            deliveryReportRepository.flush();
        }

        // Tạo lại báo cáo mới (đơn thuộc ca nên không trừ bình đầy)
        DeliveryReport primary = deliveryReportBuilder.buildAndSaveReports(order, shipper, request, false);
        log.info("Shipper {} điều chỉnh báo cáo đơn {} trong ca {}",
                shipper.getUsername(), order.getOrderCode(), shift.getCode());
        return DeliveryReportResponse.fromEntity(primary);
    }

    // ==================== HELPERS ====================

    private DeliveryShift getShiftEntity(UUID id) {
        return deliveryShiftRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ca giao hàng", "id", id));
    }

    private User resolveUser(String username, String notFoundMessage) {
        if (username == null || username.isBlank()) {
            throw new BadRequestException("Không xác định được tài khoản đang đăng nhập");
        }
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BadRequestException(notFoundMessage + " (tài khoản: " + username + ")"));
    }

    private User resolveShipperOwner(DeliveryShift shift, String shipperUsername) {
        User shipper = resolveUser(shipperUsername, "Không tìm thấy tài khoản shipper");
        if (shift.getShipper() == null || !shift.getShipper().getId().equals(shipper.getId())) {
            throw new AccessDeniedException("Bạn chỉ được thao tác trên ca giao hàng được phân công cho mình");
        }
        return shipper;
    }

    private String generateUniqueShiftCode() {
        String datePart = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        for (int i = 0; i < 10; i++) {
            String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
            String code = "SHIFT-" + datePart + "-" + suffix;
            if (!deliveryShiftRepository.existsByCode(code)) {
                return code;
            }
        }
        return "SHIFT-" + System.currentTimeMillis();
    }

    private Map<UUID, Integer> deliveredQuantityByInventory(UUID shiftId) {
        Map<UUID, Integer> deliveredByInventory = new HashMap<>();
        for (DeliveryReport report : deliveryReportRepository.findByDeliveryShiftId(shiftId)) {
            if (report.getInventory() != null) {
                deliveredByInventory.merge(report.getInventory().getId(), nvl(report.getQuantity()), Integer::sum);
            }
        }
        return deliveredByInventory;
    }

    private DeliveryShiftResponse toResponse(DeliveryShift shift) {
        if (shift == null) {
            return null;
        }
        List<DeliveryReport> reports = deliveryReportRepository.findByDeliveryShiftId(shift.getId());
        List<CustomerOrderEntity> orders = customerOrderRepository
                .findByDeliveryShiftIdOrderByCreatedAtDesc(shift.getId());

        Map<UUID, Integer> deliveredByInventory = new HashMap<>();
        int totalDelivered = 0;
        int totalEmptyReturned = 0;
        int totalDamagedEmpty = 0;
        double totalMoneyCollected = 0.0;
        for (DeliveryReport report : reports) {
            int qty = nvl(report.getQuantity());
            totalDelivered += qty;
            totalEmptyReturned += nvl(report.getEmptyReturnedQty());
            totalDamagedEmpty += nvl(report.getDamagedEmptyQty());
            totalMoneyCollected += report.getActualReceived() != null ? report.getActualReceived() : 0.0;
            if (report.getInventory() != null) {
                deliveredByInventory.merge(report.getInventory().getId(), qty, Integer::sum);
            }
        }

        List<ShiftHandoverItemResponse> handoverResponses = new ArrayList<>();
        int totalHandover = 0;
        int totalRemaining = 0;
        if (shift.getHandoverItems() != null) {
            for (ShiftHandoverItem hi : shift.getHandoverItems()) {
                if (hi.getInventory() == null) {
                    continue;
                }
                UUID invId = hi.getInventory().getId();
                int handover = nvl(hi.getHandoverQuantity());
                int delivered = deliveredByInventory.getOrDefault(invId, 0);
                int remaining = Math.max(0, handover - delivered);
                totalHandover += handover;
                totalRemaining += remaining;
                handoverResponses.add(ShiftHandoverItemResponse.builder()
                        .inventoryId(invId)
                        .containerType(hi.getInventory().getContainerType())
                        .handoverQuantity(handover)
                        .deliveredQuantity(delivered)
                        .remainingQuantity(remaining)
                        .build());
            }
        }
        handoverResponses.sort(Comparator.comparing(ShiftHandoverItemResponse::getContainerType,
                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

        int successOrders = 0;
        int failedOrders = 0;
        int pendingOrders = 0;
        double totalOrderAmount = 0.0;
        for (CustomerOrderEntity order : orders) {
            if (order.getStatus() == CustomerOrderStatus.COMPLETED) {
                successOrders++;
            } else if (order.getStatus() == CustomerOrderStatus.FAILED) {
                failedOrders++;
            } else if (order.getStatus() != CustomerOrderStatus.CANCELLED) {
                pendingOrders++;
            }
            if (order.getStatus() != CustomerOrderStatus.CANCELLED) {
                totalOrderAmount += order.getTotalAmount() != null ? order.getTotalAmount() : 0.0;
            }
        }

        DeliveryShiftResponse.DeliveryShiftResponseBuilder builder = DeliveryShiftResponse.builder()
                .id(shift.getId())
                .code(shift.getCode())
                .deliveryDate(shift.getDeliveryDate())
                .status(shift.getStatus())
                .statusLabel(shift.getStatus() != null ? shift.getStatus().getLabel() : null)
                .notes(shift.getNotes())
                .reportNote(shift.getReportNote())
                .adjustmentReason(shift.getAdjustmentReason())
                .confirmedAt(shift.getConfirmedAt())
                .reportedAt(shift.getReportedAt())
                .approvedAt(shift.getApprovedAt())
                .createdAt(shift.getCreatedAt())
                .updatedAt(shift.getUpdatedAt())
                .handoverItems(handoverResponses)
                .orders(orders.stream().map(CustomerOrderResponse::fromEntity).collect(Collectors.toList()))
                .reports(reports.stream().map(DeliveryReportResponse::fromEntity).collect(Collectors.toList()))
                .totalOrders(orders.size())
                .successOrders(successOrders)
                .failedOrders(failedOrders)
                .pendingOrders(pendingOrders)
                .totalHandoverQuantity(totalHandover)
                .totalDeliveredCylinders(totalDelivered)
                .totalEmptyReturned(totalEmptyReturned)
                .totalDamagedEmpty(totalDamagedEmpty)
                .totalRemainingQuantity(totalRemaining)
                .totalOrderAmount(totalOrderAmount)
                .totalMoneyCollected(totalMoneyCollected);

        try {
            if (shift.getShipper() != null) {
                builder.shipperId(shift.getShipper().getId())
                        .shipperName(shift.getShipper().getName())
                        .shipperUsername(shift.getShipper().getUsername())
                        .shipperPhone(shift.getShipper().getPhone());
            }
        } catch (Exception ignored) {
        }
        try {
            if (shift.getCreatedBy() != null) {
                builder.createdById(shift.getCreatedBy().getId())
                        .createdByName(shift.getCreatedBy().getName());
            }
        } catch (Exception ignored) {
        }
        try {
            if (shift.getApprovedBy() != null) {
                builder.approvedById(shift.getApprovedBy().getId())
                        .approvedByName(shift.getApprovedBy().getName());
            }
        } catch (Exception ignored) {
        }

        return builder.build();
    }

    private void notifyAdmins(String title, String message, String type, String refId) {
        try {
            for (User admin : userRepository.findByRole(Role.ADMIN)) {
                notificationService.notifyUser(admin.getId(), title, message, type, refId);
            }
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo cho admin: {}", ex.getMessage());
        }
    }

    private void notifyUserSafe(UUID userId, String title, String message, String type, String refId) {
        try {
            notificationService.notifyUser(userId, title, message, type, refId);
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo cho người dùng {}: {}", userId, ex.getMessage());
        }
    }

    private int nvl(Integer value) {
        return value != null ? value : 0;
    }
}
