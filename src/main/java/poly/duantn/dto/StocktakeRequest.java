package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.StocktakeStatus;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * DTO nhận dữ liệu tạo mới / cập nhật phiếu kiểm kê kho
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StocktakeRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 50, message = "Mã phiếu kiểm kê tối đa 50 ký tự")
    private String stocktakeCode;

    /**
     * ID người lập phiếu (nếu null sẽ tự lấy từ tài khoản đang đăng nhập)
     */
    private UUID createdById;

    private LocalDate stocktakeDate;

    private StocktakeStatus status;

    @Size(max = 1000, message = "Ghi chú phiếu kiểm kê tối đa 1000 ký tự")
    private String notes;

    /**
     * Lý do chỉnh sửa phiếu (dùng ghi nhật ký DocumentChangeLog)
     */
    @Size(max = 1000, message = "Lý do thay đổi tối đa 1000 ký tự")
    private String reason;

    @NotEmpty(message = "Phiếu kiểm kê phải có ít nhất 1 loại bình")
    @Valid
    @Builder.Default
    private List<StocktakeItemRequest> items = new ArrayList<>();
}
