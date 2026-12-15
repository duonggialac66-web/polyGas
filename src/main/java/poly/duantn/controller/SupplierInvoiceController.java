package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.SupplierInvoiceReconciliationResponse;
import poly.duantn.dto.SupplierInvoiceRequest;
import poly.duantn.dto.SupplierInvoiceResponse;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.SupplierInvoiceStatus;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.SupplierInvoiceService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase 5 - P5-3: API hóa đơn nhà cung cấp + VAT + công nợ phải trả.
 *
 * <p>Tạm dùng role ADMIN/EMPLOYEE; Phase 6A sẽ đổi sang permission
 * {@code SUPPLIER_INVOICE_*}.</p>
 */
@RestController
@RequestMapping("/api/v1/supplier-invoices")
@RequiredArgsConstructor
@Slf4j
public class SupplierInvoiceController {

    private final SupplierInvoiceService supplierInvoiceService;

    @PostMapping
    @RequirePermission(PermissionCode.SUPPLIER_PAYMENT_RECORD)
    @Audit(action = "SUPPLIER_INVOICE_CREATE", entity = "SupplierInvoice")
    public ResponseEntity<ApiResponse<SupplierInvoiceResponse>> create(
            @Valid @RequestBody SupplierInvoiceRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        SupplierInvoice invoice = supplierInvoiceService.create(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(SupplierInvoiceResponse.fromEntity(invoice),
                        "Tạo hóa đơn nhà cung cấp thành công"));
    }

    @GetMapping
    @RequirePermission(PermissionCode.SUPPLIER_PAYABLE_VIEW)
    public ResponseEntity<ApiResponse<List<SupplierInvoiceResponse>>> getAll(
            @RequestParam(required = false) SupplierInvoiceStatus status,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) UUID goodsReceiptId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        List<SupplierInvoiceResponse> data = supplierInvoiceService
                .getAll(status, supplierId, goodsReceiptId, fromDate, toDate).stream()
                .map(SupplierInvoiceResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy danh sách hóa đơn nhà cung cấp thành công"));
    }

    @GetMapping("/payables")
    @RequirePermission(PermissionCode.SUPPLIER_PAYABLE_VIEW)
    public ResponseEntity<ApiResponse<List<SupplierInvoiceResponse>>> getPayables(
            @RequestParam(required = false) UUID supplierId) {
        List<SupplierInvoiceResponse> data = supplierInvoiceService.getPayables(supplierId).stream()
                .map(SupplierInvoiceResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy công nợ phải trả nhà cung cấp thành công"));
    }

    @GetMapping("/payables/total")
    @RequirePermission(PermissionCode.SUPPLIER_PAYABLE_VIEW)
    public ResponseEntity<ApiResponse<Double>> getPayableTotal(
            @RequestParam(required = false) UUID supplierId) {
        double total = supplierInvoiceService.getPayableTotal(supplierId);
        return ResponseEntity.ok(ApiResponse.ok(total, "Tổng công nợ phải trả nhà cung cấp"));
    }

    @GetMapping("/{id}")
    @RequirePermission(PermissionCode.SUPPLIER_PAYABLE_VIEW)
    public ResponseEntity<ApiResponse<SupplierInvoiceResponse>> getById(@PathVariable UUID id) {
        SupplierInvoice invoice = supplierInvoiceService.getById(id);
        return ResponseEntity.ok(ApiResponse.ok(SupplierInvoiceResponse.fromEntity(invoice),
                "Lấy chi tiết hóa đơn nhà cung cấp thành công"));
    }

    @GetMapping("/{id}/reconcile")
    @RequirePermission(PermissionCode.SUPPLIER_PAYABLE_VIEW)
    public ResponseEntity<ApiResponse<SupplierInvoiceReconciliationResponse>> reconcile(
            @PathVariable UUID id) {
        SupplierInvoiceReconciliationResponse result = supplierInvoiceService.reconcile(id);
        return ResponseEntity.ok(ApiResponse.ok(result, "Đối chiếu hóa đơn với phiếu nhận hàng thành công"));
    }

    @PostMapping("/{id}/record")
    @RequirePermission(PermissionCode.SUPPLIER_PAYMENT_RECORD)
    @Audit(action = "SUPPLIER_INVOICE_RECORD", entity = "SupplierInvoice")
    public ResponseEntity<ApiResponse<SupplierInvoiceResponse>> record(
            @PathVariable UUID id,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        SupplierInvoice invoice = supplierInvoiceService.record(id, username);
        return ResponseEntity.ok(ApiResponse.ok(SupplierInvoiceResponse.fromEntity(invoice),
                "Ghi nhận hóa đơn vào công nợ phải trả thành công"));
    }

    @PostMapping("/{id}/pay")
    @RequirePermission(PermissionCode.SUPPLIER_PAYMENT_RECORD)
    @Audit(action = "SUPPLIER_INVOICE_PAY", entity = "SupplierInvoice")
    public ResponseEntity<ApiResponse<SupplierInvoiceResponse>> markPaid(
            @PathVariable UUID id,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        SupplierInvoice invoice = supplierInvoiceService.markPaid(id, username);
        return ResponseEntity.ok(ApiResponse.ok(SupplierInvoiceResponse.fromEntity(invoice),
                "Đánh dấu đã thanh toán hóa đơn thành công"));
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(PermissionCode.SUPPLIER_PAYMENT_RECORD)
    @Audit(action = "SUPPLIER_INVOICE_CANCEL", entity = "SupplierInvoice")
    public ResponseEntity<ApiResponse<SupplierInvoiceResponse>> cancel(
            @PathVariable UUID id,
            @RequestBody(required = false) Map<String, String> body,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        String reason = body != null ? body.getOrDefault("reason", "") : "";
        SupplierInvoice invoice = supplierInvoiceService.cancel(id, reason, username);
        return ResponseEntity.ok(ApiResponse.ok(SupplierInvoiceResponse.fromEntity(invoice),
                "Đã hủy hóa đơn nhà cung cấp"));
    }
}
