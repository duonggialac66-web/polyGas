package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.EmployeeLocation;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO trả về thông tin vị trí GPS trực tiếp của Shipper (tránh lỗi LazyInitializationException & lộ mật khẩu)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EmployeeLocationResponse {

    private UUID id;
    private UUID employeeId;
    private String employeeName;
    private String employeeUsername;
    private String employeePhone;
    private Double latitude;
    private Double longitude;
    private String availabilityStatus;
    private Integer activeOrdersCount;
    private LocalDateTime updatedAt;

    public static EmployeeLocationResponse fromEntity(EmployeeLocation location) {
        if (location == null) {
            return null;
        }
        return EmployeeLocationResponse.builder()
                .id(location.getId())
                .employeeId(location.getEmployee() != null ? location.getEmployee().getId() : null)
                .employeeName(location.getEmployee() != null ? location.getEmployee().getName() : null)
                .employeeUsername(location.getEmployee() != null ? location.getEmployee().getUsername() : null)
                .employeePhone(location.getEmployee() != null ? location.getEmployee().getPhone() : null)
                .latitude(location.getLatitude())
                .longitude(location.getLongitude())
                .availabilityStatus(location.getAvailabilityStatus())
                .activeOrdersCount(location.getActiveOrdersCount())
                .updatedAt(location.getUpdatedAt())
                .build();
    }
}
