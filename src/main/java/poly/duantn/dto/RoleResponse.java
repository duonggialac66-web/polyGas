package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.RoleDefinition;
import poly.duantn.entity.enums.PermissionCode;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RoleResponse {
    private UUID id;
    private String code;
    private String name;
    private String description;
    private boolean systemRole;
    private Set<PermissionCode> permissions;
    private LocalDateTime createdAt;

    public static RoleResponse fromEntity(RoleDefinition role, Set<PermissionCode> permissions) {
        if (role == null) {
            return null;
        }
        return RoleResponse.builder()
                .id(role.getId())
                .code(role.getCode())
                .name(role.getName())
                .description(role.getDescription())
                .systemRole(role.isSystemRole())
                .permissions(permissions)
                .createdAt(role.getCreatedAt())
                .build();
    }
}
