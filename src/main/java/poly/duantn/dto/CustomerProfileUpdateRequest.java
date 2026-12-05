package poly.duantn.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO khách hàng tự cập nhật hồ sơ của chính mình (PUT /api/v1/customers/me)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerProfileUpdateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Tên khách hàng không được để trống")
    @Size(max = 255, message = "Tên khách hàng tối đa 255 ký tự")
    private String name;

    @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
    private String phone;

    @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
    private String address;

    private Double latitude;

    private Double longitude;

    @Size(max = 1000, message = "Ghi chú tối đa 1000 ký tự")
    private String notes;
}
