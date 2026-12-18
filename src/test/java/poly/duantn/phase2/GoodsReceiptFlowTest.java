package poly.duantn.phase2;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.dto.GoodsReceiptResponse;
import poly.duantn.entity.GoodsReceiptItem;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.PurchaseOrderItem;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.GoodsReceiptStatus;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.GoodsReceiptItemRepository;
import poly.duantn.repository.GoodsReceiptNoteRepository;
import poly.duantn.repository.PurchaseOrderRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.impl.GoodsReceiptServiceImpl;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 2 - P2-6: Kịch bản tích hợp GRN (service, mock repository).
 * PO 100 bình → GRN đợt 1 nhận 60 (thiếu 40) → tồn +60, PO PARTIALLY_RECEIVED;
 * GRN đợt 2 nhận 40 → tồn +40, PO RECEIVED; confirm lặp không cộng tồn.
 */
@ExtendWith(MockitoExtension.class)
class GoodsReceiptFlowTest {

    @Mock private GoodsReceiptNoteRepository grnRepo;
    @Mock private GoodsReceiptItemRepository grnItemRepo;
    @Mock private PurchaseOrderRepository purchaseOrderRepo;
    @Mock private UserRepository userRepo;
    @Mock private InventoryService inventoryService;

    @InjectMocks private GoodsReceiptServiceImpl service;

    @Test
    @DisplayName("TC-P2-6: PO 100 → nhận 60 → nhận 40, tồn và trạng thái PO đúng")
    void fullFlow_partialThenFullReceipt() {
        UUID poId = UUID.randomUUID();
        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("12kg").fullQuantity(0).emptyQuantity(0).build();
        Supplier supplier = Supplier.builder().id(UUID.randomUUID()).name("NCC Gas Miền Nam").build();
        User keeper = User.builder().id(UUID.randomUUID()).username("keeper").name("Thủ kho").build();

        PurchaseOrder po = PurchaseOrder.builder()
                .id(poId)
                .orderCode("PO-P26-001")
                .supplier(supplier)
                .status(PurchaseOrderStatus.CONFIRMED)
                .stockPosted(false)
                .allowEmptyDebt(false)
                .totalAmount(0.0)
                .build();
        po.getItems().add(PurchaseOrderItem.builder()
                .purchaseOrder(po)
                .inventory(inventory)
                .quantity(100)
                .emptyExchangedQty(0)
                .emptyOwedQty(0)
                .unitPrice(100_000.0)
                .build());

        when(purchaseOrderRepo.findById(poId)).thenReturn(Optional.of(po));
        when(userRepo.findByUsername("keeper")).thenReturn(Optional.of(keeper));
        stubSaveAssignIds();

        List<GoodsReceiptNote> receipts = new ArrayList<>();
        when(grnRepo.findByPurchaseOrderId(poId)).thenAnswer(invocation -> new ArrayList<>(receipts));

        // ===== Đợt 1: nhận 60/100 =====
        GoodsReceiptNote grn1 = service.createFromPurchaseOrder(poId, "keeper");
        receipts.add(grn1);
        stubFindById(grn1);
        assertEquals(GoodsReceiptStatus.DRAFT, grn1.getStatus());
        assertEquals(1, grn1.getItems().size());
        assertEquals(100, grn1.getItems().get(0).getOrderedQuantity());

        GoodsReceiptItem item1 = grn1.getItems().get(0);
        service.count(grn1.getId(), Map.of(inventory.getId(), 60), "keeper");
        assertEquals(GoodsReceiptStatus.COUNTING, grn1.getStatus());

        GoodsReceiptResponse afterCount = GoodsReceiptResponse.fromEntity(grn1);
        assertEquals(60, afterCount.getTotalActualQuantity());
        assertEquals(40, afterCount.getTotalShortQuantity());
        assertTrue(afterCount.isHasDiscrepancy());

        service.inspect(grn1.getId(), inspection(item1.getId(), 60, 0, 0), "keeper");
        assertEquals(GoodsReceiptStatus.INSPECTED, grn1.getStatus());

        service.confirm(grn1.getId(), "keeper");

        verify(inventoryService).increaseStock(
                eq("12kg"),
                eq(60),
                eq(InventoryTransactionType.IMPORT),
                eq(InventoryReferenceType.GOODS_RECEIPT),
                eq(grn1.getId().toString()),
                startsWith("GRN_CONFIRM:" + grn1.getId() + ":"),
                anyString(),
                eq(keeper.getId()));
        assertEquals(GoodsReceiptStatus.CONFIRMED, grn1.getStatus());
        assertEquals(PurchaseOrderStatus.PARTIALLY_RECEIVED, po.getStatus());

        // ===== Đợt 2: nhận 40/100 =====
        GoodsReceiptNote grn2 = service.createFromPurchaseOrder(poId, "keeper");
        receipts.add(grn2);
        stubFindById(grn2);
        GoodsReceiptItem item2 = grn2.getItems().get(0);

        service.count(grn2.getId(), Map.of(inventory.getId(), 40), "keeper");
        service.inspect(grn2.getId(), inspection(item2.getId(), 40, 0, 0), "keeper");
        service.confirm(grn2.getId(), "keeper");

        verify(inventoryService).increaseStock(
                eq("12kg"),
                eq(40),
                eq(InventoryTransactionType.IMPORT),
                eq(InventoryReferenceType.GOODS_RECEIPT),
                eq(grn2.getId().toString()),
                startsWith("GRN_CONFIRM:" + grn2.getId() + ":"),
                anyString(),
                eq(keeper.getId()));
        assertEquals(GoodsReceiptStatus.CONFIRMED, grn2.getStatus());
        assertEquals(PurchaseOrderStatus.RECEIVED, po.getStatus());
    }

