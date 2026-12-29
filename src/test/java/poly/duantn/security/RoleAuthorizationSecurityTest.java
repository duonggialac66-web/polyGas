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
import poly.duantn.aspect.Audit;
import poly.duantn.controller.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.CustomerAccountStatusRequest;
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
import poly.duantn.repository.UserRoleRepository;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.UserService;
import poly.duantn.service.impl.CustomerServiceImpl;

import java.lang.reflect.Method;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
public class RoleAuthorizationSecurityTest {

    @Mock private UserRepository userRepository;
    @Mock private UserRoleRepository userRoleRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private AuthorizationService authorizationService;
    @Mock private UserService userService;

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

        Method toggleCustAcc = CustomerController.class.getMethod(
                "toggleAccountStatus", UUID.class, CustomerAccountStatusRequest.class);
        RequirePermission toggleAnno = toggleCustAcc.getAnnotation(RequirePermission.class);
        assertNotNull(toggleAnno);
        assertEquals(PermissionCode.USER_DISABLE, toggleAnno.value()[0]);
        Audit auditAnno = toggleCustAcc.getAnnotation(Audit.class);
        assertNotNull(auditAnno);
        assertEquals("CUSTOMER_ACCOUNT_STATUS_UPDATE", auditAnno.action());
        assertEquals("Customer", auditAnno.entity());
    }

    @Test
    @DisplayName("TC-AUTH-04: Khóa/mở tài khoản CUSTOMER bắt buộc lý do, revokeSessions và giữ nguyên hồ sơ khách")
    void testToggleCustomerAccountStatusInCustomersDomain() {
        UUID onlineId = UUID.randomUUID();
        UUID custUserId = UUID.randomUUID();
        User custUser = User.builder()
                .id(custUserId)
                .username("customer01")
                .role(Role.CUSTOMER)
                .status(UserStatus.ACTIVE)
                .failedLoginAttempts(3)
                .lockedUntil(java.time.LocalDateTime.now().plusMinutes(10))
                .build();
        Customer onlineCust = Customer.builder().id(onlineId).name("Quán Cô Ba").user(custUser).build();
        when(customerRepository.findById(onlineId)).thenReturn(Optional.of(onlineCust));

        // 1. Khóa thiếu lý do hoặc vượt 500 ký tự -> BadRequestException
        assertThrows(BadRequestException.class, () -> customerService.toggleCustomerAccountStatus(onlineId, null));
        assertThrows(BadRequestException.class, () -> customerService.toggleCustomerAccountStatus(onlineId, "   "));
        assertThrows(BadRequestException.class, () -> customerService.toggleCustomerAccountStatus(onlineId, "a".repeat(501)));
        verify(userRepository, never()).save(any());
        verify(userService, never()).revokeSessions(any());

        // 2. Khóa hợp lệ -> INACTIVE, lưu lockReason đã trim, gọi revokeSessions, không xóa customer
        CustomerResponse locked = customerService.toggleCustomerAccountStatus(onlineId, "  Bom hàng nhiều lần  ");
        assertEquals("customer01", locked.getUsername());
        assertEquals("INACTIVE", locked.getAccountStatus());
        assertEquals("Bom hàng nhiều lần", locked.getLockReason());
        assertEquals("Bom hàng nhiều lần", custUser.getLockReason());
        verify(userRepository, times(1)).save(custUser);
        verify(userService, times(1)).revokeSessions(custUserId);
        verify(customerRepository, never()).delete(any());

        // 3. Mở khóa -> ACTIVE, reset lockReason = null, failedLoginAttempts = 0, lockedUntil = null
        CustomerResponse unlocked = customerService.toggleCustomerAccountStatus(onlineId, null);
        assertEquals("ACTIVE", unlocked.getAccountStatus());
        assertNull(unlocked.getLockReason());
        assertEquals(UserStatus.ACTIVE, custUser.getStatus());
        assertNull(custUser.getLockReason());
        assertEquals(0, custUser.getFailedLoginAttempts());
        assertNull(custUser.getLockedUntil());
        verify(userRepository, times(2)).save(custUser);

        // 4. Khách offline không có tài khoản -> BadRequestException
        UUID offlineId = UUID.randomUUID();
        Customer offlineCust = Customer.builder().id(offlineId).name("Khách lẻ").user(null).build();
        when(customerRepository.findById(offlineId)).thenReturn(Optional.of(offlineCust));
        assertThrows(BadRequestException.class, () -> customerService.toggleCustomerAccountStatus(offlineId, "Lý do"));
    }

    @Test
    @DisplayName("TC-AUTH-05: GET /api/v1/users trả về roleNames RBAC và lọc theo mã vai trò động")
    void testGetAllUsersPopulatesRbacRoleNamesAndFiltersByDynamicRole() {
        UUID adminId = UUID.randomUUID();
        UUID accId = UUID.randomUUID();
        UUID shipperId = UUID.randomUUID();
        User admin = User.builder().id(adminId).username("admin").name("Admin").role(Role.ADMIN).status(UserStatus.ACTIVE).build();
        User accountant = User.builder().id(accId).username("accountant01").name("Trần Thị Hạnh").role(Role.EMPLOYEE).status(UserStatus.ACTIVE).build();
        User shipper = User.builder().id(shipperId).username("shipper01").name("Nguyễn Văn Giao").role(Role.EMPLOYEE).status(UserStatus.ACTIVE).build();

        when(userRepository.findAll()).thenReturn(List.of(admin, accountant, shipper));
        when(authorizationService.getRoleCodes(adminId)).thenReturn(java.util.Set.of("ADMIN", "OWNER"));
        when(authorizationService.getRoleCodes(accId)).thenReturn(java.util.Set.of("ACCOUNTANT"));
        when(authorizationService.getRoleCodes(shipperId)).thenReturn(java.util.Set.of("SHIPPER"));

        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "N/A", List.of(new SimpleGrantedAuthority("ROLE_OWNER")));

        ResponseEntity<ApiResponse<List<UserResponse>>> allRes = userController.getAllUsers(null, null, null, false, adminAuth);
        assertEquals(3, allRes.getBody().getData().size());
        assertEquals(List.of("OWNER", "ADMIN"), allRes.getBody().getData().get(0).getRoleNames());
        assertEquals(List.of("ACCOUNTANT"), allRes.getBody().getData().get(1).getRoleNames());

        ResponseEntity<ApiResponse<List<UserResponse>>> accRes = userController.getAllUsers("ACCOUNTANT", null, null, false, adminAuth);
        assertEquals(1, accRes.getBody().getData().size());
        assertEquals("accountant01", accRes.getBody().getData().get(0).getUsername());
        assertEquals(List.of("ACCOUNTANT"), accRes.getBody().getData().get(0).getRoleNames());
    }

    @Test
    @DisplayName("TC-AUTH-06: createUser tự gán startDate hôm nay (VN) nếu bỏ trống, lưu startDate & kiểm tra dữ liệu đầu vào")
    void testCreateAndUpdateUserStartDateAndValidation() {
        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "N/A", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        when(userRepository.existsByUsername("nhanvien01")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("encoded-pw");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            if (u.getId() == null) {
                u.setId(UUID.randomUUID());
            }
            return u;
        });

        // 1. Tạo mới bỏ trống startDate -> tự gán ngày hiện tại Asia/Ho_Chi_Minh
        UserRequest createReq = UserRequest.builder()
                .name("Nguyễn Thị An")
                .username("nhanvien01")
                .password("123456")
                .phone("0901234567")
                .baseSalary(8000000.0)
                .role(Role.EMPLOYEE)
                .build();

        ResponseEntity<ApiResponse<UserResponse>> createdRes = userController.createUser(createReq, adminAuth);
        assertEquals(HttpStatus.CREATED, createdRes.getStatusCode());
        assertNotNull(createdRes.getBody());
        assertEquals(LocalDate.now(ZoneId.of("Asia/Ho_Chi_Minh")), createdRes.getBody().getData().getStartDate());

        // 2. Tạo mới với startDate chỉ định -> lưu đúng giá trị đó
        LocalDate customDate = LocalDate.of(2026, 2, 15);
        UserRequest explicitDateReq = UserRequest.builder()
                .name("Trần Văn B")
                .username("nhanvien02")
                .password("123456")
                .baseSalary(9000000.0)
                .startDate(customDate)
                .role(Role.EMPLOYEE)
                .build();
        when(userRepository.existsByUsername("nhanvien02")).thenReturn(false);
        ResponseEntity<ApiResponse<UserResponse>> createdExplicit = userController.createUser(explicitDateReq, adminAuth);
        assertEquals(HttpStatus.CREATED, createdExplicit.getStatusCode());
        assertEquals(customDate, createdExplicit.getBody().getData().getStartDate());

        // 3. Từ chối lương âm & SĐT sai định dạng & trùng username
        UserRequest badSalaryReq = UserRequest.builder()
                .name("Test")
                .username("nhanvien03")
                .password("123456")
                .baseSalary(-1000.0)
                .build();
        when(userRepository.existsByUsername("nhanvien03")).thenReturn(false);
        assertEquals(HttpStatus.BAD_REQUEST, userController.createUser(badSalaryReq, adminAuth).getStatusCode());

        UserRequest badPhoneReq = UserRequest.builder()
                .name("Test")
                .username("nhanvien04")
                .password("123456")
                .phone("12345")
                .build();
        when(userRepository.existsByUsername("nhanvien04")).thenReturn(false);
        assertEquals(HttpStatus.BAD_REQUEST, userController.createUser(badPhoneReq, adminAuth).getStatusCode());

        UserRequest invalidPrefixPhoneReq = UserRequest.builder()
                .name("Test")
                .username("nhanvien05")
                .password("123456")
                .phone("0123456789")
                .build();
        when(userRepository.existsByUsername("nhanvien05")).thenReturn(false);
        assertEquals(HttpStatus.BAD_REQUEST, userController.createUser(invalidPrefixPhoneReq, adminAuth).getStatusCode());

        when(userRepository.existsByUsername("nhanvien01")).thenReturn(true);
        assertEquals(HttpStatus.BAD_REQUEST, userController.createUser(createReq, adminAuth).getStatusCode());

        // 4. Cập nhật startDate ở PUT /users/{id}
        UUID existingId = UUID.randomUUID();
        User existingUser = User.builder()
                .id(existingId)
                .username("nhanvien01")
                .name("Nguyễn Thị An")
                .role(Role.EMPLOYEE)
                .status(UserStatus.ACTIVE)
                .baseSalary(8000000.0)
                .build();
        when(userRepository.findById(existingId)).thenReturn(Optional.of(existingUser));
        UserRequest updateReq = UserRequest.builder()
                .name("Nguyễn Thị An Cập Nhật")
                .startDate(LocalDate.of(2026, 3, 1))
                .baseSalary(8500000.0)
                .build();
        ResponseEntity<ApiResponse<UserResponse>> updatedRes = userController.updateUser(existingId, updateReq, adminAuth);
        assertEquals(HttpStatus.OK, updatedRes.getStatusCode());
        assertEquals(LocalDate.of(2026, 3, 1), updatedRes.getBody().getData().getStartDate());
    }

    @Test
    @DisplayName("TC-AUTH-07: Đổi trạng thái sang INACTIVE qua PUT /users/{id} thu hồi phiên (revokeSessions) và chặn khóa OWNER")
    void testDeactivateUserRevokesSessionAndProtectsOwner() {
        Authentication adminAuth = new UsernamePasswordAuthenticationToken(
                "admin", "N/A", List.of(new SimpleGrantedAuthority("ROLE_OWNER")));

        // 1. Khóa nhân viên thường -> lưu INACTIVE & gọi revokeSessions
        UUID empId = UUID.randomUUID();
        User emp = User.builder()
                .id(empId)
                .username("shipper02")
                .name("Trần Văn Tốc")
                .role(Role.EMPLOYEE)
                .status(UserStatus.ACTIVE)
                .baseSalary(7000000.0)
                .build();
        when(userRepository.findById(empId)).thenReturn(Optional.of(emp));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));
        when(authorizationService.getRoleCodes(empId)).thenReturn(java.util.Set.of("SHIPPER"));

        UserRequest lockReq = UserRequest.builder()
                .status(UserStatus.INACTIVE)
                .lockReason("  Nghỉ việc từ 23/12/2026  ")
                .build();
        ResponseEntity<ApiResponse<UserResponse>> lockRes = userController.updateUser(empId, lockReq, adminAuth);
        assertEquals(HttpStatus.OK, lockRes.getStatusCode());
        assertEquals(UserStatus.INACTIVE, lockRes.getBody().getData().getStatus());
        assertEquals("Nghỉ việc từ 23/12/2026", lockRes.getBody().getData().getLockReason());
        verify(userService, times(1)).revokeSessions(empId);

        // 1b. Mở khóa lại -> xóa lockReason về null
        UserRequest unlockReq = UserRequest.builder().status(UserStatus.ACTIVE).build();
        ResponseEntity<ApiResponse<UserResponse>> unlockRes = userController.updateUser(empId, unlockReq, adminAuth);
        assertEquals(HttpStatus.OK, unlockRes.getStatusCode());
        assertEquals(UserStatus.ACTIVE, unlockRes.getBody().getData().getStatus());
        assertNull(unlockRes.getBody().getData().getLockReason());

        // 2. Chặn khóa tài khoản mang vai trò OWNER (dù legacy role = ADMIN)
        UUID ownerId = UUID.randomUUID();
        User ownerAcc = User.builder()
                .id(ownerId)
                .username("owner02")
                .name("Chủ cửa hàng 2")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
        when(userRepository.findById(ownerId)).thenReturn(Optional.of(ownerAcc));
        when(authorizationService.getRoleCodes(ownerId)).thenReturn(java.util.Set.of("OWNER", "ADMIN"));

        ResponseEntity<ApiResponse<UserResponse>> ownerLockRes = userController.updateUser(ownerId, lockReq, adminAuth);
        assertEquals(HttpStatus.BAD_REQUEST, ownerLockRes.getStatusCode());
        verify(userService, never()).revokeSessions(ownerId);
    }

    @Test
    @DisplayName("TC-AUTH-08: Bảo vệ OWNER chỉ có 1 tài khoản duy nhất và chặn ADMIN đụng tài khoản OWNER qua RBAC")
    void testSingleOwnerAndRbacOwnerProtectionInUserController() {
        Authentication adminOnlyAuth = new UsernamePasswordAuthenticationToken(
                "admin2", "N/A", List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        Authentication ownerAuth = new UsernamePasswordAuthenticationToken(
                "admin", "N/A", List.of(new SimpleGrantedAuthority("ROLE_OWNER")));

        UUID soleOwnerId = UUID.randomUUID();
        // Tài khoản chỉ có OWNER trong bảng RBAC (cột legacy vai_tro = ADMIN)
        User soleOwner = User.builder()
                .id(soleOwnerId)
                .username("admin")
                .name("Chủ cửa hàng")
                .role(Role.ADMIN)
                .status(UserStatus.ACTIVE)
                .build();
        when(userRepository.findById(soleOwnerId)).thenReturn(Optional.of(soleOwner));
        when(authorizationService.getRoleCodes(soleOwnerId)).thenReturn(java.util.Set.of("OWNER"));
        when(userRoleRepository.findActiveUserIdsByRoleCode(eq("OWNER"), any(java.time.LocalDateTime.class)))
                .thenReturn(List.of(soleOwnerId));

        // 1. ADMIN bị chặn 403 khi cố tạo OWNER hoặc sửa/khóa/xóa tài khoản chỉ có OWNER ở RBAC
        UserRequest createOwnerReq = UserRequest.builder()
                .username("newowner")
                .name("New Owner")
                .password("123456")
                .role(Role.OWNER)
                .build();
        assertEquals(HttpStatus.FORBIDDEN, userController.createUser(createOwnerReq, adminOnlyAuth).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, userController.updateUser(soleOwnerId, UserRequest.builder().name("Hack").build(), adminOnlyAuth).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, userController.toggleStatus(soleOwnerId, adminOnlyAuth).getStatusCode());
        assertEquals(HttpStatus.FORBIDDEN, userController.deleteUser(soleOwnerId, adminOnlyAuth).getStatusCode());

        // 2. Chính OWNER cũng bị chặn 400 nếu cố tạo thêm OWNER thứ 2 hoặc nâng nhân viên khác thành OWNER
        assertEquals(HttpStatus.BAD_REQUEST, userController.createUser(createOwnerReq, ownerAuth).getStatusCode());

        UUID otherStaffId = UUID.randomUUID();
        User otherStaff = User.builder().id(otherStaffId).username("staff01").role(Role.EMPLOYEE).status(UserStatus.ACTIVE).build();
        when(userRepository.findById(otherStaffId)).thenReturn(Optional.of(otherStaff));
        when(authorizationService.getRoleCodes(otherStaffId)).thenReturn(java.util.Set.of("CSKH"));
        assertEquals(HttpStatus.BAD_REQUEST,
                userController.updateUser(otherStaffId, UserRequest.builder().role(Role.OWNER).build(), ownerAuth).getStatusCode());

        // 3. Không thể xóa, khóa hoặc hạ quyền OWNER duy nhất đang active
        assertEquals(HttpStatus.BAD_REQUEST, userController.deleteUser(soleOwnerId, ownerAuth).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, userController.toggleStatus(soleOwnerId, ownerAuth).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST,
                userController.updateUser(soleOwnerId, UserRequest.builder().role(Role.ADMIN).build(), ownerAuth).getStatusCode());
        verify(userRepository, never()).delete(any());
        verify(userService, never()).revokeSessions(soleOwnerId);
    }
}
