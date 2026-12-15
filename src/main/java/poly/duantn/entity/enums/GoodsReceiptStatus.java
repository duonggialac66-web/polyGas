package poly.duantn.entity.enums;

/**
 * Phase 2 - P2-1: Trạng thái phiếu nhận hàng (GRN)
 */
public enum GoodsReceiptStatus {
    DRAFT("Bản nháp"),
    COUNTING("Đang kiểm đếm"),
    INSPECTED("Đã kiểm tra"),
    CONFIRMED("Đã xác nhận"),
    CANCELLED("Đã hủy");

    private final String label;

    GoodsReceiptStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isTerminal() {
        return this == CONFIRMED || this == CANCELLED;
    }

    public boolean canTransitionTo(GoodsReceiptStatus next) {
        if (this == next) return true;
        if (isTerminal()) return false;

        switch (this) {
            case DRAFT:
                return next == COUNTING || next == CANCELLED;
            case COUNTING:
                return next == INSPECTED || next == CANCELLED;
            case INSPECTED:
                return next == CONFIRMED || next == CANCELLED;
            default:
                return false;
        }
    }
}
