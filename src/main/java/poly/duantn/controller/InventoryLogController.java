package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.InventoryLogFilterRequest;
import poly.duantn.dto.InventoryTransactionResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.InventoryLogService;

import java.util.UUID;

/**
 * Phase 1 - P1-4: API tra cứu nhật ký kho (read-only).
 * GET /api/v1/inventory/transactions?containerType=&from=&to=&type=&page=&size=
 * GET /api/v1/inventory/transactions/{id}
 *
 * Phase 6A sẽ thay @PreAuthorize bằng @RequirePermission(INVENTORY_HISTORY_VIEW).
 */
@RestController
@RequestMapping("/api/v1/inventory/transactions")
@RequiredArgsConstructor
@Slf4j
public class InventoryLogController {

    private final InventoryLogService inventoryLogService;

    @GetMapping
    @RequirePermission(PermissionCode.INVENTORY_HISTORY_VIEW)
    public ResponseEntity<ApiResponse<PageResponse<InventoryTransactionResponse>>> search(
            @ModelAttribute InventoryLogFilterRequest filter) {

        log.info("API GET /api/v1/inventory/transactions - containerType={}, type={}, from={}, to={}, page={}, size={}",
                filter.getContainerType(), filter.getType(), filter.getFrom(), filter.getTo(),
                filter.getPage(), filter.getSize());

        PageResponse<InventoryTransactionResponse> result = inventoryLogService.search(filter);
        return ResponseEntity.ok(ApiResponse.ok(result,
                "Lấy nhật ký kho thành công (" + result.getTotalElements() + " bản ghi)"));
    }

    @GetMapping("/{id}")
    @RequirePermission(PermissionCode.INVENTORY_HISTORY_VIEW)
    public ResponseEntity<ApiResponse<InventoryTransactionResponse>> getById(@PathVariable UUID id) {
        log.info("API GET /api/v1/inventory/transactions/{}", id);
        return ResponseEntity.ok(ApiResponse.ok(inventoryLogService.getById(id),
                "Lấy chi tiết giao dịch kho thành công"));
    }
}
