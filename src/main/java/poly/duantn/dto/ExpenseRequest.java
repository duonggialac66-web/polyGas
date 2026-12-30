package poly.duantn.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Request payload cho nhân viên/shipper ghi nhận chi phí vận hành trong ngày
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseRequest {

    /**
     * @deprecated Bị bỏ qua hoàn toàn ở backend. Người tạo/người chi luôn được
     * xác định từ tài khoản đang đăng nhập để tránh giả mạo.
     */
    @Deprecated
    private UUID employeeId;

    @NotNull(message = "Vui lòng chọn loại chi phí")
    private UUID categoryId;

    private LocalDate expenseDate;

    @NotBlank(message = "Mô tả chi phí (xăng xe, ăn trưa...) không được để trống")
    @Size(max = 500, message = "Mô tả chi phí không được vượt quá 500 ký tự")
    private String description;

    @NotNull(message = "Số tiền không được để trống")
    @DecimalMin(value = "0.01", inclusive = true, message = "Số tiền phải lớn hơn 0")
    private Double amount;

    @Size(max = 2000, message = "Ghi chú không được vượt quá 2000 ký tự")
    private String notes;

    @Size(max = 500, message = "Đường dẫn ảnh chứng từ không được vượt quá 500 ký tự")
    private String receiptImageUrl;
}
