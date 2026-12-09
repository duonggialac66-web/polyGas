package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.SupplierItemRequest;
import poly.duantn.dto.SupplierItemResponse;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierItem;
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

    @Override
    public List<SupplierItemResponse> getBySupplier(UUID supplierId) {
        return supplierItemRepository.findBySupplierIdAndIsActiveTrue(supplierId).stream()
                .map(SupplierItemResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SupplierItemResponse create(SupplierItemRequest request) {
        Supplier supplier = supplierRepository.findById(request.getSupplierId())
                .orElseThrow(() -> new ResourceNotFoundException("Nhà cung cấp", "id", request.getSupplierId()));

        String gasTypeName = request.getGasTypeName().trim();

        if (supplierItemRepository.existsBySupplierIdAndGasTypeName(request.getSupplierId(), gasTypeName)) {
            throw new IllegalArgumentException(
                    "NCC '" + supplier.getName() + "' đã có loại gas '" + gasTypeName + "'");
        }

        SupplierItem entity = SupplierItem.builder()
                .supplier(supplier)
                .gasTypeName(gasTypeName)
                .unitPrice(request.getUnitPrice() != null ? request.getUnitPrice() : 0.0)
                .leadTimeDays(request.getLeadTimeDays())
                .isPreferred(request.getIsPreferred() != null ? request.getIsPreferred() : false)
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .notes(request.getNotes())
                .build();

        SupplierItem saved = supplierItemRepository.save(entity);
        log.info("Đã tạo loại hàng NCC: supplier={}, gasType={}", supplier.getName(), gasTypeName);
        return SupplierItemResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public SupplierItemResponse update(UUID id, SupplierItemRequest request) {
        SupplierItem entity = supplierItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loại hàng NCC", "id", id));

        if (request.getGasTypeName() != null) {
            String newName = request.getGasTypeName().trim();
            // Kiểm tra trùng trong cùng NCC
            supplierItemRepository.findBySupplierIdAndGasTypeName(entity.getSupplier().getId(), newName)
                    .ifPresent(existing -> {
                        if (!existing.getId().equals(id)) {
                            throw new IllegalArgumentException("NCC đã có loại gas '" + newName + "'");
                        }
                    });
            entity.setGasTypeName(newName);
        }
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
        log.info("Đã cập nhật loại hàng NCC id={}", id);
        return SupplierItemResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        SupplierItem entity = supplierItemRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loại hàng NCC", "id", id));
        supplierItemRepository.delete(entity);
        log.info("Đã xóa loại hàng NCC id={}", id);
    }
}
