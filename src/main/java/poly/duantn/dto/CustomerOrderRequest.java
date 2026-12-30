package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * DTO nhận và bắt lỗi tạo mới / cập nhật đơn đặt gas của khách hàng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerOrderRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * ID khách hàng đặt đơn (nếu khách hàng tự đặt qua JWT thì có thể để null để tự lấy từ tài khoản)
     */
    private UUID customerId;

    /**
     * ID nhân viên được phân công giao hàng (tùy chọn)
     */
    private UUID assignedEmployeeId;

    @NotBlank(message = "Địa chỉ giao hàng không được để trống")
    @Size(min = 5, max = 500, message = "Địa chỉ giao hàng phải từ 5 đến 500 ký tự")
    private String deliveryAddress;

    private Double latitude;

    private Double longitude;

    @Size(max = 1000, message = "Ghi chú đơn hàng tối đa 1000 ký tự")
    private String notes;

    /**
     * Lý do sửa đổi đơn hàng (ghi vào lịch sử chỉnh sửa)
     */
    @Size(max = 500, message = "Lý do sửa đổi tối đa 500 ký tự")
    private String editReason;

    @NotEmpty(message = "Đơn đặt hàng phải có ít nhất 1 sản phẩm")
    @Valid
    @Builder.Default
    private List<CustomerOrderItemRequest> items = new ArrayList<>();
}
