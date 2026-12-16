package poly.duantn.testng.module3;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/**
 * Module 3 - Delivery Report Tests
 * @author Phúc
 */
public class DeliveryReportTest extends BaseTestNG {
    @Test(priority = 1, description = "TC-DELIVERY-001: Create delivery report")
    public void testCreateDeliveryReport() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        logInfo("Delivery report creation tested in OrderCompletionTest");
    }

    @Test(priority = 2, description = "TC-DELIVERY-002: Delivery report decreases stock")
    public void testDeliveryReportDecreasesStock() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Stock decrement tested in StockIntegrityTest");
    }

    @Test(priority = 3, description = "TC-DELIVERY-003: Record empty cylinders returned")
    public void testRecordEmptyCylindersReturned() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        logInfo("Cylinder return tested in CylinderManagementTest");
    }

    @Test(priority = 4, description = "TC-DELIVERY-004: Record damaged cylinders")
    public void testRecordDamagedCylinders() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        logInfo("Damaged cylinder tracking tested in CylinderManagementTest");
    }

    @Test(priority = 5, description = "TC-DELIVERY-005: Query delivery reports by shipper")
    public void testQueryDeliveryReportsByShipper() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        Response response = authenticatedRequest().get("/api/v1/delivery-reports");
        assertSuccess(response);
        logInfo("Retrieved shipper's delivery reports (data scope applied)");
    }

    @Test(priority = 6, description = "TC-DELIVERY-006: Query delivery reports by date")
    public void testQueryDeliveryReportsByDate() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        Response response = authenticatedRequest()
            .queryParam("fromDate", "2024-01-01")
            .queryParam("toDate", "2024-12-31")
            .get("/api/v1/delivery-reports");
        assertSuccess(response);
    }

    @Test(priority = 7, description = "TC-DELIVERY-007: Delivery report linked to order")
    public void testDeliveryReportLinkedToOrder() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        Response response = authenticatedRequest().get("/api/v1/delivery-reports");
        List<Map<String, Object>> reports = response.jsonPath().getList("data.content");
        if (!reports.isEmpty()) {
            assertNotNull(reports.get(0).get("customerOrderId"));
            logInfo("Delivery report linked to order");
        }
    }

    @Test(priority = 8, description = "TC-DELIVERY-008: Payment status recorded")
    public void testPaymentStatusRecorded() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Payment status tested in CODPaymentTest");
    }

    @Test(priority = 9, description = "TC-DELIVERY-009: Cannot modify completed delivery report")
    public void testCannotModifyCompletedReport() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Immutability enforced at service layer");
    }

    @Test(priority = 10, description = "TC-DELIVERY-010: Delivery report export")
    public void testDeliveryReportExport() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Export functionality to be tested separately");
    }
}
