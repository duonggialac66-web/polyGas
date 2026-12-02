package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.DocumentChangeLogResponse;
import poly.duantn.service.DocumentChangeLogService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST Controller tra cứu Nhật Ký Thay Đổi Chứng Từ (/api/v1/change-logs)
 */
@RestController
@RequestMapping({"/api/v1/change-logs", "/api/v1/document-change-logs"})
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class DocumentChangeLogController {

    private final DocumentChangeLogService documentChangeLogService;

    /**
     * Lấy danh sách nhật ký thay đổi chứng từ (hỗ trợ lọc theo loại chứng từ, ID, hành động, người thực hiện, ngày, từ khóa)
     * GET /api/v1/change-logs
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<DocumentChangeLogResponse>>> getChangeLogs(
            @RequestParam(required = false) String documentType,
            @RequestParam(required = false) UUID documentId,
            @RequestParam(required = false) String actionType,
            @RequestParam(required = false) UUID performedById,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/change-logs - documentType={}, documentId={}, actionType={}",
                documentType, documentId, actionType);
        List<DocumentChangeLogResponse> logs = documentChangeLogService.getChangeLogs(
                documentType, documentId, actionType, performedById, fromDate, toDate, keyword
        );
        return ResponseEntity.ok(ApiResponse.ok(logs, "Lấy nhật ký thay đổi chứng từ thành công"));
    }

    /**
     * Xem chi tiết một bản ghi nhật ký thay đổi
     * GET /api/v1/change-logs/{id}
     */
    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<DocumentChangeLogResponse>> getChangeLogById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResponse.ok(
                documentChangeLogService.getChangeLogById(id),
                "Lấy chi tiết nhật ký thay đổi thành công"
        ));
    }

    /**
     * Lấy lịch sử thay đổi của một chứng từ cụ thể
     * GET /api/v1/change-logs/document/{documentType}/{documentId}
     */
    @GetMapping("/document/{documentType}/{documentId}")
    public ResponseEntity<ApiResponse<List<DocumentChangeLogResponse>>> getByDocument(
            @PathVariable String documentType,
            @PathVariable UUID documentId
    ) {
        List<DocumentChangeLogResponse> logs = documentChangeLogService.getChangeLogsByDocument(documentType, documentId);
        return ResponseEntity.ok(ApiResponse.ok(logs, "Lấy lịch sử thay đổi chứng từ thành công"));
    }
}
