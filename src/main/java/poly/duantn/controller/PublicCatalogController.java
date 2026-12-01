package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CustomerRegisterRequest;
import poly.duantn.dto.CustomerRegisterResponse;
import poly.duantn.dto.PublicCatalogItemResponse;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerPriceEntity;
import poly.duantn.entity.Inventory;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerPriceRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.service.CustomerRegistrationService;

import java.util.*;
import java.util.stream.Collectors;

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

    private final InventoryRepository inventoryRepository;
    private final CustomerRepository customerRepository;
    private final CustomerPriceRepository customerPriceRepository;
    private final CustomerRegistrationService customerRegistrationService;

    /**
     * Lấy danh sách sản phẩm bình gas công khai (Public Catalog)
     * Nếu khách hàng đã đăng nhập bằng JWT, tự động kèm giá riêng (customerPrice) nếu có.
     * GET /api/v1/public/catalog?keyword=...
     */
    @GetMapping("/catalog")
    public ResponseEntity<ApiResponse<List<PublicCatalogItemResponse>>> getPublicCatalog(
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/public/catalog - keyword={}", keyword);

        Map<UUID, Double> customPriceMap = resolveAuthenticatedCustomerPrices();
        List<Inventory> inventories = inventoryRepository.findAll();

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim().toLowerCase();
            inventories = inventories.stream()
                    .filter(inv -> (inv.getContainerType() != null && inv.getContainerType().toLowerCase().contains(kw))
                            || (inv.getDescription() != null && inv.getDescription().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
        }

        List<PublicCatalogItemResponse> catalog = inventories.stream()
                .map(inv -> PublicCatalogItemResponse.fromEntity(inv, customPriceMap.get(inv.getId())))
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(catalog, "Lấy danh mục sản phẩm bình gas thành công"));
    }

    /**
     * Xem chi tiết một sản phẩm trên Public Catalog
     * GET /api/v1/public/catalog/{id}
     */
    @GetMapping("/catalog/{id}")
    public ResponseEntity<ApiResponse<PublicCatalogItemResponse>> getCatalogItem(@PathVariable UUID id) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sản phẩm bình gas", "id", id));

        Map<UUID, Double> customPriceMap = resolveAuthenticatedCustomerPrices();
        PublicCatalogItemResponse item = PublicCatalogItemResponse.fromEntity(inventory, customPriceMap.get(inventory.getId()));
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
                .body(ApiResponse.ok(response, "Đăng ký tài khoản khách hàng thành công"));
    }

    private Map<UUID, Double> resolveAuthenticatedCustomerPrices() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return Collections.emptyMap();
        }
        String username = auth.getName();
        Optional<Customer> customerOpt = customerRepository.findByUserUsername(username);
        if (customerOpt.isEmpty()) {
            return Collections.emptyMap();
        }
        return customerPriceRepository.findByCustomerId(customerOpt.get().getId()).stream()
                .collect(Collectors.toMap(
                        cp -> cp.getInventory().getId(),
                        CustomerPriceEntity::getCurrentPrice,
                        (a, b) -> a
                ));
    }
}
