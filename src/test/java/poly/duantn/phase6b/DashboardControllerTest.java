package poly.duantn.phase6b;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;
import poly.duantn.controller.DashboardController;
import poly.duantn.dto.ApiResponse;
import poly.duantn.service.DashboardService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DashboardControllerTest {

    @Mock
    private DashboardService dashboardService;

    @InjectMocks
    private DashboardController dashboardController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetDashboardSummary() {
        LocalDate start = LocalDate.now().minusDays(30);
        LocalDate end = LocalDate.now();
        when(dashboardService.getSummary(start, end))
                .thenReturn(Map.of("totalOrders", 12, "totalRevenue", new BigDecimal("4200000.00")));

        ResponseEntity<ApiResponse<Map<String, Object>>> response = dashboardController.getDashboardSummary(start, end);
        assertNotNull(response);
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(12, response.getBody().getData().get("totalOrders"));
        verify(dashboardService).getSummary(start, end);
    }

    @Test
    void testGetFinancialDashboard() {
        LocalDate start = LocalDate.now().minusDays(30);
        LocalDate end = LocalDate.now();
        when(dashboardService.getFinancial(start, end))
                .thenReturn(Map.of("revenue", new BigDecimal("4200000.00"), "netProfit", new BigDecimal("900000.00")));

        ResponseEntity<ApiResponse<Map<String, Object>>> response = dashboardController.getFinancialDashboard(start, end);
        assertNotNull(response);
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(new BigDecimal("900000.00"), response.getBody().getData().get("netProfit"));
        verify(dashboardService).getFinancial(start, end);
    }
}
