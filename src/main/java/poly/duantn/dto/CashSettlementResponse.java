package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.enums.SettlementStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 3 - P3-4: Dữ liệu trả về của phiếu đối soát ca.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CashSettlementResponse {

    private UUID id;
    private UUID shipperId;
    private String shipperName;
    private LocalDate settlementDate;
    private Double expectedAmount;
    private Double collectedAmount;
    private Double submittedAmount;
    private Integer deliveryCount;
    private Double totalCollected;
    private Double totalTransfer;
    private Double totalExpenses;
    private Double difference;
    private String differenceLabel;
    private SettlementStatus status;
    private String statusLabel;
    private UUID confirmedById;
    private String confirmedByName;
    private LocalDateTime confirmedAt;
    private String note;
    private Integer paymentCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static CashSettlementResponse fromEntity(CashSettlement settlement) {
        if (settlement == null) {
            return null;
        }
        double difference = settlement.getDifference() != null ? settlement.getDifference() : 0.0;
        String differenceLabel;
        if (difference > 0) {
            differenceLabel = "Thừa " + formatMoney(difference);
        } else if (difference < 0) {
            differenceLabel = "Thiếu " + formatMoney(-difference);
        } else {
            differenceLabel = "Khớp";
        }

        return CashSettlementResponse.builder()
                .id(settlement.getId())
                .shipperId(settlement.getShipper() != null ? settlement.getShipper().getId() : null)
                .shipperName(settlement.getShipper() != null ? settlement.getShipper().getName() : null)
                .settlementDate(settlement.getSettlementDate())
                .expectedAmount(settlement.getExpectedAmount())
                .collectedAmount(settlement.getCollectedAmount())
                .submittedAmount(settlement.getSubmittedAmount())
                .deliveryCount(settlement.getDeliveryCount())
                .totalCollected(settlement.getTotalCollected())
                .totalTransfer(settlement.getTotalTransfer())
                .totalExpenses(settlement.getTotalExpenses())
                .difference(settlement.getDifference())
                .differenceLabel(differenceLabel)
                .status(settlement.getStatus())
                .statusLabel(settlement.getStatus() != null ? settlement.getStatus().getLabel() : null)
                .confirmedById(settlement.getConfirmedBy() != null ? settlement.getConfirmedBy().getId() : null)
                .confirmedByName(settlement.getConfirmedBy() != null ? settlement.getConfirmedBy().getName() : null)
                .confirmedAt(settlement.getConfirmedAt())
                .note(settlement.getNote())
                .paymentCount(settlement.getPayments() != null ? settlement.getPayments().size() : 0)
                .createdAt(settlement.getCreatedAt())
                .updatedAt(settlement.getUpdatedAt())
                .build();
    }

    private static String formatMoney(double amount) {
        return String.format("%,.0f", amount).replace(',', '.') + " ₫";
    }
}
