package poly.duantn.dto;

import jakarta.validation.constraints.*;
import lombok.*;
import poly.duantn.entity.enums.CustomerTier;

import java.io.Serializable;

/**
 * DTO nhận và bắt lỗi dữ liệu đăng ký tài khoản Khách hàng mới
 * Toàn bộ Jakarta Bean Validation Constraints tập trung tại DTO này.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerRegisterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Tên đăng nhập không được để trống")
    @Size(min = 3, max = 100, message = "Tên đăng nhập phải từ 3 đến 100 ký tự")
    @Pattern(regexp = "^[a-zA-Z0-9._-]+$", message = "Tên đăng nhập chỉ được chứa chữ cái, số và các ký tự . _ -")
    private String username;

    @NotBlank(message = "Mật khẩu không được để trống")
    @Size(min = 6, max = 100, message = "Mật khẩu phải có ít nhất 6 ký tự")
    private String password;

    @NotBlank(message = "Họ tên hoặc tên cửa hàng/khách hàng không được để trống")
    @Size(min = 2, max = 255, message = "Tên khách hàng phải từ 2 đến 255 ký tự")
    private String name;

    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^0[35789][0-9]{8}$", message = "Số điện thoại phải gồm 10 chữ số hợp lệ (VD: 0908123456)")
    private String phone;

    @NotBlank(message = "Địa chỉ giao gas mặc định không được để trống")
    @Size(max = 500, message = "Địa chỉ giao hàng tối đa 500 ký tự")
    private String address;

    private Double latitude;

    private Double longitude;

    /**
     * Phân hạng khách hàng: LE (Khách lẻ) hoặc SI (Khách sỉ / Đại lý)
     */
    @Pattern(regexp = "^(LE|SI|le|si)?$", message = "Phân hạng khách hàng chỉ chấp nhận LE hoặc SI")
    @Builder.Default
    private String customerTier = "LE";

    @Size(max = 1000, message = "Ghi chú không được vượt quá 1000 ký tự")
    private String notes;

    /**
     * Chuẩn hóa phân hạng khách hàng qua Enum CustomerTier
     */
    public CustomerTier resolveTier() {
        return CustomerTier.fromValue(this.customerTier);
    }
}