    @Test
    @DisplayName("TC-P2-6: Confirm lặp lại không cộng tồn lần 2")
    void confirmTwice_doesNotIncreaseTwice() {
        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("45kg").fullQuantity(10).build();
        User keeper = User.builder().id(UUID.randomUUID()).username("keeper").build();
        GoodsReceiptNote grn = confirmedReadyGrn(inventory, keeper, 25);

        when(grnRepo.findById(grn.getId())).thenReturn(Optional.of(grn));
        when(userRepo.findByUsername("keeper")).thenReturn(Optional.of(keeper));
        when(grnRepo.save(any(GoodsReceiptNote.class))).thenAnswer(i -> i.getArgument(0));

        service.confirm(grn.getId(), "keeper");
        service.confirm(grn.getId(), "keeper");

        verify(inventoryService, times(1)).increaseStock(
                anyString(), eq(25), any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("TC-P2-6: Hàng tốt = 0 thì không cộng tồn")
    void confirm_skipsWhenNoGoodQuantity() {
        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("12kg").fullQuantity(0).build();
        User keeper = User.builder().id(UUID.randomUUID()).username("keeper").build();
        GoodsReceiptNote grn = confirmedReadyGrn(inventory, keeper, 10);
        grn.getItems().get(0).setGoodQuantity(0);
        grn.getItems().get(0).setDamagedQuantity(10);

        when(grnRepo.findById(grn.getId())).thenReturn(Optional.of(grn));
        when(userRepo.findByUsername("keeper")).thenReturn(Optional.of(keeper));
        when(grnRepo.save(any(GoodsReceiptNote.class))).thenAnswer(i -> i.getArgument(0));

        service.confirm(grn.getId(), "keeper");

        verify(inventoryService, never()).increaseStock(
                anyString(), any(), any(), any(), anyString(), anyString(), anyString(), any());
        assertEquals(GoodsReceiptStatus.CONFIRMED, grn.getStatus());
    }

    @Test
    @DisplayName("TC-P2-6: Không thể confirm khi chưa inspect")
    void confirm_beforeInspectIsRejected() {
        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("12kg").build();
        User keeper = User.builder().id(UUID.randomUUID()).username("keeper").build();
        GoodsReceiptNote grn = confirmedReadyGrn(inventory, keeper, 10);
        grn.setStatus(GoodsReceiptStatus.COUNTING);

        when(grnRepo.findById(grn.getId())).thenReturn(Optional.of(grn));

        assertThrows(BadRequestException.class, () -> service.confirm(grn.getId(), "keeper"));
        verify(inventoryService, never()).increaseStock(
                anyString(), any(), any(), any(), anyString(), anyString(), anyString(), any());
    }

    @Test
    @DisplayName("TC-P2-6: Hủy phiếu đã confirm bị chặn, hủy phiếu nháp phải có lý do")
    void cancel_rules() {
        Inventory inventory = Inventory.builder().id(UUID.randomUUID()).containerType("12kg").build();
        User keeper = User.builder().id(UUID.randomUUID()).username("keeper").build();
        GoodsReceiptNote grn = confirmedReadyGrn(inventory, keeper, 5);
        grn.setStatus(GoodsReceiptStatus.CONFIRMED);
        when(grnRepo.findById(grn.getId())).thenReturn(Optional.of(grn));

        assertThrows(BadRequestException.class, () -> service.cancel(grn.getId(), "sai hàng", "keeper"));

        grn.setStatus(GoodsReceiptStatus.DRAFT);
        assertThrows(BadRequestException.class, () -> service.cancel(grn.getId(), "  ", "keeper"));

        when(grnRepo.save(any(GoodsReceiptNote.class))).thenAnswer(i -> i.getArgument(0));
        GoodsReceiptNote cancelled = service.cancel(grn.getId(), "sai hàng", "keeper");
        assertEquals(GoodsReceiptStatus.CANCELLED, cancelled.getStatus());
        assertTrue(cancelled.getNote().contains("sai hàng"));
    }

    // ===== helpers =====

    private Map<UUID, Map<String, Integer>> inspection(UUID itemId, int good, int damaged, int returned) {
        Map<String, Integer> row = new HashMap<>();
        row.put("good", good);
        row.put("damaged", damaged);
        row.put("returned", returned);
        // Đổi đủ vỏ rỗng tương ứng số bình đạt chuẩn ⇒ không phát sinh vỏ nợ NCC
        row.put("emptyExchanged", good);
        return Map.of(itemId, row);
    }

    private GoodsReceiptNote confirmedReadyGrn(Inventory inventory, User keeper, int goodQty) {
        GoodsReceiptNote grn = GoodsReceiptNote.builder()
                .id(UUID.randomUUID())
                .receiptCode("GRN-TEST-" + UUID.randomUUID().toString().substring(0, 4))
                .purchaseOrder(PurchaseOrder.builder()
                        .id(UUID.randomUUID()).orderCode("PO-TEST")
                        .status(PurchaseOrderStatus.CONFIRMED).build())
                .supplier(Supplier.builder().id(UUID.randomUUID()).name("NCC").build())
                .receivedBy(keeper)
                .status(GoodsReceiptStatus.INSPECTED)
                .build();
        grn.addItem(GoodsReceiptItem.builder()
                .id(UUID.randomUUID())
                .inventory(inventory)
                .orderedQuantity(goodQty)
                .actualQuantity(goodQty)
                .goodQuantity(goodQty)
                .damagedQuantity(0)
                .returnedQuantity(0)
                .unitPrice(100_000.0)
                .build());
        return grn;
    }

    private void stubSaveAssignIds() {
        when(grnRepo.save(any(GoodsReceiptNote.class))).thenAnswer(invocation -> {
            GoodsReceiptNote saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(UUID.randomUUID());
            }
            for (GoodsReceiptItem item : saved.getItems()) {
                if (item.getId() == null) {
                    item.setId(UUID.randomUUID());
                }
                item.setGoodsReceiptNote(saved);
            }
            return saved;
        });
    }

    private void stubFindById(GoodsReceiptNote grn) {
        when(grnRepo.findById(grn.getId())).thenReturn(Optional.of(grn));
    }
}
