package poly.duantn.dto;

import lombok.Data;
import poly.duantn.entity.enums.Role;

@Data
public class RegisterRequest {
    private String username;
    private String password;
    private String name;
    private String phone;
    private String address;
    private String customerTier;
    private Role role;
}
