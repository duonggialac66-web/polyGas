package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.PaymentRequest;
import poly.duantn.dto.PaymentResponse;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.Payment;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.PaymentService;

import java.util.List;
import java.util.UUID;

/**
 * Phase 3 - P3-5: API thu tiền COD của shipper.
 *
 * <p>Tạm dùng role ADMIN/EMPLOYEE; Phase 6A sẽ đổi sang
 * {@code PAYMENT_RECORD}/{@code COD_VIEW}.</p>
 */
@RestController
@RequestMapping("/api/v1/payments")
@RequiredArgsConstructor
@Slf4j
public class PaymentController {

    private final PaymentService paymentService;

    /**
     * Ghi nhận shipper đã thu tiền của một đơn.
     * POST /api/v1/payments
     */
    @PostMapping
    @RequirePermission(PermissionCode.PAYMENT_RECORD)
    @Audit(action = "PAYMENT_RECORD", entity = "Payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> recordCollection(
            @Valid @RequestBody PaymentRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/payments - order: {}, amount: {}", request.getOrderId(), request.getAmount());
        Payment payment = paymentService.recordCollection(
                request.getOrderId(),
                request.getAmount(),
                request.getMethod(),
                request.getReferenceNumber(),
                request.getNote(),
                username,
                request.getIdempotencyKey()
        );
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(PaymentResponse.fromEntity(payment), "Ghi nhận thu tiền thành công"));
    }

    /**
     * Shipper nộp tiền về quỹ.
     * POST /api/v1/payments/{id}/submit
     */
    @PostMapping("/{id}/submit")
    @RequirePermission(PermissionCode.PAYMENT_RECORD)
    @Audit(action = "PAYMENT_SUBMIT", entity = "Payment")
    public ResponseEntity<ApiResponse<PaymentResponse>> submitToFund(
            @PathVariable UUID id,
            @RequestParam(required = false) Double submittedAmount,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        Payment payment = paymentService.submitToFund(id, submittedAmount, username);
        return ResponseEntity.ok(ApiResponse.ok(PaymentResponse.fromEntity(payment), "Đã ghi nhận nộp quỹ"));
    }

    /**
     * Danh sách giao dịch thu tiền của một đơn.
     * GET /api/v1/payments?orderId=
     */
    @GetMapping
    @RequirePermission(PermissionCode.COD_VIEW)
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getByOrder(@RequestParam UUID orderId) {
        List<PaymentResponse> data = paymentService.getByOrder(orderId).stream()
                .map(PaymentResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy danh sách thanh toán thành công"));
    }

    /**
     * Danh sách khoản shipper đang giữ chưa đối soát.
     * GET /api/v1/payments/unreconciled?shipperId=
     */
    @GetMapping("/unreconciled")
    @RequirePermission(PermissionCode.COD_VIEW)
    public ResponseEntity<ApiResponse<List<PaymentResponse>>> getUnreconciled(@RequestParam UUID shipperId) {
        List<PaymentResponse> data = paymentService.getUnreconciledByShipper(shipperId).stream()
                .map(PaymentResponse::fromEntity)
                .toList();
        return ResponseEntity.ok(ApiResponse.ok(data, "Lấy danh sách chưa đối soát thành công"));
    }
}
