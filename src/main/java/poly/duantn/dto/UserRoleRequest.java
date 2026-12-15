package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserRoleRequest {
    @NotNull(message = "ID vai trò không được để trống")
    private UUID roleId;

    private LocalDateTime validFrom;
    private LocalDateTime validTo;
    private String reason;
}
