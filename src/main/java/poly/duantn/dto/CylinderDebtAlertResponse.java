package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Response DTO cho cảnh báo vỏ bình đang nợ của Nhà cung cấp & Khách hàng (T3.3)
 * GET /api/v1/reports/cylinder-debts
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CylinderDebtAlertResponse {

    private Integer totalSupplierDebtsCount;
    private Integer totalSupplierOwedEmpty;
    private Integer totalCustomerDebtsCount;
    private Integer totalCustomerOwedEmpty;

    @Builder.Default
    private List<SupplierCylinderDebtItem> supplierDebts = new ArrayList<>();

    @Builder.Default
    private List<CustomerCylinderDebtItem> customerDebts = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SupplierCylinderDebtItem {
        private UUID supplierId;
        private String supplierName;
        private String phone;
        private Integer owedEmptyQty;
        private String lastOrderCode;
        private LocalDate lastTransactionDate;
        private Long daysOutstanding;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class CustomerCylinderDebtItem {
        private UUID customerId;
        private String customerName;
        private String phone;
        private String customerTier;
        private Integer owedEmptyQty;
        private LocalDate lastReportDate;
        private LocalDateTime lastTransactionAt;
        private Long daysOutstanding;
    }
}
