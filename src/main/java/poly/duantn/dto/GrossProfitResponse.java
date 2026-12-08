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
 * Response DTO cho báo cáo lợi nhuận gộp theo sản phẩm (T3.1)
 * GET /api/v1/reports/gross-profit?from=&to=
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GrossProfitResponse {

    private LocalDate fromDate;
    private LocalDate toDate;
    private Integer totalQuantity;
    private Double totalRevenue;
    private Double totalCost;
    private Double totalGrossProfit;
    private Double grossMarginPercent;
    private Integer missingCostProductsCount;
    private Integer fallbackCostProductsCount;
    private String warningMessage;

    @Builder.Default
    private List<GrossProfitItemDto> items = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class GrossProfitItemDto {
        private UUID inventoryId;
        private String containerType;
        private Integer quantitySold;
        private Double revenue;
        private Double avgSellingPrice;
        private Double unitCost;
        private Double totalCost;
        private Double grossProfit;
        private Double marginPercent;
        private String costSource; // "SNAPSHOT" | "FALLBACK_PO_AVG" | "MISSING"
        private Boolean missingCost;
        private String warningMessage;
    }
}
