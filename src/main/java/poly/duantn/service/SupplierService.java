package poly.duantn.service;

import poly.duantn.dto.SupplierRequest;
import poly.duantn.dto.SupplierResponse;

import java.util.List;
import java.util.UUID;

/**
 * Service quản lý Nhà cung cấp (Suppliers)
 */
public interface SupplierService {

    List<SupplierResponse> getAllSuppliers(Boolean activeOnly, String keyword);

    SupplierResponse getSupplierById(UUID id);

    SupplierResponse createSupplier(SupplierRequest request);

    SupplierResponse updateSupplier(UUID id, SupplierRequest request);

    void deleteSupplier(UUID id);
}
