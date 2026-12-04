package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

/**
 * DTO nhận dữ liệu tạo mới / cập nhật Nhà cung cấp
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "Tên nhà cung cấp không được để trống")
    @Size(max = 255, message = "Tên nhà cung cấp tối đa 255 ký tự")
    private String name;

    @Size(max = 20, message = "Số điện thoại tối đa 20 ký tự")
    private String phone;

    @Size(max = 500, message = "Địa chỉ tối đa 500 ký tự")
    private String address;

    @Size(max = 50, message = "Mã số thuế tối đa 50 ký tự")
    private String taxCode;

    @Size(max = 255, message = "Tên người liên hệ tối đa 255 ký tự")
    private String contactPerson;

    @Min(value = 0, message = "Số vỏ nợ NCC không được âm")
    private Integer owedEmptyQty;

    private Boolean isActive;
}
