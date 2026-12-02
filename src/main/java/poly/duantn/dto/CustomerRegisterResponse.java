package poly.duantn.dto;

import lombok.*;

/**
 * DTO phản hồi sau khi Khách hàng đăng ký thành công (kèm token đăng nhập tức thì)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerRegisterResponse {

    private String token;
    private Long expiresIn;
    private UserResponse user;
    private CustomerResponse customer;
}
