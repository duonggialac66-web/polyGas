# 🔧 Phân Quyền Linh Hoạt - Changelog

## 🎯 Mục tiêu
Thay đổi hệ thống phân quyền từ **hardcode 2 roles (ADMIN/EMPLOYEE)** sang **phân quyền linh hoạt dựa trên RoleDefinition**:

1. ✅ Admin chọn **nhiều vai trò** khi tạo/sửa nhân viên (checkboxes)
2. ✅ Vai trò hiển thị **tên thực tế** từ database, không hardcode
3. ✅ **Thay đổi quyền linh hoạt** - không cần thu hồi, chỉ cần update
4. ✅ WebSocket **broadcast real-time** khi permissions thay đổi

## 📝 Các thay đổi đã thực hiện

### Backend Changes

#### 1. **UserRoleUpdateController.java** (MỚI)
- **Path**: `src/main/java/poly/duantn/controller/UserRoleUpdateController.java`
- **Endpoints**:
  - `GET /api/v1/users/{userId}/roles` - Lấy danh sách vai trò của user
  - `PUT /api/v1/users/{userId}/roles` - Cập nhật vai trò (replace all)
    - Body: `{ "roleIds": ["uuid1", "uuid2"] }`
    - Logic: 
      - Revoke roles không còn trong list mới
      - Assign roles mới chưa có
      - Giữ nguyên roles đã tồn tại
    - Broadcast WebSocket sau khi update

#### 2. **UserRoleEnrichmentService.java** (MỚI)
- **Path**: `src/main/java/poly/duantn/service/UserRoleEnrichmentService.java`
- **Methods**:
  - `enrichWithRoles(UserResponse)` - Thêm `roleNames` vào UserResponse
  - `enrichWithRoles(List<UserResponse>)` - Batch enrich
- **Purpose**: Load role names từ UserRole table và populate vào DTO

#### 3. **UserResponse.java** (CẬP NHẬT)
- **Path**: `src/main/java/poly/duantn/dto/UserResponse.java`
- **Thêm field**:
  ```java
  private List<String> roleNames; // Dynamic role names from UserRole table
  ```

### Frontend Changes

#### 4. **UsersView.vue** (CẬP NHẬT TOÀN BỘ)
- **Path**: `frontend/src/views/UsersView.vue`

**Thay đổi data:**
```javascript
const roles = ref([]) // All available roles from backend
const form = reactive({
  // ...existing fields
  selectedRoles: [] // Array of role IDs
})
```

**Thay đổi UI:**
- ❌ Xóa dropdown cứng: "ADMIN" / "EMPLOYEE"
- ✅ Thêm checkboxes động từ API `/api/v1/roles`
- ✅ Hiển thị role name, code, permissions preview
- ✅ Cho phép chọn nhiều roles

**Thay đổi logic:**
```javascript
// roleLabel(role) -> roleLabel(user)
function roleLabel(user) {
  // Use roleNames from backend (new RBAC)
  if (user.roleNames && user.roleNames.length > 0) {
    return user.roleNames.join(', ')
  }
  // Fallback to legacy role enum
  // ...
}
```

**Form submission:**
```javascript
async function submitForm() {
  // 1. Create/Update user basic info
  await apiClient.post/put('/users', payload)
  
  // 2. Update user roles
  if (form.selectedRoles.length > 0) {
    await apiClient.put(`/users/${userId}/roles`, {
      roleIds: form.selectedRoles
    })
  }
}
```

**Load user roles khi edit:**
```javascript
async function openEditModal(u) {
  // Load user's current roles from API
  const res = await apiClient.get(`/users/${u.id}/roles`)
  form.selectedRoles = res.data.map(r => r.id)
}
```

## 🔄 Flow hoàn chỉnh

### A. Tạo nhân viên mới
1. Admin click "Thêm Nhân Viên"
2. Modal hiển thị:
   - Họ tên, username, password, phone, lương
   - **Checkboxes của tất cả roles** (load từ `/api/v1/roles`)
