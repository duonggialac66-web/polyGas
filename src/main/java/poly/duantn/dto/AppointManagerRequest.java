package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.Role;

import java.util.List;

/**
 * DTO cho Admin bổ nhiệm nhân viên làm Quản lý (MANAGER) kèm quyền giới hạn
 * hoặc miễn nhiệm Quản lý về lại Nhân viên (EMPLOYEE).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppointManagerRequest {

    @NotNull(message = "Vui lòng chọn chức vụ mới (MANAGER hoặc EMPLOYEE)")
    private Role role;

    private List<String> permissions;
}
