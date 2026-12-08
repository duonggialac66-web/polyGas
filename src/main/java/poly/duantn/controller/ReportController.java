package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
import poly.duantn.service.ReportService;

import java.time.LocalDate;

/**
 * REST Controller cho nhóm Báo Cáo & Phân Tích Phase 3 (/api/v1/reports)
 */
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Slf4j
public class ReportController {

    private final ReportService reportService;

    /**
     * T3.1: Báo cáo lợi nhuận gộp theo sản phẩm
     * GET /api/v1/reports/gross-profit?from=&to=
     */
    @GetMapping("/gross-profit")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<GrossProfitResponse>> getGrossProfit(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        log.info("API GET /api/v1/reports/gross-profit - from: {}, to: {}", from, to);
        GrossProfitResponse response = reportService.getGrossProfit(from, to);
        return ResponseEntity.ok(ApiResponse.ok(response, "Lấy báo cáo lợi nhuận gộp thành công"));
    }

    /**
     * T3.2: Biểu đồ biến động xuất/nhập kho 12 tháng (FULL / EMPTY)
     * GET /api/v1/reports/stock-movement?containerType=&months=12
     */
    @GetMapping("/stock-movement")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
    public ResponseEntity<ApiResponse<StockMovementResponse>> getStockMovement(
            @RequestParam(required = false) String containerType,
            @RequestParam(defaultValue = "12") int months
    ) {
        log.info("API GET /api/v1/reports/stock-movement - containerType: {}, months: {}", containerType, months);
        StockMovementResponse response = reportService.getStockMovement(containerType, months);
        return ResponseEntity.ok(ApiResponse.ok(response, "Lấy biểu đồ xuất/nhập kho thành công"));
    }

    /**
     * T3.3: Cảnh báo vỏ bình còn nợ của Nhà cung cấp & Khách hàng
     * GET /api/v1/reports/cylinder-debts
     */
    @GetMapping("/cylinder-debts")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
    public ResponseEntity<ApiResponse<CylinderDebtAlertResponse>> getCylinderDebts() {
        log.info("API GET /api/v1/reports/cylinder-debts");
        CylinderDebtAlertResponse response = reportService.getCylinderDebts();
        return ResponseEntity.ok(ApiResponse.ok(response, "Lấy danh sách cảnh báo vỏ nợ thành công"));
    }

    /**
     * T3.4: Báo cáo tổng hợp hiệu suất theo nhân viên
     * GET /api/v1/reports/employees?month=YYYY-MM
     */
    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")
    public ResponseEntity<ApiResponse<EmployeePerformanceResponse>> getEmployeePerformance(
            @RequestParam(required = false) String month,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        boolean isAdmin = authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()) || "ADMIN".equals(a.getAuthority()));
        log.info("API GET /api/v1/reports/employees - month: {}, user: {}, isAdmin: {}", month, username, isAdmin);
        EmployeePerformanceResponse response = reportService.getEmployeePerformance(month, username, isAdmin);
        return ResponseEntity.ok(ApiResponse.ok(response, "Lấy báo cáo tổng hợp nhân viên thành công"));
    }
}