3. Admin chọn 1 hoặc nhiều roles
4. Submit:
   - POST `/api/v1/users` - Tạo user
   - POST `/api/v1/users/{userId}/roles` (foreach roleId) - Assign roles
5. Backend broadcast WebSocket update
6. User login → Menu hiển thị đúng permissions

### B. Sửa phân quyền nhân viên
1. Admin click "Sửa" nhân viên
2. Modal load:
   - Thông tin cơ bản từ user object
   - **Current roles** từ `/api/v1/users/{userId}/roles`
   - Checkboxes được tick sẵn theo roles hiện tại
3. Admin thay đổi checkboxes (thêm/bỏ roles)
4. Submit:
   - PUT `/api/v1/users/{id}` - Update basic info
   - PUT `/api/v1/users/{id}/roles` với `roleIds` mới
5. Backend:
   - So sánh current vs new roleIds
   - Revoke roles không còn
   - Assign roles mới
   - Giữ nguyên roles không đổi
   - Broadcast WebSocket
6. User đang login → Menu **tự động cập nhật** (không cần F5!)

### C. Real-time update
1. Admin update permissions
2. Backend gọi `permissionBroadcastService.broadcastPermissionUpdate(userId)`
3. WebSocket message → Frontend
4. Frontend:
   - Receive message `/topic/permissions-updated/{userId}`
   - Gọi `loadUserPermissions()` auto
   - Menu re-render với permissions mới
   - **Không cần logout, không cần F5!**

## 📦 API Endpoints

| Method | Endpoint | Purpose | Request Body | Response |
|--------|----------|---------|--------------|----------|
| GET | `/api/v1/roles` | Lấy tất cả roles | - | `[{ id, name, code, permissions }]` |
| GET | `/api/v1/users/{userId}/roles` | Lấy roles của user | - | `[{ id, name, code, permissions }]` |
| PUT | `/api/v1/users/{userId}/roles` | Update roles của user | `{ roleIds: [uuid, ...] }` | `{ message: "success" }` |
| POST | `/api/v1/users` | Tạo user mới | `{ name, username, password, ... }` | `{ id, ...}` |
| PUT | `/api/v1/users/{id}` | Update user info | `{ name, phone, baseSalary, ... }` | `{ id, ...}` |

## 🧪 Test checklist

### ✅ Test cases cần verify

#### TC1: Tạo nhân viên với 1 role
- [ ] Admin tạo user mới
- [ ] Chọn 1 role (ví dụ: "Nhân viên bán hàng")
- [ ] Submit thành công
- [ ] User login → Menu hiển thị đúng permissions của role đó

#### TC2: Tạo nhân viên với nhiều roles
- [ ] Admin tạo user mới
- [ ] Chọn 2-3 roles (ví dụ: "Shipper" + "Kế toán")
- [ ] Submit thành công
- [ ] Table hiển thị: "Shipper, Kế toán"
- [ ] User login → Menu có tất cả permissions của 2 roles

#### TC3: Sửa phân quyền - Thêm role
- [ ] Admin sửa user hiện có
- [ ] Modal load đúng roles hiện tại (checkboxes đã tick)
- [ ] Thêm 1 role mới (tick thêm checkbox)
- [ ] Submit thành công
- [ ] User đang login → Menu tự động thêm chức năng mới (real-time!)

#### TC4: Sửa phân quyền - Bỏ role
- [ ] Admin sửa user
- [ ] Bỏ tick 1 role
- [ ] Submit thành công
- [ ] User đang login → Menu tự động ẩn chức năng (real-time!)

#### TC5: Sửa phân quyền - Thay thế toàn bộ
- [ ] Admin sửa user có 2 roles
- [ ] Bỏ tick 2 roles cũ, tick 2 roles mới hoàn toàn khác
- [ ] Submit thành công
- [ ] User login → Menu thay đổi hoàn toàn (chỉ có permissions của 2 roles mới)

#### TC6: Real-time WebSocket
- [ ] User login ở tab 1
- [ ] Admin login ở tab 2, sửa phân quyền user
- [ ] Tab 1 console log: `📢 Permission update received`
- [ ] Tab 1 menu tự động cập nhật (không F5!)

