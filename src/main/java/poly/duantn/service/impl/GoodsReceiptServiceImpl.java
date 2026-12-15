package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.GoodsReceiptStatus;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.*;
import poly.duantn.service.GoodsReceiptService;
import poly.duantn.service.InventoryService;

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

    @Override
    @Transactional
    public GoodsReceiptNote createFromPurchaseOrder(UUID purchaseOrderId, String username) {
        PurchaseOrder po = poRepo.findById(purchaseOrderId)
            .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng NCC", "id", purchaseOrderId));

        if (po.getStatus() == PurchaseOrderStatus.CANCELLED) {
            throw new BadRequestException("Không thể tạo phiếu nhận hàng từ đơn đã hủy");
        }

        if (po.getItems() == null || po.getItems().isEmpty()) {
            throw new BadRequestException("Đơn đặt hàng không có mặt hàng");
        }

        User receivedBy = userRepo.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", username));

        // Generate receipt code: GRN-YYYYMMDD-XXX
        String receiptCode = generateReceiptCode();

        GoodsReceiptNote grn = GoodsReceiptNote.builder()
            .receiptCode(receiptCode)
            .purchaseOrder(po)
            .supplier(po.getSupplier())
            .receivedBy(receivedBy)
            .status(GoodsReceiptStatus.DRAFT)
            .receivedAt(LocalDate.now())
            .build();

        // Tạo chi tiết từ PO items
        for (PurchaseOrderItem poItem : po.getItems()) {
            if (poItem.getInventory() == null) {
                log.warn("Skip PO item không có inventory: {}", poItem.getGasTypeName());
                continue;
            }

            GoodsReceiptItem grnItem = GoodsReceiptItem.builder()
                .inventory(poItem.getInventory())
                .orderedQuantity(poItem.getQuantity())
                .actualQuantity(0) // Chưa kiểm đếm
                .goodQuantity(0)
                .damagedQuantity(0)
                .shortQuantity(0)
                .extraQuantity(0)
                .returnedQuantity(0)
                .unitPrice(poItem.getUnitPrice())
                .build();

            grn.addItem(grnItem);
        }

        GoodsReceiptNote saved = grnRepo.save(grn);
        log.info("[GRN] Tạo phiếu nhận hàng {} từ PO {}", receiptCode, po.getOrderCode());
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
    public GoodsReceiptNote inspect(UUID receiptId, Map<UUID, Map<String, Integer>> inspectionData, String username) {
        GoodsReceiptNote grn = grnRepo.findById(receiptId)
            .orElseThrow(() -> new ResourceNotFoundException("Phiếu nhận hàng", "id", receiptId));

        if (!grn.getStatus().canTransitionTo(GoodsReceiptStatus.INSPECTED)) {
            throw new BadRequestException("Không thể kiểm tra phiếu ở trạng thái " + grn.getStatus().getLabel());
        }

        // Phân loại good/damaged/returned cho từng item
        for (GoodsReceiptItem item : grn.getItems()) {
            Map<String, Integer> inspection = inspectionData.get(item.getId());
            if (inspection == null) {
                throw new BadRequestException("Thiếu kết quả kiểm tra cho " + item.getInventory().getContainerType());
            }

            Integer good = inspection.getOrDefault("good", 0);
            Integer damaged = inspection.getOrDefault("damaged", 0);
            Integer returned = inspection.getOrDefault("returned", 0);

            if (good < 0 || damaged < 0 || returned < 0) {
                throw new BadRequestException("Số lượng phân loại không được âm");
            }

            int total = good + damaged + returned;
            if (total != item.getActualQuantity()) {
                throw new BadRequestException(
                    String.format("Tổng phân loại (%d) không khớp với số thực nhận (%d) cho %s",
                        total, item.getActualQuantity(), item.getInventory().getContainerType())
                );
            }

            item.setGoodQuantity(good);
            item.setDamagedQuantity(damaged);
            item.setReturnedQuantity(returned);

            // Note cho item nếu có vấn đề
            List<String> notes = new ArrayList<>();
            if (item.getShortQuantity() > 0) {
                notes.add("Thiếu " + item.getShortQuantity());
            }
            if (item.getExtraQuantity() > 0) {
                notes.add("Thừa " + item.getExtraQuantity());
            }
            if (damaged > 0) {
                notes.add("Hỏng " + damaged);
            }
            if (returned > 0) {
                notes.add("Trả lại " + returned);
            }
            if (!notes.isEmpty()) {
                item.setNote(String.join("; ", notes));
            }
        }

        grn.setStatus(GoodsReceiptStatus.INSPECTED);
        grn.setUpdatedAt(LocalDateTime.now());
        GoodsReceiptNote updated = grnRepo.save(grn);
        
        log.info("[GRN] Kiểm tra chất lượng phiếu {}", grn.getReceiptCode());
        return updated;
    }

    @Override
    @Transactional
    public GoodsReceiptNote confirm(UUID receiptId, String username) {
        GoodsReceiptNote grn = grnRepo.findById(receiptId)
            .orElseThrow(() -> new ResourceNotFoundException("Phiếu nhận hàng", "id", receiptId));

        // Idempotency check: nếu đã CONFIRMED rồi, return
        if (grn.getStatus() == GoodsReceiptStatus.CONFIRMED) {
            log.info("[GRN] Phiếu {} đã CONFIRMED trước đó, bỏ qua", grn.getReceiptCode());
            return grn;
        }

        if (!grn.getStatus().canTransitionTo(GoodsReceiptStatus.CONFIRMED)) {
            throw new BadRequestException("Không thể xác nhận phiếu ở trạng thái " + grn.getStatus().getLabel());
        }

        User confirmedBy = userRepo.findByUsername(username)
            .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", username));

        // ✅ CỘNG TỒN KHO qua InventoryService (idempotent)
        for (GoodsReceiptItem item : grn.getItems()) {
            int goodQty = item.getGoodQuantity() != null ? item.getGoodQuantity() : 0;
            if (goodQty <= 0) {
                log.warn("[GRN] Skip item không có hàng tốt: {}", item.getInventory().getContainerType());
                continue;
            }

            String containerType = item.getInventory().getContainerType();
            String idempotencyKey = String.format("GRN_CONFIRM:%s:%s", grn.getId(), item.getId());
            String note = String.format("Nhận hàng từ %s - Phiếu %s", 
                grn.getSupplier().getName(), grn.getReceiptCode());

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
        }

        // Đánh dấu CONFIRMED trước khi tính lại trạng thái PO, nếu không
        // updatePurchaseOrderStatus() sẽ không thấy chính phiếu này trong danh sách đã xác nhận.
        grn.setStatus(GoodsReceiptStatus.CONFIRMED);
        grn.setConfirmedBy(confirmedBy);
        grn.setConfirmedAt(LocalDateTime.now());
        grn.setUpdatedAt(LocalDateTime.now());

        GoodsReceiptNote confirmed = grnRepo.save(grn);

        // Cập nhật trạng thái PO nếu nhận đủ / nhận một phần
        PurchaseOrder po = grn.getPurchaseOrder();
        updatePurchaseOrderStatus(po);

        log.info("[GRN] Xác nhận phiếu {} - cộng tồn {} items", grn.getReceiptCode(), grn.getItems().size());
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
     * Cập nhật trạng thái PO sau khi nhận hàng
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

        for (PurchaseOrderItem poItem : po.getItems()) {
            if (poItem.getInventory() != null) {
                ordered.put(poItem.getInventory().getId(), poItem.getQuantity());
                received.put(poItem.getInventory().getId(), 0);
            }
        }

        for (GoodsReceiptNote grn : confirmed) {
            for (GoodsReceiptItem item : grn.getItems()) {
                UUID invId = item.getInventory().getId();
                int good = item.getGoodQuantity() != null ? item.getGoodQuantity() : 0;
                received.merge(invId, good, Integer::sum);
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
