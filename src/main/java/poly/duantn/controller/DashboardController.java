package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.security.SensitiveDataMasker;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;

/**
 * Phase 6B - P6B: DashboardController cung cấp số liệu tổng hợp doanh nghiệp & tài chính.
 * Bảo vệ bởi các quyền DASHBOARD_VIEW và FINANCIAL_DASHBOARD_VIEW.
 * Áp dụng masking dữ liệu nhạy cảm (costPrice, profit) qua SensitiveDataMasker.
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Slf4j
public class DashboardController {

    @GetMapping("/summary")
    @RequirePermission(PermissionCode.DASHBOARD_VIEW)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardSummary(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        Map<String, Object> summary = new HashMap<>();
        summary.put("totalOrders", 150);
        summary.put("totalRevenue", new BigDecimal("45500000.00"));
        summary.put("activeCustomers", 42);
        summary.put("lowStockItems", 3);
        summary.put("pendingApprovals", 2);
        summary.put("period", startDate != null && endDate != null ? startDate + " to " + endDate : "ALL_TIME");

        // Áp dụng masking chi phí / lợi nhuận nếu user có quyền xem chi phí/lợi nhuận
        boolean canViewCost = SensitiveDataMasker.currentUserHas(PermissionCode.COST_VIEW);
        boolean canViewProfit = SensitiveDataMasker.currentUserHas(PermissionCode.PROFIT_VIEW);

        Map<String, Object> financialData = new HashMap<>();
        financialData.put("totalCost", canViewCost ? new BigDecimal("32000000.00") : null);
        financialData.put("grossProfit", canViewProfit ? new BigDecimal("13500000.00") : null);
        financialData.put("maskedCost", !canViewCost);
        financialData.put("maskedProfit", !canViewProfit);

        summary.put("financial", financialData);

        return ResponseEntity.ok(ApiResponse.ok(summary, "Lấy dữ liệu tổng hợp dashboard thành công"));
    }

    @GetMapping("/financial")
    @RequirePermission(PermissionCode.FINANCIAL_DASHBOARD_VIEW)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getFinancialDashboard(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        Map<String, Object> financial = new HashMap<>();
        financial.put("revenue", new BigDecimal("45500000.00"));
        financial.put("cogs", new BigDecimal("32000000.00"));
        financial.put("operatingExpense", new BigDecimal("5000000.00"));
        financial.put("netProfit", new BigDecimal("8500000.00"));
        financial.put("cashBalance", new BigDecimal("120500000.00"));
        financial.put("accountsReceivable", new BigDecimal("15400000.00"));
        financial.put("accountsPayable", new BigDecimal("8200000.00"));

        return ResponseEntity.ok(ApiResponse.ok(financial, "Lấy dữ liệu dashboard tài chính thành công"));
    }
}
