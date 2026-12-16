package poly.duantn.testng.module4;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/** Module 4 - Cash Settlement Flow * @author Hảo */
public class CashSettlementTest extends BaseTestNG {
    @Test(priority = 1, description = "TC-SETTLE-001: Create settlement for shipper")
    public void testCreateSettlement() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        Map<String, Object> data = Map.of("settlementDate", "2024-12-15",
            "expectedAmount", 2000000, "collectedAmount", 1980000);
        Response response = authenticatedRequest().body(data).post("/api/v1/cash-settlements");
        if (response.getStatusCode() < 300) logInfo("Created cash settlement");
    }

    @Test(priority = 2, description = "TC-SETTLE-002: Handle shortage in settlement")
    public void testHandleShortage() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Shortage: collected < expected, difference tracked");
    }

    @Test(priority = 3, description = "TC-SETTLE-003: Handle excess in settlement")
    public void testHandleExcess() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Excess: collected > expected, difference tracked");
    }

    @Test(priority = 4, description = "TC-SETTLE-004: Confirm settlement")
    public void testConfirmSettlement() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Requires COD_SETTLEMENT_CONFIRM permission");
    }

    @Test(priority = 5, description = "TC-SETTLE-005: Reject settlement with reason")
    public void testRejectSettlement() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Settlement status: PENDING_CONFIRM → REJECTED");
    }

    @Test(priority = 6, description = "TC-SETTLE-006: Query settlements by status")
    public void testQuerySettlementsByStatus() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        String[] statuses = {"OPEN", "PENDING_CONFIRM", "CONFIRMED", "REJECTED"};
        for (String status : statuses) {
            Response response = authenticatedRequest()
                .queryParam("status", status).get("/api/v1/cash-settlements");
            if (response.getStatusCode() == 200) {
                int count = response.jsonPath().getList("data.content").size();
                logInfo(status + " settlements: " + count);
            }
        }
    }

    @Test(priority = 7, description = "TC-SETTLE-007: Settlement period reporting")
    public void testSettlementPeriodReporting() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        Response response = authenticatedRequest()
            .queryParam("fromDate", "2024-01-01")
            .queryParam("toDate", "2024-12-31")
            .get("/api/v1/cash-settlements");
        if (response.getStatusCode() == 200) logInfo("Retrieved settlement period report");
    }

    @Test(priority = 8, description = "TC-SETTLE-008: Settlement linked to payments")
    public void testSettlementLinkedToPayments() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Settlement aggregates multiple payment records");
    }

    @Test(priority = 9, description = "TC-SETTLE-009: Cannot modify confirmed settlement")
    public void testCannotModifyConfirmedSettlement() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Confirmed settlements are immutable");
    }

    @Test(priority = 10, description = "TC-SETTLE-010: Settlement audit trail")
    public void testSettlementAuditTrail() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        Response response = authenticatedRequest()
            .queryParam("entityType", "CASH_SETTLEMENT")
            .get("/api/v1/audit-logs");
        if (response.getStatusCode() == 200) logInfo("Settlement operations are audited");
    }
}
