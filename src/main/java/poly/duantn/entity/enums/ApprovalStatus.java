package poly.duantn.entity.enums;

/**
 * Phase 6B - P6B-4: Trạng thái yêu cầu phê duyệt.
 */
public enum ApprovalStatus {
    PENDING("Chờ duyệt"),
    APPROVED("Đã duyệt"),
    REJECTED("Đã từ chối"),
    CANCELLED("Đã hủy");

    private final String label;

    ApprovalStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
