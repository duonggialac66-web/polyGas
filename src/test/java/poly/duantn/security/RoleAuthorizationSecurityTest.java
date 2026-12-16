package poly.duantn.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;
import poly.duantn.controller.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CustomerRequest;
import poly.duantn.dto.CustomerResponse;
import poly.duantn.dto.UserRequest;
import poly.duantn.dto.UserResponse;
import poly.duantn.entity.Customer;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.impl.CustomerServiceImpl;

import java.lang.reflect.Method;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RoleAuthorizationSecurityTest {

    @Mock private UserRepository userRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private PasswordEncoder passwordEncoder;

    @InjectMocks private UserController userController;
    @InjectMocks private CustomerServiceImpl customerService;

    @Test
    @DisplayName("TC-AUTH-01: GET /api/v1/users ẩn CUSTOMER mặc định, nhận ROLE_*, và ẩn lương với EMPLOYEE")
    void testGetAllUsersExcludesCustomersByDefaultAndNormalizesRoleParam() {
        User admin = User.builder().id(UUID.randomUUID()).username("admin").name("Admin").role(Role.ADMIN).status(UserStatus.ACTIVE).baseSalary(15000000.0).build();
        User shipper = User.builder().id(UUID.randomUUID()).username("shipper01").name("Shipper").role(Role.EMPLOYEE).status(UserStatus.ACTIVE).baseSalary(7000000.0).build();
        User customer = User.builder().id(UUID.randomUUID()).username("customer01").name("Khách").role(Role.CUSTOMER).status(UserStatus.ACTIVE).baseSalary(0.0).build();
        when(userRepository.findAll()).thenReturn(List.of(admin, shipper, customer));

        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "N/A", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        Authentication empAuth = new UsernamePasswordAuthenticationToken(
                "shipper01", "N/A", List.of(new SimpleGrantedAuthority("ROLE_EMPLOYEE")));

        ResponseEntity<ApiResponse<List<UserResponse>>> staffRes = userController.getAllUsers(null, null, null, false, adminAuth);
        assertEquals(HttpStatus.OK, staffRes.getStatusCode());
        assertNotNull(staffRes.getBody());
        assertEquals(2, staffRes.getBody().getData().size());
        assertTrue(staffRes.getBody().getData().stream().noneMatch(u -> "CUSTOMER".equals(u.getRole())));
        assertEquals(15000000.0, staffRes.getBody().getData().get(0).getBaseSalary());

        ResponseEntity<ApiResponse<List<UserResponse>>> empRes = userController.getAllUsers("ROLE_EMPLOYEE", null, null, false, empAuth);
        assertEquals(1, empRes.getBody().getData().size());
        assertEquals("shipper01", empRes.getBody().getData().get(0).getUsername());
        assertNull(empRes.getBody().getData().get(0).getBaseSalary());
    }

    @Test
    @DisplayName("TC-AUTH-02: Chặn sửa vai trò tài khoản CUSTOMER và chặn Admin tự hạ quyền/tự khóa")
    void testUpdateUserGuardsCustomerRoleAndAdminSelfModification() {
        UUID custUserId = UUID.randomUUID();
        User customerUser = User.builder().id(custUserId).username("customer01").role(Role.CUSTOMER).status(UserStatus.ACTIVE).build();
        when(userRepository.findById(custUserId)).thenReturn(Optional.of(customerUser));

        UserRequest demoteAttempt = new UserRequest();
        demoteAttempt.setRole(Role.EMPLOYEE);
        demoteAttempt.setBaseSalary(7000000.0);

        Authentication adminAuth = new UsernamePasswordAuthenticationToken("admin", "N/A", Collections.emptyList());
        ResponseEntity<ApiResponse<UserResponse>> custEditRes = userController.updateUser(custUserId, demoteAttempt, adminAuth);
        assertEquals(HttpStatus.BAD_REQUEST, custEditRes.getStatusCode());
        verify(userRepository, never()).save(any());

        UUID adminId = UUID.randomUUID();
        User adminUser = User.builder().id(adminId).username("admin").role(Role.ADMIN).status(UserStatus.ACTIVE).build();
        when(userRepository.findById(adminId)).thenReturn(Optional.of(adminUser));

        UserRequest selfLock = new UserRequest();
        selfLock.setStatus(UserStatus.INACTIVE);
        ResponseEntity<ApiResponse<UserResponse>> selfLockRes = userController.updateUser(adminId, selfLock, adminAuth);
        assertEquals(HttpStatus.BAD_REQUEST, selfLockRes.getStatusCode());

        ResponseEntity<ApiResponse<UserResponse>> toggleSelfRes = userController.toggleStatus(adminId, adminAuth);
        assertEquals(HttpStatus.BAD_REQUEST, toggleSelfRes.getStatusCode());
    }

    @Test
    @DisplayName("TC-AUTH-03: Toàn bộ Controller nội bộ dùng @RequirePermission thay @PreAuthorize")
    void testInternalControllersDeclareRequirePermissionAnnotations() throws NoSuchMethodException {
        assertEquals(PermissionCode.INVENTORY_VIEW,
                InventoryController.class.getMethod("getAllInventories", boolean.class)
                        .getAnnotation(RequirePermission.class).value()[0]);
        assertEquals(PermissionCode.CUSTOMER_CREDIT_VIEW,
                DebtController.class.getMethod("getDebts", String.class, UUID.class)
                        .getAnnotation(RequirePermission.class).value()[0]);
        assertEquals(PermissionCode.EXPENSE_MANAGE,
                ExpenseController.class.getMethod("createExpense",
                                poly.duantn.dto.ExpenseRequest.class, Authentication.class)
                        .getAnnotation(RequirePermission.class).value()[0]);
        assertEquals(PermissionCode.FILE_UPLOAD,
                FileUploadController.class.getMethod("uploadImage",
                                org.springframework.web.multipart.MultipartFile.class, String.class)
                        .getAnnotation(RequirePermission.class).value()[0]);

        Method getAllCustomers = CustomerController.class.getMethod("getAllCustomers");
        Method searchCustomers = CustomerController.class.getMethod("searchCustomers", String.class);
        Method createCustomer = CustomerController.class.getMethod("createCustomer", CustomerRequest.class);
        Method getCustomerById = CustomerController.class.getMethod("getCustomerById", UUID.class);
        Method updateCustomer = CustomerController.class.getMethod("updateCustomer", UUID.class, CustomerRequest.class);
        assertEquals(PermissionCode.CUSTOMER_VIEW, getAllCustomers.getAnnotation(RequirePermission.class).value()[0]);
        assertEquals(PermissionCode.CUSTOMER_VIEW, searchCustomers.getAnnotation(RequirePermission.class).value()[0]);
        assertEquals(PermissionCode.CUSTOMER_CREATE, createCustomer.getAnnotation(RequirePermission.class).value()[0]);
        assertEquals(PermissionCode.CUSTOMER_VIEW, getCustomerById.getAnnotation(RequirePermission.class).value()[0]);
        assertEquals(PermissionCode.CUSTOMER_UPDATE, updateCustomer.getAnnotation(RequirePermission.class).value()[0]);

        Method toggleCustAcc = CustomerController.class.getMethod("toggleAccountStatus", UUID.class);
        RequirePermission toggleAnno = toggleCustAcc.getAnnotation(RequirePermission.class);
        assertNotNull(toggleAnno);
        assertEquals(PermissionCode.USER_DISABLE, toggleAnno.value()[0]);
    }

    @Test
    @DisplayName("TC-AUTH-04: Quản lý khóa/mở tài khoản CUSTOMER riêng ngay ở CustomerServiceImpl")
    void testToggleCustomerAccountStatusInCustomersDomain() {
        UUID onlineId = UUID.randomUUID();
        User custUser = User.builder().id(UUID.randomUUID()).username("customer01").role(Role.CUSTOMER).status(UserStatus.ACTIVE).build();
        Customer onlineCust = Customer.builder().id(onlineId).name("Quán Cô Ba").user(custUser).build();
        when(customerRepository.findById(onlineId)).thenReturn(Optional.of(onlineCust));

        CustomerResponse toggled = customerService.toggleCustomerAccountStatus(onlineId);
        assertEquals("customer01", toggled.getUsername());
        assertEquals("INACTIVE", toggled.getAccountStatus());
        verify(userRepository, times(1)).save(custUser);

        UUID offlineId = UUID.randomUUID();
        Customer offlineCust = Customer.builder().id(offlineId).name("Khách lẻ").user(null).build();
        when(customerRepository.findById(offlineId)).thenReturn(Optional.of(offlineCust));
        assertThrows(BadRequestException.class, () -> customerService.toggleCustomerAccountStatus(offlineId));
    }
}
