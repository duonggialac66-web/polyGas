package poly.duantn.entity.enums;

/**
 * Phase 6B - P6B-1: Phạm vi dữ liệu gắn theo từng quyền.
 *
 * <p>Thứ tự {@code breadth} càng nhỏ thì phạm vi càng rộng. Khi một người dùng có
 * nhiều vai trò và nhiều dòng scope cho cùng một quyền, phạm vi rộng nhất được áp
 * dụng (nguyên tắc hợp quyền).</p>
 */
public enum DataScope {

    /** Toàn cửa hàng — mặc định cho OWNER/ADMIN và các quyền không giới hạn. */
    STORE_ALL(0, "Toàn cửa hàng"),

    /** Theo chi nhánh được gán (dự phòng cho mô hình nhiều chi nhánh). */
    BRANCH_ASSIGNED(1, "Chi nhánh được gán"),

    /** Theo kho được gán (dự phòng cho mô hình nhiều kho). */
    WAREHOUSE_ASSIGNED(2, "Kho được gán"),

    /** Chỉ khách hàng trong danh mục (portfolio) của nhân viên sales. */
    CUSTOMER_PORTFOLIO(3, "Danh mục khách hàng phụ trách"),

    /** Chỉ bản ghi được phân công cho chính người dùng (đơn giao, chuyến...). */
    ASSIGNED_RECORDS(4, "Bản ghi được phân công"),

    /** Chỉ bản ghi do chính người dùng tạo. */
    OWN_CREATED(5, "Bản ghi tự tạo");

    private final int breadth;
    private final String label;

    DataScope(int breadth, String label) {
        this.breadth = breadth;
        this.label = label;
    }

    public int getBreadth() {
        return breadth;
    }

    public String getLabel() {
        return label;
    }
}
