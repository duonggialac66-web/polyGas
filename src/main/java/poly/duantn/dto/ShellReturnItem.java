package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO mô tả một dòng vỏ thu về theo loại tồn kho cụ thể.
 * Shipper giao bình loại A nhưng có thể thu về vỏ loại B.
 * Trường hợp vỏ lạ (không có trong hệ thống): isForeign=true, inventoryId=null.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShellReturnItem {

    /**
     * ID loại bình (tồn kho) mà vỏ thu về thuộc về.
     * Null nếu là vỏ lạ (isForeign=true).
     */
    private UUID inventoryId;

    /**
     * Đánh dấu đây là vỏ lạ (không thuộc loại nào trong hệ thống).
     * Vỏ lạ cần admin báo bù tiền trước khi thu.
     */
    @Builder.Default
    private Boolean isForeign = false;

    /**
     * Số tiền bù thêm thu từ khách cho vỏ lạ (do admin chỉ định).
     * Chỉ áp dụng khi isForeign=true.
     */
    @Min(value = 0, message = "Số tiền bù không được là số âm")
    @Builder.Default
    private Double extraAmount = 0.0;

    /**
     * Số lượng vỏ đạt chuẩn thu về của loại này
     */
    @Min(value = 0, message = "Số vỏ thu về không được là số âm")
    @Builder.Default
    private Integer quantity = 0;

    /**
     * Số lượng vỏ hỏng thu về của loại này
     */
    @Min(value = 0, message = "Số vỏ hỏng không được là số âm")
    @Builder.Default
    private Integer damagedQty = 0;
}
