package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * DTO trả về thông tin hoa hồng & ước tính/chốt lương cá nhân của shipper trong tháng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryMyCommissionResponse {

    private UUID employeeId;
    private String employeeName;
    private String employeeUsername;
    private String month;
    private Boolean isFinalized;
    private String statusLabel;
    private LocalDateTime finalizedAt;

    private Integer totalCylinders;
    private Double commissionTotal;
    private Double baseSalary;
    private Double workDays;
    private Double overtime;
    private Double bonus;
    private Double deduction;
    private Double estimatedSalary;
    private Double netSalary;
    private String formulaExpression;

    private List<SalaryCommissionItemResponse> items;
}
