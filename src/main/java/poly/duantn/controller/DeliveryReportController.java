package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.service.DeliveryReportService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shipper/delivery-reports")
@RequiredArgsConstructor
@PreAuthorize("hasAnyRole('EMPLOYEE', 'ROLE_EMPLOYEE')")
public class DeliveryReportController {

    private final DeliveryReportService deliveryReportService;

    /**
     * Tạo phiếu báo cáo giao gas mới
     */
    @PostMapping
    public ResponseEntity<ApiResponse<DeliveryReportResponse>> createReport(
            @Valid @RequestBody DeliveryReportRequest request,
            Authentication authentication) {
        String username = authentication.getName();
        DeliveryReportResponse report = deliveryReportService.createReport(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo báo cáo giao gas thành công", report));
    }

    /**
     * Lấy danh sách báo cáo giao gas của shipper hiện tại
     */
    @GetMapping("/my-reports")
    public ResponseEntity<ApiResponse<List<DeliveryReportResponse>>> getMyReports(
            Authentication authentication) {
        String username = authentication.getName();
        List<DeliveryReportResponse> reports = deliveryReportService.getMyReports(username);
        return ResponseEntity.ok(ApiResponse.success(reports));
    }

    /**
     * Lấy chi tiết một báo cáo giao gas
     */
    @GetMapping("/{reportId}")
    public ResponseEntity<ApiResponse<DeliveryReportResponse>> getReportById(
            @PathVariable UUID reportId) {
        DeliveryReportResponse report = deliveryReportService.getReportById(reportId);
        return ResponseEntity.ok(ApiResponse.success(report));
    }
}
