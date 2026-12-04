package poly.duantn.entity.enums;

/**
 * Trạng thái đơn nhập hàng từ Nhà cung cấp (Purchase Order)
 */
public enum PurchaseOrderStatus {

    DRAFT("Bản nháp"),
    CONFIRMED("Đã xác nhận"),
    RECEIVED("Đã nhập kho"),
    CANCELLED("Đã hủy");

    private final String label;

    PurchaseOrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Kiểm tra trạng thái cuối (không thể chỉnh sửa thêm)
     */
    public boolean isTerminal() {
        return this == RECEIVED || this == CANCELLED;
    }
}
