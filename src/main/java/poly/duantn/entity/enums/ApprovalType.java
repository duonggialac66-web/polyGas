package poly.duantn.entity.enums;

/**
 * Phase 6B - P6B-4: Loại nghiệp vụ cần xét duyệt ngưỡng.
 */
public enum ApprovalType {
    PURCHASE_ORDER("Đơn đặt hàng nhà cung cấp vượt ngưỡng"),
    INVENTORY_ADJUSTMENT("Điều chỉnh tồn kho số lượng lớn"),
    PRICE_EXCEPTION("Báo giá giá bán ngoại lệ"),
    COD_RECONCILIATION_DISCREPANCY("Đối soát COD lệch số tiền lớn"),
    SUPPLIER_PAYMENT("Thanh toán hóa đơn NCC giá trị cao");

    private final String label;

    ApprovalType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
