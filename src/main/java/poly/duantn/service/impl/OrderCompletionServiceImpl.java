package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.dto.ShellReturnItem;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.CustomerOrderItemEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.DeliveryReportShellReturn;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.DeliveryResult;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.CylinderService;
import poly.duantn.service.NotificationService;
import poly.duantn.service.OrderCompletionService;
import poly.duantn.service.PaymentService;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Cài đặt đường hoàn thành đơn hàng duy nhất.
 *
 * <p>Đây là nơi DUY NHẤT được phép:</p>
 * <ul>
 *   <li>trừ {@code Inventory.fullQuantity} khi giao hàng,</li>
 *   <li>cộng {@code Inventory.emptyQuantity} khi thu vỏ,</li>
 *   <li>đặt đơn sang {@link CustomerOrderStatus#COMPLETED} / {@link CustomerOrderStatus#FAILED},</li>
 *   <li>ghi nhận COD qua {@link PaymentService}.</li>
 * </ul>
 *
 * <p>Đơn khách giao theo nguyên tắc "giao đủ số lượng đặt" — không có giao một phần.
 * Trạng thái thanh toán (PAID/DEBT) được hệ thống tự suy từ số tiền thực nhận;
 * chỉ chuyển khoản (TRANSFER) mới giữ nguyên theo lựa chọn của shipper.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderCompletionServiceImpl implements OrderCompletionService {

    private final CustomerOrderRepository customerOrderRepository;
    private final InventoryRepository inventoryRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final UserRepository userRepository;
    private final NotificationService notificationService;
    private final InventoryService inventoryService;
    private final PaymentService paymentService;
    private final CylinderService cylinderService;

    @Override
    @Transactional
    public DeliveryReportResponse complete(UUID orderId, CompleteOrderRequest request, String currentUsername) {
        if (request == null) {
            throw new BadRequestException("Dữ liệu hoàn thành đơn hàng không được để trống");
        }

        CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));

        if (order.getStatus() != CustomerOrderStatus.DELIVERING) {
            throw new BadRequestException(
                    "Chỉ có thể hoàn thành đơn khi đơn đang ở trạng thái Đang giao hàng");
        }

        // Chỉ shipper được phân công mới được hoàn thành đơn
        User shipper = resolveEmployeeByUsername(currentUsername);
        if (order.getAssignedEmployee() == null
                || !order.getAssignedEmployee().getId().equals(shipper.getId())) {
            throw new BadRequestException("Bạn không phải là shipper được phân công cho đơn hàng này");
        }

        PaymentStatus requestedPaymentStatus = request.getPaymentStatus();
        if (requestedPaymentStatus == null) {
            throw new BadRequestException("Vui lòng chọn hình thức thanh toán");
        }
        if (requestedPaymentStatus == PaymentStatus.TRANSFER
                && (request.getReceiptUrl() == null || request.getReceiptUrl().isBlank())) {
            throw new BadRequestException("Chuyển khoản bắt buộc phải upload biên lai chuyển khoản");
        }

        List<CustomerOrderItemEntity> items = order.getItems();
        if (items == null || items.isEmpty()) {
            throw new BadRequestException("Đơn hàng không có sản phẩm, không thể tạo báo cáo giao gas");
        }

        // Kết quả giao: chỉ thành công (giao đủ) hoặc thất bại / hoàn hàng
        boolean failure = request.getDeliveryResult() != null && request.getDeliveryResult().isFailure();
        DeliveryResult deliveryResult = failure ? request.getDeliveryResult() : DeliveryResult.DELIVERED;
        if (failure && (request.getFailureReason() == null || request.getFailureReason().isBlank())) {
            throw new BadRequestException("Vui lòng nhập lý do giao thất bại / hoàn hàng");
        }

        // Vỏ thu về chỉ xử lý khi giao thành công, gộp một lần ngoài vòng lặp dòng hàng
        ShellAggregate shells = failure ? new ShellAggregate() : aggregateShellReturns(request.getShellReturns());
        if (!failure) {
            buildShellReturnEntities(shells);
        }

        // Tổng tiền hàng giao (luôn giao đủ số lượng đặt)
        double deliveredGoodsTotal = 0.0;
        for (CustomerOrderItemEntity item : items) {
            int quantity = item.getQuantity() != null ? item.getQuantity() : 0;
            double unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : 0.0;
            deliveredGoodsTotal += quantity * unitPrice;
        }

        double foreignExtraAmount = shells.foreignExtraAmount;
        double received = request.getActualReceived() != null ? request.getActualReceived() : 0.0;
        // Tiền bù vỏ lạ là tiền mặt thực thu, cộng một lần và phân bổ cùng doanh thu
        double totalActualReceived = received + foreignExtraAmount;

        // Tự suy trạng thái thanh toán từ số thực nhận; chuyển khoản giữ nguyên.
        PaymentStatus paymentStatus;
        if (requestedPaymentStatus == PaymentStatus.TRANSFER) {
            paymentStatus = PaymentStatus.TRANSFER;
        } else {
            paymentStatus = totalActualReceived >= deliveredGoodsTotal ? PaymentStatus.PAID : PaymentStatus.DEBT;
        }

        DeliveryReport lastReport = null;
        boolean shellsAttached = false;
        String referenceId = order.getId() != null ? order.getId().toString() : null;

        if (failure) {
            // Giao thất bại: hàng ra khỏi kho rồi hoàn lại ngay, ghi đủ 2 bút toán để có vết.
            for (CustomerOrderItemEntity item : items) {
                int quantity = item.getQuantity() != null ? item.getQuantity() : 0;
                if (quantity <= 0 || item.getInventory() == null || item.getInventory().getContainerType() == null) {
                    continue;
                }
                String containerType = item.getInventory().getContainerType();
                inventoryService.decreaseStock(
                        containerType, quantity,
                        InventoryTransactionType.EXPORT,
                        InventoryReferenceType.CUSTOMER_ORDER,
                        referenceId,
                        "ORDER_COMPLETE:" + referenceId + ":" + item.getInventory().getId(),
                        "Giao thất bại đơn " + order.getOrderCode(),
                        shipper.getId());
                inventoryService.increaseStock(
                        containerType, quantity,
                        InventoryTransactionType.RETURN_IN,
                        InventoryReferenceType.CUSTOMER_ORDER,
                        referenceId,
                        "ORDER_RETURN:" + referenceId + ":" + item.getInventory().getId(),
                        "Hoàn hàng về kho đơn " + order.getOrderCode(),
                        shipper.getId());
            }
        } else {
            double[] allocations = allocateActualReceived(totalActualReceived, items);
            for (int i = 0; i < items.size(); i++) {
                CustomerOrderItemEntity orderItem = items.get(i);
                int quantity = orderItem.getQuantity() != null ? orderItem.getQuantity() : 0;
                if (quantity <= 0) {
                    continue;
                }

                if (orderItem.getInventory() == null || orderItem.getInventory().getContainerType() == null) {
                    throw new BadRequestException("Dòng hàng thiếu loại bình gas, không thể hoàn thành đơn");
                }

                // P1-3: Mọi thay đổi tồn bình đầy phải đi qua InventoryService (lock + ledger + idempotency).
                String containerType = orderItem.getInventory().getContainerType();
                String idempotencyKey = String.format("ORDER_COMPLETE:%s:%s",
                        referenceId, orderItem.getInventory().getId());
                inventoryService.decreaseStock(
                        containerType,
                        quantity,
                        InventoryTransactionType.EXPORT,
                        InventoryReferenceType.CUSTOMER_ORDER,
                        referenceId,
                        idempotencyKey,
                        "Giao hàng đơn " + order.getOrderCode(),
                        shipper.getId()
                );
                Inventory inventory = inventoryService.getByContainerType(containerType);

                double unitPrice = orderItem.getUnitPrice() != null ? orderItem.getUnitPrice() : 0.0;
                double lineTotal = quantity * unitPrice;

                String customerName = order.getCustomer() != null ? order.getCustomer().getName() : "Khách hàng";
                DeliveryReport report = DeliveryReport.builder()
                        .customer(order.getCustomer())
                        .customerName(customerName)
                        .inventory(inventory)
                        .customerOrderId(order.getId())
                        .quantity(quantity)
                        // Chỉ report đầu tiên ghi vỏ, tránh nhân bản theo số dòng hàng
                        .emptyReturnedQty(!shellsAttached ? shells.totalGoodShells : 0)
                        .damagedEmptyQty(!shellsAttached ? shells.totalDamagedShells : 0)
                        .unitPrice(unitPrice)
                        .total(lineTotal)
                        .actualReceived(allocations[i])
                        .paymentStatus(paymentStatus)
                        .receiptUrl(request.getReceiptUrl())
                        .notes(request.getNotes())
                        .reportDate(LocalDate.now())
                        .deliveryResult(deliveryResult)
                        .failureReason(null)
                        .employee(shipper)
                        .build();

                // Chỉ gắn chi tiết vỏ vào report đầu tiên
                if (!shellsAttached) {
                    for (DeliveryReportShellReturn sr : shells.entities) {
                        sr.setDeliveryReport(report);
                    }
                    report.getShellReturns().addAll(shells.entities);
                }

                lastReport = deliveryReportRepository.save(report);
                shellsAttached = true;
                log.info("Hoàn thành đơn {} ({}, giao {}): report #{}, kho {} -{} bình đầy, thực nhận phân bổ {}",
                        order.getOrderCode(), deliveryResult, quantity, i + 1,
                        inventory.getContainerType(), quantity, allocations[i]);
            }
        }

        if (!failure && lastReport == null) {
            throw new BadRequestException("Đơn hàng không có dòng sản phẩm hợp lệ để hoàn thành");
        }

        if (failure) {
            order.setStatus(CustomerOrderStatus.FAILED);
            order.setNotes(appendNote(order.getNotes(), "Giao thất bại: " + request.getFailureReason().trim()));
        } else {
            order.setStatus(CustomerOrderStatus.COMPLETED);
        }
        customerOrderRepository.save(order);

        // P3-3: ghi nhận COD shipper đã thu (nếu có)
        if (lastReport != null && totalActualReceived > 0) {
            PaymentMethod method = paymentStatus == PaymentStatus.TRANSFER
                    ? PaymentMethod.TRANSFER : PaymentMethod.CASH;
            paymentService.recordCollection(
                    orderId,
                    totalActualReceived,
                    method,
                    request.getReceiptUrl(),
                    "Thu tiền khi giao đơn " + order.getOrderCode(),
                    currentUsername,
                    "PAYMENT:ORDER:" + orderId + ":" + lastReport.getId()
            );
        }

        // P4-3: ghi sổ vỏ bình (giao ra + thu về) để tính công nợ vỏ theo từng loại.
        if (!failure) {
            recordCylinderMovements(order, items, shells, currentUsername);
        }

        log.info("Đơn {} đã chuyển sang {} qua OrderCompletionService", order.getOrderCode(), order.getStatus());
        if (order.getStatus() == CustomerOrderStatus.COMPLETED) {
            notifyCompleted(order);
        }

        return DeliveryReportResponse.fromEntity(lastReport);
    }

    /**
     * Gộp vỏ thu về theo từng loại tồn kho. Vỏ lạ (isForeign) chỉ ghi nhận, không cộng tồn.
     */
    private ShellAggregate aggregateShellReturns(List<ShellReturnItem> shellReturns) {
        ShellAggregate result = new ShellAggregate();
        if (shellReturns == null) {
            return result;
        }

        for (ShellReturnItem shellItem : shellReturns) {
            if (shellItem == null) {
                continue;
            }
            int goodQty = shellItem.getQuantity() != null ? shellItem.getQuantity() : 0;
            int damagedQty = shellItem.getDamagedQty() != null ? shellItem.getDamagedQty() : 0;
            if (goodQty <= 0 && damagedQty <= 0) {
                continue;
            }

            if (Boolean.TRUE.equals(shellItem.getIsForeign())) {
                double extraAmount = shellItem.getExtraAmount() != null ? shellItem.getExtraAmount() : 0.0;
                result.foreignReturns.add(new ForeignReturn(goodQty, damagedQty, extraAmount));
                result.foreignExtraAmount += extraAmount;
                log.info("Thu vỏ lạ: +{} vỏ đạt, +{} vỏ hỏng, tiền bù {}", goodQty, damagedQty, extraAmount);
            } else {
                if (shellItem.getInventoryId() == null) {
                    throw new BadRequestException("Vui lòng chọn loại vỏ thu về");
                }
                result.goodByInventory.merge(shellItem.getInventoryId(), goodQty, Integer::sum);
                result.damagedByInventory.merge(shellItem.getInventoryId(), damagedQty, Integer::sum);
            }

            result.totalGoodShells += goodQty;
            result.totalDamagedShells += damagedQty;
        }
        return result;
    }

    /**
     * Dựng chi tiết vỏ để gắn vào phiếu giao gas (không cập nhật tồn; CylinderService làm việc đó).
     */
    private void buildShellReturnEntities(ShellAggregate shells) {
        for (Map.Entry<UUID, Integer> entry : shells.goodByInventory.entrySet()) {
            UUID inventoryId = entry.getKey();
            int goodQty = entry.getValue();
            int damagedQty = shells.damagedByInventory.getOrDefault(inventoryId, 0);

            Inventory shellInventory = inventoryRepository.findById(inventoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "id", inventoryId));

            shells.entities.add(DeliveryReportShellReturn.builder()
                    .inventory(shellInventory)
                    .isForeign(false)
                    .extraAmount(0.0)
                    .goodQuantity(goodQty)
                    .damagedQuantity(damagedQty)
                    .build());

            log.info("Thu vỏ {}: +{} vỏ đạt, +{} vỏ hỏng",
                    shellInventory.getContainerType(), goodQty, damagedQty);
        }

        for (ForeignReturn foreign : shells.foreignReturns) {
            shells.entities.add(DeliveryReportShellReturn.builder()
                    .inventory(null)
                    .isForeign(true)
                    .extraAmount(foreign.extraAmount())
                    .goodQuantity(foreign.goodQuantity())
                    .damagedQuantity(foreign.damagedQuantity())
                    .build());
        }
    }

    /**
     * P4-3: ghi nhận giao bình đầy / thu vỏ về vào sổ vỏ để tính công nợ.
     */
    private void recordCylinderMovements(CustomerOrderEntity order,
                                         List<CustomerOrderItemEntity> items,
                                         ShellAggregate shells,
                                         String username) {
        if (order.getCustomer() == null || order.getCustomer().getId() == null) {
            return;
        }
        UUID customerId = order.getCustomer().getId();
        String reference = order.getId() != null ? order.getId().toString() : "NA";

        for (CustomerOrderItemEntity item : items) {
            int quantity = item.getQuantity() != null ? item.getQuantity() : 0;
            if (quantity <= 0 || item.getInventory() == null || item.getInventory().getId() == null) {
                continue;
            }
            String key = String.format("CYLINDER:%s:%s:GIVE_OUT",
                    reference, item.getInventory().getId());
            cylinderService.recordGiveOut(
                    customerId, order.getId(), item.getInventory().getId(),
                    item.getInventory().getContainerType(), quantity, 0.0, username, key);
        }

        for (Map.Entry<UUID, Integer> entry : shells.goodByInventory.entrySet()) {
            int quantity = entry.getValue();
            if (quantity <= 0) {
                continue;
            }
            Inventory inventory = inventoryRepository.findById(entry.getKey()).orElse(null);
            if (inventory == null) {
                continue;
            }
            String key = String.format("CYLINDER:%s:%s:RETURN_IN:GOOD",
                    reference, entry.getKey());
            cylinderService.recordReturn(
                    customerId, order.getId(), entry.getKey(), inventory.getContainerType(),
                    CylinderCondition.GOOD, quantity, 0.0, username, key);
        }

        for (Map.Entry<UUID, Integer> entry : shells.damagedByInventory.entrySet()) {
            int quantity = entry.getValue();
            if (quantity <= 0) {
                continue;
            }
            Inventory inventory = inventoryRepository.findById(entry.getKey()).orElse(null);
            if (inventory == null) {
                continue;
            }
            String key = String.format("CYLINDER:%s:%s:RETURN_IN:DAMAGED",
                    reference, entry.getKey());
            cylinderService.recordReturn(
                    customerId, order.getId(), entry.getKey(), inventory.getContainerType(),
                    CylinderCondition.DAMAGED, quantity, 0.0, username, key);
        }

        int foreignIndex = 0;
        for (ForeignReturn foreign : shells.foreignReturns) {
            int quantity = foreign.goodQuantity() + foreign.damagedQuantity();
            if (quantity <= 0) {
                continue;
            }
            foreignIndex++;
            String key = String.format("CYLINDER:%s:FOREIGN:%d",
                    reference, foreignIndex);
            cylinderService.recordReturn(
                    customerId, order.getId(), null, null,
                    CylinderCondition.FOREIGN, quantity, foreign.extraAmount(), username, key);
        }
    }

    /**
     * Phân bổ tiền thực thu theo giá trị hàng của từng dòng.
     * Dòng hợp lệ cuối cùng nhận phần dư để tổng luôn khớp tuyệt đối.
     */
    private double[] allocateActualReceived(double totalAmount, List<CustomerOrderItemEntity> items) {
        double[] result = new double[items.size()];
        if (totalAmount == 0.0) {
            return result;
        }

        double goodsTotal = 0.0;
        for (CustomerOrderItemEntity item : items) {
            int quantity = item.getQuantity() != null ? item.getQuantity() : 0;
            double unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : 0.0;
            goodsTotal += quantity * unitPrice;
        }

        int lastValidIndex = -1;
        double allocated = 0.0;

        if (goodsTotal > 0) {
            for (int i = 0; i < items.size(); i++) {
                int quantity = items.get(i).getQuantity() != null ? items.get(i).getQuantity() : 0;
                if (quantity <= 0) {
                    continue;
                }
                double unitPrice = items.get(i).getUnitPrice() != null ? items.get(i).getUnitPrice() : 0.0;
                double lineTotal = quantity * unitPrice;
                result[i] = (lineTotal / goodsTotal) * totalAmount;
                allocated += result[i];
                lastValidIndex = i;
            }
            if (lastValidIndex >= 0) {
                result[lastValidIndex] += totalAmount - allocated;
            }
        } else {
            for (int i = 0; i < items.size(); i++) {
                int quantity = items.get(i).getQuantity() != null ? items.get(i).getQuantity() : 0;
                if (quantity > 0) {
                    result[i] = totalAmount;
                    break;
                }
            }
        }
        return result;
    }

    private User resolveEmployeeByUsername(String username) {
        if (username == null || username.isBlank()) {
            throw new BadRequestException("Không xác định được tài khoản đang đăng nhập");
        }
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BadRequestException("Không tìm thấy tài khoản '" + username + "'"));
    }

    private void notifyCompleted(CustomerOrderEntity order) {
        try {
            if (order.getCustomer() == null || order.getCustomer().getUser() == null) {
                return;
            }
            String code = order.getOrderCode();
            notificationService.notifyUser(
                    order.getCustomer().getUser().getId(),
                    "Đơn " + code + ": " + CustomerOrderStatus.COMPLETED.getLabel(),
                    "Đơn " + code + " đã giao thành công. Cảm ơn bạn đã sử dụng PolyGas!",
                    "ORDER",
                    order.getId() != null ? order.getId().toString() : null
            );
        } catch (Exception ex) {
            log.warn("Không gửi được thông báo hoàn thành cho khách của đơn {}: {}",
                    order.getOrderCode(), ex.getMessage());
        }
    }

    private String appendNote(String current, String extra) {
        if (current == null || current.isBlank()) {
            return extra;
        }
        return current + " | " + extra;
    }

    private static final class ShellAggregate {
        private final Map<UUID, Integer> goodByInventory = new LinkedHashMap<>();
        private final Map<UUID, Integer> damagedByInventory = new LinkedHashMap<>();
        private final List<DeliveryReportShellReturn> entities = new ArrayList<>();
        private final List<ForeignReturn> foreignReturns = new ArrayList<>();
        private double foreignExtraAmount = 0.0;
        private int totalGoodShells = 0;
        private int totalDamagedShells = 0;
    }

    private record ForeignReturn(int goodQuantity, int damagedQuantity, double extraAmount) {
    }
}
