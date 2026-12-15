package poly.duantn.entity.enums;

/**
 * Phase 3 - P3-1: Trạng thái đối soát ca (CashSettlement)
 */
public enum SettlementStatus {
    OPEN("Đang mở"),
    PENDING_CONFIRM("Chờ xác nhận"),
    CONFIRMED("Đã xác nhận"),
    REJECTED("Đã từ chối");

    private final String label;

    SettlementStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isTerminal() {
        return this == CONFIRMED || this == REJECTED;
    }
}
