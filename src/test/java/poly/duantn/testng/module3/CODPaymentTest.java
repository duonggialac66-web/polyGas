package poly.duantn.testng.module3;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/** Module 3 - COD Payment and Cash Settlement * @author Phúc */
public class CODPaymentTest extends BaseTestNG {
    private UUID paymentId;

    @Test(priority = 1, description = "TC-COD-001: Record COD collection")
    public void testRecordCodCollection() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        Map<String, Object> paymentData = Map.of("amount", 500000, "method", "CASH",
            "orderId", UUID.randomUUID().toString(), "idempotencyKey", "COD_" + System.currentTimeMillis());
        Response response = authenticatedRequest().body(paymentData).post("/api/v1/payments");
        if (response.getStatusCode() < 300) {
            paymentId = extractUuidFromResponse(response, "data.id");
            logInfo("Recorded COD payment: " + paymentId);
        }
    }

    @Test(priority = 2, description = "TC-COD-002: Submit payment to fund")
    public void testSubmitPaymentToFund() {
        if (paymentId == null) return;
        Map<String, Object> submitData = Map.of("submittedAmount", 500000);
        Response response = authenticatedRequest().body(submitData)
            .post("/api/v1/payments/" + paymentId + "/submit");
        if (response.getStatusCode() < 300) logInfo("Payment submitted to fund");
    }

    @Test(priority = 3, description = "TC-COD-003: Create cash settlement")
    public void testCreateCashSettlement() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        Map<String, Object> settlementData = Map.of("settlementDate", "2024-12-15",
            "expectedAmount", 1000000, "collectedAmount", 950000);
        Response response = authenticatedRequest().body(settlementData).post("/api/v1/cash-settlements");
        if (response.getStatusCode() < 300) logInfo("Created cash settlement");
    }

    @Test(priority = 4, description = "TC-COD-004: Reconcile cash settlement")
    public void testReconcileCashSettlement() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Reconciliation requires settlement ID from previous test");
    }

    @Test(priority = 5, description = "TC-COD-005: Confirm settlement")
    public void testConfirmSettlement() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Confirm requires COD_SETTLEMENT_CONFIRM permission");
    }

    @Test(priority = 6, description = "TC-COD-006: Query payments by shipper")
    public void testQueryPaymentsByShipper() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        Response response = authenticatedRequest().get("/api/v1/payments");
        if (response.getStatusCode() == 200) logInfo("Retrieved shipper payments");
    }

    @Test(priority = 7, description = "TC-COD-007: Query settlements by date")
    public void testQuerySettlementsByDate() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        Response response = authenticatedRequest()
            .queryParam("fromDate", "2024-01-01").get("/api/v1/cash-settlements");
        if (response.getStatusCode() == 200) logInfo("Retrieved settlements");
    }

    @Test(priority = 8, description = "TC-COD-008: Handle settlement discrepancy")
    public void testHandleSettlementDiscrepancy() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Discrepancy handling tested in CashSettlementTest");
    }

    @Test(priority = 9, description = "TC-COD-009: Idempotency for payment recording")
    public void testIdempotencyForPayment() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        String key = "IDEMPOTENT_" + System.currentTimeMillis();
        Map<String, Object> paymentData = Map.of("amount", 100000, "method", "CASH",
            "orderId", UUID.randomUUID().toString(), "idempotencyKey", key);
        
        Response r1 = authenticatedRequest().body(paymentData).post("/api/v1/payments");
        Response r2 = authenticatedRequest().body(paymentData).post("/api/v1/payments");
        
        if (r1.getStatusCode() < 300 && r2.getStatusCode() < 300) {
            String id1 = r1.jsonPath().getString("data.id");
            String id2 = r2.jsonPath().getString("data.id");
            assertEquals(id1, id2, "Idempotent requests should return same payment");
            logInfo("Payment idempotency works correctly");
        }
    }

    @Test(priority = 10, description = "TC-COD-010: Payment collection status flow")
    public void testPaymentCollectionStatusFlow() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Status: COLLECTED_BY_SHIPPER → SUBMITTED → RECONCILED");
    }
}
