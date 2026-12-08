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
 * Response DTO cho báo cáo tổng hợp theo nhân viên theo tháng (T3.4)
 * GET /api/v1/reports/employees?month=YYYY-MM
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeePerformanceResponse {

    private String month;
    private LocalDate fromDate;
    private LocalDate toDate;
    private Boolean commissionAvailable;
    private String commissionNote;
    private Integer totalCylinders;
    private Double totalRevenue;
    private Integer totalDebtBills;

    @Builder.Default
    private List<EmployeePerformanceItem> employees = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class EmployeePerformanceItem {
        private UUID employeeId;
        private String employeeName;
        private String username;
        private Long deliveriesCount;
        private Integer totalCylinders;
        private Double totalRevenue;
        private Double actualReceived;
        private Long debtBillsCount;
        private Double debtAmount;
        private Double commissionEarned;
        private String commissionStatus;
    }
}
