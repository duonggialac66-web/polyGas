package poly.duantn.entity.enums;

/**
 * Phase 6A - P6A-1: Catalog quyền cố định của hệ thống PolyGas.
 *
 * <p>Đây là danh mục <b>read-only</b>: quản trị viên chỉ được gán quyền cho vai trò,
 * <b>không</b> được tạo mã mới. Mọi mã lưu trong DB dưới dạng
 * {@code EnumType.STRING} (xem {@code RolePermission}).</p>
 *
 * <p>Nguồn: BPS Phụ lục A. Bổ sung {@code PURCHASE_ORDER_VIEW} vì Phụ lục B
 * và ma trận migrate Phase 6A có sử dụng mã này.</p>
 */
public enum PermissionCode {

    // ===== Dashboard =====
    DASHBOARD_VIEW("Bảng điều khiển", "Xem dashboard tổng hợp"),
    FINANCIAL_DASHBOARD_VIEW("Bảng điều khiển", "Xem dashboard tài chính"),

    // ===== Users =====
    USER_VIEW("Người dùng", "Xem danh sách người dùng"),
    USER_CREATE("Người dùng", "Tạo người dùng"),
    USER_UPDATE("Người dùng", "Cập nhật người dùng"),
    USER_DISABLE("Người dùng", "Khóa/mở khóa tài khoản"),

    // ===== Roles =====
    ROLE_VIEW("Phân quyền", "Xem vai trò"),
    ROLE_CREATE("Phân quyền", "Tạo vai trò"),
    ROLE_UPDATE("Phân quyền", "Cập nhật vai trò"),
    ROLE_ASSIGN("Phân quyền", "Gán/thu hồi vai trò người dùng"),
    PERMISSION_CATALOG_VIEW("Phân quyền", "Xem danh mục quyền"),

    // ===== Approvals =====
    APPROVAL_POLICY_VIEW("Phê duyệt", "Xem chính sách phê duyệt"),
    APPROVAL_POLICY_MANAGE("Phê duyệt", "Cấu hình chính sách phê duyệt"),
    APPROVAL_TASK_VIEW("Phê duyệt", "Xem yêu cầu chờ duyệt"),
    APPROVAL_DECISION_SUBMIT("Phê duyệt", "Duyệt/từ chối yêu cầu"),

    // ===== Products =====
    PRODUCT_VIEW("Sản phẩm", "Xem sản phẩm/loại bình"),
    PRODUCT_CREATE("Sản phẩm", "Tạo sản phẩm/loại bình"),
    PRODUCT_UPDATE("Sản phẩm", "Cập nhật sản phẩm/loại bình"),
    PRODUCT_DEACTIVATE("Sản phẩm", "Ngừng sử dụng/xóa sản phẩm"),

    // ===== Suppliers =====
    SUPPLIER_VIEW("Nhà cung cấp", "Xem nhà cung cấp"),
    SUPPLIER_CREATE("Nhà cung cấp", "Tạo nhà cung cấp"),
    SUPPLIER_UPDATE("Nhà cung cấp", "Cập nhật nhà cung cấp"),
    SUPPLIER_PAYABLE_VIEW("Nhà cung cấp", "Xem công nợ phải trả nhà cung cấp"),
    SUPPLIER_PAYMENT_RECORD("Nhà cung cấp", "Ghi nhận thanh toán nhà cung cấp"),

