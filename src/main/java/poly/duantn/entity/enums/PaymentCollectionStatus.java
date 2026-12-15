package poly.duantn.entity.enums;

/**
 * Phase 3 - P3-1: Trạng thái thu tiền COD
 * KHÔNG ĐỔI PaymentStatus cũ (PAID/DEBT/TRANSFER) - đó là cho DeliveryReport
 */
public enum PaymentCollectionStatus {
    COLLECTED_BY_SHIPPER("Shipper đã thu"),
    SUBMITTED("Đã nộp quỹ"),
    RECONCILED("Đã đối soát"),
    DISCREPANCY("Có chênh lệch");

    private final String label;

    PaymentCollectionStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isTerminal() {
        return this == RECONCILED || this == DISCREPANCY;
    }
}
