package poly.duantn.entity.enums;

/**
 * Trạng thái đơn nhập hàng từ Nhà cung cấp (Purchase Order)
 */
public enum PurchaseOrderStatus {

    DRAFT("Bản nháp"),
    SUBMITTED("Đã gửi"),
    CONFIRMED("Đã xác nhận"),
    PARTIALLY_RECEIVED("Nhận một phần"),
    RECEIVED("Đã nhập kho"),
    CLOSED("Đã đóng"),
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
        return this == RECEIVED || this == CLOSED || this == CANCELLED;
    }

    /**
     * Kiểm tra có thể chuyển sang trạng thái mới không
     */
    public boolean canTransitionTo(PurchaseOrderStatus next) {
        if (this == next) return true;
        if (isTerminal()) return false;

        switch (this) {
            case DRAFT:
                return next == SUBMITTED || next == CANCELLED;
            case SUBMITTED:
                return next == CONFIRMED || next == CANCELLED;
            case CONFIRMED:
                return next == PARTIALLY_RECEIVED || next == RECEIVED || next == CANCELLED;
            case PARTIALLY_RECEIVED:
                return next == RECEIVED || next == CLOSED || next == CANCELLED;
            default:
                return false;
        }
    }
}
