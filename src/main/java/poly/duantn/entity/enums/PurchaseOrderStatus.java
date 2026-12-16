package poly.duantn.entity.enums;

/**
 * Trạng thái đơn nhập hàng từ Nhà cung cấp (Purchase Order)
 *
 * Luồng mới:
 * DRAFT → SUBMITTED (chờ duyệt nội bộ) → AWAITING_SUPPLIER (chờ NCC xác nhận)
 * → CONFIRMED (NCC đã xác nhận / chia đợt giao / báo giá) → PARTIALLY_RECEIVED → RECEIVED
 * NCC có thể từ chối (REJECTED) hoặc báo giá làm đơn quay lại SUBMITTED để duyệt lại.
 */
public enum PurchaseOrderStatus {

    DRAFT("Bản nháp"),
    SUBMITTED("Chờ duyệt nội bộ"),
    AWAITING_SUPPLIER("Chờ NCC xác nhận"),
    CONFIRMED("NCC đã xác nhận"),
    PARTIALLY_RECEIVED("Nhận một phần"),
    RECEIVED("Đã nhập kho"),
    CLOSED("Đã đóng"),
    REJECTED("NCC từ chối"),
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
        return this == RECEIVED || this == CLOSED || this == CANCELLED || this == REJECTED;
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
                return next == AWAITING_SUPPLIER || next == CANCELLED;
            case AWAITING_SUPPLIER:
                return next == CONFIRMED || next == REJECTED || next == SUBMITTED || next == CANCELLED;
            case CONFIRMED:
                return next == PARTIALLY_RECEIVED || next == RECEIVED || next == CANCELLED;
            case PARTIALLY_RECEIVED:
                return next == RECEIVED || next == CLOSED || next == CANCELLED;
            default:
                return false;
        }
    }
}
