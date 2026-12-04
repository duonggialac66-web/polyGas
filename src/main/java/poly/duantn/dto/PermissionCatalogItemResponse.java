package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * DTO mô tả một quyền hạn trong giới hạn hệ thống mà Admin có thể phân cho Quản lý
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PermissionCatalogItemResponse {
    private String code;
    private String label;
    private String description;
}
