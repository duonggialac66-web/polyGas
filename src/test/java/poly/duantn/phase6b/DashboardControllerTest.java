package poly.duantn.phase6b;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;
import poly.duantn.controller.DashboardController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.FinancialReportResponse;
import poly.duantn.service.FinancialReportService;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardControllerTest {

    @Mock
    private FinancialReportService financialReportService;

    @InjectMocks
    private DashboardController dashboardController;

    private FinancialReportResponse sampleReport;

    @BeforeEach
    void setUp() {
        sampleReport = FinancialReportResponse.builder()
                .startDate(LocalDate.of(2026, 12, 1))
                .endDate(LocalDate.of(2026, 12, 31))
                .period("2026-12-01 to 2026-12-31")
                .monthLabel("2026-12")
                .totalOrders(5)
                .deliveryCount(3)
                .deliveredQuantity(12)
                .activeCustomers(4)
                .lowStockItems(1)
                .pendingApprovals(2)
                .totalRevenue(2_000_000)
                .cashReceived(1_200_000)
                .transferReceived(800_000)
                .periodReceivable(300_000)
                .operatingExpense(100_000)
                .shellPurchaseCost(150_000)
                .supplierInvoiceCost(250_000)
                .cogs(400_000)
                .totalExpense(500_000)
                .grossProfit(1_600_000)
                .netProfit(1_500_000)
                .monthlyRevenue(2_000_000)
                .monthlyExpense(500_000)
                .monthlyProfit(1_500_000)
                .accountsReceivable(300_000)
                .accountsPayable(450_000)
                .cashBalance(900_000)
                .build();
        when(financialReportService.buildReport(any(), any())).thenReturn(sampleReport);
    }

    @Test
    void testGetDashboardSummary() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);
        ResponseEntity<ApiResponse<Map<String, Object>>> response =
                dashboardController.getDashboardSummary(start, end);
        assertNotNull(response);
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        Map<String, Object> data = response.getBody().getData();
        assertNotNull(data);
        assertEquals(5L, data.get("totalOrders"));
        assertEquals(0, new java.math.BigDecimal("2000000.00").compareTo((java.math.BigDecimal) data.get("totalRevenue")));
        assertEquals("2026-12", data.get("monthLabel"));
        assertEquals(0, new java.math.BigDecimal("2000000.00").compareTo((java.math.BigDecimal) data.get("monthlyRevenue")));
        @SuppressWarnings("unchecked")
        Map<String, Object> financial = (Map<String, Object>) data.get("financial");
        assertNotNull(financial.get("totalCost"));
        assertNotNull(financial.get("monthlyExpense"));
        assertNotNull(financial.get("grossProfit"));
        assertEquals(Boolean.FALSE, financial.get("maskedCost"));
        assertEquals(Boolean.FALSE, financial.get("maskedProfit"));
    }

    @Test
    void testGetFinancialDashboard() {
        LocalDate start = LocalDate.of(2026, 12, 1);
        LocalDate end = LocalDate.of(2026, 12, 31);
        ResponseEntity<ApiResponse<Map<String, Object>>> response =
                dashboardController.getFinancialDashboard(start, end);
        assertNotNull(response);
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        Map<String, Object> data = response.getBody().getData();
        assertNotNull(data);
        assertNotNull(data.get("netProfit"));
        assertEquals(0, new java.math.BigDecimal("1500000.00").compareTo((java.math.BigDecimal) data.get("netProfit")));
        assertEquals(0, new java.math.BigDecimal("1500000.00").compareTo((java.math.BigDecimal) data.get("monthlyProfit")));
        assertEquals(0, new java.math.BigDecimal("500000.00").compareTo((java.math.BigDecimal) data.get("totalExpense")));
        assertEquals("2026-12", data.get("monthLabel"));
    }
}
