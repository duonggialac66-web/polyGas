package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.DocumentChangeLog;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DTO trả về thông tin nhật ký thay đổi chứng từ (Audit Log)
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentChangeLogResponse {

    private UUID id;
    private UUID performedById;
    private String performedByName;
    private String performedByUsername;
    private String documentType;
    private UUID documentId;
    private String documentCode;
    private String actionType;
    private String reason;
    private String oldDataJson;
    private String newDataJson;
    private LocalDateTime createdAt;

    public static DocumentChangeLogResponse fromEntity(DocumentChangeLog log) {
        if (log == null) {
            return null;
        }

        UUID performedById = null;
        String performedByName = null;
        String performedByUsername = null;
        try {
            if (log.getPerformedBy() != null) {
                performedById = log.getPerformedBy().getId();
                performedByName = log.getPerformedBy().getName();
                performedByUsername = log.getPerformedBy().getUsername();
            }
        } catch (Exception ignored) {
        }

        return DocumentChangeLogResponse.builder()
                .id(log.getId())
                .performedById(performedById)
                .performedByName(performedByName)
                .performedByUsername(performedByUsername)
                .documentType(log.getDocumentType())
                .documentId(log.getDocumentId())
                .documentCode(log.getDocumentCode())
                .actionType(log.getActionType())
                .reason(log.getReason())
                .oldDataJson(log.getOldDataJson())
                .newDataJson(log.getNewDataJson())
                .createdAt(log.getCreatedAt())
                .build();
    }
}
