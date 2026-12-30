package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.enums.DeliveryResult;
import poly.duantn.entity.enums.PaymentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO dữ liệu trả về thông tin phiếu báo cáo giao gas hoàn chỉnh
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryReportResponse {

    private UUID id;
    private UUID employeeId;
    private String employeeName;
    private UUID customerId;
    private String customerName;
    private UUID inventoryId;
    private String containerType;
    private UUID customerOrderId;
    private Integer quantity;
    private Integer emptyReturnedQty;
    private Integer damagedEmptyQty;
    private Double unitPrice;
    private Double total;
    private Double actualReceived;
    private Double cashReceived;
    private Double transferReceived;
    private Double remainingDebt;
    private Integer returnedShells;
    private Integer debtShells;
    private String shellStatus;
    private PaymentStatus paymentStatus;
    private DeliveryResult deliveryResult;
    private String deliveryResultLabel;
    private String failureReason;
    private String notes;
    private String receiptUrl;
    private LocalDate reportDate;
    private LocalDateTime createdAt;

    /**
     * Chuyển đổi từ DeliveryReport entity sang DeliveryReportResponse DTO
     * Có kiểm tra an toàn cho các liên kết Lazy Hibernate Proxy
     */
    public static DeliveryReportResponse fromEntity(DeliveryReport report) {
        if (report == null) {
            return null;
        }

        int qty = (report.getQuantity() != null) ? report.getQuantity() : 0;
        int emptyReturned = (report.getEmptyReturnedQty() != null) ? report.getEmptyReturnedQty() : 0;
        int damagedEmpty = (report.getDamagedEmptyQty() != null) ? report.getDamagedEmptyQty() : 0;
        double total = (report.getTotal() != null) ? report.getTotal() : 0.0;
        double actual = (report.getActualReceived() != null) ? report.getActualReceived() : 0.0;
        double cashReceived;
        double transferReceived;
        if (report.getCashReceived() != null || report.getTransferReceived() != null) {
            cashReceived = report.getCashReceived() != null ? report.getCashReceived() : 0.0;
            transferReceived = report.getTransferReceived() != null ? report.getTransferReceived() : 0.0;
        } else if (report.getPaymentStatus() == PaymentStatus.TRANSFER) {
            // Dữ liệu cũ: phiếu chuyển khoản chỉ lưu tổng thực nhận.
            cashReceived = 0.0;
            transferReceived = actual;
        } else {
            cashReceived = actual;
            transferReceived = 0.0;
        }
        double remainingDebt = Math.max(0.0, total - actual);
        int debtShells = Math.max(0, qty - emptyReturned - damagedEmpty);
        String shellStatus = debtShells == 0 ? "RETURNED" : "DEBT";

        UUID employeeId = null;
        String employeeName = "Nhân viên giao gas";
        try {
            if (report.getEmployee() != null) {
                employeeId = report.getEmployee().getId();
                if (report.getEmployee().getName() != null) {
                    employeeName = report.getEmployee().getName();
                }
            }
        } catch (Exception e) {
            if (report.getEmployee() != null) {
                employeeId = report.getEmployee().getId();
            }
        }

        UUID customerId = null;
        try {
            if (report.getCustomer() != null) {
                customerId = report.getCustomer().getId();
            }
        } catch (Exception ignored) {
        }

        UUID inventoryId = null;
        String containerType = "Bình gas tiêu chuẩn";
        try {
            if (report.getInventory() != null) {
                inventoryId = report.getInventory().getId();
                if (report.getInventory().getContainerType() != null) {
                    containerType = report.getInventory().getContainerType();
                }
            }
        } catch (Exception ignored) {
        }

        return DeliveryReportResponse.builder()
                .id(report.getId())
                .employeeId(employeeId)
                .employeeName(employeeName)
                .customerId(customerId)
                .customerName(report.getCustomerName())
                .inventoryId(inventoryId)
                .containerType(containerType)
                .customerOrderId(report.getCustomerOrderId())
                .quantity(qty)
                .emptyReturnedQty(emptyReturned)
                .damagedEmptyQty(damagedEmpty)
                .unitPrice(report.getUnitPrice())
                .total(total)
                .actualReceived(actual)
                .cashReceived(cashReceived)
                .transferReceived(transferReceived)
                .remainingDebt(remainingDebt)
                .returnedShells(emptyReturned)
                .debtShells(debtShells)
                .shellStatus(shellStatus)
                .paymentStatus(report.getPaymentStatus())
                .deliveryResult(report.getDeliveryResult() != null
                        ? report.getDeliveryResult() : DeliveryResult.DELIVERED)
                .deliveryResultLabel((report.getDeliveryResult() != null
                        ? report.getDeliveryResult() : DeliveryResult.DELIVERED).getLabel())
                .failureReason(report.getFailureReason())
                .notes(report.getNotes())
                .receiptUrl(report.getReceiptUrl())
                .reportDate(report.getReportDate())
                .createdAt(report.getCreatedAt())
                .build();
    }
}
