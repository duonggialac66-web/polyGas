package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

/**
 * Phase 2 - P2-4: Nhập số lượng thực nhận (kiểm đếm) cho từng loại bình.
 * DRAFT → COUNTING
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoodsReceiptCountRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "Danh sách kiểm đếm không được để trống")
    @Valid
    private List<Item> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Item implements Serializable {

        private static final long serialVersionUID = 1L;

        @NotNull(message = "Loại bình không được để trống")
        private UUID inventoryId;

        @NotNull(message = "Số lượng thực nhận không được để trống")
        @Min(value = 0, message = "Số lượng thực nhận không được âm")
        private Integer actualQuantity;
    }
}
