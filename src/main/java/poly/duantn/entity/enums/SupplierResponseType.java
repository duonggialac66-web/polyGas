package poly.duantn.entity.enums;

/**
 * Loại phản hồi của Nhà cung cấp đối với đơn đặt hàng NCC.
 *
 * - CONFIRM: NCC xác nhận đơn (có thể kèm chia đợt giao)
 * - REJECT: NCC từ chối đơn kèm lý do
 * - QUOTE: NCC báo giá lại (điều chỉnh đơn giá dòng hàng)
 */
public enum SupplierResponseType {

    CONFIRM("NCC xác nhận"),
    REJECT("NCC từ chối"),
    QUOTE("NCC báo giá");

    private final String label;

    SupplierResponseType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
