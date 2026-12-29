package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.AuditLogResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.exception.BadRequestException;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuditLogService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.UUID;

/**
 * REST Controller tra cứu Nhật ký kiểm toán chỉ đọc (/api/v1/audit-logs).
 *
 * <p>Tuyệt đối không cung cấp endpoint POST/PUT/PATCH/DELETE để bảo đảm tính
 * bất biến của bảng {@code dbo.nhat_ky_kiem_toan}.</p>
 */
@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@Slf4j
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @RequirePermission(PermissionCode.AUDIT_LOG_VIEW)
    public ResponseEntity<ApiResponse<PageResponse<AuditLogResponse>>> searchAuditLogs(
            @RequestParam(required = false) UUID actorUserId,
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String actionCode,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(required = false) String from,
            @RequestParam(required = false) String to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        LocalDateTime fromDateTime = parseDateTimeBoundary(from, true);
        LocalDateTime toDateTime = parseDateTimeBoundary(to, false);
        if (fromDateTime != null && toDateTime != null && fromDateTime.isAfter(toDateTime)) {
            throw new BadRequestException("Khoảng thời gian không hợp lệ: 'from' phải trước 'to'");
        }

        PageResponse<AuditLogResponse> result = auditLogService.searchPaged(
                actorUserId, actor, actionCode, entityType, entityId,
                fromDateTime, toDateTime, page, size);
        return ResponseEntity.ok(ApiResponse.ok(
                result,
                "Lấy nhật ký kiểm toán thành công (" + result.getTotalElements() + " bản ghi)"));
    }

    private LocalDateTime parseDateTimeBoundary(String raw, boolean startOfDay) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String trimmed = raw.trim();
        try {
            if (trimmed.length() == 10) {
                LocalDate date = LocalDate.parse(trimmed);
                return startOfDay ? date.atStartOfDay() : date.atTime(LocalTime.MAX);
            }
            return LocalDateTime.parse(trimmed);
        } catch (Exception ex) {
            throw new BadRequestException("Định dạng thời gian không hợp lệ (hỗ trợ yyyy-MM-dd hoặc ISO-8601): " + raw);
        }
    }
}
