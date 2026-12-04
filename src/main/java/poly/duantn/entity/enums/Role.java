package poly.duantn.entity.enums;

/**
 * Vai trò / Quyền hạn của tài khoản trong hệ thống PolyGas Enterprise
 */
public enum Role {

    /**
     * Quản trị viên tối cao (Admin):
     * - Toàn quyền quản trị hệ thống.
     * - Duy nhất có quyền tạo tài khoản nhân viên, bổ nhiệm/thu hồi chức vụ Quản lý
     *   và giới hạn phạm vi quyền hạn cho Quản lý.
     */
    ADMIN,

    /**
     * Quản lý (Manager):
     * - Nhân viên được Admin bổ nhiệm làm quản lý.
     * - Chỉ truy cập được các chức năng trong giới hạn quyền hạn (permissions) mà Admin phân công.
     */
    MANAGER,

    /**
     * Nhân viên giao hàng (Employee / Shipper):
     * - Do Admin tạo tài khoản, thao tác trên thiết bị di động.
     * - Lập báo cáo giao gas, quản lý thông tin khách hàng, ghim tọa độ GPS,
     *   cập nhật thu hồi nợ và ghi nhận các chi phí phát sinh hàng ngày.
     */
    EMPLOYEE,

    /**
     * Khách hàng (Customer):
     * - Tự đăng ký tài khoản trực tuyến.
     * - Đặt gas qua cổng khách hàng, theo dõi trạng thái đơn hàng,
     *   xem lịch sử mua hàng và số vỏ đang nợ.
     */
    CUSTOMER
}
