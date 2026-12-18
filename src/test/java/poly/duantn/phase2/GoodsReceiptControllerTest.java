package poly.duantn.phase2;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import poly.duantn.controller.GoodsReceiptController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.GoodsReceiptCountRequest;
import poly.duantn.dto.GoodsReceiptCreateRequest;
import poly.duantn.dto.GoodsReceiptInspectRequest;
import poly.duantn.dto.GoodsReceiptResponse;
import poly.duantn.entity.GoodsReceiptItem;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.GoodsReceiptStatus;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.service.GoodsReceiptService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 2 - P2-4: API GRN — controller mỏng, map request → service, response → DTO.
 */
@ExtendWith(MockitoExtension.class)
class GoodsReceiptControllerTest {

    @Mock private GoodsReceiptService goodsReceiptService;

    @InjectMocks private GoodsReceiptController controller;

    private final UsernamePasswordAuthenticationToken auth =
            new UsernamePasswordAuthenticationToken("keeper", null);

    @Test
    @DisplayName("TC-P2-4: POST tạo phiếu trả 201 + DTO tổng hợp")
    void create_returns201WithTotals() {
        UUID poId = UUID.randomUUID();
        GoodsReceiptNote note = sampleGrn(GoodsReceiptStatus.DRAFT, 100, 0, 0);
        when(goodsReceiptService.createFromPurchaseOrder(poId, "keeper")).thenReturn(note);

        ResponseEntity<ApiResponse<GoodsReceiptResponse>> response = controller.createFromPurchaseOrder(
                GoodsReceiptCreateRequest.builder().purchaseOrderId(poId).build(), auth);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        GoodsReceiptResponse data = response.getBody().getData();
        assertEquals("GRN-TEST-01", data.getReceiptCode());
        assertEquals(1, data.getTotalItems());
        assertEquals(100, data.getTotalOrderedQuantity());
        assertEquals("NCC Gas", data.getSupplierName());
        verify(goodsReceiptService).createFromPurchaseOrder(poId, "keeper");
    }

    @Test
    @DisplayName("TC-P2-4: PUT count map inventoryId → actualQuantity đúng")
    void count_mapsInventoryQuantities() {
        UUID receiptId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        GoodsReceiptNote note = sampleGrn(GoodsReceiptStatus.COUNTING, 100, 60, 0);
        when(goodsReceiptService.count(eq(receiptId), any(), eq("keeper"))).thenReturn(note);

        GoodsReceiptCountRequest request = GoodsReceiptCountRequest.builder()
                .items(List.of(GoodsReceiptCountRequest.Item.builder()
                        .inventoryId(inventoryId).actualQuantity(60).build()))
                .build();

        controller.count(receiptId, request, auth);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<UUID, Integer>> captor = ArgumentCaptor.forClass(Map.class);
        verify(goodsReceiptService).count(eq(receiptId), captor.capture(), eq("keeper"));
        assertEquals(60, captor.getValue().get(inventoryId));
    }

    @Test
    @DisplayName("TC-P2-4: PUT inspect map itemId → good/damaged/returned đúng")
    void inspect_mapsInspectionResult() {
        UUID receiptId = UUID.randomUUID();
        UUID itemId = UUID.randomUUID();
        GoodsReceiptNote note = sampleGrn(GoodsReceiptStatus.INSPECTED, 100, 60, 55);
        when(goodsReceiptService.inspect(eq(receiptId), any(), any(), any(), any(), eq("keeper"))).thenReturn(note);

        GoodsReceiptInspectRequest request = GoodsReceiptInspectRequest.builder()
                .items(List.of(GoodsReceiptInspectRequest.Item.builder()
                        .itemId(itemId).good(55).damaged(3).returned(2)
                        .emptyExchanged(1).emptyDisposition("BUY").emptyUnitPrice(25_000.0).build()))
                .build();

        controller.inspect(receiptId, request, auth);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<UUID, Map<String, Integer>>> captor = ArgumentCaptor.forClass(Map.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<UUID, String>> dispositionCaptor = ArgumentCaptor.forClass(Map.class);
        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<UUID, Double>> priceCaptor = ArgumentCaptor.forClass(Map.class);
        verify(goodsReceiptService).inspect(eq(receiptId), captor.capture(), any(),
                dispositionCaptor.capture(), priceCaptor.capture(), eq("keeper"));
        Map<String, Integer> row = captor.getValue().get(itemId);
        assertEquals(55, row.get("good"));
        assertEquals(3, row.get("damaged"));
        assertEquals(2, row.get("returned"));
        assertEquals(1, row.get("emptyExchanged"));
        assertEquals("BUY", dispositionCaptor.getValue().get(itemId));
        assertEquals(25_000.0, priceCaptor.getValue().get(itemId));
    }

    @Test
    @DisplayName("TC-P2-4: confirm và cancel gọi service với username/lý do")
    void confirmAndCancel_delegateToService() {
        UUID receiptId = UUID.randomUUID();
        GoodsReceiptNote note = sampleGrn(GoodsReceiptStatus.CONFIRMED, 100, 100, 100);
        when(goodsReceiptService.confirm(receiptId, "keeper")).thenReturn(note);
        when(goodsReceiptService.cancel(eq(receiptId), eq("sai hàng"), eq("keeper"))).thenReturn(note);

        controller.confirm(receiptId, auth);
        controller.cancel(receiptId, Map.of("reason", "sai hàng"), auth);

        verify(goodsReceiptService).confirm(receiptId, "keeper");
        verify(goodsReceiptService).cancel(receiptId, "sai hàng", "keeper");
    }

    @Test
    @DisplayName("TC-P2-4: GET danh sách map entity → DTO")
    void getAll_mapsList() {
        when(goodsReceiptService.getAll(null, null, null, null, null))
                .thenReturn(List.of(sampleGrn(GoodsReceiptStatus.DRAFT, 100, 0, 0)));

        var response = controller.getAll(null, null, null, null, null);

        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().getData().size());
        assertEquals("GRN-TEST-01", response.getBody().getData().get(0).getReceiptCode());
    }

    private GoodsReceiptNote sampleGrn(GoodsReceiptStatus status, int ordered, int actual, int good) {
        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("12kg").build();
        PurchaseOrder po = PurchaseOrder.builder()
                .id(UUID.randomUUID()).orderCode("PO-TEST").status(PurchaseOrderStatus.CONFIRMED).build();
        User user = User.builder().id(UUID.randomUUID()).username("keeper").build();
        GoodsReceiptNote note = GoodsReceiptNote.builder()
                .id(UUID.randomUUID())
                .receiptCode("GRN-TEST-01")
                .purchaseOrder(po)
                .supplier(Supplier.builder().id(UUID.randomUUID()).name("NCC Gas").build())
                .receivedBy(user)
                .status(status)
                .build();
        note.addItem(GoodsReceiptItem.builder()
                .id(UUID.randomUUID())
                .inventory(inventory)
                .orderedQuantity(ordered)
                .actualQuantity(actual)
                .goodQuantity(good)
                .damagedQuantity(0)
                .returnedQuantity(0)
                .unitPrice(100_000.0)
                .build());
        return note;
    }
}
