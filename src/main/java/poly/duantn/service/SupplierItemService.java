package poly.duantn.service;

import poly.duantn.dto.SupplierItemRequest;
import poly.duantn.dto.SupplierItemResponse;

import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ quản lý ánh xạ Nhà cung cấp <-> Mặt hàng.
 */
public interface SupplierItemService {

    /**
     * Danh sách mặt hàng do một NCC cung cấp
     */
    List<SupplierItemResponse> getBySupplier(UUID supplierId);

    /**
     * Danh sách NCC cung cấp một loại bình
     */
    List<SupplierItemResponse> getByInventory(UUID inventoryId);

    /**
     * Thêm mới ánh xạ NCC - Mặt hàng
     */
    SupplierItemResponse create(SupplierItemRequest request);

    /**
     * Cập nhật thông tin ánh xạ (giá, lead time, trạng thái...)
     */
    SupplierItemResponse update(UUID id, SupplierItemRequest request);

    /**
     * Xóa ánh xạ NCC - Mặt hàng
     */
    void delete(UUID id);

    /**
     * Đảm bảo ánh xạ NCC - Mặt hàng tồn tại (tự động tạo nếu chưa có).
     * Gọi khi tạo PurchaseOrderItem mới để duy trì mapping implicit.
     */
    void ensureMapping(UUID supplierId, UUID inventoryId, Double unitPrice);
}
