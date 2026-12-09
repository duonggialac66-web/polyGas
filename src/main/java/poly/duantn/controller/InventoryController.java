package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.InventoryRequest;
import poly.duantn.dto.InventoryResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerOrderItemRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.PurchaseOrderItemRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.DocumentChangeLogService;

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
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class InventoryController {

    private static final String DOC_TYPE_INVENTORY = "INVENTORY";

    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final DocumentChangeLogService documentChangeLogService;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final CustomerOrderItemRepository customerOrderItemRepository;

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

        // Tồn kho chỉ tạo cấu hình, số lượng bình = 0 (nhập qua đơn NCC mới có hàng)
        Inventory inventory = Inventory.builder()
                .containerType(containerType)
                .fullQuantity(0)
                .emptyQuantity(0)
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

        // Chỉ cho phép sửa cấu hình (tên, mô tả, ngưỡng, giá, ảnh) — KHÔNG cho sửa trực tiếp số tồn
        inventory.setContainerType(newType);
        if (request.getWarningThreshold() != null) inventory.setWarningThreshold(request.getWarningThreshold());
        if (request.getDefaultMinPrice() != null) inventory.setDefaultMinPrice(request.getDefaultMinPrice());
        if (request.getDescription() != null) inventory.setDescription(request.getDescription());
        if (request.getImageUrl() != null) inventory.setImageUrl(request.getImageUrl());

        Inventory updated = inventoryRepository.save(inventory);
        log.info("Đã cập nhật cấu hình loại bình: {}", updated.getContainerType());

        recordInventoryChange(authentication, updated, "UPDATE",
                "Cập nhật thông tin/cấu hình loại bình " + updated.getContainerType(), before);
        return ResponseEntity.ok(ApiResponse.ok(InventoryResponse.fromEntity(updated), "Cập nhật kho thành công"));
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

        // Kiểm tra ràng buộc khóa ngoại: nếu đã có đơn hàng thì không cho xóa cứng
        boolean hasPurchaseOrder = purchaseOrderItemRepository.existsByInventoryId(id);
        boolean hasCustomerOrder = customerOrderItemRepository.existsByInventoryId(id);

        if (hasPurchaseOrder || hasCustomerOrder) {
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
