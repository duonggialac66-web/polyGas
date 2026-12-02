package poly.duantn.entity.enums;

/**
 * Trạng thái phiếu kiểm kê kho định kỳ (Stocktake)
 */
public enum StocktakeStatus {

    DRAFT("Bản nháp"),
    IN_PROGRESS("Đang kiểm kê"),
    COMPLETED("Hoàn thành"),
    CANCELLED("Đã hủy");

    private final String label;

    StocktakeStatus(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Kiểm tra trạng thái cuối (không thể chỉnh sửa thêm)
     */
    public boolean isTerminal() {
        return this == COMPLETED || this == CANCELLED;
    }
}
