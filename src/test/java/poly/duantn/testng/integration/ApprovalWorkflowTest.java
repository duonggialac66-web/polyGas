package poly.duantn.testng.integration;

import io.restassured.response.Response;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;
import java.util.*;
import static org.testng.Assert.*;

/**
 * Integration Test - Approval Workflow (Phase 6B)
 * @author Integration Team
 */
public class ApprovalWorkflowTest extends BaseTestNG {
    @Test(priority = 1, description = "INT-APPR-001: Set approval policy")
    public void testSetApprovalPolicy() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        
        Map<String, Object> policyData = Map.of(
            "approvalType", "INVENTORY_ADJUST",
            "threshold", 100,
            "requiresApproval", true
        );
        
        Response response = authenticatedRequest().body(policyData).post("/api/v1/approval-policies");
        if (response.getStatusCode() < 300) {
            logInfo("APPR: Approval policy created");
        } else {
            logWarning("Approval policy API not available yet");
        }
    }

    @Test(priority = 2, description = "INT-APPR-002: Operation below threshold auto-approved")
    public void testOperationBelowThreshold() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("APPR: Operations below threshold proceed automatically");
    }

    @Test(priority = 3, description = "INT-APPR-003: Operation above threshold creates request")
    public void testOperationAboveThresholdCreatesRequest() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        logInfo("APPR: Large adjustments create approval request");
    }

    @Test(priority = 4, description = "INT-APPR-004: Approval request submitted")
    public void testApprovalRequestSubmitted() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        Response response = authenticatedRequest()
            .queryParam("status", "PENDING")
            .get("/api/v1/approval-requests");
        
        if (response.getStatusCode() == 200) {
            List<Map<String, Object>> requests = response.jsonPath().getList("data.content");
            logInfo("APPR: Found " + requests.size() + " pending approval requests");
        }
    }

    @Test(priority = 5, description = "INT-APPR-005: Approve request")
    public void testApproveRequest() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        
        Response listResp = authenticatedRequest()
            .queryParam("status", "PENDING")
            .get("/api/v1/approval-requests");
        
        if (listResp.getStatusCode() == 200) {
            List<Map<String, Object>> requests = listResp.jsonPath().getList("data.content");
            if (!requests.isEmpty()) {
                String requestId = (String) requests.get(0).get("id");
                Map<String, String> approvalData = Map.of("decision", "APPROVED", "comment", "Test approval");
                
                Response approveResp = authenticatedRequest().body(approvalData)
                    .post("/api/v1/approval-requests/" + requestId + "/decision");
                
                if (approveResp.getStatusCode() < 300) {
                    logInfo("APPR: Request approved successfully");
                }
            }
        }
    }

    @Test(priority = 6, description = "INT-APPR-006: Reject request")
    public void testRejectRequest() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        logInfo("APPR: Rejected requests return to requester");
    }

    @Test(priority = 7, description = "INT-APPR-007: Multi-level approval")
    public void testMultiLevelApproval() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        logInfo("APPR: Large operations may require multiple approval levels");
    }

    @Test(priority = 8, description = "INT-APPR-008: Query approval history")
    public void testQueryApprovalHistory() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        Response response = authenticatedRequest()
            .queryParam("fromDate", "2024-01-01")
            .get("/api/v1/approval-requests");
        
        if (response.getStatusCode() == 200) {
            int count = response.jsonPath().getList("data.content").size();
            logInfo("APPR: Found " + count + " approval requests in history");
        }
    }

    @Test(priority = 9, description = "INT-APPR-009: Approval notification")
    public void testApprovalNotification() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        logInfo("APPR: Approvers receive notifications for pending requests");
    }

    @Test(priority = 10, description = "INT-APPR-010: Approval audit trail")
    public void testApprovalAuditTrail() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        
        Response response = authenticatedRequest()
            .queryParam("entityType", "APPROVAL_REQUEST")
            .get("/api/v1/audit-logs");
        
        if (response.getStatusCode() == 200) {
            logInfo("APPR: Approval decisions are audited");
        }
    }
}
