package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.DataScope;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RolePermissionRequest {
    @NotNull(message = "Mã quyền không được để trống")
    private PermissionCode permissionCode;

    private DataScope dataScope;
}
