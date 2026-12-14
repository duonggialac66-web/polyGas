package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.DeliveryShiftStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * DTO trả về thông tin đầy đủ của ca giao hàng (chuyến giao),
 * bao gồm phiếu bàn giao, danh sách đơn hàng, báo cáo giao gas và các tổng hợp cuối ca.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryShiftResponse {

    private UUID id;
    private String code;

    private UUID shipperId;
    private String shipperName;
    private String shipperUsername;
    private String shipperPhone;

    private UUID createdById;
    private String createdByName;

    private LocalDate deliveryDate;

    private DeliveryShiftStatus status;
    private String statusLabel;

    private String notes;
    private String reportNote;
    private String adjustmentReason;

    private LocalDateTime confirmedAt;
    private LocalDateTime reportedAt;
    private LocalDateTime approvedAt;

    private UUID approvedById;
    private String approvedByName;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    @Builder.Default
    private List<ShiftHandoverItemResponse> handoverItems = new ArrayList<>();

    @Builder.Default
    private List<CustomerOrderResponse> orders = new ArrayList<>();

    @Builder.Default
    private List<DeliveryReportResponse> reports = new ArrayList<>();

    // ===== Tổng hợp báo cáo cuối ca =====
    private Integer totalOrders;
    private Integer successOrders;
    private Integer failedOrders;
    private Integer pendingOrders;
    private Integer totalHandoverQuantity;
    private Integer totalDeliveredCylinders;
    private Integer totalEmptyReturned;
    private Integer totalDamagedEmpty;
    private Integer totalRemainingQuantity;
    private Double totalOrderAmount;
    private Double totalMoneyCollected;
}
