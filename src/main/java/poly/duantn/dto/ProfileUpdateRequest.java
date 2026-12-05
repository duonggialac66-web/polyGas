package poly.duantn.dto;

import lombok.Data;

/**
 * DTO cập nhật hồ sơ cá nhân (người dùng tự sửa thông tin của mình).
 * Không cho phép đổi username, role, lương, trạng thái — những field đó chỉ ADMIN được sửa.
 */
@Data
public class ProfileUpdateRequest {

    private String name;

    private String phone;

    private String avatarUrl;
}
