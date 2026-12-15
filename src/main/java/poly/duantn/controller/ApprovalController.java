package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.ApprovalDecisionRequest;
import poly.duantn.dto.ApprovalRequestResponse;
import poly.duantn.aspect.Audit;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.ApprovalType;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.ApprovalService;

import java.util.List;
import java.util.UUID;

/**
 * Phase 6B - P6B-4: API quản lý yêu cầu phê duyệt vượt ngưỡng.
 */
@RestController
@RequestMapping("/api/v1/approvals")
@RequiredArgsConstructor
@Slf4j
public class ApprovalController {

    private final ApprovalService approvalService;

    @GetMapping
    @RequirePermission(PermissionCode.APPROVAL_TASK_VIEW)
    public ResponseEntity<ApiResponse<List<ApprovalRequestResponse>>> search(
            @RequestParam(required = false) ApprovalStatus status,
            @RequestParam(required = false) ApprovalType type
    ) {
        List<ApprovalRequestResponse> list = approvalService.search(status, type);
        return ResponseEntity.ok(ApiResponse.ok(list, "Lấy danh sách yêu cầu phê duyệt thành công"));
    }

    @PostMapping("/{id}/approve")
    @RequirePermission(PermissionCode.APPROVAL_DECISION_SUBMIT)
    @Audit(action = "APPROVAL_APPROVE", entity = "ApprovalRequest")
    public ResponseEntity<ApiResponse<ApprovalRequestResponse>> approve(
            @PathVariable UUID id,
            @Valid @RequestBody ApprovalDecisionRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        ApprovalRequestResponse response = approvalService.approve(id, request.getComment(), username);
        return ResponseEntity.ok(ApiResponse.ok(response, "Phê duyệt yêu cầu thành công"));
    }

    @PostMapping("/{id}/reject")
    @RequirePermission(PermissionCode.APPROVAL_DECISION_SUBMIT)
    @Audit(action = "APPROVAL_REJECT", entity = "ApprovalRequest")
    public ResponseEntity<ApiResponse<ApprovalRequestResponse>> reject(
            @PathVariable UUID id,
            @Valid @RequestBody ApprovalDecisionRequest request,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        ApprovalRequestResponse response = approvalService.reject(id, request.getComment(), username);
        return ResponseEntity.ok(ApiResponse.ok(response, "Đã từ chối yêu cầu phê duyệt"));
    }
}
