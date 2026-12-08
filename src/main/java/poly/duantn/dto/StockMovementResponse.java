package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Response DTO cho biểu đồ xuất/nhập kho 12 tháng theo chiều FULL / EMPTY (T3.2)
 * GET /api/v1/reports/stock-movement?containerType=&months=12
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockMovementResponse {

    private String containerType;
    private Integer months;
    private String unit;
    private String dataSource; // "STOCK_TRANSACTIONS" | "DERIVED_FROM_ORDERS"
    private String dataSourceNote;

    @Builder.Default
    private List<StockMovementMonthDto> series = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class StockMovementMonthDto {
        private String month;         // YYYY-MM
        private String label;         // MM/YYYY
        private Integer inboundFull;
        private Integer outboundFull;
        private Integer inboundEmpty;
        private Integer outboundEmpty;
    }
}
