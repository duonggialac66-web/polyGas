package poly.duantn.testng;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.restassured.RestAssured;
import io.restassured.http.ContentType;
import io.restassured.response.Response;
import io.restassured.specification.RequestSpecification;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.testng.AbstractTestNGSpringContextTests;
import org.testng.annotations.BeforeClass;
import poly.duantn.dto.ApiResponse;
import poly.duantn.entity.User;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.JwtUtil;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static io.restassured.RestAssured.given;
import static org.testng.Assert.*;

/**
 * Base class for all TestNG tests in PolyGas project.
 * Provides Spring Boot test support, authentication helpers, and REST utilities.
 * 
 * @author PolyGas Team
 * @version 1.0
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class BaseTestNG extends AbstractTestNGSpringContextTests {

    @LocalServerPort
    protected int port;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JwtUtil jwtUtil;

    @Autowired
    protected UserRepository userRepository;

    protected String baseUrl;
    protected String authToken;
    protected User currentUser;

    // Test user credentials
    protected static final String ADMIN_USERNAME = "admin";
    protected static final String ADMIN_PASSWORD = "admin123";
    
    protected static final String OWNER_USERNAME = "owner";
    protected static final String OWNER_PASSWORD = "owner123";
    
    protected static final String ACCOUNTANT_USERNAME = "accountant";
    protected static final String ACCOUNTANT_PASSWORD = "accountant123";
    
    protected static final String SHIPPER_USERNAME = "shipper01";
    protected static final String SHIPPER_PASSWORD = "shipper123";
    
    protected static final String EMPLOYEE_USERNAME = "employee01";
    protected static final String EMPLOYEE_PASSWORD = "employee123";
    
    protected static final String CUSTOMER_USERNAME = "customer01";
    protected static final String CUSTOMER_PASSWORD = "customer123";

    @BeforeClass
    public void setUpBaseTest() {
        baseUrl = "http://localhost:" + port;
        RestAssured.baseURI = baseUrl;
        RestAssured.port = port;
        
        // Default login as admin for most tests
        loginAs(ADMIN_USERNAME, ADMIN_PASSWORD);
    }

    /**
     * Login as specific user and store auth token
     */
    protected void loginAs(String username, String password) {
        Map<String, String> credentials = new HashMap<>();
        credentials.put("username", username);
        credentials.put("password", password);

        Response response = given()
            .contentType(ContentType.JSON)
            .body(credentials)
            .when()
            .post("/api/v1/auth/login")
            .then()
            .statusCode(200)
            .extract()
            .response();

        this.authToken = response.jsonPath().getString("data.token");
        assertNotNull(authToken, "Failed to obtain auth token for user: " + username);
        
        // Load current user from database
        this.currentUser = userRepository.findByUsername(username).orElse(null);
        assertNotNull(currentUser, "User not found in database: " + username);
    }

    /**
     * Create authenticated request with current token
     */
    protected RequestSpecification authenticatedRequest() {
        assertNotNull(authToken, "No auth token available. Call loginAs() first.");
        return given()
            .header("Authorization", "Bearer " + authToken)
            .contentType(ContentType.JSON)
            .accept(ContentType.JSON);
    }

    /**
     * Create request without authentication (for public endpoints)
     */
    protected RequestSpecification publicRequest() {
        return given()
            .contentType(ContentType.JSON)
            .accept(ContentType.JSON);
    }

    /**
     * Extract UUID from response data field
     */
    protected UUID extractUuidFromResponse(Response response, String fieldPath) {
        String uuidStr = response.jsonPath().getString(fieldPath);
        assertNotNull(uuidStr, "UUID field not found: " + fieldPath);
        return UUID.fromString(uuidStr);
    }

    /**
     * Assert successful API response (2xx status)
     */
    protected void assertSuccess(Response response) {
        int statusCode = response.getStatusCode();
        assertTrue(statusCode >= 200 && statusCode < 300, 
            "Expected success status code, got: " + statusCode + 
            "\nResponse: " + response.getBody().asString());
    }

    /**
     * Assert API error response with specific status code
     */
    protected void assertError(Response response, int expectedStatusCode) {
        assertEquals(response.getStatusCode(), expectedStatusCode,
            "Expected status code " + expectedStatusCode + 
            "\nResponse: " + response.getBody().asString());
    }

    /**
     * Assert response contains error message
     */
    protected void assertErrorMessage(Response response, String expectedMessage) {
        String actualMessage = response.jsonPath().getString("message");
        assertNotNull(actualMessage, "Error message not found in response");
        assertTrue(actualMessage.contains(expectedMessage),
            "Expected error message to contain: '" + expectedMessage + 
            "'\nActual: '" + actualMessage + "'");
    }

    /**
     * Assert user has specific permission (via API test)
     */
    protected void assertHasPermission(String endpoint, String method) {
        Response response;
        switch (method.toUpperCase()) {
            case "GET":
                response = authenticatedRequest().get(endpoint);
                break;
            case "POST":
                response = authenticatedRequest().body("{}").post(endpoint);
                break;
            case "PUT":
                response = authenticatedRequest().body("{}").put(endpoint);
                break;
            case "DELETE":
                response = authenticatedRequest().delete(endpoint);
                break;
            default:
                throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        }
        
        assertNotEquals(response.getStatusCode(), 403, 
            "User should have permission to access: " + method + " " + endpoint);
    }

    /**
     * Assert user lacks specific permission (expects 403)
     */
    protected void assertLacksPermission(String endpoint, String method) {
        Response response;
        switch (method.toUpperCase()) {
            case "GET":
                response = authenticatedRequest().get(endpoint);
                break;
            case "POST":
                response = authenticatedRequest().body("{}").post(endpoint);
                break;
            case "PUT":
                response = authenticatedRequest().body("{}").put(endpoint);
                break;
            case "DELETE":
                response = authenticatedRequest().delete(endpoint);
                break;
            default:
                throw new IllegalArgumentException("Unsupported HTTP method: " + method);
        }
        
        assertEquals(response.getStatusCode(), 403,
            "Expected 403 Forbidden for: " + method + " " + endpoint + 
            "\nActual status: " + response.getStatusCode());
    }

    /**
     * Wait for async operation to complete (simple polling)
     */
    protected void waitForCondition(java.util.function.Supplier<Boolean> condition, 
                                   long timeoutMs, String errorMessage) {
        long startTime = System.currentTimeMillis();
        while (!condition.get()) {
            if (System.currentTimeMillis() - startTime > timeoutMs) {
                fail(errorMessage);
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                fail("Interrupted while waiting: " + errorMessage);
            }
        }
    }

    /**
     * Generate test data - random container type
     */
    protected String randomContainerType() {
        String[] types = {"GAS_12KG", "GAS_45KG", "GAS_6KG"};
        return types[(int) (Math.random() * types.length)];
    }

    /**
     * Generate test data - random positive integer
     */
    protected int randomQuantity() {
        return (int) (Math.random() * 50) + 1;
    }

    /**
     * Generate test data - random UUID string
     */
    protected String randomUuid() {
        return UUID.randomUUID().toString();
    }

    /**
     * Log test information (can be extended with proper logging framework)
     */
    protected void logInfo(String message) {
        System.out.println("[TEST INFO] " + message);
    }

    /**
     * Log test warning
     */
    protected void logWarning(String message) {
        System.out.println("[TEST WARN] " + message);
    }

    /**
     * Clean up test data (override in specific test classes if needed)
     */
    protected void cleanUpTestData() {
        // Override in subclasses to clean up specific test data
    }
}
