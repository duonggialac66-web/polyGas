package poly.duantn.entity.enums;

/**
 * Chiều tồn kho bị tác động trong một dòng nhật ký kho.
 *
 * FULL: bình đầy (còn gas) - fullQuantity
 * EMPTY: vỏ rỗng thu về - emptyQuantity
 */
public enum StockQuantityType {

    FULL("Bình đầy"),
    EMPTY("Vỏ rỗng");

    private final String label;

    StockQuantityType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
