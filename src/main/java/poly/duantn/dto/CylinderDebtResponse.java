package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.CylinderDebt;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 4 - P4-4: Dòng công nợ vỏ của khách hàng theo loại bình.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CylinderDebtResponse {

    private UUID id;
    private UUID customerId;
    private String customerName;
    private String cylinderType;
    private Integer debtQuantity;
    private String debtLabel;
    private LocalDateTime lastUpdated;

    public static CylinderDebtResponse fromEntity(CylinderDebt debt) {
        if (debt == null) {
            return null;
        }
        int quantity = debt.getDebtQuantity() != null ? debt.getDebtQuantity() : 0;
        String label;
        if (quantity > 0) {
            label = "Khách đang nợ " + quantity + " vỏ";
        } else if (quantity < 0) {
            label = "Khách trả thừa " + (-quantity) + " vỏ";
        } else {
            label = "Không nợ vỏ";
        }
        return CylinderDebtResponse.builder()
                .id(debt.getId())
                .customerId(debt.getCustomer() != null ? debt.getCustomer().getId() : null)
                .customerName(debt.getCustomer() != null ? debt.getCustomer().getName() : null)
                .cylinderType(debt.getCylinderType())
                .debtQuantity(quantity)
                .debtLabel(label)
                .lastUpdated(debt.getLastUpdated())
                .build();
    }
}
