package poly.duantn.entity.enums;

/**
 * Phase 1 - P1-1: Loại chứng từ tham chiếu
 */
public enum InventoryReferenceType {
    PURCHASE_ORDER("Đơn đặt hàng NCC"),
    GOODS_RECEIPT("Phiếu nhận hàng"),
    CUSTOMER_ORDER("Đơn hàng khách"),
    DELIVERY_REPORT("Báo cáo giao hàng"),
    STOCKTAKE("Kiểm kê"),
    EMPTY_SHELL_PURCHASE("Phiếu mua vỏ rỗng"),
    MANUAL("Thủ công");

    private final String label;

    InventoryReferenceType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