    // ===== Purchasing =====
    PURCHASE_REQUEST_CREATE("Mua hàng", "Tạo đề nghị mua hàng"),
    PURCHASE_REQUEST_VIEW("Mua hàng", "Xem đề nghị mua hàng"),
    PURCHASE_ORDER_VIEW("Mua hàng", "Xem đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_CREATE("Mua hàng", "Tạo đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_UPDATE("Mua hàng", "Cập nhật đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_SUBMIT("Mua hàng", "Trình duyệt đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_APPROVE("Mua hàng", "Duyệt đơn đặt hàng nhà cung cấp"),
    PURCHASE_ORDER_CANCEL("Mua hàng", "Hủy đơn đặt hàng nhà cung cấp"),
    DELIVERY_SCHEDULE_MANAGE("Mua hàng", "Quản lý lịch giao nhà cung cấp"),

    // ===== Receiving =====
    GOODS_RECEIPT_CREATE("Nhận hàng", "Tạo phiếu nhận hàng"),
    GOODS_RECEIPT_COUNT("Nhận hàng", "Kiểm đếm phiếu nhận hàng"),
    GOODS_RECEIPT_INSPECT("Nhận hàng", "Kiểm tra chất lượng phiếu nhận hàng"),
    GOODS_RECEIPT_CONFIRM("Nhận hàng", "Xác nhận phiếu nhận hàng"),
    RECEIPT_DISCREPANCY_MANAGE("Nhận hàng", "Xử lý chênh lệch nhận hàng"),
    SUPPLIER_RETURN_APPROVE("Nhận hàng", "Duyệt trả hàng nhà cung cấp"),

    // ===== Inventory =====
    INVENTORY_VIEW("Kho", "Xem tồn kho"),
    INVENTORY_HISTORY_VIEW("Kho", "Xem nhật ký kho"),
    INVENTORY_TRANSFER_CREATE("Kho", "Tạo phiếu chuyển kho"),
    INVENTORY_TRANSFER_CONFIRM("Kho", "Xác nhận phiếu chuyển kho"),
    STOCKTAKE_CREATE("Kho", "Tạo phiếu kiểm kê"),
    STOCKTAKE_COUNT("Kho", "Nhập số lượng kiểm kê"),
    INVENTORY_ADJUST_REQUEST("Kho", "Đề nghị điều chỉnh tồn kho"),
    INVENTORY_ADJUST_APPROVE("Kho", "Duyệt điều chỉnh tồn kho"),

    // ===== Pricing =====
    PRICE_LIST_VIEW("Giá", "Xem bảng giá"),
    PRICE_LIST_UPDATE("Giá", "Cập nhật bảng giá"),
    CUSTOMER_PRICE_VIEW("Giá", "Xem giá riêng khách hàng"),
    CUSTOMER_PRICE_CREATE("Giá", "Tạo giá riêng khách hàng"),
    CUSTOMER_PRICE_UPDATE("Giá", "Cập nhật giá riêng khách hàng"),
    PRICE_EXCEPTION_REQUEST("Giá", "Đề nghị giá ngoại lệ"),
    PRICE_EXCEPTION_APPROVE("Giá", "Duyệt giá ngoại lệ"),
    COST_VIEW("Giá", "Xem giá vốn"),
    MARGIN_ALERT_CONFIGURE("Giá", "Cấu hình cảnh báo biên lợi nhuận"),

    // ===== Customers =====
    CUSTOMER_VIEW("Khách hàng", "Xem khách hàng"),
    CUSTOMER_CREATE("Khách hàng", "Tạo khách hàng"),
    CUSTOMER_UPDATE("Khách hàng", "Cập nhật khách hàng"),
    CUSTOMER_CREDIT_VIEW("Khách hàng", "Xem hạn mức công nợ khách hàng"),
    CUSTOMER_CREDIT_UPDATE("Khách hàng", "Cập nhật hạn mức công nợ khách hàng"),

    // ===== Sales =====
    SALES_ORDER_CREATE("Bán hàng", "Tạo đơn bán hàng"),
    SALES_ORDER_VIEW("Bán hàng", "Xem đơn bán hàng"),
    SALES_ORDER_UPDATE("Bán hàng", "Cập nhật đơn bán hàng"),
    SALES_ORDER_CONFIRM("Bán hàng", "Xác nhận đơn bán hàng"),
    SALES_ORDER_CANCEL("Bán hàng", "Hủy đơn bán hàng"),
    SALES_RETURN_CREATE("Bán hàng", "Tạo phiếu trả hàng"),
    SALES_RETURN_APPROVE("Bán hàng", "Duyệt phiếu trả hàng"),

    // ===== Delivery =====
    DELIVERY_ASSIGN("Giao hàng", "Phân công giao hàng"),
    DELIVERY_TRIP_CREATE("Giao hàng", "Tạo chuyến giao hàng"),
    DELIVERY_TRIP_UPDATE("Giao hàng", "Cập nhật chuyến giao hàng"),
    DRIVER_HANDOVER_CONFIRM("Giao hàng", "Xác nhận bàn giao hàng cho tài xế"),
    DELIVERY_RESULT_UPDATE("Giao hàng", "Cập nhật kết quả giao hàng"),
    DELIVERY_RETURN_RECEIVE("Giao hàng", "Nhận hàng hoàn về kho"),
    DRIVER_OWN_DELIVERIES_VIEW("Giao hàng", "Xem đơn được giao cho chính mình"),

    // ===== Cylinders =====
    CYLINDER_MOVEMENT_VIEW("Vỏ bình", "Xem giao dịch vỏ bình"),
    CYLINDER_MOVEMENT_RECORD("Vỏ bình", "Ghi nhận giao dịch vỏ bình"),
    CYLINDER_RECONCILE("Vỏ bình", "Đối chiếu công nợ vỏ"),
    CYLINDER_ADJUST_APPROVE("Vỏ bình", "Duyệt điều chỉnh công nợ vỏ"),

    // ===== Payments =====
    PAYMENT_RECORD("Thanh toán", "Ghi nhận thu tiền"),
    PAYMENT_VERIFY("Thanh toán", "Xác minh thanh toán"),
    COD_VIEW("Thanh toán", "Xem tiền COD"),
    COD_RECONCILE("Thanh toán", "Đối soát COD"),
    COD_SETTLEMENT_CONFIRM("Thanh toán", "Xác nhận phiếu đối soát COD"),
    COD_SHIFT_CLOSE("Thanh toán", "Kết ca / gửi đối soát tiền COD"),
    CASH_TRANSACTION_CREATE("Thanh toán", "Tạo giao dịch tiền mặt"),
    CASH_TRANSACTION_APPROVE("Thanh toán", "Duyệt giao dịch tiền mặt"),
    BANK_TRANSACTION_VIEW("Thanh toán", "Xem giao dịch ngân hàng"),
    BANK_TRANSACTION_RECONCILE("Thanh toán", "Đối soát giao dịch ngân hàng"),

    // ===== Finance =====
    REVENUE_VIEW("Tài chính", "Xem doanh thu"),
    COGS_VIEW("Tài chính", "Xem giá vốn hàng bán"),
    PROFIT_VIEW("Tài chính", "Xem lợi nhuận"),
    RECEIVABLE_VIEW("Tài chính", "Xem công nợ phải thu"),
    PAYABLE_VIEW("Tài chính", "Xem công nợ phải trả"),
    EXPENSE_MANAGE("Tài chính", "Quản lý chi phí"),

    // ===== Reports =====
    INVENTORY_REPORT_VIEW("Báo cáo", "Xem báo cáo kho"),
    SALES_REPORT_VIEW("Báo cáo", "Xem báo cáo bán hàng"),
    DELIVERY_REPORT_VIEW("Báo cáo", "Xem báo cáo giao hàng"),
    FINANCE_REPORT_VIEW("Báo cáo", "Xem báo cáo tài chính"),

    // ===== Audit (REMOVED - Use for future reference only) =====
    AUDIT_LOG_VIEW("Kiểm toán", "Xem nhật ký kiểm toán"),
    AUDIT_LOG_EXPORT("Kiểm toán", "Xuất nhật ký kiểm toán"),

    // ===== HR / vận hành =====
    SALARY_VIEW("Nhân sự", "Xem lương/hoa hồng"),
    SALARY_MANAGE("Nhân sự", "Quản lý lương/hoa hồng"),
    EMPLOYEE_LOCATION_VIEW("Nhân sự", "Xem vị trí nhân viên"),
    EMPLOYEE_LOCATION_UPDATE("Nhân sự", "Cập nhật vị trí nhân viên"),

    // ===== Cổng khách hàng (storefront) =====
    STOREFRONT_SETTING_MANAGE("Cổng khách hàng", "Quản lý nội dung cổng khách hàng"),

    // ===== Hệ thống =====
    FILE_UPLOAD("Hệ thống", "Tải tệp lên");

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
