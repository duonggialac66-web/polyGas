package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.DeliveryShiftStatus;

import java.time.LocalDate;
import java.util.UUID;

/**
 * DTO tổng hợp thông tin và hiệu suất giao hàng của từng shipper cho admin
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ShipperSummaryResponse {

    private UUID id;
    private String name;
    private String username;
    private String phone;
    private String status;
    private String avatarUrl;

    private UUID activeShiftId;
    private String activeShiftCode;
    private DeliveryShiftStatus activeShiftStatus;
    private String activeShiftStatusLabel;
    private LocalDate activeShiftDate;

    private long assignedOrderCount;
    private long deliveringOrderCount;
    private long completedOrderCount;
    private long failedOrderCount;
    private long totalShiftCount;
    private long deliveredCylinderCount;
    private Double totalMoneyCollected;
}
