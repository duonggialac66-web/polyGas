package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.SupplierItemRequest;
import poly.duantn.dto.SupplierItemResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierItem;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.SupplierItemRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.service.SupplierItemService;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SupplierItemServiceImpl implements SupplierItemService {

    private final SupplierItemRepository supplierItemRepository;
    private final SupplierRepository supplierRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    public List<SupplierItemResponse> getBySupplier(UUID supplierId) {
        return supplierItemRepository.findBySupplierIdAndIsActiveTrue(supplierId).stream()
                .map(SupplierItemResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<SupplierItemResponse> getByInventory(UUID inventoryId) {
        return supplierItemRepository.findByInventoryIdAndIsActiveTrue(inventoryId).stream()
                .map(SupplierItemResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SupplierItemResponse create(SupplierItemRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Nhà cung cấp", "id", request.getSupplierId()));
        Inventory inventory = inventoryRepository.findById(request.getInventoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Mặt hàng tồn kho", "id", request.getInventoryId()));

        if (supplierItemRepository.existsBySupplierIdAndInventoryId(request.getSupplierId(), request.getInventoryId())) {
            throw new IllegalArgumentException(
                    "Ánh xạ NCC '" + supplier.getName() + "' với mặt hàng '" + inventory.getContainerType() + "' đã tồn tại");
        }

        SupplierItem entity = SupplierItem.builder()
                .supplier(supplier)
                .inventory(inventory)
                .unitPrice(request.getUnitPrice() != null ? request.getUnitPrice() : 0.0)
                .leadTimeDays(request.getLeadTimeDays())
                .isPreferred(request.getIsPreferred() != null ? request.getIsPreferred() : false)
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .notes(request.getNotes())
                .build();

        SupplierItem saved = supplierItemRepository.save(entity);
        log.info("Đã tạo ánh xạ NCC-Mặt hàng: supplier={}, inventory={}", supplier.getName(), inventory.getContainerType());
        return SupplierItemResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public SupplierItemResponse update(UUID id, SupplierItemRequest request) {
        SupplierItem entity = supplierItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ánh xạ NCC-Mặt hàng", "id", id));

        if (request.getUnitPrice() != null) {
            entity.setUnitPrice(request.getUnitPrice());
        }
        if (request.getLeadTimeDays() != null) {
            entity.setLeadTimeDays(request.getLeadTimeDays());
        }
        if (request.getIsPreferred() != null) {
            entity.setIsPreferred(request.getIsPreferred());
        }
        if (request.getIsActive() != null) {
            entity.setIsActive(request.getIsActive());
        }
        if (request.getNotes() != null) {
            entity.setNotes(request.getNotes());
        }

        SupplierItem saved = supplierItemRepository.save(entity);
        log.info("Đã cập nhật ánh xạ NCC-Mặt hàng id={}", id);
        return SupplierItemResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        SupplierItem entity = supplierItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Ánh xạ NCC-Mặt hàng", "id", id));
        supplierItemRepository.delete(entity);
        log.info("Đã xóa ánh xạ NCC-Mặt hàng id={}", id);
    }

    @Override
    @Transactional
    public void ensureMapping(UUID supplierId, UUID inventoryId, Double unitPrice) {
        if (!supplierItemRepository.existsBySupplierIdAndInventoryId(supplierId, inventoryId)) {
            Supplier supplier = supplierRepository.findById(supplierId).orElse(null);
            Inventory inventory = inventoryRepository.findById(inventoryId).orElse(null);
            if (supplier != null && inventory != null) {
                SupplierItem newItem = SupplierItem.builder()
                        .supplier(supplier)
                        .inventory(inventory)
                        .unitPrice(unitPrice != null ? unitPrice : 0.0)
                        .isPreferred(false)
                        .isActive(true)
                        .build();
                supplierItemRepository.save(newItem);
                log.info("Tự động tạo ánh xạ NCC-Mặt hàng: supplier={}, inventory={}",
                        supplier.getName(), inventory.getContainerType());
            }
        }
    }
}
