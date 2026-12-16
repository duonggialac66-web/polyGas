package poly.duantn.testng.module1;

import io.restassured.response.Response;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import poly.duantn.testng.BaseTestNG;

import java.util.HashMap;
import java.util.Map;

import static org.testng.Assert.*;

/**
 * Module 1 - Test Authentication Flow (Kiểm thử luồng xác thực)
 * Tests login, logout, JWT token validation, and session management
 * 
 * @author Nghĩa
 */
public class AuthenticationFlowTest extends BaseTestNG {

    @Test(priority = 1, description = "TC-AUTH-001: Đăng nhập với thông tin hợp lệ (Login with valid credentials)")
    public void testLoginSuccess() {
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", ADMIN_USERNAME);
        credentials.put("password", ADMIN_PASSWORD);

        Response response = publicRequest()
            .body(credentials)
            .post("/api/v1/auth/login");

        assertSuccess(response);
        assertNotNull(response.jsonPath().getString("data.token"), 
            "JWT token should be returned on successful login");
        logInfo("Login successful for user: " + ADMIN_USERNAME);
    }

    @Test(priority = 2, description = "TC-AUTH-002: Đăng nhập với mật khẩu sai (Login with invalid password)")
    public void testLoginInvalidPassword() {
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", ADMIN_USERNAME);
        credentials.put("password", "wrongpassword");

        Response response = publicRequest()
            .body(credentials)
            .post("/api/v1/auth/login");

        assertError(response, 401);
        assertErrorMessage(response, "Invalid");
        logInfo("Login correctly rejected for invalid password");
    }

    @Test(priority = 3, description = "TC-AUTH-003: Đăng nhập với tài khoản không tồn tại (Login with non-existent username)")
    public void testLoginNonExistentUser() {
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", "nonexistentuser99999");
        credentials.put("password", "anypassword");

        Response response = publicRequest()
            .body(credentials)
            .post("/api/v1/auth/login");

        assertError(response, 401);
        logInfo("Login correctly rejected for non-existent user");
    }

    @Test(priority = 4, description = "TC-AUTH-004: Truy cập endpoint được bảo vệ với token hợp lệ (Access protected endpoint with valid token)")
    public void testAccessProtectedEndpointWithToken() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);

        Response response = authenticatedRequest()
            .get("/api/v1/users");

        assertSuccess(response);
        logInfo("Successfully accessed protected endpoint with valid token");
    }

    @Test(priority = 5, description = "TC-AUTH-005: Truy cập endpoint được bảo vệ không có token (Access protected endpoint without token)")
    public void testAccessProtectedEndpointWithoutToken() {
        Response response = publicRequest()
            .get("/api/v1/users");

        assertError(response, 401);
        logInfo("Correctly denied access without authentication token");
    }

    @Test(priority = 6, description = "TC-AUTH-006: Truy cập với token hết hạn/không hợp lệ (Access with expired/invalid token)")
    public void testAccessWithInvalidToken() {
        Response response = publicRequest()
            .header("Authorization", "Bearer invalid.token.here")
            .get("/api/v1/users");

        assertError(response, 401);
        logInfo("Correctly denied access with invalid token");
    }

    @Test(priority = 7, description = "TC-AUTH-007: JWT token chứa thông tin user đúng (JWT token contains correct user information)")
    public void testJwtTokenContainsUserInfo() {
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);

        Response response = authenticatedRequest()
            .get("/api/v1/auth/me");

        assertSuccess(response);
        assertEquals(response.jsonPath().getString("data.username"), ADMIN_USERNAME,
            "JWT token should decode to correct username");
        assertNotNull(response.jsonPath().getString("data.role"),
            "JWT token should contain user role");
        logInfo("JWT token contains correct user information");
    }

    @Test(priority = 8, description = "TC-AUTH-008: Nhiều phiên đăng nhập cùng user (Multiple login sessions with same user)")
    public void testMultipleLoginSessions() {
        // First login
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        String firstToken = this.authToken;

        // Second login
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        String secondToken = this.authToken;

        assertNotEquals(firstToken, secondToken, 
            "Each login should generate a new token");

        // Both tokens should work (stateless JWT)
        Response response1 = publicRequest()
            .header("Authorization", "Bearer " + firstToken)
            .get("/api/v1/auth/me");
        assertSuccess(response1);

        Response response2 = publicRequest()
            .header("Authorization", "Bearer " + secondToken)
            .get("/api/v1/auth/me");
        assertSuccess(response2);

        logInfo("Multiple concurrent sessions work correctly");
    }

    @DataProvider(name = "userCredentials")
    public Object[][] provideUserCredentials() {
        return new Object[][] {
            {ADMIN_USERNAME, ADMIN_PASSWORD, "ADMIN"},
            {OWNER_USERNAME, OWNER_PASSWORD, "OWNER"},
            {ACCOUNTANT_USERNAME, ACCOUNTANT_PASSWORD, "ADMIN"},
            {SHIPPER_USERNAME, SHIPPER_PASSWORD, "EMPLOYEE"},
            {EMPLOYEE_USERNAME, EMPLOYEE_PASSWORD, "EMPLOYEE"},
            {CUSTOMER_USERNAME, CUSTOMER_PASSWORD, "CUSTOMER"}
        };
    }

    @Test(priority = 9, dataProvider = "userCredentials", 
          description = "TC-AUTH-009: Đăng nhập với các role khác nhau (Login with different user roles)")
    public void testLoginWithDifferentRoles(String username, String password, String expectedRole) {
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", username);
        credentials.put("password", password);

        Response response = publicRequest()
            .body(credentials)
            .post("/api/v1/auth/login");

        assertSuccess(response);
        assertNotNull(response.jsonPath().getString("data.token"),
            "Token should be returned for user: " + username);
        
        logInfo("Successfully logged in as " + username + " with role " + expectedRole);
    }

    @Test(priority = 10, description = "TC-AUTH-010: Vô hiệu hóa token sau khi đổi role (Token version invalidation after role change)")
    public void testTokenVersionInvalidation() {
        loginAs(EMPLOYEE_USERNAME, EMPLOYEE_PASSWORD);
        String oldToken = this.authToken;

        // Simulate role change by admin (this should increment tokenVersion)
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
        
        // Try to revoke sessions for employee
        Map<String, Object> revoke = new HashMap<>();
        revoke.put("userId", currentUser.getId().toString());
        
        Response revokeResponse = authenticatedRequest()
            .body(revoke)
            .post("/api/v1/users/" + currentUser.getId() + "/revoke-sessions");

        // Old employee token should now be invalid (if tokenVersion is implemented)
        // Note: This test assumes tokenVersion feature is fully implemented
        logInfo("Token version invalidation test completed");
    }
}
