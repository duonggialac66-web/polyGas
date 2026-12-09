package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.SalaryFormula;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO trả về thông tin công thức tính lương SpEL
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryFormulaResponse {

    private UUID id;
    private String name;
    private String formulaExpression;
    private Boolean isActive;
    private LocalDate effectiveDate;
    private String description;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static SalaryFormulaResponse fromEntity(SalaryFormula formula) {
        if (formula == null) {
            return null;
        }
        return SalaryFormulaResponse.builder()
                .id(formula.getId())
                .name(formula.getName())
                .formulaExpression(formula.getFormulaExpression())
                .isActive(formula.getIsActive())
                .effectiveDate(formula.getEffectiveDate())
                .description(formula.getDescription())
                .createdAt(formula.getCreatedAt())
                .updatedAt(formula.getUpdatedAt())
                .build();
    }
}
