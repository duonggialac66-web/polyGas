package poly.duantn.entity.enums;

/**
 * Trạng thái đơn đặt gas trực tuyến của khách hàng
 */
public enum CustomerOrderStatus {

    /**
     * Chờ xác nhận (Khách hàng vừa đặt đơn)
     */
    PENDING("Chờ xác nhận"),

    /**
     * Đã xác nhận (Admin/Cửa hàng đã tiếp nhận đơn)
     */
    CONFIRMED("Đã xác nhận"),

    /**
     * Đã phân công nhân viên giao hàng (Shipper)
     */
    ASSIGNED("Đã phân công shipper"),

    /**
     * Shipper đang trên đường giao gas
     */
    DELIVERING("Đang giao hàng"),

    /**
     * Giao hàng và thu vỏ/thanh toán hoàn tất
     */
    COMPLETED("Hoàn thành"),

    /**
     * Đơn hàng đã bị hủy
     */
    CANCELLED("Đã hủy");

    private final String label;

    CustomerOrderStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Kiểm tra trạng thái cuối (không thể chuyển tiếp sang trạng thái khác)
     */
    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }
}
