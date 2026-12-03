package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.EmployeeLocationRequest;
import poly.duantn.dto.EmployeeLocationResponse;
import poly.duantn.entity.EmployeeLocation;
import poly.duantn.entity.User;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.EmployeeLocationRepository;
import poly.duantn.repository.UserRepository;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * REST Controller quản lý định vị GPS trực tiếp của nhân viên giao hàng (Shipper)
 * Endpoints:
 * - POST /api/v1/employee/location
 * - GET  /api/v1/admin/locations/live
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@Slf4j
public class EmployeeLocationController {

    private static final Set<String> VALID_STATUSES = Set.of("ONLINE", "BUSY", "OFFLINE");

    private final EmployeeLocationRepository employeeLocationRepository;
    private final UserRepository userRepository;

    /**
     * Shipper cập nhật tọa độ GPS hiện tại và trạng thái sẵn sàng nhận đơn
     * POST /api/v1/employee/location
     */
    @PostMapping("/employee/location")
    @Transactional
    public ResponseEntity<ApiResponse<EmployeeLocationResponse>> updateLocation(
            @Valid @RequestBody EmployeeLocationRequest request,
            Authentication authentication
    ) {
        User employee = resolveEmployee(request, authentication);

        EmployeeLocation location = employeeLocationRepository.findByEmployeeId(employee.getId())
                .orElseGet(() -> EmployeeLocation.builder()
                        .employee(employee)
                        .availabilityStatus("ONLINE")
                        .activeOrdersCount(0)
                        .build());

        location.setLatitude(request.getLatitude());
        location.setLongitude(request.getLongitude());

        if (request.getAvailabilityStatus() != null && !request.getAvailabilityStatus().isBlank()) {
            String normalizedStatus = request.getAvailabilityStatus().trim().toUpperCase();
            if (!VALID_STATUSES.contains(normalizedStatus)) {
                throw new BadRequestException("Trạng thái sẵn sàng không hợp lệ (chỉ chấp nhận: ONLINE, BUSY, OFFLINE)");
            }
            location.setAvailabilityStatus(normalizedStatus);
        }

        if (request.getActiveOrdersCount() != null) {
            location.setActiveOrdersCount(request.getActiveOrdersCount());
        }

        EmployeeLocation saved = employeeLocationRepository.save(location);
        log.info("Đã cập nhật vị trí GPS cho nhân viên {} ({}, {}) - {}",
                employee.getUsername(), saved.getLatitude(), saved.getLongitude(), saved.getAvailabilityStatus());

        return ResponseEntity.ok(ApiResponse.ok(
                EmployeeLocationResponse.fromEntity(saved),
                "Cập nhật vị trí GPS thành công"
        ));
    }

    /**
     * Admin xem danh sách vị trí GPS trực tiếp của toàn bộ Shipper
     * GET /api/v1/admin/locations/live
     */
    @GetMapping("/admin/locations/live")
    @Transactional(readOnly = true)
    public ResponseEntity<ApiResponse<List<EmployeeLocationResponse>>> getLiveLocations(
            @RequestParam(required = false) String status
    ) {
        List<EmployeeLocation> locations;
        if (status != null && !status.isBlank()) {
            String normalizedStatus = status.trim().toUpperCase();
            if (!VALID_STATUSES.contains(normalizedStatus)) {
                throw new BadRequestException("Trạng thái lọc không hợp lệ (chỉ chấp nhận: ONLINE, BUSY, OFFLINE)");
            }
            locations = employeeLocationRepository.findByAvailabilityStatusOrderByUpdatedAtDesc(normalizedStatus);
        } else {
            locations = employeeLocationRepository.findAllByOrderByUpdatedAtDesc();
        }

        List<EmployeeLocationResponse> responses = locations.stream()
                .map(EmployeeLocationResponse::fromEntity)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(
                responses,
                "Lấy danh sách vị trí GPS trực tiếp thành công"
        ));
    }

    private User resolveEmployee(EmployeeLocationRequest request, Authentication authentication) {
        if (request.getEmployeeId() != null) {
            return userRepository.findById(request.getEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "id", request.getEmployeeId()));
        }
        if (authentication != null && authentication.getName() != null) {
            return userRepository.findByUsername(authentication.getName())
                    .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "username", authentication.getName()));
        }
        throw new BadRequestException("Không xác định được nhân viên cập nhật vị trí GPS");
    }
}
