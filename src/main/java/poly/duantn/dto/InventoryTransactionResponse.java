package poly.duantn.dto;

import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;
import poly.duantn.entity.InventoryTransaction;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 1 - P1-4: DTO trả về một dòng nhật ký kho ({@code nhat_ky_kho}).
 * Map thủ công từ entity, không trả entity trực tiếp ra API.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryTransactionResponse {

    private UUID id;
    private UUID inventoryId;
    private String containerType;
    private InventoryTransactionType type;
    private String typeLabel;
    private String direction;
    private Integer quantity;
    private Integer beforeQuantity;
    private Integer afterQuantity;
    private InventoryReferenceType referenceType;
    private String referenceTypeLabel;
    private String referenceId;
    private String note;
    private UUID performedById;
    private String performedByUsername;
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private LocalDateTime createdAt;
    /** true nếu giao dịch ghi nhận tồn vỏ rỗng (emptyQuantity), false nếu bình đầy. */
    private Boolean emptyShell;
    private String stockTypeLabel;

    public static InventoryTransactionResponse fromEntity(InventoryTransaction tx) {
        if (tx == null) {
            return null;
        }
        return InventoryTransactionResponse.builder()
                .id(tx.getId())
                .inventoryId(tx.getInventory() != null ? tx.getInventory().getId() : null)
                .containerType(tx.getContainerType())
                .type(tx.getType())
                .typeLabel(tx.getType() != null ? tx.getType().getLabel() : null)
                .direction(tx.getDirection())
                .quantity(tx.getQuantity())
                .beforeQuantity(tx.getBeforeQuantity())
                .afterQuantity(tx.getAfterQuantity())
                .referenceType(tx.getReferenceType())
                .referenceTypeLabel(tx.getReferenceType() != null ? tx.getReferenceType().getLabel() : null)
                .referenceId(tx.getReferenceId())
                .note(tx.getNote())
                .performedById(tx.getPerformedBy() != null ? tx.getPerformedBy().getId() : null)
                .performedByUsername(tx.getPerformedBy() != null ? tx.getPerformedBy().getUsername() : null)
                .createdAt(tx.getCreatedAt())
                .emptyShell(Boolean.TRUE.equals(tx.getEmptyShell()))
                .stockTypeLabel(Boolean.TRUE.equals(tx.getEmptyShell()) ? "Vỏ rỗng" : "Bình đầy")
                .build();
    }
}
