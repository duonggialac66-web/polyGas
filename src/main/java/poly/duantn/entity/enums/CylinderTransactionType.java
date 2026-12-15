package poly.duantn.entity.enums;

/**
 * Phase 4 - P4-1: Loại giao dịch vỏ bình.
 */
public enum CylinderTransactionType {
    GIVE_OUT("Giao vỏ cho khách"),
    RETURN_IN("Thu vỏ về"),
    EXCHANGE("Đổi vỏ"),
    ADJUST("Điều chỉnh công nợ vỏ");

    private final String label;

    CylinderTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
