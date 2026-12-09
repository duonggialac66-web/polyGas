package poly.duantn.service;

import poly.duantn.dto.SupplierItemRequest;
import poly.duantn.dto.SupplierItemResponse;

import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ quản lý Loại hàng do Nhà cung cấp cung cấp.
 */
public interface SupplierItemService {

    /**
     * Danh sách loại hàng do một NCC cung cấp
     */
    List<SupplierItemResponse> getBySupplier(UUID supplierId);

    /**
     * Thêm mới loại hàng NCC
     */
    SupplierItemResponse create(SupplierItemRequest request);

    /**
     * Cập nhật thông tin loại hàng (giá, lead time, trạng thái...)
     */
    SupplierItemResponse update(UUID id, SupplierItemRequest request);

    /**
     * Xóa loại hàng NCC
     */
    void delete(UUID id);
}
