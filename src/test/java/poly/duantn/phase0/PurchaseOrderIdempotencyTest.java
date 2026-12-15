package poly.duantn.phase0;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.PurchaseOrderItem;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.PurchaseOrderRepository;
import poly.duantn.repository.SupplierCylinderTransactionRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.SupplierCylinderService;
import poly.duantn.service.SupplierItemService;
import poly.duantn.service.impl.PurchaseOrderServiceImpl;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 0 - P0-5: PO không còn đường nào tự cộng tồn.
 * Phase 2 - P2-3 thay đổi hợp đồng: nhập kho chỉ qua Phiếu nhận hàng (GRN),
 * nên updateStatus(RECEIVED/PARTIALLY_RECEIVED) phải bị chặn tuyệt đối.
 */
@ExtendWith(MockitoExtension.class)
class PurchaseOrderIdempotencyTest {

    @Mock private PurchaseOrderRepository purchaseOrderRepository;
    @Mock private SupplierRepository supplierRepository;
    @Mock private InventoryRepository inventoryRepository;
    @Mock private UserRepository userRepository;
    @Mock private SupplierCylinderService supplierCylinderService;
    @Mock private SupplierItemService supplierItemService;
    @Mock private SupplierCylinderTransactionRepository supplierCylinderTransactionRepository;

    @InjectMocks private PurchaseOrderServiceImpl service;

    @Test
    @DisplayName("TC-P0-5/P2-3: Chuyển RECEIVED trực tiếp bị chặn, không đụng tồn kho")
    void updateStatus_receivedIsBlocked() {
        UUID poId = UUID.randomUUID();
        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("12kg").fullQuantity(100).emptyQuantity(0).build();
        PurchaseOrder po = buildPurchaseOrder(poId, PurchaseOrderStatus.CONFIRMED);
        po.getItems().add(PurchaseOrderItem.builder()
                .purchaseOrder(po)
                .inventory(inventory)
                .quantity(10)
                .emptyExchangedQty(0)
                .emptyOwedQty(0)
                .unitPrice(50_000.0)
                .build());

        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> service.updateStatus(poId, PurchaseOrderStatus.RECEIVED));

        assertTrue(ex.getMessage().contains("Phiếu nhận hàng"),
                "Thông báo phải hướng dẫn dùng GRN: " + ex.getMessage());
        assertEquals(PurchaseOrderStatus.CONFIRMED, po.getStatus());
        assertEquals(100, inventory.getFullQuantity());
        verify(inventoryRepository, never()).save(any());
        verify(purchaseOrderRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P2-3: Chuyển PARTIALLY_RECEIVED trực tiếp cũng bị chặn")
    void updateStatus_partiallyReceivedIsBlocked() {
        UUID poId = UUID.randomUUID();
        PurchaseOrder po = buildPurchaseOrder(poId, PurchaseOrderStatus.CONFIRMED);
        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));

        BadRequestException ex = assertThrows(BadRequestException.class,
                () -> service.updateStatus(poId, PurchaseOrderStatus.PARTIALLY_RECEIVED));

        assertTrue(ex.getMessage().contains("Phiếu nhận hàng"));
        assertEquals(PurchaseOrderStatus.CONFIRMED, po.getStatus());
        verify(inventoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("TC-P2-3: Trạng thái không phải nhập kho vẫn chuyển được bình thường")
    void updateStatus_nonReceiptStatusStillWorks() {
        UUID poId = UUID.randomUUID();
        PurchaseOrder po = buildPurchaseOrder(poId, PurchaseOrderStatus.DRAFT);
        when(purchaseOrderRepository.findById(poId)).thenReturn(Optional.of(po));
        when(purchaseOrderRepository.save(po)).thenReturn(po);

        service.updateStatus(poId, PurchaseOrderStatus.SUBMITTED);

        assertEquals(PurchaseOrderStatus.SUBMITTED, po.getStatus());
        verify(inventoryRepository, never()).save(any());
    }

    private PurchaseOrder buildPurchaseOrder(UUID id, PurchaseOrderStatus status) {
        return PurchaseOrder.builder()
                .id(id)
                .orderCode("PN-TEST-001")
                .status(status)
                .stockPosted(false)
                .allowEmptyDebt(false)
                .totalAmount(0.0)
                .build();
    }
}
