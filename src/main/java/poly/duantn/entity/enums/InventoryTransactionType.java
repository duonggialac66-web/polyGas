package poly.duantn.entity.enums;

/**
 * Phase 1 - P1-1: Loại giao dịch tồn kho
 */
public enum InventoryTransactionType {
    IMPORT("Nhập kho"),
    EXPORT("Xuất kho"),
    ADJUST("Điều chỉnh"),
    RETURN_IN("Hàng trả về"),
    RETURN_OUT("Hàng trả đi"),
    TRANSFER("Chuyển kho"),
    STOCKTAKE("Kiểm kê");

    private final String label;

    InventoryTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
