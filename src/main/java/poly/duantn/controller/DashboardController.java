package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.FinancialReportResponse;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.security.SensitiveDataMasker;
import poly.duantn.service.FinancialReportService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * DashboardController cung cấp số liệu tổng hợp doanh nghiệp & tài chính
 * tính trực tiếp từ dữ liệu nghiệp vụ thực tế (DeliveryReport, Expense,
 * EmptyShellPurchase, SupplierInvoice, CustomerOrder...).
 * Bảo vệ bởi các quyền DASHBOARD_VIEW và FINANCIAL_DASHBOARD_VIEW.
 * Áp dụng masking dữ liệu chi phí/lợi nhuận qua SensitiveDataMasker.
 */
@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@Slf4j
public class DashboardController {

    private final FinancialReportService financialReportService;

    @GetMapping("/summary")
    @RequirePermission(PermissionCode.DASHBOARD_VIEW)
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardSummary(
            @RequestParam(required = false) LocalDate startDate,
            @RequestParam(required = false) LocalDate endDate
    ) {
        FinancialReportResponse report = financialReportService.buildReport(startDate, endDate);

        boolean canViewCost = SensitiveDataMasker.currentUserHas(PermissionCode.COST_VIEW);
        boolean canViewProfit = SensitiveDataMasker.currentUserHas(PermissionCode.PROFIT_VIEW);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("period", report.getPeriod());
        summary.put("startDate", report.getStartDate());
        summary.put("endDate", report.getEndDate());
        summary.put("monthLabel", report.getMonthLabel());
        summary.put("totalOrders", report.getTotalOrders());
        summary.put("deliveryCount", report.getDeliveryCount());
        summary.put("deliveredQuantity", report.getDeliveredQuantity());
        summary.put("totalRevenue", money(report.getTotalRevenue()));
        summary.put("monthlyRevenue", money(report.getMonthlyRevenue()));
        summary.put("cashReceived", money(report.getCashReceived()));
        summary.put("transferReceived", money(report.getTransferReceived()));
        summary.put("periodReceivable", money(report.getPeriodReceivable()));
        summary.put("activeCustomers", report.getActiveCustomers());
        summary.put("lowStockItems", report.getLowStockItems());
        summary.put("pendingApprovals", report.getPendingApprovals());

        Map<String, Object> financialData = new LinkedHashMap<>();
        financialData.put("totalCost", canViewCost ? money(report.getTotalExpense()) : null);
        financialData.put("cogs", canViewCost ? money(report.getCogs()) : null);
        financialData.put("operatingExpense", canViewCost ? money(report.getOperatingExpense()) : null);
        financialData.put("shellPurchaseCost", canViewCost ? money(report.getShellPurchaseCost()) : null);
        financialData.put("supplierInvoiceCost", canViewCost ? money(report.getSupplierInvoiceCost()) : null);
        financialData.put("monthlyExpense", canViewCost ? money(report.getMonthlyExpense()) : null);
        financialData.put("grossProfit", canViewProfit ? money(report.getGrossProfit()) : null);
        financialData.put("netProfit", canViewProfit ? money(report.getNetProfit()) : null);
        financialData.put("monthlyProfit", canViewProfit ? money(report.getMonthlyProfit()) : null);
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
        FinancialReportResponse report = financialReportService.buildReport(startDate, endDate);

        boolean canViewCost = SensitiveDataMasker.currentUserHas(PermissionCode.COST_VIEW);
        boolean canViewProfit = SensitiveDataMasker.currentUserHas(PermissionCode.PROFIT_VIEW);

        Map<String, Object> financial = new LinkedHashMap<>();
        financial.put("period", report.getPeriod());
        financial.put("startDate", report.getStartDate());
        financial.put("endDate", report.getEndDate());
        financial.put("monthLabel", report.getMonthLabel());
        financial.put("totalOrders", report.getTotalOrders());
        financial.put("deliveryCount", report.getDeliveryCount());
        financial.put("deliveredQuantity", report.getDeliveredQuantity());
        financial.put("activeCustomers", report.getActiveCustomers());
        financial.put("lowStockItems", report.getLowStockItems());
        financial.put("pendingApprovals", report.getPendingApprovals());

        financial.put("revenue", money(report.getTotalRevenue()));
        financial.put("cashReceived", money(report.getCashReceived()));
        financial.put("transferReceived", money(report.getTransferReceived()));
        financial.put("cogs", canViewCost ? money(report.getCogs()) : null);
        financial.put("operatingExpense", canViewCost ? money(report.getOperatingExpense()) : null);
        financial.put("shellPurchaseCost", canViewCost ? money(report.getShellPurchaseCost()) : null);
        financial.put("supplierInvoiceCost", canViewCost ? money(report.getSupplierInvoiceCost()) : null);
        financial.put("totalExpense", canViewCost ? money(report.getTotalExpense()) : null);
        financial.put("netProfit", canViewProfit ? money(report.getNetProfit()) : null);
        financial.put("grossProfit", canViewProfit ? money(report.getGrossProfit()) : null);
        financial.put("monthlyRevenue", money(report.getMonthlyRevenue()));
        financial.put("monthlyExpense", canViewCost ? money(report.getMonthlyExpense()) : null);
        financial.put("monthlyProfit", canViewProfit ? money(report.getMonthlyProfit()) : null);
        financial.put("cashBalance", money(report.getCashBalance()));
        financial.put("accountsReceivable", money(report.getAccountsReceivable()));
        financial.put("accountsPayable", money(report.getAccountsPayable()));
        financial.put("maskedCost", !canViewCost);
        financial.put("maskedProfit", !canViewProfit);

        return ResponseEntity.ok(ApiResponse.ok(financial, "Lấy dữ liệu dashboard tài chính thành công"));
    }

    private static BigDecimal money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }
}
