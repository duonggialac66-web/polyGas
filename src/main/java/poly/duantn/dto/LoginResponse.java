package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private UUID userId;
    private String token;
    private String username;
    private String name;
    private String role;
    private List<String> permissions;
    private Long expiresIn;  // milliseconds — để frontend tính lúc nào token hết hạn
}
