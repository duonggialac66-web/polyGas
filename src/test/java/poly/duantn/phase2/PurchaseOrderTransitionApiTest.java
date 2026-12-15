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
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.service.PurchaseOrderService;

import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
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
    @DisplayName("TC-P2-5: POST /approve gọi service với username")
    void approve_delegates() {
        UUID id = UUID.randomUUID();
        when(purchaseOrderService.approve(id, "admin"))
                .thenReturn(response(id, PurchaseOrderStatus.CONFIRMED));

        var response = controller.approve(id, auth);

        assertEquals(PurchaseOrderStatus.CONFIRMED, response.getBody().getData().getStatus());
        verify(purchaseOrderService).approve(id, "admin");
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
