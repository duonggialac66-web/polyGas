package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.InventoryRequest;
import poly.duantn.dto.InventoryResponse;
import poly.duantn.dto.InventoryStockRequest;
import poly.duantn.dto.SupplierItemResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.enums.StockQuantityType;
import poly.duantn.entity.enums.StockTransactionType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerOrderItemRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.PurchaseOrderItemRepository;
import poly.duantn.repository.StockTransactionRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.DocumentChangeLogService;
import poly.duantn.service.StockTransactionService;
import poly.duantn.service.SupplierItemService;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * RESTful Controller quản lý tồn kho bình gas, vỏ rỗng và cấu hình giá tham khảo
 * Resource path: /api/v1/inventories
 */
@RestController
@RequestMapping("/api/v1/inventories")
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class InventoryController {

    private static final String DOC_TYPE_INVENTORY = "INVENTORY";

    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final DocumentChangeLogService documentChangeLogService;
    private final StockTransactionService stockTransactionService;
    private final StockTransactionRepository stockTransactionRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final CustomerOrderItemRepository customerOrderItemRepository;
    private final SupplierItemService supplierItemService;

    /**
     * Lấy toàn bộ danh sách tồn kho bình gas kèm trạng thái cảnh báo thiếu hàng
     * GET /api/v1/inventories
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<InventoryResponse>>> getAllInventories(
            @RequestParam(required = false, defaultValue = "false") boolean lowStockOnly
    ) {
        log.info("Lấy danh sách tồn kho gas toàn hệ thống (lowStockOnly={})", lowStockOnly);
        List<Inventory> inventories = lowStockOnly
                ? inventoryRepository.findLowStockInventories()
                : inventoryRepository.findAll();

        List<InventoryResponse> responses = inventories.stream()
                .map(InventoryResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(responses, "Lấy danh sách tồn kho thành công"));
    }

    @GetMapping("/low-stock")
    public ResponseEntity<ApiResponse<List<InventoryResponse>>> getLowStockInventories() {
        List<InventoryResponse> responses = inventoryRepository.findLowStockInventories().stream()
                .map(InventoryResponse::fromEntity)
                .collect(Collectors.toList());
        return ResponseEntity.ok(ApiResponse.ok(responses, "Lấy danh sách bình sắp hết hàng thành công"));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<InventoryResponse>> getInventoryById(@PathVariable UUID id) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tồn kho bình gas", "id", id));
        return ResponseEntity.ok(ApiResponse.ok(InventoryResponse.fromEntity(inventory), "Thành công"));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<ApiResponse<InventoryResponse>> createInventory(
            @Valid @RequestBody InventoryRequest request
    ) {
        String containerType = request.getContainerType().trim();
        if (inventoryRepository.existsByContainerType(containerType)) {
            throw new BadRequestException("Loại bình '" + containerType + "' đã tồn tại trong kho");
        }

        Inventory inventory = Inventory.builder()
                .containerType(containerType)
                .fullQuantity(request.getFullQuantity() != null ? request.getFullQuantity() : 0)
                .emptyQuantity(request.getEmptyQuantity() != null ? request.getEmptyQuantity() : 0)
                .warningThreshold(request.getWarningThreshold() != null ? request.getWarningThreshold() : 10)
                .defaultMinPrice(request.getDefaultMinPrice() != null ? request.getDefaultMinPrice() : 0.0)
                .description(request.getDescription())
                .imageUrl(request.getImageUrl())
                .build();

        Inventory saved = inventoryRepository.save(inventory);
        log.info("Đã tạo mới loại bình gas trong kho: {}", saved.getContainerType());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(InventoryResponse.fromEntity(saved), "Thêm loại bình gas mới thành công"));
    }

    @PutMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<InventoryResponse>> updateInventory(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryRequest request,
            Authentication authentication
    ) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tồn kho bình gas", "id", id));

        String newType = request.getContainerType().trim();
        if (!newType.equalsIgnoreCase(inventory.getContainerType())
                && inventoryRepository.existsByContainerType(newType)) {
            throw new BadRequestException("Loại bình '" + newType + "' đã tồn tại trong kho");
        }

        Map<String, Object> before = inventorySnapshot(inventory);
        int fullBefore = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
        int emptyBefore = inventory.getEmptyQuantity() != null ? inventory.getEmptyQuantity() : 0;

        inventory.setContainerType(newType);
        if (request.getFullQuantity() != null) inventory.setFullQuantity(request.getFullQuantity());
        if (request.getEmptyQuantity() != null) inventory.setEmptyQuantity(request.getEmptyQuantity());
        if (request.getWarningThreshold() != null) inventory.setWarningThreshold(request.getWarningThreshold());
        if (request.getDefaultMinPrice() != null) inventory.setDefaultMinPrice(request.getDefaultMinPrice());
        if (request.getDescription() != null) inventory.setDescription(request.getDescription());
        if (request.getImageUrl() != null) inventory.setImageUrl(request.getImageUrl());

        Inventory updated = inventoryRepository.save(inventory);
        log.info("Đã cập nhật tồn kho / cấu hình loại bình: {}", updated.getContainerType());

        // Nếu sửa trực tiếp số tồn trên form cấu hình thì vẫn phải ghi nhật ký kho
        if (updated.getFullQuantity() != fullBefore) {
            stockTransactionService.recordChange(updated, StockTransactionType.ADJUST, StockQuantityType.FULL,
                    fullBefore, updated.getFullQuantity(), null, "Sửa tồn bình đầy từ màn Kho");
        }
        if (updated.getEmptyQuantity() != emptyBefore) {
            stockTransactionService.recordChange(updated, StockTransactionType.ADJUST, StockQuantityType.EMPTY,
                    emptyBefore, updated.getEmptyQuantity(), null, "Sửa tồn vỏ rỗng từ màn Kho");
        }

        recordInventoryChange(authentication, updated, "UPDATE",
                "Cập nhật thông tin/cấu hình loại bình " + updated.getContainerType(), before);
        return ResponseEntity.ok(ApiResponse.ok(InventoryResponse.fromEntity(updated), "Cập nhật kho thành công"));
    }

    /**
     * Lấy danh sách Nhà cung cấp cung cấp loại bình này
     * GET /api/v1/inventories/{id}/suppliers
     */
    @GetMapping("/{id}/suppliers")
    public ResponseEntity<ApiResponse<List<SupplierItemResponse>>> getSuppliersForInventory(@PathVariable UUID id) {
        inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tồn kho bình gas", "id", id));
        List<SupplierItemResponse> items = supplierItemService.getByInventory(id);
        return ResponseEntity.ok(ApiResponse.ok(items, "Lấy danh sách NCC cho mặt hàng thành công"));
    }

    /**
     * Cập nhật điều chỉnh tồn kho (Nhập/Xuất bình đầy & vỏ rỗng)
     * PUT /api/v1/inventories/{id}/stock
     */
    @PutMapping("/{id}/stock")
    @Transactional
    public ResponseEntity<ApiResponse<InventoryResponse>> updateStock(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryStockRequest request,
            Authentication authentication
    ) {
        log.info("Điều chỉnh tồn kho ID: {}, SL: {}, Loại: {}", id, request.getQuantity(), request.getType());

        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tồn kho bình gas", "id", id));

        int qty = request.getQuantity();
        String type = request.getType().toUpperCase().trim();
        Map<String, Object> before = inventorySnapshot(inventory);
        int fullBefore = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
        int emptyBefore = inventory.getEmptyQuantity() != null ? inventory.getEmptyQuantity() : 0;

        switch (type) {
            case "IMPORT_FULL":
                inventory.setFullQuantity(inventory.getFullQuantity() + qty);
                break;

            case "EXPORT_FULL":
                if (inventory.getFullQuantity() < qty) {
                    throw new BadRequestException("Số lượng bình đầy trong kho (" + inventory.getFullQuantity() + ") không đủ để xuất!");
                }
                inventory.setFullQuantity(inventory.getFullQuantity() - qty);
                break;

            case "IMPORT_EMPTY":
                inventory.setEmptyQuantity(inventory.getEmptyQuantity() + qty);
                break;

            case "EXPORT_EMPTY":
                if (inventory.getEmptyQuantity() < qty) {
                    throw new BadRequestException("Số lượng vỏ rỗng trong kho (" + inventory.getEmptyQuantity() + ") không đủ để xuất!");
                }
                inventory.setEmptyQuantity(inventory.getEmptyQuantity() - qty);
                break;

            default:
                throw new BadRequestException("Loại thao tác kho không hợp lệ: " + type + ". Cho phép: IMPORT_FULL, EXPORT_FULL, IMPORT_EMPTY, EXPORT_EMPTY");
        }

        inventory.setUpdatedAt(LocalDateTime.now());
        Inventory saved = inventoryRepository.save(inventory);

        if (saved.getFullQuantity() != fullBefore) {
            stockTransactionService.recordChange(saved, StockTransactionType.ADJUST, StockQuantityType.FULL,
                    fullBefore, saved.getFullQuantity(), null, "Điều chỉnh kho " + type + " " + saved.getContainerType());
        }
        if (saved.getEmptyQuantity() != emptyBefore) {
            stockTransactionService.recordChange(saved, StockTransactionType.ADJUST, StockQuantityType.EMPTY,
                    emptyBefore, saved.getEmptyQuantity(), null, "Điều chỉnh kho " + type + " " + saved.getContainerType());
        }

        recordInventoryChange(authentication, saved, "ADJUST",
                "Điều chỉnh kho " + type + " " + qty + " bình " + saved.getContainerType(), before);
        return ResponseEntity.ok(ApiResponse.ok(InventoryResponse.fromEntity(saved), "Cập nhật tồn kho thành công"));
    }

    /**
     * Nhập kho linh hoạt (Tự động thêm loại bình mới nếu chưa có trong danh mục)
     * POST /api/v1/inventories/import-flexible
     */
    @PostMapping("/import-flexible")
    @Transactional
    public ResponseEntity<ApiResponse<InventoryResponse>> importFlexible(
            @RequestBody Map<String, Object> body,
            Authentication authentication
    ) {
        String containerType = (String) body.get("containerType");
        if (containerType == null || containerType.trim().isEmpty()) {
            throw new BadRequestException("Tên loại bình gas không được để trống");
        }
        containerType = containerType.trim();
        int qty = body.get("quantity") != null ? Integer.parseInt(body.get("quantity").toString()) : 0;
        String type = body.get("type") != null ? body.get("type").toString().toUpperCase() : "IMPORT_FULL";
        int threshold = body.get("warningThreshold") != null ? Integer.parseInt(body.get("warningThreshold").toString()) : 10;

        String finalContainerType = containerType;
        Inventory inventory = inventoryRepository.findByContainerType(containerType)
                .orElseGet(() -> inventoryRepository.save(Inventory.builder()
                        .containerType(finalContainerType)
                        .fullQuantity(0)
                        .emptyQuantity(0)
                        .warningThreshold(threshold)
                        .build()));
        Map<String, Object> before = inventorySnapshot(inventory);

        Map<String, Object> before = inventorySnapshot(inventory);
        int fullBefore = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
        int emptyBefore = inventory.getEmptyQuantity() != null ? inventory.getEmptyQuantity() : 0;

        if ("IMPORT_EMPTY".equalsIgnoreCase(type)) {
            inventory.setEmptyQuantity(emptyBefore + qty);
        } else {
            inventory.setFullQuantity(fullBefore + qty);
        }
        if (threshold > 0) {
            inventory.setWarningThreshold(threshold);
        }
        inventory.setUpdatedAt(LocalDateTime.now());
        Inventory saved = inventoryRepository.save(inventory);

        if (saved.getFullQuantity() != fullBefore) {
            stockTransactionService.recordChange(saved, StockTransactionType.ADJUST, StockQuantityType.FULL,
                    fullBefore, saved.getFullQuantity(), null, "Nhập kho linh hoạt " + saved.getContainerType());
        }
        if (saved.getEmptyQuantity() != emptyBefore) {
            stockTransactionService.recordChange(saved, StockTransactionType.ADJUST, StockQuantityType.EMPTY,
                    emptyBefore, saved.getEmptyQuantity(), null, "Nhập kho linh hoạt " + saved.getContainerType());
        }

        recordInventoryChange(authentication, saved, "ADJUST",
                "Nhập kho linh hoạt " + type + " " + qty + " bình " + saved.getContainerType(), before);
        return ResponseEntity.ok(ApiResponse.ok(InventoryResponse.fromEntity(saved), "Nhập kho linh hoạt thành công"));
    }

    /**
     * Xóa loại bình gas khỏi danh mục
     * DELETE /api/v1/inventories/{id}
     * Nếu loại bình đã phát sinh giao dịch (nhập/xuất kho, đơn hàng, đơn NCC) thì từ chối xóa.
     */
    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<ApiResponse<Void>> deleteInventory(@PathVariable UUID id) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Tồn kho bình gas", "id", id));

        // Kiểm tra ràng buộc khóa ngoại: nếu đã có giao dịch thì không cho xóa cứng
        boolean hasStockTx = stockTransactionRepository.existsByInventoryId(id);
        boolean hasPurchaseOrder = purchaseOrderItemRepository.existsByInventoryId(id);
        boolean hasCustomerOrder = customerOrderItemRepository.existsByInventoryId(id);

        if (hasStockTx || hasPurchaseOrder || hasCustomerOrder) {
            throw new BadRequestException(
                    "Không thể xóa loại bình '" + inventory.getContainerType() +
                    "' vì đã có lịch sử giao dịch (nhập/xuất kho, đơn đặt hàng hoặc đơn khách hàng). " +
                    "Hãy ngừng sử dụng thay vì xóa."
            );
        }

        String typeName = inventory.getContainerType();
        inventoryRepository.delete(inventory);
        log.info("Đã xóa loại bình gas: {} ({})", typeName, id);
        return ResponseEntity.ok(ApiResponse.ok(null, "Đã xóa loại bình '" + typeName + "' thành công"));
    }

    /** Ảnh chụp nhanh các trường tồn kho để ghi nhật ký thay đổi (old/new) */
    private Map<String, Object> inventorySnapshot(Inventory inventory) {
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("containerType", inventory.getContainerType());
        snapshot.put("fullQuantity", inventory.getFullQuantity());
        snapshot.put("emptyQuantity", inventory.getEmptyQuantity());
        snapshot.put("warningThreshold", inventory.getWarningThreshold());
        snapshot.put("defaultMinPrice", inventory.getDefaultMinPrice());
        return snapshot;
    }

    /**
     * Ghi nhật ký thay đổi kho (best-effort): lỗi ghi log không được làm hỏng nghiệp vụ chính.
     */
    private void recordInventoryChange(Authentication authentication, Inventory inventory,
                                       String actionType, String reason, Map<String, Object> before) {
        if (authentication == null || authentication.getName() == null) {
            return;
        }
        try {
            userRepository.findByUsername(authentication.getName()).ifPresent(actor ->
                    documentChangeLogService.logChange(
                            actor,
                            DOC_TYPE_INVENTORY,
                            inventory.getId(),
                            inventory.getContainerType(),
                            actionType,
                            reason,
                            before,
                            inventorySnapshot(inventory)));
        } catch (Exception ex) {
            log.warn("Không ghi được nhật ký thay đổi kho: {}", ex.getMessage());
        }
    }
}
