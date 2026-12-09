package poly.duantn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupplierItemRequest {

    @NotNull(message = "Nhà cung cấp không được để trống")
    private UUID supplierId;

    @NotBlank(message = "Tên loại gas không được để trống")
    private String gasTypeName;

    private Double unitPrice;
    private Integer leadTimeDays;
    private Boolean isPreferred;
    private Boolean isActive;
    private String notes;
}
