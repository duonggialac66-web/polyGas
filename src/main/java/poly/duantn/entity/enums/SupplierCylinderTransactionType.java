package poly.duantn.entity.enums;

/**
 * Loại giao dịch sổ công nợ vỏ bình với Nhà cung cấp.
 *
 * - DEBT_IMPORT: nhận hàng từ NCC và còn nợ vỏ (hệ thống tự ghi khi đơn NCC → RECEIVED)
 * - RETURN: trả vỏ cho NCC (giảm nợ)
 * - ADJUST: điều chỉnh số dư (tăng/giảm tay, ghi số dư đầu kỳ)
 */
public enum SupplierCylinderTransactionType {

    DEBT_IMPORT("Nhập hàng - nợ vỏ"),
    RETURN("Trả vỏ cho NCC"),
    ADJUST("Điều chỉnh số dư");

    private final String label;

    SupplierCylinderTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Chỉ các loại này được phép gọi từ API (DEBT_IMPORT do hệ thống ghi khi nhận hàng)
     */
    public boolean isManualEntry() {
        return this == RETURN || this == ADJUST;
    }
}
