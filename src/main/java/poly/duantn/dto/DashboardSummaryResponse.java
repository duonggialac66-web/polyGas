package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Response DTO cho Dashboard tổng quan số liệu thực (T3.5)
 * GET /api/v1/dashboard/summary?date=
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DashboardSummaryResponse {

    private LocalDate date;
    private String month;

    private Double monthlyRevenue;
    private Double todayRevenue;
    private Double todayCollectedCash;
    private Double todayExpenses;

    private Long todayOrdersCount;
    private Long todayDeliveriesCount;
    private Integer todayDeliveredCylinders;

    private Double uncollectedDebtAmount;
    private Long uncollectedDebtCount;

    private Integer lowStockCount;

    @Builder.Default
    private List<LowStockItemDto> lowStockItems = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class LowStockItemDto {
        private UUID inventoryId;
        private String containerType;
        private Integer fullQuantity;
        private Integer emptyQuantity;
        private Integer warningThreshold;
    }
}
