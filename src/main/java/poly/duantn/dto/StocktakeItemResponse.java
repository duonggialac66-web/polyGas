package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.StocktakeItem;

import java.util.UUID;

/**
 * DTO trả về thông tin chi tiết đối chiếu tồn kho trong phiếu kiểm kê
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StocktakeItemResponse {

    private UUID id;
    private UUID inventoryId;
    private String containerType;
    private Integer systemFullQty;
    private Integer actualFullQty;
    private Integer systemEmptyQty;
    private Integer actualEmptyQty;
    private Integer diffFull;
    private Integer diffEmpty;
    private String notes;

    public static StocktakeItemResponse fromEntity(StocktakeItem item) {
        if (item == null) {
            return null;
        }

        UUID inventoryId = null;
        String containerType = null;
        try {
            if (item.getInventory() != null) {
                inventoryId = item.getInventory().getId();
                containerType = item.getInventory().getContainerType();
            }
        } catch (Exception ignored) {
        }

        return StocktakeItemResponse.builder()
                .id(item.getId())
                .inventoryId(inventoryId)
                .containerType(containerType)
                .systemFullQty(item.getSystemFullQty())
                .actualFullQty(item.getActualFullQty())
                .systemEmptyQty(item.getSystemEmptyQty())
                .actualEmptyQty(item.getActualEmptyQty())
                .diffFull(item.getDiffFull())
                .diffEmpty(item.getDiffEmpty())
                .notes(item.getNotes())
                .build();
    }
}
