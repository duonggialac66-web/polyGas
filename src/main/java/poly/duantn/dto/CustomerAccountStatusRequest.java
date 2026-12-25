package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Payload khóa / mở khóa tài khoản đăng nhập Online của khách hàng.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerAccountStatusRequest {

    private String lockReason;
}
