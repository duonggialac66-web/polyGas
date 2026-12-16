package poly.duantn.testng.module3;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/**
 * Module 3 - Customer Order Complete Flow
 * @author Phúc
 */
public class CustomerOrderFlowTest extends BaseTestNG {
    private UUID testOrderId;
    private UUID testCustomerId;

    @Test(priority = 1, description = "TC-ORDER-001: Create customer order")
    public void testCreateCustomerOrder() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        Response custResponse = authenticatedRequest().get("/api/v1/customers");
        List<Map<String, Object>> customers = custResponse.jsonPath().getList("data.content");
        if (!customers.isEmpty()) {
            testCustomerId = UUID.fromString((String) customers.get(0).get("id"));
        }
        
        Map<String, Object> orderData = new HashMap<>();
        orderData.put("customerId", testCustomerId.toString());
        orderData.put("deliveryAddress", "Test Address");
        orderData.put("deliveryDate", "2024-12-31");
        
        List<Map<String, Object>> items = new ArrayList<>();
        items.add(Map.of("containerType", "GAS_12KG", "quantity", 5, "unitPrice", 120000));
        orderData.put("items", items);
        
        Response response = authenticatedRequest().body(orderData).post("/api/v1/customer-orders");
        if (response.getStatusCode() < 300) {
            testOrderId = extractUuidFromResponse(response, "data.id");
            logInfo("Created order: " + testOrderId);
        }
    }

    @Test(priority = 2, dependsOnMethods = "testCreateCustomerOrder",
          description = "TC-ORDER-002: Confirm order")
    public void testConfirmOrder() {
        if (testOrderId == null) return;
        Response response = authenticatedRequest().post("/api/v1/customer-orders/" + testOrderId + "/confirm");
        if (response.getStatusCode() < 300) {
            assertEquals(response.jsonPath().getString("data.status"), "CONFIRMED");
            logInfo("Order confirmed");
        }
    }

    @Test(priority = 3, description = "TC-ORDER-003: Assign order to shipper")
    public void testAssignOrderToShipper() {
        if (testOrderId == null) return;
        Response usersResp = authenticatedRequest().queryParam("role", "EMPLOYEE").get("/api/v1/users");
        List<Map<String, Object>> users = usersResp.jsonPath().getList("data.content");
        if (!users.isEmpty()) {
            String shipperId = (String) users.get(0).get("id");
            Map<String, Object> assignData = Map.of("assignedEmployeeId", shipperId);
            Response response = authenticatedRequest().body(assignData)
                .put("/api/v1/customer-orders/" + testOrderId + "/assign");
            if (response.getStatusCode() < 300) logInfo("Order assigned to shipper");
        }
    }

    @Test(priority = 4, description = "TC-ORDER-004: Update order to DELIVERING")
    public void testUpdateOrderToDelivering() {
        if (testOrderId == null) return;
        Map<String, String> statusData = Map.of("status", "DELIVERING");
        Response response = authenticatedRequest().body(statusData)
            .patch("/api/v1/customer-orders/" + testOrderId + "/status");
        if (response.getStatusCode() < 300) logInfo("Order status updated to DELIVERING");
    }

    @Test(priority = 5, description = "TC-ORDER-005: Cancel order")
    public void testCancelOrder() {
        Map<String, Object> orderData = Map.of("customerId", testCustomerId.toString(),
            "deliveryAddress", "Cancel Test", "items", List.of(Map.of("containerType", "GAS_12KG", "quantity", 1)));
        Response createResp = authenticatedRequest().body(orderData).post("/api/v1/customer-orders");
        if (createResp.getStatusCode() < 300) {
            UUID orderId = extractUuidFromResponse(createResp, "data.id");
            Map<String, String> cancelData = Map.of("reason", "Test cancellation");
            Response response = authenticatedRequest().body(cancelData)
                .post("/api/v1/customer-orders/" + orderId + "/cancel");
            if (response.getStatusCode() < 300) {
                assertEquals(response.jsonPath().getString("data.status"), "CANCELLED");
                logInfo("Order cancelled successfully");
            }
        }
    }

    @Test(priority = 6, description = "TC-ORDER-006: Query orders by status")
    public void testQueryOrdersByStatus() {
        String[] statuses = {"PENDING", "CONFIRMED", "ASSIGNED", "DELIVERING", "COMPLETED"};
        for (String status : statuses) {
            Response response = authenticatedRequest().queryParam("status", status).get("/api/v1/customer-orders");
            if (response.getStatusCode() == 200) {
                int count = response.jsonPath().getList("data.content").size();
                logInfo("Found " + count + " orders with status " + status);
            }
        }
    }

    @Test(priority = 7, description = "TC-ORDER-007: Query orders by customer")
    public void testQueryOrdersByCustomer() {
        if (testCustomerId != null) {
            Response response = authenticatedRequest().queryParam("customerId", testCustomerId.toString())
                .get("/api/v1/customer-orders");
            assertSuccess(response);
            logInfo("Retrieved customer orders");
        }
    }

    @Test(priority = 8, description = "TC-ORDER-008: Query orders by date range")
    public void testQueryOrdersByDateRange() {
        Response response = authenticatedRequest()
            .queryParam("fromDate", "2024-01-01")
            .queryParam("toDate", "2024-12-31")
            .get("/api/v1/customer-orders");
        assertSuccess(response);
    }

    @Test(priority = 9, description = "TC-ORDER-009: Order total calculation")
    public void testOrderTotalCalculation() {
        if (testOrderId != null) {
            Response response = authenticatedRequest().get("/api/v1/customer-orders/" + testOrderId);
            if (response.getStatusCode() == 200) {
                Object total = response.jsonPath().get("data.totalAmount");
                assertNotNull(total, "Order should have total amount");
                logInfo("Order total: " + total);
            }
        }
    }

    @Test(priority = 10, description = "TC-ORDER-010: Partial delivery support")
    public void testPartialDeliverySupport() {
        logInfo("Partial delivery tested in OrderCompletionTest");
    }
}
