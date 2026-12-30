package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;
import poly.duantn.entity.enums.CustomerOrderStatus;

import java.io.Serializable;
import java.util.UUID;

/**
 * DTO cập nhật trạng thái đơn đặt gas (Xác nhận, Phân công shipper, Đang giao, Hoàn thành, Hủy)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerOrderStatusRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Trạng thái đơn hàng mới không được để trống")
    private CustomerOrderStatus status;

    /**
     * ID shipper được phân công giao (dùng khi chuyển sang trạng thái ASSIGNED)
     */
    private UUID assignedEmployeeId;

    /**
     * Lý do hủy đơn (bắt buộc nhập khi trạng thái là CANCELLED)
     */
    @Size(max = 500, message = "Lý do hủy đơn tối đa 500 ký tự")
    private String cancelReason;

    /**
     * Ghi chú / lý do điều phối (dùng khi phân công hoặc hoàn trả đơn)
     */
    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String reason;
}
