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
import poly.duantn.dto.StocktakeActionRequest;
import poly.duantn.dto.StocktakeRequest;
import poly.duantn.dto.StocktakeResponse;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.StocktakeStatus;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.StocktakeService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST Controller quản lý Phiếu Kiểm Kê Kho Định Kỳ (/api/v1/stocktakes)
 */
@RestController
@RequestMapping("/api/v1/stocktakes")
@RequiredArgsConstructor
@Slf4j
public class StocktakeController {

    private final StocktakeService stocktakeService;

    /**
     * Lấy danh sách phiếu kiểm kê kho (lọc theo status, khoảng ngày, từ khóa)
     * GET /api/v1/stocktakes
     */
    @GetMapping
    @RequirePermission(PermissionCode.INVENTORY_VIEW)
    public ResponseEntity<ApiResponse<List<StocktakeResponse>>> getAllStocktakes(
            @RequestParam(required = false) StocktakeStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/stocktakes - status={}, fromDate={}, toDate={}", status, fromDate, toDate);
        List<StocktakeResponse> list = stocktakeService.getAllStocktakes(status, fromDate, toDate, keyword);
        return ResponseEntity.ok(ApiResponse.ok(list, "Lấy danh sách phiếu kiểm kê thành công"));
    }

    /**
     * Xem chi tiết phiếu kiểm kê kèm bảng đối chiếu tồn hệ thống vs thực tế
     * GET /api/v1/stocktakes/{id}
     */
    @GetMapping("/{id}")
    @RequirePermission(PermissionCode.INVENTORY_VIEW)
    public ResponseEntity<ApiResponse<StocktakeResponse>> getStocktakeById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                stocktakeService.getStocktakeById(id),
                "Lấy chi tiết phiếu kiểm kê thành công"
        ));
    }

    /**
     * Tạo mới phiếu kiểm kê kho
     * POST /api/v1/stocktakes
     */
    @PostMapping
    @RequirePermission(PermissionCode.STOCKTAKE_CREATE)
    @Audit(action = "STOCKTAKE_CREATE", entity = "Stocktake")
    public ResponseEntity<ApiResponse<StocktakeResponse>> createStocktake(
            @Valid @RequestBody StocktakeRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/stocktakes - user={}", username);
        StocktakeResponse created = stocktakeService.createStocktake(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(created, "Tạo phiếu kiểm kê thành công"));
    }

    /**
     * Cập nhật phiếu kiểm kê kho (chỉ áp dụng khi chưa ở trạng thái kết thúc)
     * PUT /api/v1/stocktakes/{id}
     */
    @PutMapping("/{id}")
    @RequirePermission(PermissionCode.STOCKTAKE_COUNT)
    @Audit(action = "STOCKTAKE_COUNT", entity = "Stocktake")
    public ResponseEntity<ApiResponse<StocktakeResponse>> updateStocktake(
            @PathVariable UUID id,
            @Valid @RequestBody StocktakeRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        log.info("API PUT /api/v1/stocktakes/{} - user={}", id, username);
        StocktakeResponse updated = stocktakeService.updateStocktake(id, request, username);
        return ResponseEntity.ok(ApiResponse.ok(updated, "Cập nhật phiếu kiểm kê thành công"));
    }

    /**
     * Hoàn thành phiếu kiểm kê và cập nhật số lượng tồn thực tế vào kho
     * PATCH /api/v1/stocktakes/{id}/complete
     */
    @PatchMapping("/{id}/complete")
    @RequirePermission(PermissionCode.INVENTORY_ADJUST_APPROVE)
    @Audit(action = "STOCKTAKE_COMPLETE", entity = "Stocktake")
    public ResponseEntity<ApiResponse<StocktakeResponse>> completeStocktake(
            @PathVariable UUID id,
            @Valid @RequestBody(required = false) StocktakeActionRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        String reason = request != null ? request.getReason() : null;
        StocktakeResponse completed = stocktakeService.completeStocktake(id, reason, username);
        return ResponseEntity.ok(ApiResponse.ok(completed, "Hoàn thành phiếu kiểm kê và cân bằng kho thành công"));
    }

    /**
     * Hủy phiếu kiểm kê (bắt buộc nhập lý do để ghi nhật ký)
     * PATCH /api/v1/stocktakes/{id}/cancel
     */
    @PatchMapping("/{id}/cancel")
    @RequirePermission(PermissionCode.STOCKTAKE_CREATE)
    @Audit(action = "STOCKTAKE_CANCEL", entity = "Stocktake")
    public ResponseEntity<ApiResponse<StocktakeResponse>> cancelStocktake(
            @PathVariable UUID id,
            @Valid @RequestBody StocktakeActionRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        StocktakeResponse cancelled = stocktakeService.cancelStocktake(id, request.getReason(), username);
        return ResponseEntity.ok(ApiResponse.ok(cancelled, "Hủy phiếu kiểm kê thành công"));
    }

    /**
     * Xóa phiếu kiểm kê (chỉ áp dụng khi chưa hoàn thành)
     * DELETE /api/v1/stocktakes/{id}
     */
    @DeleteMapping("/{id}")
    @RequirePermission(PermissionCode.STOCKTAKE_CREATE)
    public ResponseEntity<ApiResponse<Void>> deleteStocktake(
            @PathVariable UUID id,
            @RequestParam(required = false) String reason,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        stocktakeService.deleteStocktake(id, reason, username);
        return ResponseEntity.ok(ApiResponse.<Void>ok(null, "Xóa phiếu kiểm kê thành công"));
    }
}
