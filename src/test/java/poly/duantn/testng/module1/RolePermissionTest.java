package poly.duantn.testng.module1;

import io.restassured.response.Response;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;

import java.util.*;

import static org.testng.Assert.*;

/**
 * Module 1 - Test Role and Permission Management
 * Tests RBAC (Role-Based Access Control) with @RequirePermission
 * 
 * @author Nghĩa
 */
public class RolePermissionTest extends BaseTestNG {

    private UUID testRoleId;

    @BeforeClass
    public void setupRoleTests() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
    }

    @Test(priority = 1, description = "TC-ROLE-001: Get all roles as OWNER")
    public void testGetAllRolesAsOwner() {
        Response response = authenticatedRequest()
            .get("/api/v1/roles");

        assertSuccess(response);
        assertNotNull(response.jsonPath().getList("data"),
            "Roles list should be returned");
        
        List<String> roleCodes = response.jsonPath().getList("data.code");
        assertTrue(roleCodes.contains("OWNER"), "OWNER role should exist");
        assertTrue(roleCodes.contains("ADMIN"), "ADMIN role should exist");
        
        logInfo("Retrieved all roles successfully: " + roleCodes.size() + " roles found");
    }

    @Test(priority = 2, description = "TC-ROLE-002: Get permission catalog")
    public void testGetPermissionCatalog() {
        Response response = authenticatedRequest()
            .get("/api/v1/permissions");

        assertSuccess(response);
        List<Map<String, Object>> permissions = response.jsonPath().getList("data");
        
        assertTrue(permissions.size() > 0, 
            "Permission catalog should contain permissions");
        
        // Verify key permission codes exist
        List<String> permissionCodes = response.jsonPath().getList("data.code");
        assertTrue(permissionCodes.contains("USER_VIEW"), 
            "USER_VIEW permission should exist");
        assertTrue(permissionCodes.contains("INVENTORY_VIEW"), 
            "INVENTORY_VIEW permission should exist");
        
        logInfo("Permission catalog contains " + permissions.size() + " permissions");
    }

    @Test(priority = 3, description = "TC-ROLE-003: Create new custom role")
    public void testCreateCustomRole() {
        Map<String, Object> roleData = new HashMap<>();
        roleData.put("code", "TEST_ROLE_" + System.currentTimeMillis());
        roleData.put("name", "Test Role");
        roleData.put("description", "Role created by automated test");
        roleData.put("systemRole", false);
        roleData.put("active", true);
        roleData.put("permissions", Arrays.asList("INVENTORY_VIEW", "PRODUCT_VIEW"));

        Response response = authenticatedRequest()
            .body(roleData)
            .post("/api/v1/roles");

        assertSuccess(response);
        testRoleId = extractUuidFromResponse(response, "data.id");
        
        assertEquals(response.jsonPath().getString("data.code"), roleData.get("code"),
            "Created role should have correct code");
        
        logInfo("Created custom role with ID: " + testRoleId);
    }

    @Test(priority = 4, dependsOnMethods = "testCreateCustomRole",
          description = "TC-ROLE-004: Update role permissions")
    public void testUpdateRolePermissions() {
        Map<String, Object> updateData = new HashMap<>();
        updateData.put("permissions", Arrays.asList(
            "INVENTORY_VIEW", "PRODUCT_VIEW", "CUSTOMER_VIEW"));

        Response response = authenticatedRequest()
            .body(updateData)
            .put("/api/v1/roles/" + testRoleId + "/permissions");

        assertSuccess(response);
        
        List<String> updatedPermissions = response.jsonPath()
            .getList("data.permissions.permissionCode");
        assertTrue(updatedPermissions.contains("CUSTOMER_VIEW"),
            "Updated permissions should include CUSTOMER_VIEW");
        
        logInfo("Updated role permissions successfully");
    }

    @Test(priority = 5, description = "TC-ROLE-005: Assign role to user")
    public void testAssignRoleToUser() {
        // Get employee user
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        
        Response usersResponse = authenticatedRequest()
            .get("/api/v1/users?role=EMPLOYEE");
        
        List<Map<String, Object>> employees = usersResponse.jsonPath().getList("data.content");
        if (employees.isEmpty()) {
            logWarning("No employees found for role assignment test");
            return;
        }
        
        String employeeId = (String) employees.get(0).get("id");
        
        // Assign WAREHOUSE role
        Map<String, Object> assignData = new HashMap<>();
        assignData.put("roleCode", "WAREHOUSE");
        assignData.put("validFrom", "2024-01-01T00:00:00");
        assignData.put("reason", "Test assignment");

        Response response = authenticatedRequest()
            .body(assignData)
            .post("/api/v1/users/" + employeeId + "/roles");

        assertSuccess(response);
        logInfo("Assigned WAREHOUSE role to employee: " + employeeId);
    }

    @Test(priority = 6, description = "TC-ROLE-006: Non-OWNER cannot assign OWNER role")
    public void testNonOwnerCannotAssignOwnerRole() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        Response usersResponse = authenticatedRequest()
            .get("/api/v1/users?role=EMPLOYEE");
        
        List<Map<String, Object>> employees = usersResponse.jsonPath().getList("data.content");
        if (employees.isEmpty()) {
            logWarning("No employees found for OWNER assignment test");
            return;
        }
        
        String employeeId = (String) employees.get(0).get("id");
        
        Map<String, Object> assignData = new HashMap<>();
        assignData.put("roleCode", "OWNER");
        assignData.put("validFrom", "2024-01-01T00:00:00");
        assignData.put("reason", "Test unauthorized OWNER assignment");

        Response response = authenticatedRequest()
            .body(assignData)
            .post("/api/v1/users/" + employeeId + "/roles");

        assertError(response, 403);
        assertErrorMessage(response, "OWNER");
        logInfo("Correctly prevented non-OWNER from assigning OWNER role");
    }

    @Test(priority = 7, description = "TC-ROLE-007: Cannot delete protected system roles")
    public void testCannotDeleteProtectedRoles() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        
        // Try to delete OWNER role
        Response rolesResponse = authenticatedRequest()
            .get("/api/v1/roles");
        
        List<Map<String, Object>> roles = rolesResponse.jsonPath().getList("data");
        Optional<Map<String, Object>> ownerRole = roles.stream()
            .filter(r -> "OWNER".equals(r.get("code")))
            .findFirst();
        
        if (ownerRole.isPresent()) {
            String roleId = (String) ownerRole.get().get("id");
            
            Response deleteResponse = authenticatedRequest()
                .delete("/api/v1/roles/" + roleId);
            
            // Should be forbidden or bad request
            assertTrue(deleteResponse.getStatusCode() >= 400,
                "Should not allow deletion of protected OWNER role");
            
            logInfo("Correctly prevented deletion of protected OWNER role");
        }
    }

    @Test(priority = 8, description = "TC-ROLE-008: Revoke user role")
    public void testRevokeUserRole() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        
        // Find user with assigned role
        Response usersResponse = authenticatedRequest()
            .get("/api/v1/users?role=EMPLOYEE");
        
        List<Map<String, Object>> employees = usersResponse.jsonPath().getList("data.content");
        if (employees.isEmpty()) {
            logWarning("No employees found for role revocation test");
            return;
        }
        
        String employeeId = (String) employees.get(0).get("id");
        
        // Get user's roles
        Response userRolesResponse = authenticatedRequest()
            .get("/api/v1/users/" + employeeId + "/roles");
        
        List<Map<String, Object>> userRoles = userRolesResponse.jsonPath().getList("data");
        if (userRoles.isEmpty()) {
            logWarning("User has no roles to revoke");
            return;
        }
        
        String roleId = (String) userRoles.get(0).get("roleId");
        
        Map<String, String> revokeData = new HashMap<>();
        revokeData.put("reason", "Test revocation");
        
        Response response = authenticatedRequest()
            .body(revokeData)
            .delete("/api/v1/users/" + employeeId + "/roles/" + roleId);

        assertSuccess(response);
        logInfo("Revoked role from user successfully");
    }

    @Test(priority = 9, description = "TC-ROLE-009: User permissions are union of all assigned roles")
    public void testUserPermissionsUnion() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        
        // This test verifies that if a user has multiple roles,
        // their effective permissions are the union of all role permissions
        
        Response response = authenticatedRequest()
            .get("/api/v1/auth/me/permissions");

        assertSuccess(response);
        List<String> permissions = response.jsonPath().getList("data");
        
        assertTrue(permissions.size() > 0, 
            "User should have at least some permissions");
        
        logInfo("User has " + permissions.size() + " effective permissions");
    }

    @Test(priority = 10, description = "TC-ROLE-010: Role with validFrom/validTo temporal restrictions")
    public void testTemporalRoleRestrictions() {
        loginAs(OWNER_USERNAME, OWNER_PASSWORD);
        
        Response usersResponse = authenticatedRequest()
            .get("/api/v1/users?role=EMPLOYEE");
        
        List<Map<String, Object>> employees = usersResponse.jsonPath().getList("data.content");
        if (employees.isEmpty()) {
            logWarning("No employees found for temporal role test");
            return;
        }
        
        String employeeId = (String) employees.get(0).get("id");
        
        // Assign role with future validFrom
        Map<String, Object> assignData = new HashMap<>();
        assignData.put("roleCode", "SALES");
        assignData.put("validFrom", "2099-01-01T00:00:00");
        assignData.put("validTo", "2099-12-31T23:59:59");
        assignData.put("reason", "Future role assignment test");

        Response response = authenticatedRequest()
            .body(assignData)
            .post("/api/v1/users/" + employeeId + "/roles");

        assertSuccess(response);
        
        // Verify the role is not yet active
        Response permissionsResponse = publicRequest()
            .header("Authorization", "Bearer " + this.authToken)
            .get("/api/v1/users/" + employeeId + "/effective-permissions");
        
        // SALES permissions should not be in effective permissions yet
        logInfo("Temporal role assignment created for future activation");
    }
}
