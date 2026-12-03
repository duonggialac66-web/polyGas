package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.Supplier;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO trả về thông tin Nhà cung cấp
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierResponse {

    private UUID id;
    private String name;
    private String phone;
    private String address;
    private String taxCode;
    private String contactPerson;
    private Integer owedEmptyQty;
    private Boolean isActive;
    private LocalDateTime createdAt;

    public static SupplierResponse fromEntity(Supplier supplier) {
        if (supplier == null) {
            return null;
        }
        return SupplierResponse.builder()
                .id(supplier.getId())
                .name(supplier.getName())
                .phone(supplier.getPhone())
                .address(supplier.getAddress())
                .taxCode(supplier.getTaxCode())
                .contactPerson(supplier.getContactPerson())
                .owedEmptyQty(supplier.getOwedEmptyQty())
                .isActive(supplier.getIsActive())
                .createdAt(supplier.getCreatedAt())
                .build();
    }
}
