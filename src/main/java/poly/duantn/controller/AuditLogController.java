package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.AuditLogResponse;
import poly.duantn.entity.AuditLog;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuditLogService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Phase 6B - P6B-2: API tra cứu nhật ký kiểm toán.
 *
 * <p>Chỉ có endpoint đọc; không có API sửa/xóa để bảo toàn vết kiểm toán.</p>
 */
@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
@Slf4j
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    @RequirePermission(PermissionCode.AUDIT_LOG_VIEW)
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> search(
            @RequestParam(required = false) String actionCode,
            @RequestParam(required = false) String entityType,
            @RequestParam(required = false) UUID entityId,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime from,
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime to
    ) {
        List<AuditLog> logs = auditLogService.search(actionCode, entityType, entityId, from, to);
        List<AuditLogResponse> response = logs.stream().map(AuditLogResponse::fromEntity).toList();
        return ResponseEntity.ok(ApiResponse.ok(response, "Lấy nhật ký kiểm toán thành công"));
    }
}
