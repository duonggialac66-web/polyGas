package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.AuditLog;
import poly.duantn.entity.User;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO chỉ đọc trả về bản ghi Nhật ký kiểm toán (dbo.nhat_ky_kiem_toan).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AuditLogResponse {

    private UUID id;
    private UUID actorUserId;
    private String actorUsername;
    private String actorName;
    private String actionCode;
    private String entityType;
    private UUID entityId;
    private String beforeJson;
    private String afterJson;
    private String reason;
    private LocalDateTime occurredAt;
    private String source;
    private String correlationId;

    public static AuditLogResponse fromEntity(AuditLog entry, User actor) {
        return AuditLogResponse.builder()
                .id(entry.getId())
                .actorUserId(entry.getActorUserId())
                .actorUsername(actor != null ? actor.getUsername() : null)
                .actorName(actor != null ? actor.getName() : null)
                .actionCode(entry.getActionCode())
                .entityType(entry.getEntityType())
                .entityId(entry.getEntityId())
                .beforeJson(entry.getBeforeJson())
                .afterJson(entry.getAfterJson())
                .reason(entry.getReason())
                .occurredAt(entry.getOccurredAt())
                .source(entry.getSource())
                .correlationId(entry.getCorrelationId())
                .build();
    }
}
