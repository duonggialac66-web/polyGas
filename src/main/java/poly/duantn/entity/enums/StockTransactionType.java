package poly.duantn.entity.enums;

/**
 * Loại phát sinh trong nhật ký kho (stock_transactions).
 *
 * - IMPORT: nhập bình đầy / đổi vỏ từ nhà cung cấp (đơn nhập hàng RECEIVED)
 * - SALE: xuất bán cho khách (chốt đơn khách COMPLETED hoặc phiếu giao gas)
 * - ADJUST: điều chỉnh tay trên màn Kho (nhập/xuất linh hoạt, sửa số tồn)
 * - STOCKTAKE: chênh lệch khi chốt phiếu kiểm kê
 */
public enum StockTransactionType {

    IMPORT("Nhập từ NCC"),
    SALE("Xuất bán"),
    ADJUST("Điều chỉnh"),
    STOCKTAKE("Kiểm kê");

    private final String label;

    StockTransactionType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
