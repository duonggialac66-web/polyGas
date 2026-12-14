package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * DTO trả về một dòng hàng bàn giao gồm số lượng bàn giao, đã giao và còn lại
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShiftHandoverItemResponse {

    private UUID inventoryId;
    private String containerType;
    private Integer handoverQuantity;
    private Integer deliveredQuantity;
    private Integer remainingQuantity;
}
