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
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.DashboardService;

import java.time.LocalDate;
import java.util.Map;

/**
 * DashboardController cung cấp số liệu tổng hợp doanh nghiệp & tài chính từ SQL Server.
 * Bảo vệ bởi các quyền DASHBOARD_VIEW và FINANCIAL_DASHBOARD_VIEW.
 * Áp dụng masking dữ liệu nhạy cảm (costPrice, profit) qua SensitiveDataMasker trong DashboardServiceImpl.
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Slf4j
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/summary")
    @RequirePermission(PermissionCode.DASHBOARD_VIEW)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        Map<String, Object> summary = dashboardService.getSummary(startDate, endDate);
        return ResponseEntity.ok(ApiResponse.ok(summary, "Lấy dữ liệu tổng hợp dashboard thành công"));
    }

    @GetMapping("/financial")
    @RequirePermission(PermissionCode.FINANCIAL_DASHBOARD_VIEW)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFinancialDashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate
    ) {
        Map<String, Object> financial = dashboardService.getFinancial(startDate, endDate);
        return ResponseEntity.ok(ApiResponse.ok(financial, "Lấy dữ liệu dashboard tài chính thành công"));
    }
}
