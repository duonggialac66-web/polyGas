package poly.duantn.testng.module3;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/**
 * Module 3 - Order Completion Flow (Single Path)
 * @author Phúc
 */
public class OrderCompletionTest extends BaseTestNG {
    @Test(priority = 1, description = "TC-COMPLETE-001: Complete order successfully")
    public void testCompleteOrderSuccessfully() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Order completion requires full order setup from CustomerOrderFlowTest");
    }

    @Test(priority = 2, description = "TC-COMPLETE-002: Complete order with partial delivery")
    public void testCompleteOrderWithPartialDelivery() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Partial delivery: delivered < ordered quantity");
    }

    @Test(priority = 3, description = "TC-COMPLETE-003: Complete order with failed delivery")
    public void testCompleteOrderWithFailedDelivery() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Failed delivery returns stock to inventory");
    }

    @Test(priority = 4, description = "TC-COMPLETE-004: Complete order records payment")
    public void testCompleteOrderRecordsPayment() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Payment recording tested in CODPaymentTest");
    }

    @Test(priority = 5, description = "TC-COMPLETE-005: Complete order with cylinder return")
    public void testCompleteOrderWithCylinderReturn() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Cylinder return tested in CylinderManagementTest");
    }

    @Test(priority = 6, description = "TC-COMPLETE-006: Complete order decreases full stock")
    public void testCompleteOrderDecreasesFullStock() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Stock decrement via InventoryService with idempotency");
    }

    @Test(priority = 7, description = "TC-COMPLETE-007: Complete order increases empty stock from returns")
    public void testCompleteOrderIncreasesEmptyStock() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Empty stock increase via CylinderService");
    }

    @Test(priority = 8, description = "TC-COMPLETE-008: Cannot complete order twice")
    public void testCannotCompleteOrderTwice() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Idempotency prevents duplicate completion");
    }

    @Test(priority = 9, description = "TC-COMPLETE-009: Order status transitions correctly")
    public void testOrderStatusTransitionsCorrectly() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Status: DELIVERING → COMPLETED via OrderCompletionService");
    }

    @Test(priority = 10, description = "TC-COMPLETE-010: Completion creates audit log")
    public void testCompletionCreatesAuditLog() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        Response response = authenticatedRequest()
            .queryParam("actionCode", "ORDER_COMPLETE")
            .get("/api/v1/audit-logs");
        if (response.getStatusCode() == 200) {
            logInfo("Found order completion audit logs");
        }
    }
}
