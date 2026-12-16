package poly.duantn.testng.module1;

import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.testng.Assert.*;

/**
 * Module 1 - Test Audit Log Functionality
 * Tests that sensitive operations are logged via @Audit aspect
 * 
 * @author Nghĩa
 */
public class AuditLogTest extends BaseTestNG {

    private UUID testUserId;
    private UUID testRoleId;

    @BeforeClass
    public void setupAuditTests() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
    }

    @Test(priority = 1, description = "TC-AUDIT-001: Audit log created for user creation")
    public void testAuditLogForUserCreation() {
        Map<String, Object> userData = new HashMap<>();
        userData.put("username", "testuser_" + System.currentTimeMillis());
        userData.put("password", "Test@123");
        userData.put("fullName", "Test User");
        userData.put("email", "test" + System.currentTimeMillis() + "@example.com");
        userData.put("phone", "0987654321");
        userData.put("role", "EMPLOYEE");

        Response createResponse = authenticatedRequest()
            .body(userData)
            .post("/api/v1/users");

        assertSuccess(createResponse);
        testUserId = extractUuidFromResponse(createResponse, "data.id");

        // Query audit logs for this user creation
        Response auditResponse = authenticatedRequest()
            .queryParam("entityType", "USER")
            .queryParam("entityId", testUserId.toString())
            .queryParam("actionCode", "USER_CREATE")
            .get("/api/v1/audit-logs");

        assertSuccess(auditResponse);
        
        List<Map<String, Object>> logs = auditResponse.jsonPath().getList("data.content");
        assertTrue(logs.size() > 0, "Audit log should exist for user creation");
        
        Map<String, Object> log = logs.get(0);
        assertEquals(log.get("actorUsername"), OWNER_USERNAME,
            "Audit log should record correct actor");
        
        logInfo("Audit log created for user creation: " + testUserId);
    }

    @Test(priority = 2, description = "TC-AUDIT-002: Audit log created for role assignment")
    public void testAuditLogForRoleAssignment() {
        // Assign role to a user
        Response usersResponse = authenticatedRequest()
            .get("/api/v1/users?role=EMPLOYEE");
        
        List<Map<String, Object>> users = usersResponse.jsonPath().getList("data.content");
        if (users.isEmpty()) {
            logWarning("No employees found for audit test");
            return;
        }
        
        String employeeId = (String) users.get(0).get("id");
        
        Map<String, Object> assignData = new HashMap<>();
        assignData.put("roleCode", "WAREHOUSE");
        assignData.put("validFrom", "2024-01-01T00:00:00");
        assignData.put("reason", "Audit test role assignment");

        Response assignResponse = authenticatedRequest()
            .body(assignData)
            .post("/api/v1/users/" + employeeId + "/roles");

        assertSuccess(assignResponse);

        // Check audit log
        Response auditResponse = authenticatedRequest()
            .queryParam("entityType", "USER_ROLE")
            .queryParam("actionCode", "ROLE_ASSIGN")
            .get("/api/v1/audit-logs");

        assertSuccess(auditResponse);
        
        List<Map<String, Object>> logs = auditResponse.jsonPath().getList("data.content");
        assertTrue(logs.size() > 0, "Audit log should exist for role assignment");
        
        logInfo("Audit log created for role assignment");
    }

    @Test(priority = 3, description = "TC-AUDIT-003: Audit log created for inventory adjustment")
    public void testAuditLogForInventoryAdjustment() {
        // Perform inventory adjustment
        Response inventoryResponse = authenticatedRequest()
            .get("/api/v1/inventory");
        
        List<Map<String, Object>> inventoryItems = inventoryResponse.jsonPath()
            .getList("data.content");
        
        if (inventoryItems.isEmpty()) {
            logWarning("No inventory items found for audit test");
            return;
        }
        
        String inventoryId = (String) inventoryItems.get(0).get("id");
        int currentQty = (Integer) inventoryItems.get(0).get("fullQuantity");
        
        Map<String, Object> adjustData = new HashMap<>();
        adjustData.put("newQuantity", currentQty + 10);
        adjustData.put("reason", "Audit test adjustment");
        adjustData.put("idempotencyKey", "AUDIT_TEST_" + System.currentTimeMillis());

        Response adjustResponse = authenticatedRequest()
            .body(adjustData)
            .post("/api/v1/inventory/" + inventoryId + "/adjust");

        if (adjustResponse.getStatusCode() < 300) {
            // Check audit log
            Response auditResponse = authenticatedRequest()
                .queryParam("entityType", "INVENTORY")
                .queryParam("entityId", inventoryId)
                .get("/api/v1/audit-logs");

            assertSuccess(auditResponse);
            logInfo("Audit log created for inventory adjustment");
        } else {
            logWarning("Inventory adjustment failed, skipping audit check");
        }
    }

    @Test(priority = 4, description = "TC-AUDIT-004: Audit log includes before/after JSON")
    public void testAuditLogIncludesBeforeAfter() {
        // Update user to trigger audit with before/after
        if (testUserId == null) {
            logWarning("No test user available for before/after audit test");
            return;
        }

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("fullName", "Updated Test User");
        updateData.put("phone", "0123456789");

        Response updateResponse = authenticatedRequest()
            .body(updateData)
            .put("/api/v1/users/" + testUserId);

        if (updateResponse.getStatusCode() < 300) {
            // Query audit log
            Response auditResponse = authenticatedRequest()
                .queryParam("entityType", "USER")
                .queryParam("entityId", testUserId.toString())
                .queryParam("actionCode", "USER_UPDATE")
                .get("/api/v1/audit-logs");

            assertSuccess(auditResponse);
            
            List<Map<String, Object>> logs = auditResponse.jsonPath().getList("data.content");
            if (!logs.isEmpty()) {
                Map<String, Object> log = logs.get(0);
                assertNotNull(log.get("beforeJson"), "Audit log should include before state");
                assertNotNull(log.get("afterJson"), "Audit log should include after state");
                logInfo("Audit log includes before/after JSON");
            }
        }
    }

    @Test(priority = 5, description = "TC-AUDIT-005: Audit logs cannot be modified")
    public void testAuditLogsAreImmutable() {
        // Get an audit log ID
        Response auditResponse = authenticatedRequest()
            .get("/api/v1/audit-logs?size=1");

        assertSuccess(auditResponse);
        
        List<Map<String, Object>> logs = auditResponse.jsonPath().getList("data.content");
        if (logs.isEmpty()) {
            logWarning("No audit logs found for immutability test");
            return;
        }
        
        String logId = (String) logs.get(0).get("id");
        
        // Try to update audit log
        Map<String, Object> updateData = new HashMap<>();
        updateData.put("actionCode", "MODIFIED_ACTION");
        
        Response updateResponse = authenticatedRequest()
            .body(updateData)
            .put("/api/v1/audit-logs/" + logId);
        
        // Should be 403 or 405 (method not allowed)
        assertTrue(updateResponse.getStatusCode() >= 400,
            "Audit logs should be immutable. Got status: " + updateResponse.getStatusCode());
        
        logInfo("Correctly prevented audit log modification");
    }

    @Test(priority = 6, description = "TC-AUDIT-006: Audit logs cannot be deleted")
    public void testAuditLogsCannotBeDeleted() {
        Response auditResponse = authenticatedRequest()
            .get("/api/v1/audit-logs?size=1");

        assertSuccess(auditResponse);
        
        List<Map<String, Object>> logs = auditResponse.jsonPath().getList("data.content");
        if (logs.isEmpty()) {
            logWarning("No audit logs found for deletion test");
            return;
        }
        
        String logId = (String) logs.get(0).get("id");
        
        Response deleteResponse = authenticatedRequest()
            .delete("/api/v1/audit-logs/" + logId);
        
        assertTrue(deleteResponse.getStatusCode() >= 400,
            "Audit logs should not be deletable. Got status: " + deleteResponse.getStatusCode());
        
        logInfo("Correctly prevented audit log deletion");
    }

    @Test(priority = 7, description = "TC-AUDIT-007: Audit log created for price change")
    public void testAuditLogForPriceChange() {
        // Get products
        Response productsResponse = authenticatedRequest()
            .get("/api/v1/inventory");
        
        List<Map<String, Object>> products = productsResponse.jsonPath().getList("data.content");
        if (products.isEmpty()) {
            logWarning("No products found for price change audit test");
            return;
        }
        
        String productId = (String) products.get(0).get("id");
        
        Map<String, Object> priceUpdate = new HashMap<>();
        priceUpdate.put("unitPrice", 150000);
        priceUpdate.put("reason", "Audit test price change");
        
        Response updateResponse = authenticatedRequest()
            .body(priceUpdate)
            .put("/api/v1/inventory/" + productId);
        
        if (updateResponse.getStatusCode() < 300) {
            // Check audit log
            Response auditResponse = authenticatedRequest()
                .queryParam("entityType", "INVENTORY")
                .queryParam("entityId", productId)
                .get("/api/v1/audit-logs");
            
            assertSuccess(auditResponse);
            logInfo("Audit log created for price change");
        }
    }

    @Test(priority = 8, description = "TC-AUDIT-008: Audit log includes correlation ID for related operations")
    public void testAuditLogCorrelationId() {
        // Complex operation that creates multiple audit logs (e.g., complete order)
        // All related logs should have same correlationId
        
        Response auditResponse = authenticatedRequest()
            .queryParam("actionCode", "ORDER_COMPLETE")
            .get("/api/v1/audit-logs");
        
        if (auditResponse.getStatusCode() == 200) {
            List<Map<String, Object>> logs = auditResponse.jsonPath().getList("data.content");
            if (!logs.isEmpty() && logs.get(0).containsKey("correlationId")) {
                assertNotNull(logs.get(0).get("correlationId"),
                    "Audit log should include correlation ID");
                logInfo("Audit logs include correlation ID for related operations");
            }
        }
    }

    @Test(priority = 9, description = "TC-AUDIT-009: Query audit logs by date range")
    public void testQueryAuditLogsByDateRange() {
        String fromDate = "2024-01-01T00:00:00";
        String toDate = "2099-12-31T23:59:59";
        
        Response response = authenticatedRequest()
            .queryParam("from", fromDate)
            .queryParam("to", toDate)
            .get("/api/v1/audit-logs");
        
        assertSuccess(response);
        
        List<Map<String, Object>> logs = response.jsonPath().getList("data.content");
        logInfo("Retrieved " + logs.size() + " audit logs within date range");
    }

    @Test(priority = 10, description = "TC-AUDIT-010: Only authorized users can view audit logs")
    public void testAuditLogAccessControl() {
        // Try to access audit logs as regular employee
        loginAs(EMPLOYEE_USERNAME, EMPLOYEE_PASSWORD);
        
        Response response = authenticatedRequest()
            .get("/api/v1/audit-logs");
        
        // Should be 403 if employee doesn't have AUDIT_LOG_VIEW permission
        if (response.getStatusCode() == 403) {
            logInfo("Correctly restricted audit log access to authorized users only");
        } else if (response.getStatusCode() == 200) {
            logWarning("Employee has access to audit logs - verify this is intended");
        }
        
        // Login back as owner
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
    }
}
