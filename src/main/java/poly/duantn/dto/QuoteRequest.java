package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import lombok.*;

import java.io.Serializable;
import java.util.List;

/**
 * DTO admin gửi để báo giá cho đơn hàng đang ở trạng thái QUOTE_REQUESTED
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class QuoteRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "Danh sách báo giá không được để trống")
    @Valid
    private List<QuoteItemRequest> items;
}
