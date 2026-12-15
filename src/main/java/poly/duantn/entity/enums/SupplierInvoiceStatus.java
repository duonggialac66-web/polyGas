package poly.duantn.entity.enums;

/**
 * Phase 5 - P5-1: Trạng thái hóa đơn nhà cung cấp.
 */
public enum SupplierInvoiceStatus {
    DRAFT("Bản nháp"),
    RECORDED("Đã ghi nhận"),
    PAID("Đã thanh toán"),
    CANCELLED("Đã hủy");

    private final String label;

    SupplierInvoiceStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isTerminal() {
        return this == PAID || this == CANCELLED;
    }

    /** Hóa đơn đã ghi nhận nhưng chưa thanh toán được coi là công nợ phải trả. */
    public boolean isPayable() {
        return this == RECORDED;
    }

    public boolean canTransitionTo(SupplierInvoiceStatus next) {
        if (this == next) {
            return true;
        }
        if (isTerminal()) {
            return false;
        }
        switch (this) {
            case DRAFT:
                return next == RECORDED || next == CANCELLED;
            case RECORDED:
                return next == PAID || next == CANCELLED;
            default:
                return false;
        }
    }
}
