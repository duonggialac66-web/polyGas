package poly.duantn.entity.enums;

/**
 * Trạng thái khoản chi phí vận hành.
 * - ACTIVE: đang có hiệu lực, được tính vào tổng chi phí.
 * - CANCELLED: đã hủy (lưu vết kế toán, không xóa cứng), không tính vào tổng chi phí.
 */
public enum ExpenseStatus {
    ACTIVE("Có hiệu lực"),
    CANCELLED("Đã hủy");

    private final String label;

    ExpenseStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isCancelled() {
        return this == CANCELLED;
    }
}
