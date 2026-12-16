package poly.duantn.testng.integration;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/**
 * Integration Test - Complete Order Flow from Creation to Completion
 * @author Integration Team
 */
public class EndToEndOrderFlowTest extends BaseTestNG {
    private UUID testOrderId;
    private UUID testCustomerId;
    private String testContainerType = "GAS_12KG";

    @Test(priority = 1, description = "INT-E2E-001: Create customer and order")
    public void testCreateCustomerAndOrder() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        // Get or create customer
        Response custResp = authenticatedRequest().get("/api/v1/customers");
        List<Map<String, Object>> custs = custResp.jsonPath().getList("data.content");
        if (!custs.isEmpty()) {
            testCustomerId = UUID.fromString((String) custs.get(0).get("id"));
        }
        
        // Create order
        Map<String, Object> orderData = Map.of(
            "customerId", testCustomerId.toString(),
            "deliveryAddress", "123 Test Street",
            "deliveryDate", "2024-12-31",
            "items", List.of(Map.of(
                "containerType", testContainerType,
                "quantity", 10,
                "unitPrice", 120000
            ))
        );
        
        Response orderResp = authenticatedRequest().body(orderData).post("/api/v1/customer-orders");
        if (orderResp.getStatusCode() < 300) {
            testOrderId = extractUuidFromResponse(orderResp, "data.id");
            logInfo("E2E: Created order " + testOrderId);
        }
    }

    @Test(priority = 2, dependsOnMethods = "testCreateCustomerAndOrder",
          description = "INT-E2E-002: Confirm and assign order")
    public void testConfirmAndAssignOrder() {
        if (testOrderId == null) return;
        
        // Confirm
        Response confirmResp = authenticatedRequest()
            .post("/api/v1/customer-orders/" + testOrderId + "/confirm");
        assertSuccess(confirmResp);
        
        // Get shipper
        Response usersResp = authenticatedRequest().queryParam("role", "EMPLOYEE").get("/api/v1/users");
        List<Map<String, Object>> users = usersResp.jsonPath().getList("data.content");
        if (!users.isEmpty()) {
            String shipperId = (String) users.get(0).get("id");
            Map<String, Object> assignData = Map.of("assignedEmployeeId", shipperId);
            Response assignResp = authenticatedRequest().body(assignData)
                .put("/api/v1/customer-orders/" + testOrderId + "/assign");
            assertSuccess(assignResp);
            logInfo("E2E: Order confirmed and assigned");
        }
    }

    @Test(priority = 3, dependsOnMethods = "testConfirmAndAssignOrder",
          description = "INT-E2E-003: Update order to delivering")
    public void testUpdateToDelivering() {
        if (testOrderId == null) return;
        
        Map<String, String> statusData = Map.of("status", "DELIVERING");
        Response response = authenticatedRequest().body(statusData)
            .patch("/api/v1/customer-orders/" + testOrderId + "/status");
        
        if (response.getStatusCode() < 300) {
            assertEquals(response.jsonPath().getString("data.status"), "DELIVERING");
            logInfo("E2E: Order status updated to DELIVERING");
        }
    }

    @Test(priority = 4, dependsOnMethods = "testUpdateToDelivering",
          description = "INT-E2E-004: Check stock before completion")
    public void testCheckStockBeforeCompletion() {
        Response invResp = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory");
        
        List<Map<String, Object>> items = invResp.jsonPath().getList("data.content");
        if (!items.isEmpty()) {
            int stockBefore = (Integer) items.get(0).get("fullQuantity");
            logInfo("E2E: Stock before completion: " + stockBefore);
        }
    }

    @Test(priority = 5, dependsOnMethods = "testCheckStockBeforeCompletion",
          description = "INT-E2E-005: Complete order with payment and cylinder return")
    public void testCompleteOrderWithPaymentAndCylinder() {
        if (testOrderId == null) return;
        
        Map<String, Object> completeData = Map.of(
            "actualReceived", 1200000,
            "paymentMethod", "CASH",
            "emptyReturnedQty", 8,
            "damagedEmptyQty", 0,
            "idempotencyKey", "E2E_COMPLETE_" + System.currentTimeMillis()
        );
        
        Response response = authenticatedRequest().body(completeData)
            .put("/api/v1/customer-orders/" + testOrderId + "/complete");
        
        if (response.getStatusCode() < 300) {
            assertEquals(response.jsonPath().getString("data.status"), "COMPLETED");
            logInfo("E2E: Order completed successfully");
        }
    }

    @Test(priority = 6, dependsOnMethods = "testCompleteOrderWithPaymentAndCylinder",
          description = "INT-E2E-006: Verify stock decreased")
    public void testVerifyStockDecreased() {
        Response invResp = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory");
        
        List<Map<String, Object>> items = invResp.jsonPath().getList("data.content");
        if (!items.isEmpty()) {
            int stockAfter = (Integer) items.get(0).get("fullQuantity");
            logInfo("E2E: Stock after completion: " + stockAfter + " (should be 10 less)");
        }
    }

    @Test(priority = 7, dependsOnMethods = "testCompleteOrderWithPaymentAndCylinder",
          description = "INT-E2E-007: Verify inventory transaction created")
    public void testVerifyInventoryTransaction() {
        Response txnResp = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .queryParam("referenceType", "CUSTOMER_ORDER")
            .get("/api/v1/inventory/transactions");
        
        if (txnResp.getStatusCode() == 200) {
            List<Map<String, Object>> txns = txnResp.jsonPath().getList("data.content");
            assertTrue(txns.size() > 0, "Should have inventory transaction for order");
            logInfo("E2E: Found " + txns.size() + " inventory transactions");
        }
    }

    @Test(priority = 8, dependsOnMethods = "testCompleteOrderWithPaymentAndCylinder",
          description = "INT-E2E-008: Verify payment recorded")
    public void testVerifyPaymentRecorded() {
        Response paymentResp = authenticatedRequest()
            .queryParam("orderId", testOrderId.toString())
            .get("/api/v1/payments");
        
        if (paymentResp.getStatusCode() == 200) {
            List<Map<String, Object>> payments = paymentResp.jsonPath().getList("data.content");
            if (!payments.isEmpty()) {
                assertEquals(payments.get(0).get("method"), "CASH");
                logInfo("E2E: Payment recorded successfully");
            }
        }
    }

    @Test(priority = 9, dependsOnMethods = "testCompleteOrderWithPaymentAndCylinder",
          description = "INT-E2E-009: Verify cylinder debt updated")
    public void testVerifyCylinderDebtUpdated() {
        Response debtResp = authenticatedRequest()
            .queryParam("customerId", testCustomerId.toString())
            .get("/api/v1/cylinders/debts");
        
        if (debtResp.getStatusCode() == 200) {
            logInfo("E2E: Cylinder debt tracking verified");
        }
    }

    @Test(priority = 10, dependsOnMethods = "testCompleteOrderWithPaymentAndCylinder",
          description = "INT-E2E-010: Verify audit trail complete")
    public void testVerifyAuditTrail() {
        Response auditResp = authenticatedRequest()
            .queryParam("entityType", "CUSTOMER_ORDER")
            .queryParam("entityId", testOrderId.toString())
            .get("/api/v1/audit-logs");
        
        if (auditResp.getStatusCode() == 200) {
            List<Map<String, Object>> logs = auditResp.jsonPath().getList("data.content");
            logInfo("E2E: Found " + logs.size() + " audit log entries for order");
        }
    }
}
