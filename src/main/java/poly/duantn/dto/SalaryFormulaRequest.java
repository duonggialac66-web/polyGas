package poly.duantn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

/**
 * DTO nhận dữ liệu tạo mới / cập nhật công thức tính lương SpEL (chỉ ADMIN)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryFormulaRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private UUID id;

    @NotBlank(message = "Tên công thức không được để trống")
    @Size(max = 255, message = "Tên công thức tối đa 255 ký tự")
    private String name;

    @NotBlank(message = "Biểu thức SpEL không được để trống")
    @Size(max = 1000, message = "Biểu thức SpEL tối đa 1000 ký tự")
    private String formulaExpression;

    private Boolean isActive;

    private LocalDate effectiveDate;

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    private String description;
}
