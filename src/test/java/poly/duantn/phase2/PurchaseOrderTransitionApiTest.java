package poly.duantn.phase2;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import poly.duantn.controller.PurchaseOrderController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.dto.PurchaseOrderSupplierResponseRequest;
import poly.duantn.dto.SupplierPriceHistoryResponse;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.entity.enums.SupplierResponseType;
import poly.duantn.service.PurchaseOrderService;

import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 2 - P2-5: Endpoint submit/approve/cancel của đơn đặt hàng NCC.
 */
@ExtendWith(MockitoExtension.class)
class PurchaseOrderTransitionApiTest {

    @Mock private PurchaseOrderService purchaseOrderService;

    @InjectMocks private PurchaseOrderController controller;

    private final UsernamePasswordAuthenticationToken auth =
            new UsernamePasswordAuthenticationToken("admin", null);

    @Test
    @DisplayName("TC-P2-5: POST /submit gọi service với username")
    void submit_delegates() {
        UUID id = UUID.randomUUID();
        PurchaseOrderResponse dto = response(id, PurchaseOrderStatus.SUBMITTED);
        when(purchaseOrderService.submit(id, "admin")).thenReturn(dto);

        var response = controller.submit(id, auth);

        assertEquals(200, response.getStatusCode().value());
        assertEquals(PurchaseOrderStatus.SUBMITTED, response.getBody().getData().getStatus());
        verify(purchaseOrderService).submit(id, "admin");
    }

    @Test
    @DisplayName("TC-P2-5: POST /approve duyệt nội bộ → AWAITING_SUPPLIER chờ xác nhận từ NCC")
    void approve_delegates() {
        UUID id = UUID.randomUUID();
        when(purchaseOrderService.approve(id, "admin"))
                .thenReturn(response(id, PurchaseOrderStatus.AWAITING_SUPPLIER));

        var response = controller.approve(id, auth);

        assertEquals(PurchaseOrderStatus.AWAITING_SUPPLIER, response.getBody().getData().getStatus());
        verify(purchaseOrderService).approve(id, "admin");
    }

    @Test
    @DisplayName("POST /supplier-response gọi recordSupplierResponse với username")
    void supplierResponse_delegates() {
        UUID id = UUID.randomUUID();
        PurchaseOrderSupplierResponseRequest req = new PurchaseOrderSupplierResponseRequest();
        req.setResponseType(SupplierResponseType.CONFIRM);
        req.setNote("NCC đồng ý giao 1 đợt");

        when(purchaseOrderService.recordSupplierResponse(eq(id), any(PurchaseOrderSupplierResponseRequest.class), eq("admin")))
                .thenReturn(response(id, PurchaseOrderStatus.CONFIRMED));

        var response = controller.recordSupplierResponse(id, req, auth);

        assertEquals(PurchaseOrderStatus.CONFIRMED, response.getBody().getData().getStatus());
        verify(purchaseOrderService).recordSupplierResponse(id, req, "admin");
    }

    @Test
    @DisplayName("GET /supplier-price-history trả lịch sử báo giá gần nhất của NCC")
    void supplierPriceHistory_delegates() {
        UUID supplierId = UUID.randomUUID();
        UUID inventoryId = UUID.randomUUID();
        List<SupplierPriceHistoryResponse> expected = List.of(
                SupplierPriceHistoryResponse.builder()
                        .id(UUID.randomUUID())
                        .supplierId(supplierId)
                        .inventoryId(inventoryId)
                        .gasTypeName("Gas 12kg")
                        .oldUnitPrice(280000d)
                        .newUnitPrice(295000d)
                        .build()
        );
        when(purchaseOrderService.getSupplierPriceHistory(supplierId, inventoryId)).thenReturn(expected);

        var response = controller.getSupplierPriceHistory(supplierId, inventoryId);

        assertNotNull(response.getBody());
        assertEquals(1, response.getBody().getData().size());
        assertEquals(295000d, response.getBody().getData().get(0).getNewUnitPrice());
        verify(purchaseOrderService).getSupplierPriceHistory(supplierId, inventoryId);
    }

    @Test
    @DisplayName("TC-P2-5: POST /cancel lấy lý do từ body; thiếu body → chuỗi rỗng để service validate")
    void cancel_extractsReason() {
        UUID id = UUID.randomUUID();
        when(purchaseOrderService.cancelWithReason(eq(id), eq("giá cao"), eq("admin")))
                .thenReturn(response(id, PurchaseOrderStatus.CANCELLED));
        when(purchaseOrderService.cancelWithReason(eq(id), eq(""), eq("admin")))
                .thenReturn(response(id, PurchaseOrderStatus.CANCELLED));

        controller.cancel(id, Map.of("reason", "giá cao"), auth);
        controller.cancel(id, null, auth);

        verify(purchaseOrderService).cancelWithReason(id, "giá cao", "admin");
        verify(purchaseOrderService).cancelWithReason(id, "", "admin");
    }

    @Test
    @DisplayName("TC-P2-5: PATCH /status vẫn giữ nguyên hành vi cũ")
    void updateStatus_stillWorks() {
        UUID id = UUID.randomUUID();
        when(purchaseOrderService.updateStatus(id, PurchaseOrderStatus.CONFIRMED))
                .thenReturn(response(id, PurchaseOrderStatus.CONFIRMED));

        var response = controller.updateStatus(id, Map.of("status", "CONFIRMED"));

        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        verify(purchaseOrderService).updateStatus(id, PurchaseOrderStatus.CONFIRMED);
    }

    private PurchaseOrderResponse response(UUID id, PurchaseOrderStatus status) {
        return PurchaseOrderResponse.builder()
                .id(id)
                .orderCode("PO-TEST-01")
                .status(status)
                .statusLabel(status.getLabel())
                .build();
    }
}
