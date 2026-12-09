package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.SupplierRequest;
import poly.duantn.dto.SupplierResponse;
import poly.duantn.entity.Supplier;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.PurchaseOrderRepository;
import poly.duantn.repository.SupplierCylinderTransactionRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.service.SupplierCylinderService;
import poly.duantn.service.SupplierService;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cài đặt nghiệp vụ quản lý Nhà cung cấp
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class SupplierServiceImpl implements SupplierService {

    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierCylinderTransactionRepository supplierCylinderTransactionRepository;
    private final SupplierCylinderService supplierCylinderService;

    @Override
    @Transactional(readOnly = true)
    public List<SupplierResponse> getAllSuppliers(Boolean activeOnly, String keyword) {
        List<Supplier> suppliers = Boolean.TRUE.equals(activeOnly)
                ? supplierRepository.findByIsActiveTrueOrderByNameAsc()
                : supplierRepository.findAll().stream()
                        .sorted(Comparator.comparing(Supplier::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                        .collect(Collectors.toList());

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim().toLowerCase();
            suppliers = suppliers.stream()
                    .filter(s -> (s.getName() != null && s.getName().toLowerCase().contains(kw))
                            || (s.getPhone() != null && s.getPhone().toLowerCase().contains(kw))
                            || (s.getTaxCode() != null && s.getTaxCode().toLowerCase().contains(kw))
                            || (s.getContactPerson() != null && s.getContactPerson().toLowerCase().contains(kw)))
                    .collect(Collectors.toList());
        }

        return suppliers.stream()
                .map(SupplierResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public SupplierResponse getSupplierById(UUID id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhà cung cấp", "id", id));
        return SupplierResponse.fromEntity(supplier);
    }

    @Override
    @Transactional
    public SupplierResponse createSupplier(SupplierRequest request) {
        String trimmedName = request.getName().trim();
        if (supplierRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new BadRequestException("Nhà cung cấp '" + trimmedName + "' đã tồn tại trong hệ thống");
        }

        Supplier supplier = Supplier.builder()
                .name(trimmedName)
                .phone(trimToNull(request.getPhone()))
                .address(trimToNull(request.getAddress()))
                .taxCode(trimToNull(request.getTaxCode()))
                .contactPerson(trimToNull(request.getContactPerson()))
                .owedEmptyQty(request.getOwedEmptyQty() != null ? request.getOwedEmptyQty() : 0)
                .isActive(request.getIsActive() != null ? request.getIsActive() : true)
                .build();

        Supplier saved = supplierRepository.save(supplier);
        log.info("Đã tạo nhà cung cấp mới: {} ({})", saved.getName(), saved.getId());

        // Nếu khai báo số vỏ đang nợ ban đầu thì ghi luôn một dòng sổ để đối chiếu
        if (saved.getOwedEmptyQty() != null && saved.getOwedEmptyQty() > 0) {
            supplierCylinderService.recordAdjustment(saved, saved.getOwedEmptyQty(), "Số dư vỏ đầu kỳ khi tạo nhà cung cấp");
        }
        return SupplierResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public SupplierResponse updateSupplier(UUID id, SupplierRequest request) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhà cung cấp", "id", id));

        String trimmedName = request.getName().trim();
        supplierRepository.findByNameIgnoreCase(trimmedName).ifPresent(existing -> {
            if (!existing.getId().equals(id)) {
                throw new BadRequestException("Tên nhà cung cấp '" + trimmedName + "' đã được sử dụng");
            }
        });

        supplier.setName(trimmedName);
        supplier.setPhone(trimToNull(request.getPhone()));
        supplier.setAddress(trimToNull(request.getAddress()));
        supplier.setTaxCode(trimToNull(request.getTaxCode()));
        supplier.setContactPerson(trimToNull(request.getContactPerson()));

        // Giữ lại số dư cũ để ghi chênh lệch vào sổ vỏ (tránh sổ và hồ sơ NCC lệch nhau)
        int previousOwedQty = supplier.getOwedEmptyQty() != null ? supplier.getOwedEmptyQty() : 0;

        if (request.getOwedEmptyQty() != null) {
            supplier.setOwedEmptyQty(request.getOwedEmptyQty());
        }
        if (request.getIsActive() != null) {
            supplier.setIsActive(request.getIsActive());
        }

        Supplier updated = supplierRepository.save(supplier);
        log.info("Đã cập nhật nhà cung cấp: {} ({})", updated.getName(), updated.getId());

        int currentOwedQty = updated.getOwedEmptyQty() != null ? updated.getOwedEmptyQty() : 0;
        if (currentOwedQty != previousOwedQty) {
            supplierCylinderService.recordAdjustment(updated, currentOwedQty - previousOwedQty,
                    "Điều chỉnh số dư từ hồ sơ nhà cung cấp");
        }
        return SupplierResponse.fromEntity(updated);
    }

    @Override
    @Transactional
    public void deleteSupplier(UUID id) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhà cung cấp", "id", id));

        // Nếu NCC đã có đơn đặt hàng hoặc đã có lịch sử sổ vỏ thì chuyển sang ngừng hoạt động
        // để bảo toàn khóa ngoại lịch sử (không xoá cứng)
        if (purchaseOrderRepository.existsBySupplierId(id)
                || supplierCylinderTransactionRepository.countBySupplierId(id) > 0) {
            supplier.setIsActive(false);
            supplierRepository.save(supplier);
            log.info("Nhà cung cấp {} đã có đơn đặt hàng/lịch sử sổ vỏ, chuyển sang ngừng hoạt động (isActive=false)", id);
            return;
        }

        supplierRepository.delete(supplier);
        log.info("Đã xóa nhà cung cấp: {} ({})", supplier.getName(), id);
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
