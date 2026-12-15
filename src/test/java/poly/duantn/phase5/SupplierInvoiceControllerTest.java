package poly.duantn.phase5;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import poly.duantn.controller.SupplierInvoiceController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.SupplierInvoiceItemResponse;
import poly.duantn.dto.SupplierInvoiceReconciliationResponse;
import poly.duantn.dto.SupplierInvoiceRequest;
import poly.duantn.dto.SupplierInvoiceResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.SupplierInvoiceItem;
import poly.duantn.entity.enums.SupplierInvoiceStatus;
import poly.duantn.service.SupplierInvoiceService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Phase 5 - P5-3: API hóa đơn NCC — controller mỏng, map request/response.
 */
@ExtendWith(MockitoExtension.class)
class SupplierInvoiceControllerTest {

    @Mock private SupplierInvoiceService supplierInvoiceService;

    @InjectMocks private SupplierInvoiceController controller;

    private final UsernamePasswordAuthenticationToken auth =
            new UsernamePasswordAuthenticationToken("keeper", null);

    @Test
    @DisplayName("TC-P5-3: POST tạo hóa đơn trả 201 + DTO tổng hợp")
    void create_returns201() {
        SupplierInvoiceRequest request = SupplierInvoiceRequest.builder()
                .invoiceNumber("INV-API-01")
                .invoiceDate(LocalDate.now())
                .supplierId(UUID.randomUUID())
                .build();
        SupplierInvoice invoice = sampleInvoice(SupplierInvoiceStatus.DRAFT);
        when(supplierInvoiceService.create(any(SupplierInvoiceRequest.class), eq("keeper")))
                .thenReturn(invoice);

        ResponseEntity<ApiResponse<SupplierInvoiceResponse>> response = controller.create(request, auth);

        assertEquals(HttpStatus.CREATED, response.getStatusCode());
        assertNotNull(response.getBody());
        SupplierInvoiceResponse data = response.getBody().getData();
        assertEquals("INV-API-01", data.getInvoiceNumber());
        assertEquals(11_000_000.0, data.getTotalAmount(), 0.001);
        assertEquals(1, data.getTotalItems());
        assertEquals(100, data.getTotalQuantity());
        assertFalse(data.isPayable());
        verify(supplierInvoiceService).create(request, "keeper");
    }

    @Test
    @DisplayName("TC-P5-3: GET danh sách + payables map đúng")
    void listAndPayables_mapEntities() {
        SupplierInvoice recorded = sampleInvoice(SupplierInvoiceStatus.RECORDED);
        when(supplierInvoiceService.getAll(null, null, null, null, null))
                .thenReturn(List.of(recorded));
        when(supplierInvoiceService.getPayables(null)).thenReturn(List.of(recorded));
        when(supplierInvoiceService.getPayableTotal(null)).thenReturn(11_000_000.0);

        var listResponse = controller.getAll(null, null, null, null, null);
        var payableResponse = controller.getPayables(null);
        var totalResponse = controller.getPayableTotal(null);

        assertEquals(1, listResponse.getBody().getData().size());
        assertTrue(payableResponse.getBody().getData().get(0).isPayable());
        assertEquals(11_000_000.0, totalResponse.getBody().getData(), 0.001);
    }

    @Test
    @DisplayName("TC-P5-3: record/pay/cancel gọi service với username và lý do")
    void transitions_delegateToService() {
        UUID id = UUID.randomUUID();
        SupplierInvoice recorded = sampleInvoice(SupplierInvoiceStatus.RECORDED);
        when(supplierInvoiceService.record(id, "keeper")).thenReturn(recorded);
        when(supplierInvoiceService.markPaid(id, "keeper")).thenReturn(recorded);
        when(supplierInvoiceService.cancel(eq(id), eq("NCC xuất sai"), eq("keeper"))).thenReturn(recorded);

        controller.record(id, auth);
        controller.markPaid(id, auth);
        controller.cancel(id, Map.of("reason", "NCC xuất sai"), auth);

        verify(supplierInvoiceService).record(id, "keeper");
        verify(supplierInvoiceService).markPaid(id, "keeper");
        verify(supplierInvoiceService).cancel(id, "NCC xuất sai", "keeper");
    }

    @Test
    @DisplayName("TC-P5-3: GET chi tiết + đối chiếu trả kết quả DTO")
    void getByIdAndReconcile_returnDto() {
        UUID id = UUID.randomUUID();
        when(supplierInvoiceService.getById(id)).thenReturn(sampleInvoice(SupplierInvoiceStatus.DRAFT));
        when(supplierInvoiceService.reconcile(id)).thenReturn(
                SupplierInvoiceReconciliationResponse.builder()
                        .invoiceId(id)
                        .goodsReceiptCode("GRN-P5-001")
                        .invoiceAmount(10_000_000.0)
                        .goodsReceiptAmount(10_000_000.0)
                        .difference(0.0)
                        .matched(true)
                        .message("Hóa đơn khớp phiếu nhận hàng")
                        .build());

        var detail = controller.getById(id);
        var reconciliation = controller.reconcile(id);

        assertEquals("INV-API-01", detail.getBody().getData().getInvoiceNumber());
        assertTrue(reconciliation.getBody().getData().isMatched());
        assertEquals(0.0, reconciliation.getBody().getData().getDifference(), 0.001);
    }

    private SupplierInvoice sampleInvoice(SupplierInvoiceStatus status) {
        Inventory inventory = Inventory.builder()
                .id(UUID.randomUUID()).containerType("Bình 12kg").build();
        SupplierInvoice invoice = SupplierInvoice.builder()
                .id(UUID.randomUUID())
                .invoiceNumber("INV-API-01")
                .invoiceDate(LocalDate.now())
                .supplier(Supplier.builder().id(UUID.randomUUID()).name("NCC Gas").build())
                .status(status)
                .build();
        invoice.addItem(SupplierInvoiceItem.builder()
                .id(UUID.randomUUID())
                .inventory(inventory)
                .quantity(100)
                .unitPrice(100_000.0)
                .vatRate(10.0)
                .build());
        invoice.recalculateTotals();
        return invoice;
    }
}
