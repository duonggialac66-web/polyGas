package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CustomerRegisterRequest;
import poly.duantn.dto.CustomerRegisterResponse;
import poly.duantn.dto.PublicCatalogItemResponse;
import poly.duantn.security.AuthCookieService;
import poly.duantn.service.CustomerRegistrationService;
import poly.duantn.service.PublicCatalogService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller công khai cho Khách hàng (/api/v1/public)
 * - Xem danh mục sản phẩm bình gas (Public Catalog)
 * - Đăng ký tài khoản Khách hàng mới
 */
@RestController
@RequestMapping("/api/v1/public")
@RequiredArgsConstructor
@Slf4j
public class PublicCatalogController {

    private final PublicCatalogService publicCatalogService;
    private final CustomerRegistrationService customerRegistrationService;
    private final AuthCookieService authCookieService;

    /**
     * Lấy danh sách sản phẩm bình gas công khai (Public Catalog)
     * GET /api/v1/public/catalog?keyword=...
     */
    @GetMapping("/catalog")
    public ResponseEntity<ApiResponse<List<PublicCatalogItemResponse>>> getPublicCatalog(
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/public/catalog - keyword={}", keyword);
        String username = resolveAuthenticatedUsername();
        List<PublicCatalogItemResponse> catalog = publicCatalogService.getPublicCatalog(keyword, username);
        return ResponseEntity.ok(ApiResponse.ok(catalog, "Lấy danh mục sản phẩm bình gas thành công"));
    }

    /**
     * Xem chi tiết một sản phẩm trên Public Catalog
     * GET /api/v1/public/catalog/{id}
     */
    @GetMapping("/catalog/{id}")
    public ResponseEntity<ApiResponse<PublicCatalogItemResponse>> getCatalogItem(@PathVariable UUID id) {
        String username = resolveAuthenticatedUsername();
        PublicCatalogItemResponse item = publicCatalogService.getCatalogItem(id, username);
        return ResponseEntity.ok(ApiResponse.ok(item, "Lấy chi tiết sản phẩm thành công"));
    }

    /**
     * Đăng ký tài khoản Khách hàng trực tuyến
     * POST /api/v1/public/customers/register
     */
    @PostMapping("/customers/register")
    public ResponseEntity<ApiResponse<CustomerRegisterResponse>> registerCustomer(
            @Valid @RequestBody CustomerRegisterRequest request
    ) {
        log.info("API POST /api/v1/public/customers/register - username={}", request.getUsername());
        CustomerRegisterResponse response = customerRegistrationService.registerCustomer(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, authCookieService.buildLoginCookie(response.getToken()).toString())
                .body(ApiResponse.ok(response, "Đăng ký tài khoản khách hàng thành công"));
    }

    private String resolveAuthenticatedUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        return auth.getName();
    }
}
