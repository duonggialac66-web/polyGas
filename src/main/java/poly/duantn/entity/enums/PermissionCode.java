package poly.duantn.entity.enums;

/**
 * Catalog quyền chuẩn hóa của hệ thống PolyGas — chia thành đúng 10 cụm quyền rõ ràng.
 *
 * <p>Chỉ giữ lại các quyền thực sự gắn với API/màn hình đang hoạt động.
 * Quản trị viên chỉ gán/thu hồi các mã trong catalog này cho vai trò, không tự tạo mã mới.</p>
 */
public enum PermissionCode {

    // ===== 1. Tổng quan & Báo cáo =====
    DASHBOARD_VIEW("Tổng quan & Báo cáo", "Xem tổng quan điều hành"),
    FINANCIAL_DASHBOARD_VIEW("Tổng quan & Báo cáo", "Xem tổng quan tài chính"),
    DELIVERY_REPORT_VIEW("Tổng quan & Báo cáo", "Xem báo cáo giao gas"),

    // ===== 2. Đơn hàng (Bán hàng) =====
    SALES_ORDER_VIEW("Đơn hàng (Bán hàng)", "Xem danh sách đơn đặt gas & danh sách shipper"),
    SALES_ORDER_CREATE("Đơn hàng (Bán hàng)", "Tạo mới đơn đặt gas"),
    SALES_ORDER_UPDATE("Đơn hàng (Bán hàng)", "Cập nhật thông tin & trạng thái đơn bán"),
    SALES_ORDER_CONFIRM("Đơn hàng (Bán hàng)", "Báo giá & xác nhận đơn bán"),
    SALES_ORDER_CANCEL("Đơn hàng (Bán hàng)", "Hủy đơn đặt gas"),

    // ===== 3. Giao hàng & Điều phối =====
    DELIVERY_ASSIGN("Giao hàng & Điều phối", "Phân công shipper giao hàng"),
    DRIVER_OWN_DELIVERIES_VIEW("Giao hàng & Điều phối", "Xem đơn hàng được giao cho chính mình"),
    DELIVERY_RESULT_UPDATE("Giao hàng & Điều phối", "Nhận đơn, hoàn thành giao & lập báo cáo giao gas"),
    EMPLOYEE_LOCATION_VIEW("Giao hàng & Điều phối", "Xem bản đồ vị trí shipper"),
    EMPLOYEE_LOCATION_UPDATE("Giao hàng & Điều phối", "Cập nhật vị trí GPS cá nhân"),

