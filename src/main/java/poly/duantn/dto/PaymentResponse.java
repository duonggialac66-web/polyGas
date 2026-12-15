package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.Payment;
import poly.duantn.entity.enums.PaymentCollectionStatus;
import poly.duantn.entity.enums.PaymentMethod;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 3 - P3-4: Dữ liệu trả về của một giao dịch thu tiền COD.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PaymentResponse {

    private UUID id;
    private UUID orderId;
    private String orderCode;
    private UUID customerId;
    private String customerName;
    private Double amount;
    private PaymentMethod method;
    private String methodLabel;
    private PaymentCollectionStatus collectionStatus;
    private String collectionStatusLabel;
    private UUID collectedById;
    private String collectedByName;
    private LocalDateTime collectedAt;
    private UUID settlementId;
    private String referenceNumber;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static PaymentResponse fromEntity(Payment payment) {
        if (payment == null) {
            return null;
        }
        UUID orderId = null;
        String orderCode = null;
        if (payment.getCustomerOrder() != null) {
            orderId = payment.getCustomerOrder().getId();
            orderCode = payment.getCustomerOrder().getOrderCode();
        }
        UUID customerId = null;
        String customerName = null;
        if (payment.getCustomer() != null) {
            customerId = payment.getCustomer().getId();
            customerName = payment.getCustomer().getName();
        }
        UUID collectedById = null;
        String collectedByName = null;
        if (payment.getCollectedBy() != null) {
            collectedById = payment.getCollectedBy().getId();
            collectedByName = payment.getCollectedBy().getName();
        }
        return PaymentResponse.builder()
                .id(payment.getId())
                .orderId(orderId)
                .orderCode(orderCode)
                .customerId(customerId)
                .customerName(customerName)
                .amount(payment.getAmount())
                .method(payment.getMethod())
                .methodLabel(payment.getMethod() != null ? payment.getMethod().getLabel() : null)
                .collectionStatus(payment.getCollectionStatus())
                .collectionStatusLabel(payment.getCollectionStatus() != null
                        ? payment.getCollectionStatus().getLabel() : null)
                .collectedById(collectedById)
                .collectedByName(collectedByName)
                .collectedAt(payment.getCollectedAt())
                .settlementId(payment.getSettlement() != null ? payment.getSettlement().getId() : null)
                .referenceNumber(payment.getReferenceNumber())
                .note(payment.getNote())
                .createdAt(payment.getCreatedAt())
                .updatedAt(payment.getUpdatedAt())
                .build();
    }
}
