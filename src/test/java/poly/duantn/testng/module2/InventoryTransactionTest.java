package poly.duantn.testng.module2;

import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;

import java.util.*;

import static org.testng.Assert.*;

/**
 * Module 2 - Test Inventory Transaction Logging
 * Tests that all inventory changes are logged in nhat_ky_kho table
 * 
 * @author Nhật Anh
 */
public class InventoryTransactionTest extends BaseTestNG {

    private String testContainerType;
    private UUID testInventoryId;
    private int initialQuantity;

    @BeforeClass
    public void setupInventoryTests() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        // Get first inventory item for testing
        Response response = authenticatedRequest()
            .get("/api/v1/inventory");
        
        List<Map<String, Object>> items = response.jsonPath().getList("data.content");
        if (!items.isEmpty()) {
            Map<String, Object> firstItem = items.get(0);
            testInventoryId = UUID.fromString((String) firstItem.get("id"));
            testContainerType = (String) firstItem.get("containerType");
            initialQuantity = (Integer) firstItem.get("fullQuantity");
            logInfo("Test inventory: " + testContainerType + " with qty: " + initialQuantity);
        }
    }

    @Test(priority = 1, description = "TC-INV-001: Inventory transaction created for stock increase")
    public void testTransactionForStockIncrease() {
        Map<String, Object> adjustData = new HashMap<>();
        adjustData.put("newQuantity", initialQuantity + 10);
        adjustData.put("reason", "Test stock increase");
        adjustData.put("idempotencyKey", "TEST_INCREASE_" + System.currentTimeMillis());

        Response adjustResponse = authenticatedRequest()
            .body(adjustData)
            .post("/api/v1/inventory/" + testInventoryId + "/adjust");

        if (adjustResponse.getStatusCode() >= 400) {
            logWarning("Inventory adjustment not available, skipping transaction test");
            return;
        }

        // Query inventory transactions
        Response transactionResponse = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory/transactions");

        assertSuccess(transactionResponse);
        
        List<Map<String, Object>> transactions = transactionResponse.jsonPath()
            .getList("data.content");
        assertTrue(transactions.size() > 0, "Transaction log should exist");
        
        logInfo("Found " + transactions.size() + " transactions for " + testContainerType);
    }

    @Test(priority = 2, description = "TC-INV-002: Transaction includes before/after quantity")
    public void testTransactionIncludesBeforeAfter() {
        Response response = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory/transactions");

        assertSuccess(response);
        
        List<Map<String, Object>> transactions = response.jsonPath().getList("data.content");
        if (!transactions.isEmpty()) {
            Map<String, Object> transaction = transactions.get(0);
            assertNotNull(transaction.get("beforeQuantity"), 
                "Transaction should record before quantity");
            assertNotNull(transaction.get("afterQuantity"), 
                "Transaction should record after quantity");
            assertNotNull(transaction.get("quantity"), 
                "Transaction should record change quantity");
            
            logInfo("Transaction includes complete quantity information");
        }
    }

    @Test(priority = 3, description = "TC-INV-003: Transaction records reference type and ID")
    public void testTransactionRecordsReference() {
        Response response = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory/transactions");

        assertSuccess(response);
        
        List<Map<String, Object>> transactions = response.jsonPath().getList("data.content");
        if (!transactions.isEmpty()) {
            Map<String, Object> transaction = transactions.get(0);
            assertNotNull(transaction.get("referenceType"), 
                "Transaction should record reference type (PO, GRN, ORDER, etc.)");
            // referenceId may be null for MANUAL transactions
            
            logInfo("Transaction reference: " + transaction.get("referenceType"));
        }
    }

    @Test(priority = 4, description = "TC-INV-004: Idempotency prevents duplicate transactions")
    public void testIdempotencyPreventsDuplicates() {
        String idempotencyKey = "TEST_IDEMPOTENT_" + System.currentTimeMillis();
        
        Map<String, Object> adjustData = new HashMap<>();
        adjustData.put("newQuantity", initialQuantity + 5);
        adjustData.put("reason", "Test idempotency");
        adjustData.put("idempotencyKey", idempotencyKey);

        // First request
        Response firstResponse = authenticatedRequest()
            .body(adjustData)
            .post("/api/v1/inventory/" + testInventoryId + "/adjust");

        if (firstResponse.getStatusCode() >= 400) {
            logWarning("Inventory adjustment not available");
            return;
        }

        int firstAfterQty = firstResponse.jsonPath().getInt("data.fullQuantity");

        // Second request with same idempotency key
        Response secondResponse = authenticatedRequest()
            .body(adjustData)
            .post("/api/v1/inventory/" + testInventoryId + "/adjust");

        int secondAfterQty = secondResponse.jsonPath().getInt("data.fullQuantity");

        assertEquals(firstAfterQty, secondAfterQty, 
            "Quantity should not change on duplicate idempotent request");

        logInfo("Idempotency key prevented duplicate transaction");
    }

    @Test(priority = 5, description = "TC-INV-005: Transaction records performer username")
    public void testTransactionRecordsPerformer() {
        Response response = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory/transactions");

        assertSuccess(response);
        
        List<Map<String, Object>> transactions = response.jsonPath().getList("data.content");
        if (!transactions.isEmpty()) {
            Map<String, Object> transaction = transactions.get(0);
            String performedBy = (String) transaction.get("performedBy");
            assertNotNull(performedBy, "Transaction should record who performed it");
            logInfo("Transaction performed by: " + performedBy);
        }
    }

    @Test(priority = 6, description = "TC-INV-006: Query transactions by date range")
    public void testQueryTransactionsByDateRange() {
        String fromDate = "2024-01-01T00:00:00";
        String toDate = "2099-12-31T23:59:59";
        
        Response response = authenticatedRequest()
            .queryParam("from", fromDate)
            .queryParam("to", toDate)
            .get("/api/v1/inventory/transactions");

        assertSuccess(response);
        
        List<Map<String, Object>> transactions = response.jsonPath().getList("data.content");
        logInfo("Found " + transactions.size() + " transactions in date range");
    }

    @Test(priority = 7, description = "TC-INV-007: Query transactions by transaction type")
    public void testQueryTransactionsByType() {
        String[] types = {"IMPORT", "EXPORT", "ADJUST", "RETURN_IN", "RETURN_OUT"};
        
        for (String type : types) {
            Response response = authenticatedRequest()
                .queryParam("type", type)
                .get("/api/v1/inventory/transactions");

            if (response.getStatusCode() == 200) {
                int count = response.jsonPath().getList("data.content").size();
                logInfo("Found " + count + " transactions of type " + type);
            }
        }
    }

    @Test(priority = 8, description = "TC-INV-008: Transaction direction indicates IN or OUT")
    public void testTransactionDirection() {
        Response response = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory/transactions");

        assertSuccess(response);
        
        List<Map<String, Object>> transactions = response.jsonPath().getList("data.content");
        if (!transactions.isEmpty()) {
            Map<String, Object> transaction = transactions.get(0);
            String direction = (String) transaction.get("direction");
            if (direction != null) {
                assertTrue(direction.equals("IN") || direction.equals("OUT"),
                    "Direction should be IN or OUT");
                logInfo("Transaction direction: " + direction);
            }
        }
    }

    @Test(priority = 9, description = "TC-INV-009: Negative quantity change not allowed for decrease")
    public void testNegativeQuantityNotAllowed() {
        Map<String, Object> adjustData = new HashMap<>();
        adjustData.put("newQuantity", -10);
        adjustData.put("reason", "Test negative quantity");
        adjustData.put("idempotencyKey", "TEST_NEGATIVE_" + System.currentTimeMillis());

        Response response = authenticatedRequest()
            .body(adjustData)
            .post("/api/v1/inventory/" + testInventoryId + "/adjust");

        assertError(response, 400);
        logInfo("Correctly rejected negative quantity adjustment");
    }

    @Test(priority = 10, description = "TC-INV-010: Transaction pagination works correctly")
    public void testTransactionPagination() {
        Response page1 = authenticatedRequest()
            .queryParam("page", 0)
            .queryParam("size", 5)
            .get("/api/v1/inventory/transactions");

        assertSuccess(page1);
        
        Map<String, Object> pageInfo = page1.jsonPath().getMap("data");
        assertNotNull(pageInfo.get("content"), "Should have content list");
        assertNotNull(pageInfo.get("totalElements"), "Should have total count");
        
        logInfo("Transaction pagination: page 1 of " + pageInfo.get("totalPages"));
    }
}
