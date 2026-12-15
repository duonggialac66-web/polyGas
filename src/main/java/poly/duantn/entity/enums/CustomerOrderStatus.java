package poly.duantn.entity.enums;

import java.util.EnumSet;
import java.util.Set;

/**
 * Trạng thái đơn đặt gas trực tuyến của khách hàng
 */
public enum CustomerOrderStatus {

    /**
     * Khách hàng vừa gửi yêu cầu đặt gas, chờ admin báo giá
     */
    QUOTE_REQUESTED("Chờ báo giá"),

    /**
     * Admin đã báo giá, chờ khách hàng xác nhận hoặc từ chối
     */
    QUOTED("Đã báo giá"),

    /**
     * Khách hàng đã xác nhận báo giá (bước trung gian trước khi giữ tồn)
     */
    CONFIRMED("Đã xác nhận"),

    /**
     * Khách hàng đã xác nhận báo giá, chờ admin phân công shipper
     */
    PENDING("Chờ xác nhận"),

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
     * Đã giao một phần, phần còn lại chờ giao bù (không phải trạng thái cuối)
     */
    PARTIALLY_DELIVERED("Giao một phần"),

    /**
     * Giao thất bại, chờ điều phối lại (không phải trạng thái cuối)
     */
    FAILED("Giao thất bại"),

    /**
     * Khách hàng từ chối báo giá
     */
    REJECTED("Đã từ chối"),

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
        return this == COMPLETED || this == CANCELLED || this == REJECTED;
    }

    /**
     * Các trạng thái hợp lệ được phép chuyển tiếp từ trạng thái hiện tại (chống chuyển nhảy cóc)
     */
    public Set<CustomerOrderStatus> allowedNextStatuses() {
        return switch (this) {
            case QUOTE_REQUESTED -> EnumSet.of(QUOTED, CANCELLED);
            case QUOTED -> EnumSet.of(CONFIRMED, PENDING, REJECTED, CANCELLED);
            case CONFIRMED -> EnumSet.of(PENDING, ASSIGNED, CANCELLED);
            case PENDING -> EnumSet.of(ASSIGNED, CANCELLED);
            case ASSIGNED -> EnumSet.of(ASSIGNED, DELIVERING, CANCELLED);
            case DELIVERING -> EnumSet.of(
                    COMPLETED, PARTIALLY_DELIVERED, FAILED, CANCELLED);
            // P3-3: giao bù phần còn lại, hoặc đóng đơn sau khi đã giao đủ
            case PARTIALLY_DELIVERED -> EnumSet.of(
                    COMPLETED, PARTIALLY_DELIVERED, FAILED, CANCELLED);
            // Giao thất bại có thể điều phối lại
            case FAILED -> EnumSet.of(ASSIGNED, PENDING, CANCELLED);
            case COMPLETED, CANCELLED, REJECTED -> EnumSet.noneOf(CustomerOrderStatus.class);
        };
    }

    /**
     * Kiểm tra luồng chuyển trạng thái có hợp lệ hay không
     */
    public boolean canTransitionTo(CustomerOrderStatus nextStatus) {
        if (nextStatus == null) {
            return false;
        }
        return allowedNextStatuses().contains(nextStatus);
    }
}
