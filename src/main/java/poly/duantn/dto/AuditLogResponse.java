package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.AuditLog;

import java.time.LocalDateTime;
import java.util.UUID;

/** Phase 6B - P6B-2: DTO đọc nhật ký kiểm toán (chỉ trả về, không sửa/xóa). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogResponse {

    private UUID id;
    private UUID actorUserId;
    private String actionCode;
    private String entityType;
    private UUID entityId;
    private String beforeJson;
    private String afterJson;
    private String reason;
    private LocalDateTime occurredAt;
    private String source;
    private String correlationId;

    public static AuditLogResponse fromEntity(AuditLog log) {
        if (log == null) {
            return null;
        }
        return AuditLogResponse.builder()
                .id(log.getId())
                .actorUserId(log.getActorUserId())
                .actionCode(log.getActionCode())
                .entityType(log.getEntityType())
                .entityId(log.getEntityId())
                .beforeJson(log.getBeforeJson())
                .afterJson(log.getAfterJson())
                .reason(log.getReason())
                .occurredAt(log.getOccurredAt())
                .source(log.getSource())
                .correlationId(log.getCorrelationId())
                .build();
    }
}
