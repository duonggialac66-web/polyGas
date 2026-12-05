package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.EmployeeLocationRequest;
import poly.duantn.dto.EmployeeLocationResponse;
import poly.duantn.entity.EmployeeLocation;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.EmployeeLocationRepository;
import poly.duantn.repository.UserRepository;

import java.util.EnumSet;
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

    /** Trạng thái đơn được coi là "đang trong tay shipper" */
    private static final EnumSet<CustomerOrderStatus> ACTIVE_ORDER_STATUSES =
            EnumSet.of(CustomerOrderStatus.ASSIGNED, CustomerOrderStatus.DELIVERING);

    private final EmployeeLocationRepository employeeLocationRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final UserRepository userRepository;

    /**
     * Shipper cập nhật tọa độ GPS hiện tại và trạng thái sẵn sàng nhận đơn
     * POST /api/v1/employee/location
     */
    @PostMapping("/employee/location")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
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
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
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
                .map(this::withLiveOrderCount)
                .collect(Collectors.toList());

        return ResponseEntity.ok(ApiResponse.ok(
                responses,
                "Lấy danh sách vị trí GPS trực tiếp thành công"
        ));
    }

    /**
     * Ghi đè activeOrdersCount bằng số đơn thật đang nằm trong tay shipper
     * (cột lưu trong bảng có thể cũ vì app không tự đồng bộ)
     */
    private EmployeeLocationResponse withLiveOrderCount(EmployeeLocationResponse response) {
        if (response == null || response.getEmployeeId() == null) {
            return response;
        }
        long activeOrders = customerOrderRepository.countByAssignedEmployeeIdAndStatusIn(
                response.getEmployeeId(), ACTIVE_ORDER_STATUSES);
        response.setActiveOrdersCount((int) activeOrders);
        return response;
    }

    private User resolveEmployee(EmployeeLocationRequest request, Authentication authentication) {
        User current = null;
        if (authentication != null && authentication.getName() != null) {
            current = userRepository.findByUsername(authentication.getName()).orElse(null);
        }

        if (request.getEmployeeId() != null) {
            // Chỉ ADMIN mới được ghim vị trí thay cho nhân viên khác
            boolean admin = current != null && isAdmin(current, authentication);
            if (!admin && (current == null || !request.getEmployeeId().equals(current.getId()))) {
                throw new BadRequestException("Bạn chỉ được cập nhật vị trí GPS của chính mình");
            }
            return userRepository.findById(request.getEmployeeId())
                    .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "id", request.getEmployeeId()));
        }
        if (current != null) {
            return current;
        }
        throw new BadRequestException("Không xác định được nhân viên cập nhật vị trí GPS");
    }

    private boolean isAdmin(User user, Authentication authentication) {
        if (user.getRole() != null && "ADMIN".equals(user.getRole().name())) {
            return true;
        }
        if (authentication == null) {
            return false;
        }
        for (GrantedAuthority authority : authentication.getAuthorities()) {
            if ("ROLE_ADMIN".equals(authority.getAuthority())) {
                return true;
            }
        }
        return false;
    }
}
