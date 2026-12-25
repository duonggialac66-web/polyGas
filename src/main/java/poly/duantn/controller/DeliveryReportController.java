package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.aspect.Audit;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.dto.DeliveryReportResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.DeliveryReportService;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/shipper/delivery-reports")
@RequiredArgsConstructor
public class DeliveryReportController {

    private final DeliveryReportService deliveryReportService;

    /**
     * Tạo phiếu báo cáo giao gas mới
     */
    @PostMapping
    @RequirePermission(PermissionCode.DELIVERY_RESULT_UPDATE)
    @Audit(action = "DELIVERY_REPORT_CREATE", entity = "DeliveryReport")
    public ResponseEntity<ApiResponse<DeliveryReportResponse>> createReport(
            @Valid @RequestBody DeliveryReportRequest request,
            Authentication authentication) {
        String username = authentication.getName();
        DeliveryReportResponse report = deliveryReportService.createReport(request, username);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok(report, "Tạo báo cáo giao gas thành công"));
    }

    /**
     * Lấy danh sách báo cáo giao gas của shipper hiện tại
     */
    @GetMapping("/my-reports")
    @RequirePermission(PermissionCode.DRIVER_OWN_DELIVERIES_VIEW)
    public ResponseEntity<ApiResponse<List<DeliveryReportResponse>>> getMyReports(
            Authentication authentication) {
        String username = authentication.getName();
        List<DeliveryReportResponse> reports = deliveryReportService.getMyReports(username);
        return ResponseEntity.ok(ApiResponse.ok(reports));
    }

    /**
     * Lấy chi tiết một báo cáo giao gas
     */
    @GetMapping("/{reportId}")
    @RequirePermission(PermissionCode.DELIVERY_REPORT_VIEW)
    public ResponseEntity<ApiResponse<DeliveryReportResponse>> getReportById(
            @PathVariable UUID reportId) {
        DeliveryReportResponse report = deliveryReportService.getReportById(reportId);
        return ResponseEntity.ok(ApiResponse.ok(report));
    }

    /**
     * Admin: Lấy tất cả báo cáo giao gas với bộ lọc (ngày, nhân viên)
     * GET /api/v1/shipper/delivery-reports/all?employeeId=&reportDate=&fromDate=&toDate=
     */
    @GetMapping("/all")
    @RequirePermission(PermissionCode.DELIVERY_REPORT_VIEW)
    public ResponseEntity<ApiResponse<List<DeliveryReportResponse>>> getAllReports(
            @RequestParam(required = false) UUID employeeId,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate reportDate,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate fromDate,
            @RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate toDate
    ) {
        List<DeliveryReportResponse> reports = deliveryReportService.getAllReportsFiltered(employeeId, reportDate, fromDate, toDate);
        return ResponseEntity.ok(ApiResponse.ok(reports, "Lấy danh sách báo cáo thành công"));
    }

    /**
     * Lấy các phiếu báo cáo giao gas theo mã đơn đặt hàng
     */
    @GetMapping("/order/{orderId}")
    @RequirePermission(PermissionCode.DELIVERY_REPORT_VIEW)
    public ResponseEntity<ApiResponse<List<DeliveryReportResponse>>> getReportsByOrder(
            @PathVariable UUID orderId) {
        List<DeliveryReportResponse> reports = deliveryReportService.getReportsByOrder(orderId);
        return ResponseEntity.ok(ApiResponse.ok(reports));
    }
}

