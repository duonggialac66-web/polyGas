package poly.duantn.entity.enums;

import poly.duantn.exception.BadRequestException;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Danh mục quyền giới hạn trong hệ thống mà Admin có thể phân cho Nhân viên được bổ nhiệm làm Quản lý (MANAGER).
 * Lưu ý: Quản lý KHÔNG bao giờ có quyền tối cao của ADMIN (như tạo/xóa Admin hoặc tự bổ nhiệm quyền).
 */
public enum ManagerPermission {

    VIEW_DASHBOARD("Xem Tổng Quan & Thống Kê", "Xem biểu đồ doanh thu, sản lượng và số liệu tổng hợp Dashboard"),
    MANAGE_INVENTORY("Quản Lý Kho Gas", "Xem kho, nhập/xuất bình đầy, vỏ rỗng và cập nhật ngưỡng cảnh báo"),
    VIEW_REPORTS("Đối Soát Thu Chi & Báo Cáo", "Xem báo cáo giao gas, đối soát thu chi và sổ nợ toàn hệ thống"),
    MANAGE_CUSTOMERS("Quản Lý Khách Hàng & Giá Riêng", "Quản lý danh bạ khách hàng, nợ vỏ và thiết lập giá bán riêng"),
    MANAGE_ORDERS("Điều Phối Đơn Đặt Gas", "Xác nhận đơn đặt gas online, phân công shipper và cập nhật trạng thái đơn"),
    MANAGE_EMPLOYEES("Theo Dõi Nhân Sự (Chỉ Xem)", "Xem danh sách và theo dõi trạng thái nhân viên (không được tạo/xóa/bổ nhiệm)");

    private final String label;
    private final String description;

    ManagerPermission(String label, String description) {
        this.label = label;
        this.description = description;
    }

    public String getLabel() {
        return label;
    }

    public String getDescription() {
        return description;
    }

    public static ManagerPermission fromCode(String code) {
        if (code == null || code.trim().isEmpty()) {
            throw new BadRequestException("Mã quyền hạn không được để trống");
        }
        String normalized = code.trim().toUpperCase();
        for (ManagerPermission perm : values()) {
            if (perm.name().equals(normalized)) {
                return perm;
            }
        }
        throw new BadRequestException("Quyền hạn '" + code + "' không nằm trong giới hạn cho phép của hệ thống");
    }

    public static List<String> normalizeList(Collection<String> rawPermissions) {
        if (rawPermissions == null || rawPermissions.isEmpty()) {
            return Collections.emptyList();
        }
        Set<String> uniqueOrdered = new LinkedHashSet<>();
        for (String raw : rawPermissions) {
            if (raw != null && !raw.trim().isEmpty()) {
                uniqueOrdered.add(fromCode(raw).name());
            }
        }
        return new ArrayList<>(uniqueOrdered);
    }

    public static List<String> parseStorageString(String stored) {
        if (stored == null || stored.isBlank()) {
            return Collections.emptyList();
        }
        return Arrays.stream(stored.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .filter(s -> {
                    for (ManagerPermission p : values()) {
                        if (p.name().equalsIgnoreCase(s)) return true;
                    }
                    return false;
                })
                .map(String::toUpperCase)
                .distinct()
                .collect(Collectors.toList());
    }

    public static String toStorageString(Collection<String> permissions) {
        List<String> normalized = normalizeList(permissions);
        return normalized.isEmpty() ? null : String.join(",", normalized);
    }
}
