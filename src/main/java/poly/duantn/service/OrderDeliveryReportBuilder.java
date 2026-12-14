package poly.duantn.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import poly.duantn.dto.CompleteOrderRequest;
import poly.duantn.dto.ShellReturnItem;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.service.InventoryLedgerService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

/**
 * Bộ dựng phiếu báo cáo giao gas dùng chung cho luồng hoàn thành đơn và luồng điều chỉnh báo cáo.
 *
 * Quy ước tồn kho:
 * - Đơn thuộc ca giao hàng (deliveryShift != null): bình đầy đã bị trừ khi lập phiếu bàn giao
 *   → KHÔNG trừ bình đầy lần nữa khi giao thành công (tránh trừ hai lần).
 * - Đơn ngoài ca (deliveryShift == null): giữ luồng cũ, trừ bình đầy khi hoàn thành đơn.
 * - Vỏ thu về đạt chuẩn: cộng vào tồn vỏ rỗng ĐÚNG MỘT LẦN cho cả đơn (kể cả đơn nhiều dòng sản phẩm).
 * - Tiền thực thu: ghi nhận MỘT LẦN trên phiếu đầu tiên của đơn (tránh cộng trùng khi đơn nhiều dòng).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class OrderDeliveryReportBuilder {

    private final InventoryRepository inventoryRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final InventoryLedgerService inventoryLedgerService;

    /**
     * Mô tả tạm một dòng vỏ thu về trước khi gắn vào phiếu báo cáo cụ thể
     */
    private record ShellSpec(Inventory inventory, boolean foreign, double extraAmount, int goodQty, int damagedQty) {
    }

    /**
     * Tạo và lưu danh sách phiếu báo cáo giao gas cho một đơn hàng.
     *
     * @param order           đơn hàng (items đã được nạp trong transaction)
     * @param shipper         shipper thực hiện giao
     * @param request         dữ liệu thanh toán + vỏ thu về + ghi chú
     * @param deductFullStock true nếu cần trừ bình đầy khỏi kho (đơn ngoài ca)
     * @return phiếu báo cáo đầu tiên của đơn
     */
    public DeliveryReport buildAndSaveReports(CustomerOrderEntity order, User shipper, CompleteOrderRequest request,
                                              boolean deductFullStock) {
        // 0. Lọc các dòng sản phẩm hợp lệ
        List<CustomerOrderItemEntity> items = new ArrayList<>();
        if (order.getItems() != null) {
            for (CustomerOrderItemEntity item : order.getItems()) {
                if (item.getQuantity() != null && item.getQuantity() > 0 && item.getInventory() != null) {
                    items.add(item);
                }
            }
        }
        if (items.isEmpty()) {
            throw new BadRequestException("Đơn hàng không có sản phẩm, không thể tạo báo cáo giao gas");
        }

        PaymentStatus paymentStatus = request.getPaymentStatus();
        if (paymentStatus == null) {
            throw new BadRequestException("Vui lòng chọn trạng thái thanh toán");
        }
        if (paymentStatus == PaymentStatus.TRANSFER
                && (request.getReceiptUrl() == null || request.getReceiptUrl().isBlank())) {
            throw new BadRequestException("Chuyển khoản bắt buộc phải upload biên lai chuyển khoản");
        }

        // 1. Xử lý vỏ thu về MỘT LẦN cho cả đơn
        int totalForeignExtraAmount = 0;
        double totalForeignExtra = 0.0;
        List<ShellSpec> shellSpecs = new ArrayList<>();

        if (request.getShellReturns() != null) {
            for (ShellReturnItem shellItem : request.getShellReturns()) {
                int goodQty = shellItem.getQuantity() != null ? shellItem.getQuantity() : 0;
                int dmgQty = shellItem.getDamagedQty() != null ? shellItem.getDamagedQty() : 0;
                if (goodQty < 0 || dmgQty < 0) {
                    throw new BadRequestException("Số lượng vỏ thu về không được là số âm");
                }
                if (goodQty == 0 && dmgQty == 0) {
                    continue;
                }
                boolean isForeign = Boolean.TRUE.equals(shellItem.getIsForeign());
                double extraAmt = shellItem.getExtraAmount() != null ? shellItem.getExtraAmount() : 0.0;
                if (extraAmt < 0) {
                    throw new BadRequestException("Số tiền bù vỏ lạ không được là số âm");
                }

                if (isForeign) {
                    shellSpecs.add(new ShellSpec(null, true, extraAmt, goodQty, dmgQty));
                    totalForeignExtra += extraAmt;
                    log.info("Thu vỏ lạ: +{} vỏ đạt chuẩn, +{} vỏ hỏng, tiền bù: {}",
                            goodQty, dmgQty, extraAmt);
                } else {
                    if (shellItem.getInventoryId() == null) {
                        throw new BadRequestException("Vui lòng chọn loại vỏ thu về");
                    }
                    Inventory shellInventory = inventoryRepository.findByIdWithLock(shellItem.getInventoryId())
                            .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "id", shellItem.getInventoryId()));
                    if (goodQty > 0) {
                        int emptyBefore = nvl(shellInventory.getEmptyQuantity());
                        shellInventory.setEmptyQuantity(emptyBefore + goodQty);
                        shellInventory.setUpdatedAt(LocalDateTime.now());
                        inventoryRepository.save(shellInventory);
                        inventoryLedgerService.record(shellInventory, shipper, InventoryLedgerService.TYPE_SALE,
                                InventoryLedgerService.SIDE_EMPTY, goodQty, emptyBefore, emptyBefore + goodQty,
                                order.getOrderCode(), "Thu vỏ theo đơn " + order.getOrderCode()
                                        + (order.getDeliveryShift() != null ? " (ca " + order.getDeliveryShift().getCode() + ")" : ""));
                    }
                    shellSpecs.add(new ShellSpec(shellInventory, false, 0.0, goodQty, dmgQty));
                    log.info("Thu vỏ {}: +{} vỏ đạt chuẩn, +{} vỏ hỏng",
                            shellInventory.getContainerType(), goodQty, dmgQty);
                }
            }
        }
        totalForeignExtraAmount = (int) Math.round(totalForeignExtra);

        // 2. Tổng hợp số lượng theo loại bình của đơn
        Map<UUID, Integer> orderQtyByInventory = new LinkedHashMap<>();
        Map<UUID, Inventory> inventoryById = new HashMap<>();
        for (CustomerOrderItemEntity item : items) {
            UUID invId = item.getInventory().getId();
            orderQtyByInventory.merge(invId, item.getQuantity(), Integer::sum);
            inventoryById.putIfAbsent(invId, item.getInventory());
        }

        // 3. Nếu đơn thuộc ca giao hàng → kiểm tra không giao vượt số lượng đã bàn giao
        DeliveryShift shift = order.getDeliveryShift();
        if (shift != null) {
            Map<UUID, Integer> deliveredByInventory = new HashMap<>();
            for (DeliveryReport existing : deliveryReportRepository.findByDeliveryShiftId(shift.getId())) {
                if (existing.getInventory() != null && existing.getQuantity() != null) {
                    deliveredByInventory.merge(existing.getInventory().getId(), existing.getQuantity(), Integer::sum);
                }
            }
            Map<UUID, Integer> handoverByInventory = new HashMap<>();
            if (shift.getHandoverItems() != null) {
                for (ShiftHandoverItem hi : shift.getHandoverItems()) {
                    if (hi.getInventory() != null) {
                        handoverByInventory.merge(hi.getInventory().getId(), nvl(hi.getHandoverQuantity()), Integer::sum);
                    }
                }
            }
            for (Map.Entry<UUID, Integer> e : orderQtyByInventory.entrySet()) {
                Inventory inv = inventoryById.get(e.getKey());
                String containerType = inv != null ? inv.getContainerType() : "";
                if (!handoverByInventory.containsKey(e.getKey())) {
                    throw new BadRequestException("Phiếu bàn giao của ca " + shift.getCode()
                            + " không có loại bình '" + containerType + "'");
                }
                int handover = handoverByInventory.get(e.getKey());
                int deliveredSoFar = deliveredByInventory.getOrDefault(e.getKey(), 0);
                if (deliveredSoFar + e.getValue() > handover) {
                    throw new BadRequestException("Số lượng bình '" + containerType + "' giao ("
                            + (deliveredSoFar + e.getValue()) + ") vượt quá số lượng đã bàn giao (" + handover + ")");
                }
            }
        }

        // 4. Trừ tồn bình đầy nếu là đơn ngoài ca (đơn trong ca đã trừ khi bàn giao)
        if (deductFullStock) {
            for (Map.Entry<UUID, Integer> e : orderQtyByInventory.entrySet()) {
                Inventory locked = inventoryRepository.findByIdWithLock(e.getKey())
                        .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "id", e.getKey()));
                int fullBefore = nvl(locked.getFullQuantity());
                if (fullBefore < e.getValue()) {
                    throw new BadRequestException("Số lượng bình '" + locked.getContainerType()
                            + "' trong kho (" + fullBefore + ") không đủ để giao (" + e.getValue() + ")");
                }
                locked.setFullQuantity(fullBefore - e.getValue());
                locked.setUpdatedAt(LocalDateTime.now());
                inventoryRepository.save(locked);
                inventoryLedgerService.record(locked, shipper, InventoryLedgerService.TYPE_SALE,
                        InventoryLedgerService.SIDE_FULL, -e.getValue(), fullBefore, fullBefore - e.getValue(),
                        order.getOrderCode(), "Xuất bán theo đơn " + order.getOrderCode());
                log.info("Hoàn thành đơn {}: kho {} -{} bình đầy",
                        order.getOrderCode(), locked.getContainerType(), e.getValue());
            }
        }

        // 5. Tính tiền thực thu cho cả đơn (ghi nhận 1 lần trên phiếu đầu tiên)
        double orderTotal = 0.0;
        for (CustomerOrderItemEntity item : items) {
            double unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : 0.0;
            orderTotal += item.getQuantity() * unitPrice;
        }
        double actualReceived;
        if (paymentStatus == PaymentStatus.PAID) {
            actualReceived = request.getActualReceived() != null ? request.getActualReceived() : orderTotal;
        } else {
            actualReceived = 0.0;
        }
        actualReceived += totalForeignExtra;

        // 6. Tạo phiếu báo cáo cho từng dòng sản phẩm
        String customerName = order.getCustomer() != null ? order.getCustomer().getName() : "Khách hàng";
        List<DeliveryReport> reports = new ArrayList<>();
        boolean[] usedSpecs = new boolean[shellSpecs.size()];

        for (CustomerOrderItemEntity item : items) {
            Inventory inventory = item.getInventory();
            int quantity = item.getQuantity();
            double unitPrice = item.getUnitPrice() != null ? item.getUnitPrice() : 0.0;
            double total = quantity * unitPrice;

            DeliveryReport report = DeliveryReport.builder()
                    .customer(order.getCustomer())
                    .customerName(customerName)
                    .inventory(inventory)
                    .customerOrderId(order.getId())
                    .deliveryShift(shift)
                    .quantity(quantity)
                    .emptyReturnedQty(0)
                    .damagedEmptyQty(0)
                    .unitPrice(unitPrice)
                    .total(total)
                    .actualReceived(0.0)
                    .paymentStatus(paymentStatus)
                    .receiptUrl(request.getReceiptUrl())
                    .notes(request.getNotes())
                    .reportDate(LocalDate.now())
                    .employee(shipper)
                    .build();

            // Ưu tiên gắn vỏ thu cùng loại bình vào phiếu của dòng sản phẩm đó
            for (int i = 0; i < shellSpecs.size(); i++) {
                if (usedSpecs[i]) continue;
                ShellSpec spec = shellSpecs.get(i);
                if (!spec.foreign() && spec.inventory() != null
                        && spec.inventory().getId().equals(inventory.getId())) {
                    attachShellSpec(report, spec);
                    usedSpecs[i] = true;
                }
            }
            reports.add(report);
        }

        // Các vỏ còn lại (vỏ lạ, vỏ khác loại) gắn vào phiếu đầu tiên và ghi nhận tiền thực thu 1 lần
        if (!reports.isEmpty()) {
            DeliveryReport firstReport = reports.get(0);
            for (int i = 0; i < shellSpecs.size(); i++) {
                if (!usedSpecs[i]) {
                    attachShellSpec(firstReport, shellSpecs.get(i));
                    usedSpecs[i] = true;
                }
            }
            firstReport.setActualReceived(actualReceived);
        }

        List<DeliveryReport> saved = deliveryReportRepository.saveAll(reports);
        DeliveryReport primary = saved.isEmpty() ? null : saved.get(0);
        log.info("Đã tạo {} phiếu giao gas cho đơn {} (khách '{}', tiền thực thu: {})",
                saved.size(), order.getOrderCode(), customerName, actualReceived);
        return primary;
    }

    private void attachShellSpec(DeliveryReport report, ShellSpec spec) {
        DeliveryReportShellReturn entity = DeliveryReportShellReturn.builder()
                .deliveryReport(report)
                .inventory(spec.foreign() ? null : spec.inventory())
                .isForeign(spec.foreign())
                .extraAmount(spec.foreign() ? spec.extraAmount() : 0.0)
                .goodQuantity(spec.goodQty())
                .damagedQuantity(spec.damagedQty())
                .build();
        report.getShellReturns().add(entity);
        report.setEmptyReturnedQty(nvl(report.getEmptyReturnedQty()) + spec.goodQty());
        report.setDamagedEmptyQty(nvl(report.getDamagedEmptyQty()) + spec.damagedQty());
    }

    private int nvl(Integer value) {
        return value != null ? value : 0;
    }
}
