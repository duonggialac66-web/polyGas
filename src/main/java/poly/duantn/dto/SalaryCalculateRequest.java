package poly.duantn.dto;

import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO yêu cầu tính lương hoặc chốt kỳ lương tháng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryCalculateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "Tháng lương phải đúng định dạng YYYY-MM (VD: 2026-11)")
    private String month;

    private UUID formulaId;
}
