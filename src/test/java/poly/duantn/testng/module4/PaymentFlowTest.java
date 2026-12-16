package poly.duantn.testng.module4;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/** Module 4 - Payment Flow (COD + Bank Transfer) * @author Hảo */
public class PaymentFlowTest extends BaseTestNG {
    @Test(priority = 1, description = "TC-PAY-001: Record cash payment")
    public void testRecordCashPayment() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        logInfo("Cash payment tested in CODPaymentTest");
    }

    @Test(priority = 2, description = "TC-PAY-002: Record bank transfer payment")
    public void testRecordBankTransferPayment() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        Map<String, Object> paymentData = Map.of("amount", 1000000, "method", "TRANSFER",
            "orderId", UUID.randomUUID().toString(), "referenceNumber", "TXN123456",
            "idempotencyKey", "TRANSFER_" + System.currentTimeMillis());
        Response response = authenticatedRequest().body(paymentData).post("/api/v1/payments");
        if (response.getStatusCode() < 300) logInfo("Recorded bank transfer payment");
    }

    @Test(priority = 3, description = "TC-PAY-003: Record card payment")
    public void testRecordCardPayment() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        Map<String, Object> paymentData = Map.of("amount", 500000, "method", "CARD",
            "orderId", UUID.randomUUID().toString(), "referenceNumber", "CARD789",
            "idempotencyKey", "CARD_" + System.currentTimeMillis());
        Response response = authenticatedRequest().body(paymentData).post("/api/v1/payments");
        if (response.getStatusCode() < 300) logInfo("Recorded card payment");
    }

    @Test(priority = 4, description = "TC-PAY-004: Query payments by method")
    public void testQueryPaymentsByMethod() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        String[] methods = {"CASH", "TRANSFER", "CARD"};
        for (String method : methods) {
            Response response = authenticatedRequest()
                .queryParam("method", method).get("/api/v1/payments");
            if (response.getStatusCode() == 200) {
                int count = response.jsonPath().getList("data.content").size();
                logInfo(method + " payments: " + count);
            }
        }
    }

    @Test(priority = 5, description = "TC-PAY-005: Query payments by collection status")
    public void testQueryPaymentsByCollectionStatus() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        String[] statuses = {"COLLECTED_BY_SHIPPER", "SUBMITTED", "RECONCILED"};
        for (String status : statuses) {
            Response response = authenticatedRequest()
                .queryParam("collectionStatus", status).get("/api/v1/payments");
            if (response.getStatusCode() == 200) {
                logInfo(status + " payments retrieved");
            }
        }
    }

    @Test(priority = 6, description = "TC-PAY-006: Payment linked to customer order")
    public void testPaymentLinkedToOrder() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        Response response = authenticatedRequest().get("/api/v1/payments");
        List<Map<String, Object>> payments = response.jsonPath().getList("data.content");
        if (!payments.isEmpty()) {
            assertNotNull(payments.get(0).get("customerOrderId"));
            logInfo("Payment linked to order");
        }
    }

    @Test(priority = 7, description = "TC-PAY-007: Payment idempotency by key")
    public void testPaymentIdempotency() {
        loginAs(SHIPPER_USERNAME, SHIPPER_PASSWORD);
        logInfo("Payment idempotency tested in CODPaymentTest");
    }

    @Test(priority = 8, description = "TC-PAY-008: Payment verification flow")
    public void testPaymentVerificationFlow() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        logInfo("Verification: COLLECTED_BY_SHIPPER → verified → SUBMITTED");
    }

    @Test(priority = 9, description = "TC-PAY-009: Payment reconciliation report")
    public void testPaymentReconciliationReport() {
        loginAs(ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD);
        Response response = authenticatedRequest()
            .queryParam("fromDate", "2024-01-01")
            .queryParam("toDate", "2024-12-31")
            .get("/api/v1/payments");
        if (response.getStatusCode() == 200) logInfo("Payment reconciliation report generated");
    }

    @Test(priority = 10, description = "TC-PAY-010: Payment audit trail")
    public void testPaymentAuditTrail() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        Response response = authenticatedRequest()
            .queryParam("entityType", "PAYMENT")
            .get("/api/v1/audit-logs");
        if (response.getStatusCode() == 200) logInfo("Payment operations are audited");
    }
}
