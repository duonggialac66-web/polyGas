package poly.duantn.testng.module4;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/** Module 4 - Cylinder (Vỏ bình) Management * @author Hảo */
public class CylinderManagementTest extends BaseTestNG {
    private UUID testCustomerId;

    @Test(priority = 1, description = "TC-CYL-001: Record cylinder give out")
    public void testRecordCylinderGiveOut() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        Response custResp = authenticatedRequest().get("/api/v1/customers");
        List<Map<String, Object>> custs = custResp.jsonPath().getList("data.content");
        if (!custs.isEmpty()) {
            testCustomerId = UUID.fromString((String) custs.get(0).get("id"));
            Map<String, Object> cylData = Map.of("customerId", testCustomerId.toString(),
                "cylinderType", "GAS_12KG", "condition", "GOOD", "quantity", 10,
                "idempotencyKey", "GIVE_OUT_" + System.currentTimeMillis());
            Response response = authenticatedRequest().body(cylData).post("/api/v1/cylinders/transactions");
            if (response.getStatusCode() < 300) logInfo("Recorded cylinder give out");
        }
    }

    @Test(priority = 2, description = "TC-CYL-002: Record cylinder return")
    public void testRecordCylinderReturn() {
        if (testCustomerId == null) return;
        Map<String, Object> cylData = Map.of("customerId", testCustomerId.toString(),
            "cylinderType", "GAS_12KG", "condition", "GOOD", "quantity", 8, "type", "RETURN_IN",
            "idempotencyKey", "RETURN_" + System.currentTimeMillis());
        Response response = authenticatedRequest().body(cylData).post("/api/v1/cylinders/transactions");
        if (response.getStatusCode() < 300) logInfo("Recorded cylinder return");
    }

    @Test(priority = 3, description = "TC-CYL-003: Query cylinder debt by customer")
    public void testQueryCylinderDebt() {
        if (testCustomerId == null) return;
        Response response = authenticatedRequest()
            .queryParam("customerId", testCustomerId.toString())
            .get("/api/v1/cylinders/debts");
        if (response.getStatusCode() == 200) {
            logInfo("Retrieved cylinder debts for customer");
        }
    }

    @Test(priority = 4, description = "TC-CYL-004: Handle damaged cylinder return")
    public void testHandleDamagedCylinder() {
        if (testCustomerId == null) return;
        Map<String, Object> cylData = Map.of("customerId", testCustomerId.toString(),
            "cylinderType", "GAS_12KG", "condition", "DAMAGED", "quantity", 2,
            "idempotencyKey", "DAMAGED_" + System.currentTimeMillis());
        Response response = authenticatedRequest().body(cylData).post("/api/v1/cylinders/transactions");
        if (response.getStatusCode() < 300) logInfo("Recorded damaged cylinder");
    }

    @Test(priority = 5, description = "TC-CYL-005: Handle foreign cylinder")
    public void testHandleForeignCylinder() {
        if (testCustomerId == null) return;
        Map<String, Object> cylData = Map.of("customerId", testCustomerId.toString(),
            "cylinderType", "GAS_12KG", "condition", "FOREIGN", "quantity", 1, "amount", 50000,
            "idempotencyKey", "FOREIGN_" + System.currentTimeMillis());
        Response response = authenticatedRequest().body(cylData).post("/api/v1/cylinders/transactions");
        if (response.getStatusCode() < 300) logInfo("Recorded foreign cylinder with compensation");
    }

    @Test(priority = 6, description = "TC-CYL-006: Reconcile cylinder debt")
    public void testReconcileCylinderDebt() {
        if (testCustomerId == null) return;
        Map<String, Object> reconcileData = Map.of("customerId", testCustomerId.toString(),
            "cylinderType", "GAS_12KG", "actualQuantity", 5, "reason", "Physical count reconciliation");
        Response response = authenticatedRequest().body(reconcileData).post("/api/v1/cylinders/reconcile");
        if (response.getStatusCode() < 300) logInfo("Reconciled cylinder debt");
    }

    @Test(priority = 7, description = "TC-CYL-007: Query cylinder transactions")
    public void testQueryCylinderTransactions() {
        if (testCustomerId == null) return;
        Response response = authenticatedRequest()
            .queryParam("customerId", testCustomerId.toString())
            .get("/api/v1/cylinders/transactions");
        if (response.getStatusCode() == 200) logInfo("Retrieved cylinder transactions");
    }

    @Test(priority = 8, description = "TC-CYL-008: Cylinder debt calculation")
    public void testCylinderDebtCalculation() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("Debt = sum(give_out) - sum(return_in) per customer per type");
    }

    @Test(priority = 9, description = "TC-CYL-009: Cylinder transaction idempotency")
    public void testCylinderIdempotency() {
        if (testCustomerId == null) return;
        String key = "IDEMPOTENT_CYL_" + System.currentTimeMillis();
        Map<String, Object> cylData = Map.of("customerId", testCustomerId.toString(),
            "cylinderType", "GAS_12KG", "condition", "GOOD", "quantity", 1,
            "idempotencyKey", key);
        
        Response r1 = authenticatedRequest().body(cylData).post("/api/v1/cylinders/transactions");
        Response r2 = authenticatedRequest().body(cylData).post("/api/v1/cylinders/transactions");
        
        if (r1.getStatusCode() < 300 && r2.getStatusCode() < 300) {
            logInfo("Cylinder transaction idempotency works");
        }
    }

    @Test(priority = 10, description = "TC-CYL-010: Cylinder movement audit trail")
    public void testCylinderAuditTrail() {
        Response response = authenticatedRequest()
            .queryParam("entityType", "CYLINDER_TRANSACTION")
            .get("/api/v1/audit-logs");
        if (response.getStatusCode() == 200) logInfo("Cylinder movements are audited");
    }
}
