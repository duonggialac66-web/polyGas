package poly.duantn.entity.enums;

/**
 * Vai trò / Quyền hạn của tài khoản trong hệ thống PolyGas Enterprise
 */
public enum Role {

    /**
     * Chủ cửa hàng (Owner):
     * - Toàn quyền trên hệ thống, kể cả cấp/thu vai trò OWNER.
     * - Là vai trò được bảo vệ, không thể xóa hoặc hạ cấp bởi ADMIN.
     */
    OWNER,

    /**
     * Quản trị viên (Admin):
     * - Toàn quyền quản trị hệ thống.
     * - Xem Dashboard tổng hợp tài chính, sản lượng, quản lý kho hàng,
     *   danh mục sản phẩm, nhân sự, cấu hình hoa hồng và chốt lương tháng.
     */
    ADMIN,

    /**
     * Nhân viên giao hàng (Employee / Shipper):
     * - Thao tác trên thiết bị di động.
     * - Lập báo cáo giao gas, quản lý thông tin khách hàng, ghim tọa độ GPS,
     *   cập nhật thu hồi nợ và ghi nhận các chi phí phát sinh hàng ngày.
     */
    EMPLOYEE,

    /**
     * Khách hàng (Customer):
     * - Đặt gas trực tuyến qua cổng khách hàng, theo dõi trạng thái đơn hàng,
     *   xem lịch sử mua hàng và số vỏ đang nợ.
     */
    CUSTOMER
}
