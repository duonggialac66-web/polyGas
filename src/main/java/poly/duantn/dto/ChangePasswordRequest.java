package poly.duantn.dto;

import lombok.Data;

/**
 * DTO đổi mật khẩu tự phục vụ: phải xác nhận mật khẩu hiện tại.
 */
@Data
public class ChangePasswordRequest {

    private String currentPassword;

    private String newPassword;
}
