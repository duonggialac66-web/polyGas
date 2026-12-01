package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.InventoryRequest;
import poly.duantn.dto.InventoryResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryRepository;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * REST Controller cơ bản quản lý danh mục loại bình gas & tồn kho
 * URL: /api/v1/inventories
 */
@RestController
@RequestMapping("/api/v1/inventories")
@RequiredArgsConstructor
@Slf4j
public class InventoryController {

    private final InventoryRepository inventoryRepository;

    @GetMapping
    public ResponseEntity<ApiResponse<List<InventoryResponse>>> getAllInventories(
            @RequestParam(required = false, defaultValue = "false") boolean lowStockOnly
    ) {
        List<Inventory> items = lowStockOnly
                ? inventoryRepository.findLowStockInventories()
                : inventoryRepository.findAll();

        List<InventoryResponse> responses = items.stream()
                .map(InventoryResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(responses, "Lấy danh sách kho gas thành công"));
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
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", "id", id));
        return ResponseEntity.ok(ApiResponse.ok(InventoryResponse.fromEntity(inventory), "Thành công"));
    }

    @PostMapping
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
    public ResponseEntity<ApiResponse<InventoryResponse>> updateInventory(
            @PathVariable UUID id,
            @Valid @RequestBody InventoryRequest request
    ) {
        Inventory inventory = inventoryRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Inventory", "id", id));

        String newType = request.getContainerType().trim();
        if (!newType.equalsIgnoreCase(inventory.getContainerType())
                && inventoryRepository.existsByContainerType(newType)) {
            throw new BadRequestException("Loại bình '" + newType + "' đã tồn tại trong kho");
        }

        inventory.setContainerType(newType);
        if (request.getFullQuantity() != null) inventory.setFullQuantity(request.getFullQuantity());
        if (request.getEmptyQuantity() != null) inventory.setEmptyQuantity(request.getEmptyQuantity());
        if (request.getWarningThreshold() != null) inventory.setWarningThreshold(request.getWarningThreshold());
        if (request.getDefaultMinPrice() != null) inventory.setDefaultMinPrice(request.getDefaultMinPrice());
        if (request.getDescription() != null) inventory.setDescription(request.getDescription());
        if (request.getImageUrl() != null) inventory.setImageUrl(request.getImageUrl());

        Inventory updated = inventoryRepository.save(inventory);
        log.info("Đã cập nhật tồn kho / cấu hình loại bình: {}", updated.getContainerType());
        return ResponseEntity.ok(ApiResponse.ok(InventoryResponse.fromEntity(updated), "Cập nhật kho thành công"));
    }
}
