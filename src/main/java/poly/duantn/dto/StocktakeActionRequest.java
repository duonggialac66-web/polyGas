package poly.duantn.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO nhận lý do khi chốt hoàn thành hoặc hủy phiếu kiểm kê
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StocktakeActionRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 1000, message = "Lý do tối đa 1000 ký tự")
    private String reason;
}
