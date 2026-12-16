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
     * Nhân viên (Employee):
     * - Bao gồm: nhân viên giao hàng (Shipper), nhân viên bán hàng, thủ kho, kế toán, v.v.
     * - Phân quyền chi tiết dựa trên RoleDefinition và UserRole (RBAC).
     * - Thao tác trên thiết bị di động hoặc web tùy quyền được cấp.
     * 
     * Note: UI hiển thị là "NHÂN VIÊN" thay vì "SHIPPER"
     */
    EMPLOYEE,

    /**
     * Khách hàng (Customer):
     * - Đặt gas trực tuyến qua cổng khách hàng, theo dõi trạng thái đơn hàng,
     *   xem lịch sử mua hàng và số vỏ đang nợ.
     * - KHÔNG thuộc hệ thống phân quyền RBAC nội bộ.
     * - Được quản lý riêng qua CustomersView với nghiệp vụ riêng.
     * 
     * @deprecated Sử dụng Customer entity riêng, không dùng User.role = CUSTOMER trong bảng users
     */
    @Deprecated
    CUSTOMER
}
