package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * DTO admin lập phiếu bàn giao hàng hóa cho shipper:
 * chọn shipper, ngày giao, các đơn hàng phân công và số lượng bình gas bàn giao.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryShiftRequest {

    @NotNull(message = "Vui lòng chọn shipper nhận bàn giao")
    private UUID shipperId;

    private LocalDate deliveryDate;

    @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự")
    private String notes;

    @NotEmpty(message = "Vui lòng chọn ít nhất một đơn hàng để phân công")
    @Builder.Default
    private List<UUID> orderIds = new ArrayList<>();

    @NotEmpty(message = "Phiếu bàn giao phải có ít nhất một loại bình gas")
    @Valid
    @Builder.Default
    private List<ShiftHandoverItemRequest> items = new ArrayList<>();
}
