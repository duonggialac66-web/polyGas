package poly.duantn.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Request tạo nhanh loại chi phí vận hành.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseCategoryRequest {

    @NotBlank(message = "Tên loại chi phí không được để trống")
    private String name;
}
