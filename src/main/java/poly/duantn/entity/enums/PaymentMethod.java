package poly.duantn.entity.enums;

/**
 * Phase 3 - P3-1: Phương thức thanh toán
 */
public enum PaymentMethod {
    CASH("Tiền mặt"),
    TRANSFER("Chuyển khoản"),
    CARD("Thẻ");

    private final String label;

    PaymentMethod(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
