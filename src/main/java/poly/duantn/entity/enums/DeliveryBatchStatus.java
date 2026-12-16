package poly.duantn.entity.enums;

/**
 * Trạng thái đợt giao hàng do NCC xác nhận.
 */
public enum DeliveryBatchStatus {

    PENDING("Chờ giao"),
    RECEIVED("Đã nhận hàng"),
    CANCELLED("Đã hủy");

    private final String label;

    DeliveryBatchStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
