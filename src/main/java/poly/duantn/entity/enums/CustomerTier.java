package poly.duantn.entity.enums;

/**
 * Phân hạng / Nhóm khách hàng trong hệ thống PolyGas Enterprise
 */
public enum CustomerTier {

    /**
     * Khách lẻ / Hộ gia đình
     */
    LE("Khách lẻ"),

    /**
     * Khách sỉ / Quán ăn / Nhà hàng / Đại lý (thường có bảng giá riêng)
     */
    SI("Khách sỉ / Đại lý");

    private final String label;

    CustomerTier(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }

    /**
     * Chuẩn hóa chuỗi phân hạng đầu vào về enum hợp lệ (mặc định LE nếu trống)
     */
    public static CustomerTier fromValue(String value) {
        if (value == null || value.trim().isEmpty()) {
            return LE;
        }
        String normalized = value.trim().toUpperCase();
        for (CustomerTier tier : values()) {
            if (tier.name().equals(normalized)) {
                return tier;
            }
        }
        throw new IllegalArgumentException("Phân hạng khách hàng không hợp lệ: '" + value + "'. Chỉ chấp nhận: LE hoặc SI");
    }
}
