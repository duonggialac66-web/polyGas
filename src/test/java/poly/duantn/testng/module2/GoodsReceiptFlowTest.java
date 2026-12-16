package poly.duantn.testng.module2;

import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;

import java.util.*;

import static org.testng.Assert.*;

/**
 * Module 2 - Test Goods Receipt Note (GRN) Complete Flow
 * Tests: Create GRN → Count → Inspect → Confirm → Stock updated
 * 
 * @author Nhật Anh
 */
public class GoodsReceiptFlowTest extends BaseTestNG {

    private UUID testPurchaseOrderId;
    private UUID testGoodsReceiptId;
    private String testSupplierCode;

    @BeforeClass
    public void setupGrnTests() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        // Create a test purchase order first
        createTestPurchaseOrder();
    }

    private void createTestPurchaseOrder() {
        // Get a supplier
        Response suppliersResponse = authenticatedRequest()
            .get("/api/v1/suppliers");
        
        List<Map<String, Object>> suppliers = suppliersResponse.jsonPath().getList("data.content");
        if (!suppliers.isEmpty()) {
            testSupplierCode = (String) suppliers.get(0).get("code");
        }

        // Create PO
        Map<String, Object> poData = new HashMap<>();
        poData.put("supplierCode", testSupplierCode);
        poData.put("expectedDeliveryDate", "2024-12-31");
        poData.put("notes", "Test PO for GRN flow");
        
        List<Map<String, Object>> items = new ArrayList<>();
        Map<String, Object> item = new HashMap<>();
        item.put("containerType", "GAS_12KG");
        item.put("quantity", 100);
        item.put("unitPrice", 100000);
        items.add(item);
        poData.put("items", items);

        Response poResponse = authenticatedRequest()
            .body(poData)
            .post("/api/v1/purchase-orders");

        if (poResponse.getStatusCode() < 300) {
            testPurchaseOrderId = extractUuidFromResponse(poResponse, "data.id");
            
            // Submit and approve PO
            authenticatedRequest()
                .post("/api/v1/purchase-orders/" + testPurchaseOrderId + "/submit");
            authenticatedRequest()
                .post("/api/v1/purchase-orders/" + testPurchaseOrderId + "/approve");
            
            logInfo("Created test PO: " + testPurchaseOrderId);
        }
    }

    @Test(priority = 1, description = "TC-GRN-001: Create GRN from approved PO")
    public void testCreateGrnFromPo() {
        if (testPurchaseOrderId == null) {
            logWarning("No test PO available");
            return;
        }

        Map<String, Object> grnData = new HashMap<>();
        grnData.put("purchaseOrderId", testPurchaseOrderId.toString());
        grnData.put("notes", "Test GRN creation");

        Response response = authenticatedRequest()
            .body(grnData)
            .post("/api/v1/goods-receipts");

        assertSuccess(response);
        testGoodsReceiptId = extractUuidFromResponse(response, "data.id");
        
        assertEquals(response.jsonPath().getString("data.status"), "DRAFT",
            "New GRN should have DRAFT status");
        
        logInfo("Created GRN: " + testGoodsReceiptId);
    }

    @Test(priority = 2, dependsOnMethods = "testCreateGrnFromPo",
          description = "TC-GRN-002: Count received goods")
    public void testCountReceivedGoods() {
        if (testGoodsReceiptId == null) {
            logWarning("No test GRN available");
            return;
        }

        // Get GRN details to get item IDs
        Response grnResponse = authenticatedRequest()
            .get("/api/v1/goods-receipts/" + testGoodsReceiptId);
        
        List<Map<String, Object>> items = grnResponse.jsonPath().getList("data.items");
        
        List<Map<String, Object>> countData = new ArrayList<>();
        for (Map<String, Object> item : items) {
            Map<String, Object> count = new HashMap<>();
            count.put("itemId", item.get("id"));
            count.put("actualQuantity", 95); // Count 95 out of 100 ordered
            countData.add(count);
        }

        Map<String, Object> request = new HashMap<>();
        request.put("items", countData);

        Response response = authenticatedRequest()
            .body(request)
            .put("/api/v1/goods-receipts/" + testGoodsReceiptId + "/count");

        assertSuccess(response);
        assertEquals(response.jsonPath().getString("data.status"), "COUNTING",
            "GRN status should be COUNTING after count");
        
        logInfo("Counted goods: 95/100");
    }

    @Test(priority = 3, dependsOnMethods = "testCountReceivedGoods",
          description = "TC-GRN-003: Inspect goods quality")
    public void testInspectGoods() {
        if (testGoodsReceiptId == null) {
            logWarning("No test GRN available");
            return;
        }

        Response grnResponse = authenticatedRequest()
            .get("/api/v1/goods-receipts/" + testGoodsReceiptId);
        
        List<Map<String, Object>> items = grnResponse.jsonPath().getList("data.items");
        
        List<Map<String, Object>> inspectData = new ArrayList<>();
        for (Map<String, Object> item : items) {
            Map<String, Object> inspect = new HashMap<>();
            inspect.put("itemId", item.get("id"));
            inspect.put("goodQuantity", 90);
            inspect.put("damagedQuantity", 5);
            inspect.put("shortQuantity", 5);  // 100 ordered - 95 received = 5 short
            inspect.put("extraQuantity", 0);
            inspectData.add(inspect);
        }

        Map<String, Object> request = new HashMap<>();
        request.put("items", inspectData);

        Response response = authenticatedRequest()
            .body(request)
            .put("/api/v1/goods-receipts/" + testGoodsReceiptId + "/inspect");

        assertSuccess(response);
        assertEquals(response.jsonPath().getString("data.status"), "INSPECTED",
            "GRN status should be INSPECTED after inspection");
        
        logInfo("Inspected: 90 good, 5 damaged, 5 short");
    }

    @Test(priority = 4, dependsOnMethods = "testInspectGoods",
          description = "TC-GRN-004: Confirm GRN and update stock")
    public void testConfirmGrnUpdatesStock() {
        if (testGoodsReceiptId == null) {
            logWarning("No test GRN available");
            return;
        }

        // Get stock before confirm
        Response invBefore = authenticatedRequest()
            .queryParam("containerType", "GAS_12KG")
            .get("/api/v1/inventory");
        
        int qtyBefore = 0;
        List<Map<String, Object>> invItems = invBefore.jsonPath().getList("data.content");
        if (!invItems.isEmpty()) {
            qtyBefore = (Integer) invItems.get(0).get("fullQuantity");
        }

        // Confirm GRN
        Response response = authenticatedRequest()
            .post("/api/v1/goods-receipts/" + testGoodsReceiptId + "/confirm");

        assertSuccess(response);
        assertEquals(response.jsonPath().getString("data.status"), "CONFIRMED",
            "GRN status should be CONFIRMED");

        // Check stock after confirm
        Response invAfter = authenticatedRequest()
            .queryParam("containerType", "GAS_12KG")
            .get("/api/v1/inventory");
        
        List<Map<String, Object>> invAfterItems = invAfter.jsonPath().getList("data.content");
        int qtyAfter = (Integer) invAfterItems.get(0).get("fullQuantity");
        
        assertEquals(qtyAfter, qtyBefore + 90, 
            "Stock should increase by 90 (good quantity only)");
        
        logInfo("GRN confirmed, stock increased from " + qtyBefore + " to " + qtyAfter);
    }

    @Test(priority = 5, description = "TC-GRN-005: Cannot confirm GRN twice")
    public void testCannotConfirmGrnTwice() {
        if (testGoodsReceiptId == null) {
            logWarning("No test GRN available");
            return;
        }

        // Try to confirm again
        Response response = authenticatedRequest()
            .post("/api/v1/goods-receipts/" + testGoodsReceiptId + "/confirm");

        assertError(response, 400);
        assertErrorMessage(response, "already");
        
        logInfo("Correctly prevented duplicate GRN confirmation");
    }

    @Test(priority = 6, description = "TC-GRN-006: GRN creates inventory transaction")
    public void testGrnCreatesInventoryTransaction() {
        if (testGoodsReceiptId == null) {
            logWarning("No test GRN available");
            return;
        }

        Response transactionResponse = authenticatedRequest()
            .queryParam("referenceType", "GOODS_RECEIPT")
            .queryParam("referenceId", testGoodsReceiptId.toString())
            .get("/api/v1/inventory/transactions");

        assertSuccess(transactionResponse);
        
        List<Map<String, Object>> transactions = transactionResponse.jsonPath()
            .getList("data.content");
        assertTrue(transactions.size() > 0, 
            "GRN confirmation should create inventory transaction");
        
        logInfo("Found " + transactions.size() + " inventory transactions from GRN");
    }

    @Test(priority = 7, description = "TC-GRN-007: Cancel GRN before confirmation")
    public void testCancelGrnBeforeConfirmation() {
        // Create new GRN for cancellation test
        if (testPurchaseOrderId == null) {
            logWarning("No test PO available");
            return;
        }

        Map<String, Object> grnData = new HashMap<>();
        grnData.put("purchaseOrderId", testPurchaseOrderId.toString());
        
        Response createResponse = authenticatedRequest()
            .body(grnData)
            .post("/api/v1/goods-receipts");

        if (createResponse.getStatusCode() >= 300) {
            logWarning("Cannot create GRN for cancellation test");
            return;
        }

        UUID grnId = extractUuidFromResponse(createResponse, "data.id");

        // Cancel it
        Map<String, String> cancelData = new HashMap<>();
        cancelData.put("reason", "Test cancellation");
        
        Response response = authenticatedRequest()
            .body(cancelData)
            .post("/api/v1/goods-receipts/" + grnId + "/cancel");

        assertSuccess(response);
        assertEquals(response.jsonPath().getString("data.status"), "CANCELLED",
            "GRN should be CANCELLED");
        
        logInfo("GRN cancelled successfully");
    }

    @Test(priority = 8, description = "TC-GRN-008: Cannot modify confirmed GRN")
    public void testCannotModifyConfirmedGrn() {
        if (testGoodsReceiptId == null) {
            logWarning("No test GRN available");
            return;
        }

        Map<String, Object> updateData = new HashMap<>();
        updateData.put("notes", "Attempting to modify confirmed GRN");
        
        Response response = authenticatedRequest()
            .body(updateData)
            .put("/api/v1/goods-receipts/" + testGoodsReceiptId);

        assertTrue(response.getStatusCode() >= 400,
            "Should not allow modification of confirmed GRN");
        
        logInfo("Correctly prevented modification of confirmed GRN");
    }

    @Test(priority = 9, description = "TC-GRN-009: GRN discrepancy tracking")
    public void testGrnDiscrepancyTracking() {
        if (testGoodsReceiptId == null) {
            logWarning("No test GRN available");
            return;
        }

        Response response = authenticatedRequest()
            .get("/api/v1/goods-receipts/" + testGoodsReceiptId);

        assertSuccess(response);
        
        List<Map<String, Object>> items = response.jsonPath().getList("data.items");
        for (Map<String, Object> item : items) {
            int ordered = (Integer) item.get("orderedQuantity");
            int actual = (Integer) item.get("actualQuantity");
            int shortage = (Integer) item.get("shortQuantity");
            
            logInfo("Discrepancy: Ordered=" + ordered + ", Actual=" + actual + 
                   ", Shortage=" + shortage);
        }
    }

    @Test(priority = 10, description = "TC-GRN-010: Query GRNs by status and date")
    public void testQueryGrnsByStatusAndDate() {
        Response confirmedGrns = authenticatedRequest()
            .queryParam("status", "CONFIRMED")
            .get("/api/v1/goods-receipts");

        assertSuccess(confirmedGrns);
        
        int confirmedCount = confirmedGrns.jsonPath().getList("data.content").size();
        logInfo("Found " + confirmedCount + " confirmed GRNs");

        Response draftGrns = authenticatedRequest()
            .queryParam("status", "DRAFT")
            .get("/api/v1/goods-receipts");

        assertSuccess(draftGrns);
        
        int draftCount = draftGrns.jsonPath().getList("data.content").size();
        logInfo("Found " + draftCount + " draft GRNs");
    }
}
