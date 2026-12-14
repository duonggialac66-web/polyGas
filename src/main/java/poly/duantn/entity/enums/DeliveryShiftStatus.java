package poly.duantn.entity.enums;

/**
 * Trạng thái ca giao hàng (chuyến giao) của Shipper
 */
public enum DeliveryShiftStatus {

    /**
     * Admin đã lập phiếu bàn giao và phân công, chờ shipper xác nhận nhận ca
     */
    WAITING_CONFIRM("Chờ shipper xác nhận"),

    /**
     * Shipper đã xác nhận nhận ca và đang đi giao các đơn được phân công
     */
    IN_PROGRESS("Đang giao hàng"),

    /**
     * Shipper đã kết thúc ca và gửi báo cáo, chờ admin duyệt
     */
    SUBMITTED("Chờ admin duyệt báo cáo"),

    /**
     * Admin phát hiện sai lệch và yêu cầu shipper điều chỉnh lại báo cáo
     */
    ADJUSTMENT_REQUESTED("Yêu cầu điều chỉnh"),

    /**
     * Admin đã kiểm tra và xác nhận báo cáo cuối ca
     */
    APPROVED("Đã duyệt báo cáo");

    private final String label;

    DeliveryShiftStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Trạng thái ca đã kết thúc hoàn toàn, không thể thay đổi nữa
     */
    public boolean isTerminal() {
        return this == APPROVED;
    }
}
