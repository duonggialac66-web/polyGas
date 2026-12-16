package poly.duantn.entity.enums;

/**
 * Trạng thái yêu cầu sửa kết quả kiểm nhận phiếu nhận hàng (GRN).
 *
 * <p>Nhân viên kiểm nhận gửi lý do sửa → quản trị duyệt/từ chối → khi được duyệt,
 * nhân viên được phép kiểm nhận lại và yêu cầu chuyển sang USED để lưu vết.</p>
 */
public enum InspectionEditStatus {
    PENDING("Chờ duyệt"),
    APPROVED("Đã duyệt lý do"),
    REJECTED("Đã từ chối"),
    USED("Đã sửa kết quả"),
    CANCELLED("Đã hủy");

    private final String label;

    InspectionEditStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    public boolean isPending() {
        return this == PENDING;
    }

    public boolean isApproved() {
        return this == APPROVED;
    }
}
