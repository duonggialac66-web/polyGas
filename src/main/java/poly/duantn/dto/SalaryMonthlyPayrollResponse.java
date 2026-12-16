package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Bảng lương tổng hợp toàn bộ nhân sự trong một tháng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryMonthlyPayrollResponse {

    private String month;
    private Boolean isFinalized;
    private LocalDateTime finalizedAt;
    private String finalizedBy;

    private UUID formulaId;
    private String formulaName;
    private String formulaExpression;

    private Integer employeeCount;
    private Double totalBaseSalary;
    private Double totalCommission;
    private Double totalBonus;
    private Double totalDeduction;
    private Double totalPayroll;
    private Double totalNetPayroll;

    private List<SalaryBreakdownResponse> employees;
}
