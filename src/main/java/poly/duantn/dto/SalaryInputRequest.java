package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO nhập biến số bảng lương hàng tháng cho nhân viên (ngày công, tăng ca, thưởng)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryInputRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Nhân viên (employeeId) không được để trống")
    private UUID employeeId;

    @NotBlank(message = "Tháng lương (YYYY-MM) không được để trống")
    @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "Tháng lương phải đúng định dạng YYYY-MM (VD: 2026-11)")
    private String month;

    @NotNull(message = "Số ngày công không được để trống")
    @Min(value = 0, message = "Số ngày công phải >= 0")
    private Double workDays;

    @NotNull(message = "Hệ số tăng ca không được để trống")
    @Min(value = 0, message = "Hệ số tăng ca phải >= 0")
    private Double overtime;

    @NotNull(message = "Thưởng/phụ cấp không được để trống")
    @Min(value = 0, message = "Thưởng/phụ cấp phải >= 0")
    private Double bonus;

    /**
     * Tổng tiền khấu trừ trong tháng (không bắt buộc). Mặc định giữ nguyên giá trị hiện có.
     */
    @Min(value = 0, message = "Khấu trừ phải >= 0")
    private Double deduction;
}