#### TC7: Hiển thị tên role động
- [ ] Admin tạo role mới trong RolesView (ví dụ: "Thủ kho")
- [ ] Admin assign role "Thủ kho" cho user
- [ ] UsersView table hiển thị "Thủ kho" (không phải "SHIPPER" hardcode)

## 🐛 Known issues & Notes

### Issue 1: UserController cần inject UserRoleEnrichmentService
**Status**: ⏳ Chưa implement

**Solution needed**:
```java
@RestController
public class UserController {
    private final UserRoleEnrichmentService enrichmentService;
    
    @GetMapping
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllUsers(...) {
        List<UserResponse> responses = users.stream()
                .map(UserResponse::fromEntity)
                .collect(Collectors.toList());
        
        // Enrich with role names
        responses = enrichmentService.enrichWithRoles(responses);
        
        return ResponseEntity.ok(ApiResponse.ok(responses));
    }
}
```

### Issue 2: Legacy Role enum vs RoleDefinition
**Current**: User table có field `role` enum (ADMIN/EMPLOYEE/CUSTOMER)  
**New**: UserRole table có RoleDefinition (RBAC)

**Strategy**: 
- Keep legacy `role` enum for backward compatibility
- Use `roleNames` field for new RBAC display
- Frontend prioritizes `roleNames` over `role` enum

### Issue 3: Modal validation
**Missing**: Validation nếu admin không chọn role nào

**Solution needed**:
```javascript
function validateForm() {
  if (form.selectedRoles.length === 0) {
    modal.error = 'Vui lòng chọn ít nhất 1 vai trò'
    return false
  }
  return true
}
```

## 📋 TODO - Các bước tiếp theo

1. [ ] **Inject UserRoleEnrichmentService vào UserController**
   - Update constructor
   - Call `enrichWithRoles()` in `getAllUsers()` và `getUserById()`

2. [ ] **Test backend endpoints**
   - Test GET `/api/v1/users/{userId}/roles`
   - Test PUT `/api/v1/users/{userId}/roles` với roleIds array

3. [ ] **Compile backend**
   - Maven: `mvn clean compile`
   - Hoặc dùng IDE

4. [ ] **Test frontend**
   - `npm run build` - Verify no errors
   - `npm run dev`
   - Login admin → Vào "Nhân sự" → Click "Thêm nhân viên"
   - Verify checkboxes hiển thị đúng roles

5. [ ] **Test full flow**
   - Tạo user mới với 2 roles
   - Verify table hiển thị tên roles
   - Login user mới → Verify menu
   - Admin sửa phân quyền
   - Verify real-time update

6. [ ] **Add validation**
   - Frontend: Validate ít nhất 1 role
   - Backend: Validate roleIds exist

7. [ ] **UI polish**
   - Loading state khi fetch roles
   - Better role selection UI (search, filter)
   - Show permission count per role

## 🔗 Related files

### Backend
- ✅ `UserRoleUpdateController.java` (NEW)
- ✅ `UserRoleEnrichmentService.java` (NEW)
- ✅ `UserResponse.java` (UPDATED)
- ⏳ `UserController.java` (NEED UPDATE - inject enrichment service)
- ✅ `RoleController.java` (Already has broadcast)
- ✅ `WebSocketConfig.java` (Already configured)
- ✅ `PermissionBroadcastService.java` (Already exists)

### Frontend
- ✅ `UsersView.vue` (UPDATED - full rewrite)
- ✅ `websocketService.js` (Already configured)
- ✅ `auth.js` (Already has loadUserPermissions)
- ✅ `usePermissions.js` (Already reactive)
- ✅ `EmployeeLayout.vue` (Already uses hasPermission)

---

**Last updated**: $(Get-Date -Format "yyyy-MM-dd HH:mm:ss")  
**Status**: ⏳ Backend changes done, need testing + UserController injection  
**Next**: Test & verify all 7 test cases above
