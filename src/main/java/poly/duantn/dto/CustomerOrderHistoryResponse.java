package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.CustomerOrderHistory;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerOrderHistoryResponse {

    private UUID id;
    private UUID orderId;
    private String action;
    private String actionLabel;
    private String previousStatus;
    private String newStatus;
    private UUID performedById;
    private String performedByName;
    private String performedByRole;
    private LocalDateTime occurredAt;
    private LocalDateTime confirmedAt;
    private String reason;
    private String oldDataJson;
    private String newDataJson;
    private String note;

    public static CustomerOrderHistoryResponse fromEntity(CustomerOrderHistory entity) {
        if (entity == null) {
            return null;
        }
        UUID orderId = entity.getCustomerOrder() != null ? entity.getCustomerOrder().getId() : null;
        return CustomerOrderHistoryResponse.builder()
                .id(entity.getId())
                .orderId(orderId)
                .action(entity.getAction())
                .actionLabel(labelForAction(entity.getAction()))
                .previousStatus(entity.getPreviousStatus())
                .newStatus(entity.getNewStatus())
                .performedById(entity.getPerformedById())
                .performedByName(entity.getPerformedByName())
                .performedByRole(entity.getPerformedByRole())
                .occurredAt(entity.getOccurredAt())
                .confirmedAt(entity.getConfirmedAt())
                .reason(entity.getReason())
                .oldDataJson(entity.getOldDataJson())
                .newDataJson(entity.getNewDataJson())
                .note(entity.getNote())
                .build();
    }

    private static String labelForAction(String action) {
        if (action == null) return "Cập nhật";
        return switch (action) {
            case "CREATED" -> "Lập phiếu đặt hàng";
            case "UPDATED" -> "Sửa đổi phiếu đặt hàng";
            case "QUOTED_APPROVED" -> "Báo giá & Duyệt đơn";
            case "ASSIGNED" -> "Phân công shipper";
            case "ACCEPTED" -> "Shipper nhận đơn bắt đầu giao";
            case "REJECTED_BY_SHIPPER" -> "Shipper hoàn trả / từ chối nhận đơn";
            case "COMPLETED" -> "Xác nhận giao đủ & hoàn thành";
            case "PARTIAL_OR_DAMAGED" -> "Xác nhận giao thiếu / hư hỏng";
            case "FAILED" -> "Xác nhận giao thất bại / hoàn hàng";
            case "CANCELLED" -> "Hủy đơn đặt hàng";
            case "CUSTOMER_REJECTED" -> "Khách hàng từ chối báo giá";
            case "DEBT_COLLECTED" -> "Thu hồi công nợ từ đơn hàng";
            default -> action;
        };
    }
}
