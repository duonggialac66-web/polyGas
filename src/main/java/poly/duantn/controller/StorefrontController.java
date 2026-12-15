package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.StorefrontSettingService;

import java.util.Map;

/**
 * Nội dung cổng khách hàng (ảnh + chữ hiển thị ở /shop)
 * - GET  /api/v1/public/storefront  → công khai, trả về nội dung mặc định + phần admin đã sửa
 * - PUT  /api/v1/admin/storefront   → chỉ ADMIN, lưu các khóa đã thay đổi
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class StorefrontController {

    private final StorefrontSettingService storefrontSettingService;

    @GetMapping("/public/storefront")
    public ResponseEntity<ApiResponse<Map<String, String>>> getPublicContent() {
        return ResponseEntity.ok(ApiResponse.ok(
                storefrontSettingService.getContent(),
                "Lấy nội dung cổng khách hàng thành công"));
    }

    @PutMapping("/admin/storefront")
    @RequirePermission(PermissionCode.STOREFRONT_SETTING_MANAGE)
    public ResponseEntity<ApiResponse<Map<String, String>>> updateContent(
            @RequestBody Map<String, String> payload
    ) {
        log.info("API PUT /api/v1/admin/storefront - {} khóa", payload == null ? 0 : payload.size());
        return ResponseEntity.ok(ApiResponse.ok(
                storefrontSettingService.updateContent(payload),
                "Đã lưu cấu hình cổng khách hàng"));
    }
}
