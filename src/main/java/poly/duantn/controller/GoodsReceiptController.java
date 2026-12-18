package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.enums.GoodsReceiptStatus;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.GoodsReceiptService;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Phase 2 - P2-4: API phiếu nhận hàng (GRN). Tạm dùng role ADMIN/EMPLOYEE đến Phase 6A.
 */
@RestController
@RequestMapping("/api/v1/goods-receipts")
@RequiredArgsConstructor
@Slf4j
public class GoodsReceiptController {

    private final GoodsReceiptService goodsReceiptService;

    @PostMapping
    @RequirePermission(PermissionCode.GOODS_RECEIPT_CREATE)
    @Audit(action = "GRN_CREATE", entity = "GoodsReceiptNote")
    public ResponseEntity<ApiResponse<GoodsReceiptResponse>> createFromPurchaseOrder(
            @Valid @RequestBody GoodsReceiptCreateRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/goods-receipts from PO {}, deliveryId={}",
                request.getPurchaseOrderId(), request.getDeliveryId());
        GoodsReceiptNote note = request.getDeliveryId() != null
                ? goodsReceiptService.createFromPurchaseOrder(request.getPurchaseOrderId(), request.getDeliveryId(), username)
                : goodsReceiptService.createFromPurchaseOrder(request.getPurchaseOrderId(), username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(GoodsReceiptResponse.fromEntity(note), "Tạo phiếu nhận hàng thành công"));
    }

    @PutMapping("/{id}/count")
    @RequirePermission(PermissionCode.GOODS_RECEIPT_COUNT)
    @Audit(action = "GRN_COUNT", entity = "GoodsReceiptNote")
    public ResponseEntity<ApiResponse<GoodsReceiptResponse>> count(
            @PathVariable UUID id,
            @Valid @RequestBody GoodsReceiptCountRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        Map<UUID, Integer> countData = request.getItems().stream()
                .collect(Collectors.toMap(GoodsReceiptCountRequest.Item::getInventoryId,
                        GoodsReceiptCountRequest.Item::getActualQuantity));
        GoodsReceiptNote note = goodsReceiptService.count(id, countData, username);
        return ResponseEntity.ok(ApiResponse.ok(GoodsReceiptResponse.fromEntity(note), "Cập nhật kiểm đếm thành công"));
    }

    @PutMapping("/{id}/inspect")
    @RequirePermission(PermissionCode.GOODS_RECEIPT_INSPECT)
    @Audit(action = "GRN_INSPECT", entity = "GoodsReceiptNote")
    public ResponseEntity<ApiResponse<GoodsReceiptResponse>> inspect(
            @PathVariable UUID id,
            @Valid @RequestBody GoodsReceiptInspectRequest request,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        Map<UUID, Map<String, Integer>> inspectionData = request.getItems().stream()
                .collect(Collectors.toMap(GoodsReceiptInspectRequest.Item::getItemId, item -> {
                    Map<String, Integer> m = new java.util.HashMap<>();
                    m.put("good", item.getGood());
                    m.put("damaged", item.getDamaged());
                    m.put("wrongType", item.getWrongType() != null ? item.getWrongType() : 0);
                    m.put("returned", item.getReturned());
                    if (item.getEmptyExchanged() != null) {
                        m.put("emptyExchanged", item.getEmptyExchanged());
                    }
                    if (item.getEmptyOwed() != null) {
                        m.put("emptyOwed", item.getEmptyOwed());
                    }
                    return m;
                }));
        Map<UUID, String> shortageReasons = request.getItems().stream()
                .filter(i -> i.getShortageReason() != null && !i.getShortageReason().isBlank())
                .collect(Collectors.toMap(GoodsReceiptInspectRequest.Item::getItemId,
                        GoodsReceiptInspectRequest.Item::getShortageReason, (a, b) -> a));
        Map<UUID, String> emptyDispositions = request.getItems().stream()
                .filter(i -> i.getEmptyDisposition() != null && !i.getEmptyDisposition().isBlank())
                .collect(Collectors.toMap(GoodsReceiptInspectRequest.Item::getItemId,
                        i -> i.getEmptyDisposition().trim().toUpperCase(), (a, b) -> a));
        Map<UUID, Double> emptyUnitPrices = request.getItems().stream()
                .filter(i -> i.getEmptyUnitPrice() != null)
                .collect(Collectors.toMap(GoodsReceiptInspectRequest.Item::getItemId,
                        GoodsReceiptInspectRequest.Item::getEmptyUnitPrice, (a, b) -> a));
        GoodsReceiptNote note = goodsReceiptService.inspect(
                id, inspectionData, shortageReasons, emptyDispositions, emptyUnitPrices, username);
        return ResponseEntity.ok(ApiResponse.ok(GoodsReceiptResponse.fromEntity(note), "Cập nhật kiểm tra chất lượng thành công"));
    }

    @PostMapping("/{id}/confirm")
    @RequirePermission(PermissionCode.GOODS_RECEIPT_CONFIRM)
    @Audit(action = "GRN_CONFIRM", entity = "GoodsReceiptNote")
    public ResponseEntity<ApiResponse<GoodsReceiptResponse>> confirm(
            @PathVariable UUID id,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        GoodsReceiptNote note = goodsReceiptService.confirm(id, username);
        return ResponseEntity.ok(ApiResponse.ok(GoodsReceiptResponse.fromEntity(note), "Xác nhận phiếu nhận hàng thành công"));
    }

    @PostMapping("/{id}/cancel")
    @RequirePermission(PermissionCode.GOODS_RECEIPT_CREATE)
    @Audit(action = "GRN_CANCEL", entity = "GoodsReceiptNote")
    public ResponseEntity<ApiResponse<GoodsReceiptResponse>> cancel(
            @PathVariable UUID id,
            @RequestBody(required = false) Map<String, String> body,
            Authentication authentication) {
        String username = authentication != null ? authentication.getName() : null;
        String reason = body != null ? body.getOrDefault("reason", "") : "";
        GoodsReceiptNote note = goodsReceiptService.cancel(id, reason, username);
        return ResponseEntity.ok(ApiResponse.ok(GoodsReceiptResponse.fromEntity(note), "Đã hủy phiếu nhận hàng"));
    }

    @GetMapping
    @RequirePermission(PermissionCode.INVENTORY_VIEW)
    public ResponseEntity<ApiResponse<List<GoodsReceiptResponse>>> getAll(
            @RequestParam(required = false) GoodsReceiptStatus status,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false) UUID purchaseOrderId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        List<GoodsReceiptNote> list = goodsReceiptService.getAll(status, supplierId, purchaseOrderId, fromDate, toDate);
        List<GoodsReceiptResponse> response = list.stream().map(GoodsReceiptResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.ok(response, "Lấy danh sách phiếu nhận hàng thành công"));
    }

    @GetMapping("/{id}")
    @RequirePermission(PermissionCode.INVENTORY_VIEW)
    public ResponseEntity<ApiResponse<GoodsReceiptResponse>> getById(@PathVariable UUID id) {
        GoodsReceiptNote note = goodsReceiptService.getById(id);
        return ResponseEntity.ok(ApiResponse.ok(GoodsReceiptResponse.fromEntity(note), "Lấy chi tiết phiếu nhận hàng thành công"));
    }
}
