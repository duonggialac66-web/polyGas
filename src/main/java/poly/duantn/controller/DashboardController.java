package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.DashboardSummaryResponse;
import poly.duantn.service.DashboardService;

import java.time.LocalDate;

/**
 * REST Controller cung cấp số liệu thực cho Dashboard tổng quan (T3.5)
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Slf4j
public class DashboardController {

    private final DashboardService dashboardService;

    /**
     * GET /api/v1/dashboard/summary?date=YYYY-MM-DD
     */
    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<DashboardSummaryResponse>> getSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        log.info("API GET /api/v1/dashboard/summary - date: {}", date);
        DashboardSummaryResponse summary = dashboardService.getSummary(date);
        return ResponseEntity.ok(ApiResponse.ok(summary, "Lấy số liệu Dashboard thành công"));
    }
}
