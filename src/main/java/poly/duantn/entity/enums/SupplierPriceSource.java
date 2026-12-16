package poly.duantn.entity.enums;

/**
 * Nguồn ghi nhận lịch sử giá NCC.
 */
public enum SupplierPriceSource {

    SUPPLIER_QUOTE("NCC báo giá"),
    SUPPLIER_CONFIRM("NCC xác nhận đơn"),
    MANUAL_UPDATE("Cập nhật thủ công");

    private final String label;

    SupplierPriceSource(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
