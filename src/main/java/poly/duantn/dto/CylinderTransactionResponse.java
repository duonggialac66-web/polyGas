package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.CylinderTransaction;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.CylinderTransactionType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 4 - P4-4: Một dòng sổ giao dịch vỏ bình.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CylinderTransactionResponse {

    private UUID id;
    private UUID customerId;
    private String customerName;
    private UUID customerOrderId;
    private UUID inventoryId;
    private String cylinderType;
    private CylinderCondition condition;
    private String conditionLabel;
    private CylinderTransactionType type;
    private String typeLabel;
    private Integer quantity;
    private Double amount;
    private UUID recordedById;
    private String recordedByName;
    private LocalDateTime transactionTime;
    private String note;

    public static CylinderTransactionResponse fromEntity(CylinderTransaction tx) {
        if (tx == null) {
            return null;
        }
        return CylinderTransactionResponse.builder()
                .id(tx.getId())
                .customerId(tx.getCustomer() != null ? tx.getCustomer().getId() : null)
                .customerName(tx.getCustomer() != null ? tx.getCustomer().getName() : null)
                .customerOrderId(tx.getCustomerOrder() != null ? tx.getCustomerOrder().getId() : null)
                .inventoryId(tx.getInventory() != null ? tx.getInventory().getId() : null)
                .cylinderType(tx.getCylinderType())
                .condition(tx.getCondition())
                .conditionLabel(tx.getCondition() != null ? tx.getCondition().getLabel() : null)
                .type(tx.getType())
                .typeLabel(tx.getType() != null ? tx.getType().getLabel() : null)
                .quantity(tx.getQuantity())
                .amount(tx.getAmount())
                .recordedById(tx.getRecordedBy() != null ? tx.getRecordedBy().getId() : null)
                .recordedByName(tx.getRecordedBy() != null ? tx.getRecordedBy().getName() : null)
                .transactionTime(tx.getTransactionTime())
                .note(tx.getNote())
                .build();
    }
}
