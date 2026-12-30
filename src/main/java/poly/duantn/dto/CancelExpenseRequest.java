package poly.duantn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request hủy khoản chi phí (soft-cancel, bắt buộc nhập lý do).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CancelExpenseRequest {

    @NotBlank(message = "Vui lòng nhập lý do hủy khoản chi phí")
    @Size(max = 500, message = "Lý do hủy không được vượt quá 500 ký tự")
    private String reason;
}
