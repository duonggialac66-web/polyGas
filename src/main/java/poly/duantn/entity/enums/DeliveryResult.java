package poly.duantn.entity.enums;

/**
 * Kết quả của một lần xác nhận giao hàng (lưu trên phiếu giao gas {@code DeliveryReport}).
 */
public enum DeliveryResult {

    DELIVERED("Giao đủ"),
    PARTIALLY_DELIVERED("Giao thiếu / một phần"),
    DAMAGED("Hư hỏng khi giao"),
    FAILED("Giao thất bại"),
    RETURNED("Hoàn hàng");

    private final String label;

    DeliveryResult(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isFailure() {
        return this == FAILED || this == RETURNED;
    }

    public boolean hasIncident() {
        return this == PARTIALLY_DELIVERED || this == DAMAGED || this == FAILED || this == RETURNED;
    }
}
