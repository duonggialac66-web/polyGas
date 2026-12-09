package poly.duantn.service;

import poly.duantn.dto.SupplierCylinderSummaryResponse;
import poly.duantn.dto.SupplierCylinderTransactionRequest;
import poly.duantn.dto.SupplierCylinderTransactionResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.User;

import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ sổ công nợ vỏ bình với Nhà cung cấp
 */
public interface SupplierCylinderService {

    /**
     * Bảng đối chiếu công nợ vỏ của tất cả NCC (nợ nhiều xếp trước)
     */
    List<SupplierCylinderSummaryResponse> getSummary(String keyword);

    /**
     * Lịch sử giao dịch vỏ của một NCC, mới nhất trước
     */
    List<SupplierCylinderTransactionResponse> getHistory(UUID supplierId);

    /**
     * Ghi nhận trả vỏ / điều chỉnh số dư từ UI
     */
    SupplierCylinderTransactionResponse recordTransaction(UUID supplierId, SupplierCylinderTransactionRequest request);

    /**
     * Hệ thống gọi khi nhận hàng từ NCC và còn nợ vỏ.
     * balanceAfter là số dư của NCC SAU khi đã cộng quantity (caller đã cập nhật supplier).
     */
    void recordDebtImport(Supplier supplier, PurchaseOrder purchaseOrder, Inventory inventory,
                          int quantity, int balanceAfter, User performedBy);

    /**
     * Ghi nhận điều chỉnh số dư (caller đã cập nhật supplier.owedEmptyQty)
     */
    void recordAdjustment(Supplier supplier, int quantityChange, String notes);
}
