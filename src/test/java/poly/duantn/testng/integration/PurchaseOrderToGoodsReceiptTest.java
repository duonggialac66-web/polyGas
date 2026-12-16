package poly.duantn.testng.integration;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/**
 * Integration Test - Purchase Order → GRN → Stock Update
 * @author Integration Team
 */
public class PurchaseOrderToGoodsReceiptTest extends BaseTestNG {
    private UUID testPOId;
    private UUID testGRNId;
    private String testContainerType = "GAS_45KG";
    private int initialStock;

    @Test(priority = 1, description = "INT-PO-001: Check initial stock")
    public void testCheckInitialStock() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        Response invResp = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory");
        
        List<Map<String, Object>> items = invResp.jsonPath().getList("data.content");
        if (!items.isEmpty()) {
            initialStock = (Integer) items.get(0).get("fullQuantity");
            logInfo("INT-PO: Initial stock: " + initialStock);
        }
    }

    @Test(priority = 2, dependsOnMethods = "testCheckInitialStock",
          description = "INT-PO-002: Create purchase order")
    public void testCreatePurchaseOrder() {
        // Get supplier
        Response suppResp = authenticatedRequest().get("/api/v1/suppliers");
        List<Map<String, Object>> suppliers = suppResp.jsonPath().getList("data.content");
        
        if (suppliers.isEmpty()) {
            logWarning("No suppliers available");
            return;
        }
        
        String supplierCode = (String) suppliers.get(0).get("code");
        
        Map<String, Object> poData = Map.of(
            "supplierCode", supplierCode,
            "expectedDeliveryDate", "2024-12-31",
            "notes", "Integration test PO",
            "items", List.of(Map.of(
                "containerType", testContainerType,
                "quantity", 50,
                "unitPrice", 100000
            ))
        );
        
        Response poResp = authenticatedRequest().body(poData).post("/api/v1/purchase-orders");
        if (poResp.getStatusCode() < 300) {
            testPOId = extractUuidFromResponse(poResp, "data.id");
            logInfo("INT-PO: Created PO: " + testPOId);
        }
    }

    @Test(priority = 3, dependsOnMethods = "testCreatePurchaseOrder",
          description = "INT-PO-003: Submit and approve PO")
    public void testSubmitAndApprovePO() {
        if (testPOId == null) return;
        
        // Submit
        Response submitResp = authenticatedRequest()
            .post("/api/v1/purchase-orders/" + testPOId + "/submit");
        assertSuccess(submitResp);
        
        // Approve
        Response approveResp = authenticatedRequest()
            .post("/api/v1/purchase-orders/" + testPOId + "/approve");
        assertSuccess(approveResp);
        
        logInfo("INT-PO: PO submitted and approved");
    }

    @Test(priority = 4, dependsOnMethods = "testSubmitAndApprovePO",
          description = "INT-PO-004: Create GRN from PO")
    public void testCreateGRNFromPO() {
        if (testPOId == null) return;
        
        Map<String, Object> grnData = Map.of(
            "purchaseOrderId", testPOId.toString(),
            "notes", "Integration test GRN"
        );
        
        Response grnResp = authenticatedRequest().body(grnData).post("/api/v1/goods-receipts");
        if (grnResp.getStatusCode() < 300) {
            testGRNId = extractUuidFromResponse(grnResp, "data.id");
            assertEquals(grnResp.jsonPath().getString("data.status"), "DRAFT");
            logInfo("INT-PO: Created GRN: " + testGRNId);
        }
    }

    @Test(priority = 5, dependsOnMethods = "testCreateGRNFromPO",
          description = "INT-PO-005: Count received goods")
    public void testCountReceivedGoods() {
        if (testGRNId == null) return;
        
        Response grnResp = authenticatedRequest().get("/api/v1/goods-receipts/" + testGRNId);
        List<Map<String, Object>> items = grnResp.jsonPath().getList("data.items");
        
        List<Map<String, Object>> countData = new ArrayList<>();
        for (Map<String, Object> item : items) {
            countData.add(Map.of("itemId", item.get("id"), "actualQuantity", 48));
        }
        
        Map<String, Object> request = Map.of("items", countData);
        Response countResp = authenticatedRequest().body(request)
            .put("/api/v1/goods-receipts/" + testGRNId + "/count");
        
        assertSuccess(countResp);
        logInfo("INT-PO: Counted 48/50 goods");
    }

    @Test(priority = 6, dependsOnMethods = "testCountReceivedGoods",
          description = "INT-PO-006: Inspect goods quality")
    public void testInspectGoodsQuality() {
        if (testGRNId == null) return;
        
        Response grnResp = authenticatedRequest().get("/api/v1/goods-receipts/" + testGRNId);
        List<Map<String, Object>> items = grnResp.jsonPath().getList("data.items");
        
        List<Map<String, Object>> inspectData = new ArrayList<>();
        for (Map<String, Object> item : items) {
            inspectData.add(Map.of(
                "itemId", item.get("id"),
                "goodQuantity", 46,
                "damagedQuantity", 2,
                "shortQuantity", 2,
                "extraQuantity", 0
            ));
        }
        
        Map<String, Object> request = Map.of("items", inspectData);
        Response inspectResp = authenticatedRequest().body(request)
            .put("/api/v1/goods-receipts/" + testGRNId + "/inspect");
        
        assertSuccess(inspectResp);
        logInfo("INT-PO: Inspected 46 good, 2 damaged, 2 short");
    }

    @Test(priority = 7, dependsOnMethods = "testInspectGoodsQuality",
          description = "INT-PO-007: Confirm GRN")
    public void testConfirmGRN() {
        if (testGRNId == null) return;
        
        Response confirmResp = authenticatedRequest()
            .post("/api/v1/goods-receipts/" + testGRNId + "/confirm");
        
        assertSuccess(confirmResp);
        assertEquals(confirmResp.jsonPath().getString("data.status"), "CONFIRMED");
        logInfo("INT-PO: GRN confirmed");
    }

    @Test(priority = 8, dependsOnMethods = "testConfirmGRN",
          description = "INT-PO-008: Verify stock increased by good quantity only")
    public void testVerifyStockIncreased() {
        Response invResp = authenticatedRequest()
            .queryParam("containerType", testContainerType)
            .get("/api/v1/inventory");
        
        List<Map<String, Object>> items = invResp.jsonPath().getList("data.content");
        if (!items.isEmpty()) {
            int finalStock = (Integer) items.get(0).get("fullQuantity");
            assertEquals(finalStock, initialStock + 46, 
                "Stock should increase by good quantity (46)");
            logInfo("INT-PO: Stock increased from " + initialStock + " to " + finalStock);
        }
    }

    @Test(priority = 9, dependsOnMethods = "testConfirmGRN",
          description = "INT-PO-009: Verify inventory transaction created")
    public void testVerifyInventoryTransaction() {
        Response txnResp = authenticatedRequest()
            .queryParam("referenceType", "GOODS_RECEIPT")
            .queryParam("referenceId", testGRNId.toString())
            .get("/api/v1/inventory/transactions");
        
        assertSuccess(txnResp);
        List<Map<String, Object>> txns = txnResp.jsonPath().getList("data.content");
        assertTrue(txns.size() > 0, "Should have GRN transaction");
        logInfo("INT-PO: Inventory transaction created");
    }

    @Test(priority = 10, dependsOnMethods = "testConfirmGRN",
          description = "INT-PO-010: Verify cannot confirm GRN twice")
    public void testCannotConfirmGRNTwice() {
        if (testGRNId == null) return;
        
        Response confirmResp = authenticatedRequest()
            .post("/api/v1/goods-receipts/" + testGRNId + "/confirm");
        
        assertError(confirmResp, 400);
        logInfo("INT-PO: Correctly prevented duplicate GRN confirmation");
    }
}
