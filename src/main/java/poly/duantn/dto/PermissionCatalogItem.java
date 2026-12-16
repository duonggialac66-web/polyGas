package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.enums.PermissionCode;

/**
 * Phase 6A - P6A-1: Item trong danh mục quyền hệ thống.
 *
 * <p>Trả về cho frontend đầy đủ {@code code}, {@code module} (nhóm nghiệp vụ) và
 * {@code description} để giao diện nhóm quyền theo đúng module mà backend định nghĩa,
 * thay vì tự suy đoán từ tên mã quyền.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PermissionCatalogItem {
    private String code;
    private String module;
    private String description;

    public static PermissionCatalogItem fromEnum(PermissionCode permission) {
        if (permission == null) {
            return null;
        }
        return PermissionCatalogItem.builder()
                .code(permission.name())
                .module(permission.getModule())
                .description(permission.getDescription())
                .build();
    }
}
