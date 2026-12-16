package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Chi tiết breakdown lương của một nhân viên trong tháng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryBreakdownResponse {

    private UUID id;
    private UUID employeeId;
    private String employeeName;
    private String employeeUsername;
    private String employeeRole;
    private String month;

    private Double baseSalary;
    private Double workDays;
    private Double overtime;
    private Double bonus;
    private Double deduction;

    private Integer totalCylindersDelivered;
    private Double commissionTotal;
    private List<SalaryCommissionItemResponse> commissionDetails;

    /** Lương gross theo công thức (trước khấu trừ). */
    private Double calculatedSalary;
    /** Thực lĩnh = calculatedSalary - deduction. */
    private Double netSalary;

    private UUID formulaId;
    private String formulaName;
    private String formulaExpression;

    private Boolean isFinalized;
    private LocalDateTime finalizedAt;
    private String finalizedBy;
    private LocalDateTime updatedAt;
}
