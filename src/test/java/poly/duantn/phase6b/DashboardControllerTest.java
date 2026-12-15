package poly.duantn.phase6b;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.MockitoAnnotations;
import org.springframework.http.ResponseEntity;
import poly.duantn.controller.DashboardController;
import poly.duantn.dto.ApiResponse;

import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DashboardControllerTest {

    @InjectMocks
    private DashboardController dashboardController;

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
    }

    @Test
    void testGetDashboardSummary() {
        ResponseEntity<ApiResponse<Map<String, Object>>> response = dashboardController.getDashboardSummary(
                LocalDate.now().minusDays(30), LocalDate.now()
        );
        assertNotNull(response);
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertEquals(150, response.getBody().getData().get("totalOrders"));
    }

    @Test
    void testGetFinancialDashboard() {
        ResponseEntity<ApiResponse<Map<String, Object>>> response = dashboardController.getFinancialDashboard(
                LocalDate.now().minusDays(30), LocalDate.now()
        );
        assertNotNull(response);
        assertNotNull(response.getBody());
        assertTrue(response.getBody().isSuccess());
        assertNotNull(response.getBody().getData());
        assertNotNull(response.getBody().getData().get("netProfit"));
    }
}
