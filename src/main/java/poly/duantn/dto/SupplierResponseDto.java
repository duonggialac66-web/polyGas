package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.PurchaseOrderSupplierResponse;
import poly.duantn.entity.enums.SupplierResponseType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Lịch sử phản hồi của NCC đối với một đơn đặt hàng (xác nhận / từ chối / báo giá).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierResponseDto {

    private UUID id;
    private SupplierResponseType responseType;
    private String responseTypeLabel;
    private String note;
    private Double totalAmount;
    private UUID performedById;
    private String performedByUsername;
    private String performedByName;
    private LocalDateTime createdAt;

    public static SupplierResponseDto fromEntity(PurchaseOrderSupplierResponse entity) {
        if (entity == null) {
            return null;
        }
        UUID performedById = null;
        String performedByUsername = null;
        String performedByName = null;
        try {
            if (entity.getPerformedBy() != null) {
                performedById = entity.getPerformedBy().getId();
                performedByUsername = entity.getPerformedBy().getUsername();
                performedByName = entity.getPerformedBy().getName();
            }
        } catch (Exception ignored) {
        }

        return SupplierResponseDto.builder()
                .id(entity.getId())
                .responseType(entity.getResponseType())
                .responseTypeLabel(entity.getResponseType() != null ? entity.getResponseType().getLabel() : null)
                .note(entity.getNote())
                .totalAmount(entity.getTotalAmount())
                .performedById(performedById)
                .performedByUsername(performedByUsername)
                .performedByName(performedByName)
                .createdAt(entity.getCreatedAt())
                .build();
    }
}