    // ===== 4. Kho & Nhập hàng =====
    INVENTORY_VIEW("Kho & Nhập hàng", "Xem tồn kho & danh sách sản phẩm"),
    INVENTORY_HISTORY_VIEW("Kho & Nhập hàng", "Xem nhật ký biến động kho"),
    PURCHASE_ORDER_VIEW("Kho & Nhập hàng", "Xem đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_CREATE("Kho & Nhập hàng", "Tạo đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_UPDATE("Kho & Nhập hàng", "Cập nhật đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_SUBMIT("Kho & Nhập hàng", "Trình duyệt đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_APPROVE("Kho & Nhập hàng", "Duyệt đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_CANCEL("Kho & Nhập hàng", "Hủy đơn đặt hàng nhà cung cấp"),
    GOODS_RECEIPT_CREATE("Kho & Nhập hàng", "Tạo phiếu nhận hàng (GRN)"),
    GOODS_RECEIPT_COUNT("Kho & Nhập hàng", "Kiểm đếm phiếu nhận hàng"),
    GOODS_RECEIPT_INSPECT("Kho & Nhập hàng", "Kiểm tra chất lượng phiếu nhận hàng"),
    GOODS_RECEIPT_CONFIRM("Kho & Nhập hàng", "Xác nhận nhập kho phiếu nhận hàng"),
    STOCKTAKE_CREATE("Kho & Nhập hàng", "Tạo phiếu kiểm kê kho"),
    STOCKTAKE_COUNT("Kho & Nhập hàng", "Nhập số lượng kiểm kê kho"),
    INVENTORY_ADJUST_APPROVE("Kho & Nhập hàng", "Duyệt điều chỉnh tồn kho kiểm kê"),

    // ===== 5. Sản phẩm & Nhà cung cấp =====
    PRODUCT_CREATE("Sản phẩm & Nhà cung cấp", "Tạo sản phẩm/loại bình"),
    PRODUCT_UPDATE("Sản phẩm & Nhà cung cấp", "Cập nhật sản phẩm/loại bình"),
    PRODUCT_DEACTIVATE("Sản phẩm & Nhà cung cấp", "Ngừng sử dụng/xóa sản phẩm"),
    SUPPLIER_VIEW("Sản phẩm & Nhà cung cấp", "Xem nhà cung cấp & mặt hàng NCC"),
    SUPPLIER_CREATE("Sản phẩm & Nhà cung cấp", "Tạo nhà cung cấp"),
    SUPPLIER_UPDATE("Sản phẩm & Nhà cung cấp", "Cập nhật nhà cung cấp & mặt hàng NCC"),
    SUPPLIER_PAYABLE_VIEW("Sản phẩm & Nhà cung cấp", "Xem hóa đơn & công nợ phải trả NCC"),
    SUPPLIER_PAYMENT_RECORD("Sản phẩm & Nhà cung cấp", "Ghi nhận thanh toán nhà cung cấp"),

    // ===== 6. Vỏ bình =====
    CYLINDER_MOVEMENT_VIEW("Vỏ bình", "Xem công nợ & giao dịch vỏ bình"),
    CYLINDER_MOVEMENT_RECORD("Vỏ bình", "Ghi nhận giao dịch vỏ bình"),
    CYLINDER_RECONCILE("Vỏ bình", "Đối chiếu công nợ vỏ bình"),

    // ===== 7. Khách hàng & Giá riêng =====
    CUSTOMER_VIEW("Khách hàng & Giá riêng", "Xem danh bạ khách hàng"),
    CUSTOMER_CREATE("Khách hàng & Giá riêng", "Tạo khách hàng mới"),
    CUSTOMER_UPDATE("Khách hàng & Giá riêng", "Cập nhật thông tin khách hàng"),
    CUSTOMER_CREDIT_VIEW("Khách hàng & Giá riêng", "Xem sổ nợ cần thu của khách hàng"),
    CHAT_SUPPORT("Khách hàng & Giá riêng", "Hỗ trợ chat & tư vấn khách hàng trực tuyến"),

    // ===== 8. Thanh toán & COD =====
    PAYMENT_RECORD("Thanh toán & COD", "Ghi nhận thu tiền / trả nợ khách hàng"),
    COD_VIEW("Thanh toán & COD", "Xem tiền COD & dữ liệu ca"),
    COD_RECONCILE("Thanh toán & COD", "Mở phiếu & đối soát tiền COD"),
    COD_SETTLEMENT_CONFIRM("Thanh toán & COD", "Xác nhận / từ chối phiếu đối soát COD"),
    COD_SHIFT_CLOSE("Thanh toán & COD", "Chốt ca giao hàng & gửi đối soát COD"),

    // ===== 9. Tài chính & Lương =====
    COST_VIEW("Tài chính & Lương", "Xem giá vốn"),
    PROFIT_VIEW("Tài chính & Lương", "Xem lợi nhuận"),
    EXPENSE_MANAGE("Tài chính & Lương", "Ghi nhận & quản lý chi phí vận hành"),
    SALARY_VIEW("Tài chính & Lương", "Xem bảng lương & hoa hồng"),
    SALARY_MANAGE("Tài chính & Lương", "Tính lương, thưởng phạt & chốt lương tháng"),

    // ===== 10. Hệ thống & Phân quyền =====
    PROFILE_VIEW("Hệ thống & Phân quyền", "Xem & cập nhật hồ sơ cá nhân"),
    USER_VIEW("Hệ thống & Phân quyền", "Xem danh sách nhân sự nội bộ"),
    USER_CREATE("Hệ thống & Phân quyền", "Tạo tài khoản nhân sự"),
    USER_UPDATE("Hệ thống & Phân quyền", "Cập nhật tài khoản nhân sự"),
    USER_DISABLE("Hệ thống & Phân quyền", "Khóa/mở khóa tài khoản"),
    ROLE_VIEW("Hệ thống & Phân quyền", "Xem vai trò & phân quyền"),
    ROLE_CREATE("Hệ thống & Phân quyền", "Tạo vai trò mới"),
    ROLE_UPDATE("Hệ thống & Phân quyền", "Cập nhật quyền của vai trò"),
    ROLE_ASSIGN("Hệ thống & Phân quyền", "Gán/thu hồi vai trò người dùng"),
    PERMISSION_CATALOG_VIEW("Hệ thống & Phân quyền", "Xem danh mục quyền"),
    AUDIT_LOG_VIEW("Hệ thống & Phân quyền", "Xem nhật ký kiểm toán hệ thống (chỉ đọc)"),
    APPROVAL_TASK_VIEW("Hệ thống & Phân quyền", "Xem yêu cầu phê duyệt vượt ngưỡng"),
    APPROVAL_DECISION_SUBMIT("Hệ thống & Phân quyền", "Duyệt/từ chối yêu cầu vượt ngưỡng"),
    STOREFRONT_SETTING_MANAGE("Hệ thống & Phân quyền", "Quản lý cấu hình cổng cửa hàng 3D"),
    FILE_UPLOAD("Hệ thống & Phân quyền", "Tải tệp/ảnh lên hệ thống");

    private final String module;
    private final String description;

    PermissionCode(String module, String description) {
        this.module = module;
        this.description = description;
    }

    public String getModule() {
        return module;
    }

    public String getDescription() {
        return description;
    }

    /**
     * Authority string dùng trong SecurityContext: {@code PERM_<CODE>}.
     */
    public String authority() {
        return "PERM_" + name();
    }
}
