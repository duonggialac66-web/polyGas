package poly.duantn.dto;

import lombok.*;
import poly.duantn.entity.ApprovalRequest;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.ApprovalType;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalRequestResponse {

    private UUID id;
    private ApprovalType approvalType;
    private String approvalTypeLabel;
    private String entityType;
    private UUID entityId;
    private Double amount;
    private ApprovalStatus status;
    private String statusLabel;
    private UUID requesterId;
    private String requesterName;
    private String requestReason;
    private UUID approverId;
    private String approverName;
    private String approvalComment;
    private LocalDateTime requestedAt;
    private LocalDateTime resolvedAt;

    public static ApprovalRequestResponse fromEntity(ApprovalRequest req) {
        if (req == null) {
            return null;
        }
        UUID reqId = null;
        String reqName = null;
        try {
            if (req.getRequester() != null) {
                reqId = req.getRequester().getId();
                reqName = req.getRequester().getName();
            }
        } catch (Exception ignored) {
        }

        UUID appId = null;
        String appName = null;
        try {
            if (req.getApprover() != null) {
                appId = req.getApprover().getId();
                appName = req.getApprover().getName();
            }
        } catch (Exception ignored) {
        }

        return ApprovalRequestResponse.builder()
                .id(req.getId())
                .approvalType(req.getApprovalType())
                .approvalTypeLabel(req.getApprovalType() != null ? req.getApprovalType().getLabel() : null)
                .entityType(req.getEntityType())
                .entityId(req.getEntityId())
                .amount(req.getAmount())
                .status(req.getStatus())
                .statusLabel(req.getStatus() != null ? req.getStatus().getLabel() : null)
                .requesterId(reqId)
                .requesterName(reqName)
                .requestReason(req.getRequestReason())
                .approverId(appId)
                .approverName(appName)
                .approvalComment(req.getApprovalComment())
                .requestedAt(req.getRequestedAt())
                .resolvedAt(req.getResolvedAt())
                .build();
    }
}
