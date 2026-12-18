package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.DeliveryBatchStatus;
import poly.duantn.entity.enums.GoodsReceiptStatus;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.*;
import poly.duantn.service.EmptyShellPurchaseService;
import poly.duantn.service.GoodsReceiptService;
import poly.duantn.service.InventoryService;
import poly.duantn.service.SupplierCylinderService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Phase 2 - P2-2: Implementation GoodsReceiptService
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GoodsReceiptServiceImpl implements GoodsReceiptService {

    private final GoodsReceiptNoteRepository grnRepo;
    private final GoodsReceiptItemRepository grnItemRepo;
    private final PurchaseOrderRepository poRepo;
    private final UserRepository userRepo;
    private final InventoryService inventoryService;
    private final PurchaseOrderDeliveryRepository deliveryRepo;
    private final SupplierRepository supplierRepo;
    private final SupplierCylinderService supplierCylinderService;
    private final EmptyShellPurchaseService emptyShellPurchaseService;

    @Override
    @Transactional
    public GoodsReceiptNote createFromPurchaseOrder(UUID purchaseOrderId, String username) {
        return createFromPurchaseOrder(purchaseOrderId, null, username);
    }

    @Override
    @Transactional
    public GoodsReceiptNote createFromPurchaseOrder(UUID purchaseOrderId, UUID deliveryId, String username) {
        PurchaseOrder po = poRepo.findById(purchaseOrderId)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", purchaseOrderId));

        if (po.getStatus() != PurchaseOrderStatus.CONFIRMED && po.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED) {
            throw new BadRequestException("Chỉ có thể tạo phiếu nhận hàng cho đơn ở trạng thái NCC đã xác nhận hoặc Nhận một phần");
        }

        if (po.getItems() == null || po.getItems().isEmpty()) {
            throw new BadRequestException("Đơn đặt hàng không có mặt hàng");
        }

        // PO đã được NCC chia đợt giao: bắt buộc chọn đợt để tránh nhận trùng toàn đơn
        if (deliveryId == null && deliveryRepo != null) {
            List<PurchaseOrderDelivery> batches = deliveryRepo.findByPurchaseOrderIdOrderByBatchNoAsc(po.getId());
            if (batches != null && !batches.isEmpty()) {
                throw new BadRequestException(
                    "Đơn đặt hàng đã được NCC chia đợt giao. Vui lòng chọn đợt giao khi tạo phiếu nhận hàng.");
            }
        }

        User receivedBy = userRepo.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", username));

        PurchaseOrderDelivery delivery = null;
        if (deliveryId != null) {
            if (deliveryRepo == null) {
                throw new BadRequestException("Hệ thống chưa cấu hình quản lý đợt giao NCC");
            }
            delivery = deliveryRepo.findByIdForUpdate(deliveryId)
                .orElseGet(() -> deliveryRepo.findById(deliveryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Đợt giao NCC", "id", deliveryId)));
            if (delivery.getPurchaseOrder() == null || !purchaseOrderId.equals(delivery.getPurchaseOrder().getId())) {
                throw new BadRequestException("Đợt giao không thuộc đơn đặt hàng đã chọn");
            }
            if (delivery.getStatus() != DeliveryBatchStatus.PENDING) {
                throw new BadRequestException("Đợt giao #" + delivery.getBatchNo() + " không ở trạng thái Chờ giao");
            }
            boolean hasActiveGrn = grnRepo.findByPurchaseOrderId(po.getId()).stream()
                .anyMatch(g -> g.getDelivery() != null
                    && deliveryId.equals(g.getDelivery().getId())
                    && g.getStatus() != GoodsReceiptStatus.CANCELLED);
            if (hasActiveGrn) {
                throw new BadRequestException("Đợt giao #" + delivery.getBatchNo() + " đã có phiếu nhận hàng đang xử lý");
            }
        }

        String receiptCode = generateReceiptCode();

        GoodsReceiptNote grn = GoodsReceiptNote.builder()
            .receiptCode(receiptCode)
            .purchaseOrder(po)
            .supplier(po.getSupplier())
            .delivery(delivery)
            .receivedBy(receivedBy)
            .status(GoodsReceiptStatus.DRAFT)
            .receivedAt(LocalDate.now())
            .build();

        if (delivery != null) {
            Map<UUID, Double> priceByInvId = new HashMap<>();
            Map<String, Double> priceByGasType = new HashMap<>();
            for (PurchaseOrderItem poItem : po.getItems()) {
                double unitPrice = poItem.getUnitPrice() != null ? poItem.getUnitPrice() : 0.0;
                if (poItem.getInventory() != null) {
                    priceByInvId.putIfAbsent(poItem.getInventory().getId(), unitPrice);
                }
                if (poItem.getGasTypeName() != null) {
                    priceByGasType.putIfAbsent(poItem.getGasTypeName().trim().toLowerCase(), unitPrice);
                }
            }

            for (PurchaseOrderDeliveryItem batchItem : delivery.getItems()) {
                if (batchItem.getInventory() == null) {
                    log.warn("Skip delivery item không có inventory: {}", batchItem.getGasTypeName());
                    continue;
                }
                double unitPrice = priceByInvId.getOrDefault(
                    batchItem.getInventory().getId(),
                    batchItem.getGasTypeName() != null
                        ? priceByGasType.getOrDefault(batchItem.getGasTypeName().trim().toLowerCase(), 0.0)
                        : 0.0
                );
                grn.addItem(GoodsReceiptItem.builder()
                    .inventory(batchItem.getInventory())
                    .orderedQuantity(batchItem.getQuantity())
                    .actualQuantity(0)
                    .goodQuantity(0)
                    .damagedQuantity(0)
                    .wrongTypeQuantity(0)
                    .shortQuantity(0)
                    .extraQuantity(0)
                    .returnedQuantity(0)
                    .emptyExchangedQuantity(0)
                    .emptyOwedQuantity(0)
                    .unitPrice(unitPrice)
                    .build());
            }
        } else {
            for (PurchaseOrderItem poItem : po.getItems()) {
                if (poItem.getInventory() == null) {
                    log.warn("Skip PO item không có inventory: {}", poItem.getGasTypeName());
                    continue;
                }

                grn.addItem(GoodsReceiptItem.builder()
                    .inventory(poItem.getInventory())
                    .orderedQuantity(poItem.getQuantity())
                    .actualQuantity(0)
                    .goodQuantity(0)
                    .damagedQuantity(0)
                    .wrongTypeQuantity(0)
                    .shortQuantity(0)
                    .extraQuantity(0)
                    .returnedQuantity(0)
                    .emptyExchangedQuantity(0)
                    .emptyOwedQuantity(0)
                    .unitPrice(poItem.getUnitPrice())
                    .build());
            }
        }

        if (grn.getItems().isEmpty()) {
            throw new BadRequestException("Không có mặt hàng hợp lệ gắn với tồn kho để tạo phiếu nhận hàng");
        }

        GoodsReceiptNote saved = grnRepo.save(grn);
        log.info("[GRN] Tạo phiếu nhận hàng {} từ PO {}{}",
            receiptCode, po.getOrderCode(), delivery != null ? " (Đợt #" + delivery.getBatchNo() + ")" : "");
        return saved;
    }

    @Override
    @Transactional
    public GoodsReceiptNote count(UUID receiptId, Map<UUID, Integer> countData, String username) {
        GoodsReceiptNote grn = grnRepo.findById(receiptId)
            .orElseThrow(() -> new ResourceNotFoundException("Phiếu nhận hàng", "id", receiptId));

        if (!grn.getStatus().canTransitionTo(GoodsReceiptStatus.COUNTING)) {
            throw new BadRequestException("Không thể kiểm đếm phiếu ở trạng thái " + grn.getStatus().getLabel());
        }

        // Cập nhật actualQuantity cho từng item
        for (GoodsReceiptItem item : grn.getItems()) {
            Integer actual = countData.get(item.getInventory().getId());
            if (actual == null) {
                throw new BadRequestException("Thiếu số lượng kiểm đếm cho " + item.getInventory().getContainerType());
            }
            if (actual < 0) {
                throw new BadRequestException("Số lượng kiểm đếm không được âm");
            }
            item.setActualQuantity(actual);
        }

        grn.setStatus(GoodsReceiptStatus.COUNTING);
        grn.setUpdatedAt(LocalDateTime.now());
        GoodsReceiptNote updated = grnRepo.save(grn);
        
        log.info("[GRN] Kiểm đếm phiếu {}: {} items", grn.getReceiptCode(), countData.size());
        return updated;
    }

    @Override
    @Transactional
    public GoodsReceiptNote inspect(UUID receiptId,
                                    Map<UUID, Map<String, Integer>> inspectionData,
                                    Map<UUID, String> shortageReasons,
                                    Map<UUID, String> emptyDispositions,
                                    Map<UUID, Double> emptyUnitPrices,
                                    String username) {
        GoodsReceiptNote grn = grnRepo.findById(receiptId)
            .orElseThrow(() -> new ResourceNotFoundException("Phiếu nhận hàng", "id", receiptId));

        if (!grn.getStatus().canTransitionTo(GoodsReceiptStatus.INSPECTED)) {
            throw new BadRequestException("Không thể kiểm tra phiếu ở trạng thái " + grn.getStatus().getLabel());
        }

        User inspector = userRepo.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", username));

        boolean allowEmptyDebt = grn.getPurchaseOrder() != null
            && Boolean.TRUE.equals(grn.getPurchaseOrder().getAllowEmptyDebt());

        Map<UUID, String> reasons = shortageReasons != null ? shortageReasons : Map.of();
        Map<UUID, String> dispositions = emptyDispositions != null ? emptyDispositions : Map.of();
        Map<UUID, Double> buyUnitPrices = emptyUnitPrices != null ? emptyUnitPrices : Map.of();

        // Phân loại đạt chuẩn / hỏng / sai yêu cầu và vỏ đổi / vỏ nợ cho từng dòng
        for (GoodsReceiptItem item : grn.getItems()) {
            Map<String, Integer> inspection = inspectionData.get(item.getId());
            if (inspection == null) {
                throw new BadRequestException("Thiếu kết quả kiểm tra cho " + item.getInventory().getContainerType());
            }

            int good = inspection.getOrDefault("good", 0);
            int damaged = inspection.getOrDefault("damaged", 0);
            int wrongType = inspection.getOrDefault("wrongType", 0);
            int returned = inspection.getOrDefault("returned", 0);
            int emptyExchanged = inspection.getOrDefault("emptyExchanged",
                item.getEmptyExchangedQuantity() != null ? item.getEmptyExchangedQuantity() : 0);

            // Hệ thống tự tính vỏ nợ = số bình đạt chuẩn nhận về - số vỏ rỗng đã đổi trả NCC
            int emptyOwed = Math.max(0, good - emptyExchanged);

            if (good < 0 || damaged < 0 || wrongType < 0 || returned < 0 || emptyExchanged < 0) {
                throw new BadRequestException("Số lượng kiểm kê và vỏ đổi/nợ không được âm");
            }

            // Thực giao = Đạt chuẩn + Bình lỗi + Sai yêu cầu; Trả lại NCC là hướng xử lý của hàng lỗi/sai
            int totalClassified = good + damaged + wrongType;
            int actual = item.getActualQuantity() != null ? item.getActualQuantity() : 0;
            if (totalClassified != actual) {
                throw new BadRequestException(
                    String.format("Tổng phân loại (Đạt %d + Hỏng %d + Sai YC %d = %d) không khớp với số thực nhận (%d) cho %s",
                        good, damaged, wrongType, totalClassified, actual, item.getInventory().getContainerType())
                );
            }
            if (returned > damaged + wrongType) {
                throw new BadRequestException(
                    String.format("Số trả lại NCC (%d) không được vượt quá tổng hàng hỏng + sai yêu cầu (%d) cho %s",
                        returned, damaged + wrongType, item.getInventory().getContainerType())
                );
            }

            String disposition = null;
            Double buyUnitPrice = null;
            if (emptyOwed > 0) {
                String requested = dispositions.get(item.getId());
                disposition = requested != null && !requested.isBlank()
                    ? requested.trim().toUpperCase(Locale.ROOT)
                    : "DEBT";
                if (!"DEBT".equals(disposition) && !"BUY".equals(disposition)) {
                    throw new BadRequestException("Cách xử lý vỏ nợ chỉ nhận DEBT (ghi nợ NCC) hoặc BUY (mua vỏ)");
                }
                if ("DEBT".equals(disposition) && !allowEmptyDebt) {
                    throw new BadRequestException("Đơn đặt hàng chưa bật cho phép nợ vỏ NCC (allowEmptyDebt = false). Vui lòng chọn mua vỏ.");
                }
                if ("BUY".equals(disposition)) {
                    buyUnitPrice = buyUnitPrices.get(item.getId());
                    if (buyUnitPrice == null || buyUnitPrice < 0) {
                        throw new BadRequestException("Vui lòng nhập đơn giá mua vỏ không âm cho " + item.getInventory().getContainerType());
                    }
                    buyUnitPrice = Math.round(buyUnitPrice * 100.0) / 100.0;
                }
            }

            item.setGoodQuantity(good);
            item.setDamagedQuantity(damaged);
            item.setWrongTypeQuantity(wrongType);
            item.setReturnedQuantity(returned);
            item.setEmptyExchangedQuantity(emptyExchanged);
            item.setEmptyOwedQuantity(emptyOwed);
            item.setEmptyDisposition(disposition);
            item.setEmptyPurchaseUnitPrice(buyUnitPrice);

            // Lý do NCC giao thiếu (tuỳ chọn): chỉ giữ khi dòng thực sự thiếu
            int shortQty = item.getShortQuantity() != null ? item.getShortQuantity() : 0;
            String shortageReason = reasons.get(item.getId());
            if (shortageReason != null) {
                shortageReason = shortageReason.trim();
                if (shortageReason.isEmpty()) {
                    shortageReason = null;
                }
            }
            if (shortQty <= 0) {
                shortageReason = null;
            }
            item.setShortageReason(shortageReason);

            // Note cho item nếu có vấn đề hoặc vỏ đổi/nợ
            List<String> notes = new ArrayList<>();
            if (shortQty > 0) {
                notes.add("Thiếu " + shortQty + (shortageReason != null ? " (" + shortageReason + ")" : ""));
            }
            if (item.getExtraQuantity() > 0) {
                notes.add("Thừa " + item.getExtraQuantity());
            }
            if (damaged > 0) {
                notes.add("Hỏng " + damaged);
            }
            if (wrongType > 0) {
                notes.add("Sai YC " + wrongType);
            }
            if (returned > 0) {
                notes.add("Trả lại " + returned);
            }
            if (emptyExchanged > 0) {
                notes.add("Đổi vỏ " + emptyExchanged);
            }
            if (emptyOwed > 0) {
                if ("BUY".equalsIgnoreCase(disposition)) {
                    String priceLabel = buyUnitPrice != null
                        ? String.format(" @%,.0f", buyUnitPrice) : "";
                    notes.add("Mua vỏ " + emptyOwed + priceLabel);
                } else {
                    notes.add("Nợ vỏ " + emptyOwed);
                }
            }
            item.setNote(!notes.isEmpty() ? String.join("; ", notes) : null);
        }

        grn.setStatus(GoodsReceiptStatus.INSPECTED);
        grn.setInspectedBy(inspector);
        grn.setInspectedAt(LocalDateTime.now());
        grn.setUpdatedAt(LocalDateTime.now());
        GoodsReceiptNote updated = grnRepo.save(grn);

        log.info("[GRN] Kiểm tra chất lượng phiếu {} bởi {}", grn.getReceiptCode(), username);
        return updated;
    }

    @Override
    @Transactional
    public GoodsReceiptNote confirm(UUID receiptId, String username) {
        GoodsReceiptNote grn = grnRepo.findByIdForUpdate(receiptId)
            .orElseGet(() -> grnRepo.findById(receiptId)
                .orElseThrow(() -> new ResourceNotFoundException("Phiếu nhận hàng", "id", receiptId)));

        // Idempotency check: nếu đã CONFIRMED rồi, return
        if (grn.getStatus() == GoodsReceiptStatus.CONFIRMED) {
            log.info("[GRN] Phiếu {} đã CONFIRMED trước đó, bỏ qua", grn.getReceiptCode());
            return grn;
        }

        if (!grn.getStatus().canTransitionTo(GoodsReceiptStatus.CONFIRMED)) {
            throw new BadRequestException("Không thể xác nhận phiếu ở trạng thái " + grn.getStatus().getLabel());
        }

        // Đợt giao chỉ được xác nhận bởi đúng một GRN
        if (grn.getDelivery() != null && grn.getDelivery().getStatus() != DeliveryBatchStatus.PENDING) {
            throw new BadRequestException("Đợt giao #" + grn.getDelivery().getBatchNo()
                    + " đã được xác nhận bởi phiếu nhận hàng khác");
        }

        User confirmedBy = userRepo.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", username));

        PurchaseOrder po = grn.getPurchaseOrder();
        Supplier supplier = grn.getSupplier() != null ? grn.getSupplier() : (po != null ? po.getSupplier() : null);

        // ✅ CỘNG TỒN KHO bình đạt chuẩn + xử lý vỏ đổi trả & ghi nợ vỏ theo loại bình
        for (GoodsReceiptItem item : grn.getItems()) {
            String containerType = item.getInventory().getContainerType();
            int goodQty = item.getGoodQuantity() != null ? item.getGoodQuantity() : 0;

            if (goodQty > 0) {
                String idempotencyKey = String.format("GRN_CONFIRM:%s:%s", grn.getId(), item.getId());
                String note = String.format("Nhận hàng từ %s - Phiếu %s",
                    supplier != null ? supplier.getName() : "NCC", grn.getReceiptCode());

                inventoryService.increaseStock(
                    containerType,
                    goodQty,
                    InventoryTransactionType.IMPORT,
                    InventoryReferenceType.GOODS_RECEIPT,
                    grn.getId().toString(),
                    idempotencyKey,
                    note,
                    confirmedBy.getId()
                );

                log.info("[GRN] Cộng tồn: {} +{} từ phiếu {}", containerType, goodQty, grn.getReceiptCode());
            } else {
                log.warn("[GRN] Skip cộng tồn item không có hàng tốt: {}", containerType);
            }

            // Vỏ đổi trả thực tế: kiểm tra đủ vỏ rỗng, trừ emptyQuantity, nếu trả vượt để bù nợ cũ thì ghi RETURN
            int emptyExchanged = item.getEmptyExchangedQuantity() != null ? item.getEmptyExchangedQuantity() : 0;
            if (emptyExchanged > 0) {
                inventoryService.decreaseEmptyQuantity(
                    containerType,
                    emptyExchanged,
                    InventoryTransactionType.RETURN_OUT,
                    InventoryReferenceType.GOODS_RECEIPT,
                    grn.getId().toString(),
                    "GRN_EMPTY:" + grn.getId() + ":" + item.getId() + ":OUT",
                    "Đổi trả vỏ cho NCC theo phiếu " + grn.getReceiptCode(),
                    confirmedBy.getId()
                );
                int excessOverGood = Math.max(0, emptyExchanged - goodQty);
                if (excessOverGood > 0 && supplier != null && supplierCylinderService != null) {
                    supplierCylinderService.repayEmptyDebtOnExchange(
                        supplier, po, item.getInventory(), excessOverGood, confirmedBy);
                }
            }

            // Nợ vỏ phát sinh mới: ghi nợ vỏ NCC hoặc mua vỏ (cộng tiền vào hóa đơn NCC)
            int emptyOwed = item.getEmptyOwedQuantity() != null ? item.getEmptyOwedQuantity() : 0;
            if (emptyOwed > 0) {
                String disposition = item.getEmptyDisposition();
                if (disposition == null || disposition.isBlank()) {
                    disposition = "DEBT";
                }
                if ("BUY".equalsIgnoreCase(disposition)) {
                    if (emptyShellPurchaseService == null) {
                        throw new BadRequestException("Chưa cấu hình nghiệp vụ mua vỏ để xử lý vỏ nợ");
                    }
                    if (supplier == null) {
                        throw new BadRequestException("Phiếu nhận hàng chưa có nhà cung cấp để mua vỏ");
                    }
                    Double buyUnitPrice = item.getEmptyPurchaseUnitPrice();
                    if (buyUnitPrice == null || buyUnitPrice < 0) {
                        throw new BadRequestException("Thiếu đơn giá mua vỏ cho " + item.getInventory().getContainerType());
                    }
                    String buyNote = String.format(
                        "Mua %d vỏ %s theo phiếu nhận hàng %s%s",
                        emptyOwed,
                        item.getInventory().getContainerType(),
                        grn.getReceiptCode(),
                        po != null && po.getOrderCode() != null ? " (PO " + po.getOrderCode() + ")" : "");
                    emptyShellPurchaseService.createFromGoodsReceipt(
                        grn, item.getInventory(), supplier, emptyOwed, buyUnitPrice, buyNote, confirmedBy);
                    log.info("[GRN] Mua vỏ NCC {} vỏ '{}' @{} theo phiếu {} - cộng tiền vào hóa đơn NCC",
                        emptyOwed, item.getInventory().getContainerType(), buyUnitPrice, grn.getReceiptCode());
                } else {
                    if (po != null && !Boolean.TRUE.equals(po.getAllowEmptyDebt())) {
                        throw new BadRequestException("Đơn đặt hàng chưa cho phép nợ vỏ NCC");
                    }
                    if (supplier != null) {
                        int currentOwed = supplier.getOwedEmptyQty() != null ? supplier.getOwedEmptyQty() : 0;
                        int newBalance = currentOwed + emptyOwed;
                        supplier.setOwedEmptyQty(newBalance);
                        if (supplierRepo != null) {
                            supplierRepo.save(supplier);
                        }
                        if (supplierCylinderService != null) {
                            supplierCylinderService.recordDebtImport(
                                supplier, po, item.getInventory(), emptyOwed, newBalance, confirmedBy);
                        }
                    }
                }
            }
        }

        // Cập nhật đợt giao NCC nếu GRN gắn với 1 đợt giao
        if (grn.getDelivery() != null && deliveryRepo != null) {
            PurchaseOrderDelivery delivery = grn.getDelivery();
            delivery.setStatus(DeliveryBatchStatus.RECEIVED);
            deliveryRepo.save(delivery);
        }

        // Đánh dấu CONFIRMED trước khi tính lại trạng thái PO
        grn.setStatus(GoodsReceiptStatus.CONFIRMED);
        grn.setConfirmedBy(confirmedBy);
        grn.setConfirmedAt(LocalDateTime.now());
        grn.setUpdatedAt(LocalDateTime.now());

        GoodsReceiptNote confirmed = grnRepo.save(grn);

        // Cập nhật trạng thái PO nếu nhận đủ / nhận một phần
        updatePurchaseOrderStatus(po);

        log.info("[GRN] Xác nhận phiếu {} - hoàn tất cộng tồn & đối chiếu vỏ", grn.getReceiptCode());
        return confirmed;
    }

    @Override
    @Transactional
    public GoodsReceiptNote cancel(UUID receiptId, String reason, String username) {
        GoodsReceiptNote grn = grnRepo.findById(receiptId)
            .orElseThrow(() -> new ResourceNotFoundException("Phiếu nhận hàng", "id", receiptId));

        if (grn.getStatus() == GoodsReceiptStatus.CONFIRMED) {
            throw new BadRequestException("Không thể hủy phiếu đã xác nhận");
        }

        if (grn.getStatus() == GoodsReceiptStatus.CANCELLED) {
            log.info("[GRN] Phiếu {} đã bị hủy trước đó", grn.getReceiptCode());
            return grn;
        }

        if (reason == null || reason.trim().isEmpty()) {
            throw new BadRequestException("Phải có lý do khi hủy phiếu nhận hàng");
        }

        grn.setStatus(GoodsReceiptStatus.CANCELLED);
        grn.setNote(grn.getNote() != null 
            ? grn.getNote() + " | HỦY: " + reason 
            : "HỦY: " + reason);
        grn.setUpdatedAt(LocalDateTime.now());
        
        GoodsReceiptNote cancelled = grnRepo.save(grn);
        log.info("[GRN] Hủy phiếu {}: {}", grn.getReceiptCode(), reason);
        return cancelled;
    }

    @Override
    @Transactional(readOnly = true)
    public GoodsReceiptNote getById(UUID receiptId) {
        return grnRepo.findById(receiptId)
            .orElseThrow(() -> new ResourceNotFoundException("Phiếu nhận hàng", "id", receiptId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<GoodsReceiptNote> getAll(
            GoodsReceiptStatus status,
            UUID supplierId,
            UUID purchaseOrderId,
            LocalDate fromDate,
            LocalDate toDate) {
        
        List<GoodsReceiptNote> all = grnRepo.findAll();
        
        return all.stream()
            .filter(g -> status == null || g.getStatus() == status)
            .filter(g -> supplierId == null || g.getSupplier().getId().equals(supplierId))
            .filter(g -> purchaseOrderId == null || g.getPurchaseOrder().getId().equals(purchaseOrderId))
            .filter(g -> fromDate == null || !g.getReceivedAt().isBefore(fromDate))
            .filter(g -> toDate == null || !g.getReceivedAt().isAfter(toDate))
            .sorted((a, b) -> b.getCreatedAt().compareTo(a.getCreatedAt()))
            .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<GoodsReceiptNote> getPendingReceipts() {
        return grnRepo.findAll().stream()
            .filter(g -> g.getStatus() == GoodsReceiptStatus.DRAFT 
                      || g.getStatus() == GoodsReceiptStatus.COUNTING 
                      || g.getStatus() == GoodsReceiptStatus.INSPECTED)
            .sorted((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
            .collect(Collectors.toList());
    }

    /**
     * Cập nhật trạng thái PO sau khi nhận hàng.
     *
     * <p>Quy tắc:</p>
     * <ul>
     *   <li>NCC giao thiếu (có {@code shortQuantity > 0}) và không còn đợt giao nào đang chờ
     *       ⇒ tự động đóng đơn ({@link PurchaseOrderStatus#CLOSED}), vì phần thiếu đã được
     *       ghi nhận và không nhận nốt.</li>
     *   <li>Nhận đủ ⇒ {@link PurchaseOrderStatus#RECEIVED}.</li>
     *   <li>Còn lại ⇒ {@link PurchaseOrderStatus#PARTIALLY_RECEIVED}.</li>
     * </ul>
     */
    private void updatePurchaseOrderStatus(PurchaseOrder po) {
        if (po == null) return;

        List<GoodsReceiptNote> allReceipts = grnRepo.findByPurchaseOrderId(po.getId());
        List<GoodsReceiptNote> confirmed = allReceipts.stream()
            .filter(g -> g.getStatus() == GoodsReceiptStatus.CONFIRMED)
            .collect(Collectors.toList());

        if (confirmed.isEmpty()) {
            return; // Chưa có phiếu nào được xác nhận
        }

        // Tính tổng đã nhận vs đã đặt
        Map<UUID, Integer> ordered = new HashMap<>();
        Map<UUID, Integer> received = new HashMap<>();
        int totalShort = 0;
        boolean hasShortageReason = false;

        for (PurchaseOrderItem poItem : po.getItems()) {
            if (poItem.getInventory() != null) {
                int qty = poItem.getQuantity() != null ? poItem.getQuantity() : 0;
                ordered.merge(poItem.getInventory().getId(), qty, Integer::sum);
                received.putIfAbsent(poItem.getInventory().getId(), 0);
            }
        }

        for (GoodsReceiptNote grn : confirmed) {
            for (GoodsReceiptItem item : grn.getItems()) {
                UUID invId = item.getInventory().getId();
                int good = item.getGoodQuantity() != null ? item.getGoodQuantity() : 0;
                received.merge(invId, good, Integer::sum);
                totalShort += item.getShortQuantity() != null ? item.getShortQuantity() : 0;
                if (item.getShortageReason() != null && !item.getShortageReason().isBlank()) {
                    hasShortageReason = true;
                }
            }
        }

        // Kiểm tra đã nhận đủ chưa
        boolean fullyReceived = true;
        for (UUID invId : ordered.keySet()) {
            if (received.getOrDefault(invId, 0) < ordered.get(invId)) {
                fullyReceived = false;
                break;
            }
        }

        // Còn đợt giao NCC nào đang chờ thì chưa đóng vội (vẫn có thể nhận nốt phần thiếu)
        boolean hasPendingDelivery = deliveryRepo != null
            && deliveryRepo.findByPurchaseOrderIdOrderByBatchNoAsc(po.getId()).stream()
                .anyMatch(d -> d.getStatus() == DeliveryBatchStatus.PENDING);

        // NCC giao thiếu ⇒ ghi nhận và tự động đóng đơn
        if (totalShort > 0 && !hasPendingDelivery) {
            if (po.getStatus() != PurchaseOrderStatus.CLOSED) {
                po.setStatus(PurchaseOrderStatus.CLOSED);
                poRepo.save(po);
                log.info("[GRN] PO {} giao thiếu {} (lý do: {}) → tự động CLOSED",
                    po.getOrderCode(), totalShort, hasShortageReason ? "có" : "chưa ghi");
            }
            return;
        }

        if (fullyReceived) {
            if (po.getStatus() != PurchaseOrderStatus.RECEIVED) {
                po.setStatus(PurchaseOrderStatus.RECEIVED);
                poRepo.save(po);
                log.info("[GRN] PO {} đã nhận đủ hàng → RECEIVED", po.getOrderCode());
            }
        } else {
            if (po.getStatus() != PurchaseOrderStatus.PARTIALLY_RECEIVED 
                && po.getStatus() != PurchaseOrderStatus.RECEIVED) {
                po.setStatus(PurchaseOrderStatus.PARTIALLY_RECEIVED);
                poRepo.save(po);
                log.info("[GRN] PO {} nhận một phần → PARTIALLY_RECEIVED", po.getOrderCode());
            }
        }
    }

    private String generateReceiptCode() {
        String date = LocalDate.now().toString().replace("-", "");
        String suffix = UUID.randomUUID().toString().substring(0, 4).toUpperCase();
        String code = "GRN-" + date + "-" + suffix;
        
        // Đảm bảo unique
        int counter = 1;
        while (grnRepo.existsByReceiptCode(code)) {
            code = "GRN-" + date + "-" + suffix + "-" + counter;
            counter++;
        }
        
        return code;
    }
}
