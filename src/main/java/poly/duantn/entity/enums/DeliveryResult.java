package poly.duantn.entity.enums;

/**
 * Phase 3 - P3-3: Kết quả của một lần xác nhận giao hàng.
 *
 * <p>Tách khỏi {@link CustomerOrderStatus} vì một đơn có thể giao nhiều lần:
 * lần 1 giao một phần, lần 2 giao đủ. Kết quả được lưu trên từng
 * phiếu giao gas ({@code DeliveryReport}).</p>
 */
public enum DeliveryResult {

    DELIVERED("Giao đủ"),
    PARTIALLY_DELIVERED("Giao một phần"),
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
}
