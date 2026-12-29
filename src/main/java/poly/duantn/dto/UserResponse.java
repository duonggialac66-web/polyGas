package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO dữ liệu nhân viên trả về cho Frontend (không chứa mật khẩu)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserResponse {

    private UUID id;
    private String name;
    private String username;
    private Role role;
    private String phone;
    private LocalDate startDate;
    private UserStatus status;
    private String lockReason;
    private Double baseSalary;
    private String avatarUrl;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    
    // Dynamic role names & display names from UserRole -> RoleDefinition table (for RBAC UI)
    private java.util.List<String> roleNames;
    private java.util.List<String> roleDisplayNames;

    public static UserResponse fromEntity(User user) {
        if (user == null) return null;
        return UserResponse.builder()
                .id(user.getId())
                .name(user.getName())
                .username(user.getUsername())
                .role(user.getRole())
                .phone(user.getPhone())
                .startDate(user.getStartDate())
                .status(user.getStatus())
                .lockReason(user.getLockReason())
                .baseSalary(user.getBaseSalary())
                .avatarUrl(user.getAvatarUrl())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}

