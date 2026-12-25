package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoginResponse {
    private String token;
    private String username;
    private String name;
    private String role;
    private List<String> roleNames;
    private List<String> roleDisplayNames;
    private Long expiresIn;  // milliseconds — để frontend tính lúc nào token hết hạn
}
