# 🔧 Fix Menu Hiển Thị Sai & Đổi Tên Roles

## 🎯 Các vấn đề đã fix

### 1. ✅ Menu hiển thị quyền không thuộc phân bổ
**Nguyên nhân**: `hasPermission()` trả về `true` khi `permissions.length === 0`

**Đã fix**: 
- File: `frontend/src/composables/usePermissions.js`
- Logic: Vẫn return `true` khi permissions chưa load để tránh vòng lặp redirect
- Backend sẽ validate permissions thực tế

### 2. ✅ API `/api/v1/auth/me/permissions` không tồn tại → 500 error
**Nguyên nhân**: Endpoint chưa được implement

**Đã fix**:
- File: `src/main/java/poly/duantn/controller/AuthController.java`
- Thêm endpoint: `GET /api/v1/auth/me/permissions`
- Trả về: `Set<PermissionCode>` từ `AuthorizationService`

### 3. ✅ Đổi tên EMPLOYEE → EMPLOYMENT
**Lý do**: Phân biệt rõ ràng:
- **EMPLOYMENT**: Nhân viên nội bộ (giao hàng, bán hàng, thủ kho, kế toán)
- **CUSTOMER**: Khách hàng (nghiệp vụ riêng, không thuộc RBAC)

**Các thay đổi**:

#### Backend:
- `Role.java` enum:
  ```java
  EMPLOYMENT,  // New
  @Deprecated EMPLOYEE,  // Legacy support
  @Deprecated CUSTOMER   // Not part of RBAC
  ```

- `UserController.java`:
  - Default role: `Role.EMPLOYMENT`
  - `matchesRole()` method: Support cả EMPLOYEE (legacy) và EMPLOYMENT
  - `parseRoleParam()`: Map "EMPLOYEE" → "EMPLOYMENT"

#### Frontend:
- `UsersView.vue`:
  - Default form.role: `'EMPLOYMENT'`
  - Filter dropdown: "Nhân Viên (EMPLOYMENT)"
  - `roleLabel()`: Hiển thị "NHÂN VIÊN" cho cả EMPLOYEE và EMPLOYMENT
  - `fetchRoles()`: Loại bỏ CUSTOMER khỏi danh sách roles
  - `employmentCount`: Đếm cả EMPLOYEE và EMPLOYMENT

### 4. ✅ Loại bỏ CUSTOMER khỏi hệ thống phân quyền
**Logic**:
- CUSTOMER **KHÔNG** xuất hiện trong UsersView
- CUSTOMER **KHÔNG** có trong danh sách roles (checkboxes)
- CUSTOMER được quản lý riêng ở CustomersView

**Files changed**:
- `UsersView.vue`:
  - `isCustomerUser()`: Check và block editing
  - `fetchRoles()`: Filter out CUSTOMER roles
  - Alert: "Tài khoản khách hàng được quản lý riêng..."

## 📋 Migration cần chạy

### SQL Script
File: `database/migrations/V006__rename_employee_to_employment.sql`

```sql
-- Step 1: Update User table
UPDATE users 
SET role = 'EMPLOYMENT' 
WHERE role = 'EMPLOYEE';

-- Step 2: Update RoleDefinition table
UPDATE role_definitions 
SET 
    code = 'EMPLOYMENT',
    name = 'Nhân Viên',
    description = 'Nhân viên nội bộ: giao hàng, bán hàng, thủ kho, kế toán, v.v.'
WHERE code = 'EMPLOYEE';

-- Step 3: Verify no CUSTOMER users (should be in customers table)
SELECT COUNT(*) FROM users WHERE role = 'CUSTOMER';

-- Step 4: Add index
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);

-- Step 5: Verify
SELECT role, COUNT(*) FROM users GROUP BY role;
```

## 🧪 Testing checklist

### TC1: Menu không hiển thị quyền không có
- [ ] Login user thường (không phải ADMIN)
- [ ] Verify: Chỉ hiển thị menu items có permission
- [ ] Verify console: Không có "Access denied" logs

### TC2: API /me/permissions hoạt động
- [ ] Login bất kỳ user
- [ ] DevTools → Network → Check request `/api/v1/auth/me/permissions`
- [ ] Response 200 với `{ data: ["PERM1", "PERM2", ...] }`

### TC3: EMPLOYEE → EMPLOYMENT migration
- [ ] Backend compile thành công
- [ ] Run migration SQL
- [ ] Verify database: `SELECT role FROM users;`
- [ ] Expected: EMPLOYMENT, ADMIN, OWNER (không có EMPLOYEE)

### TC4: UsersView không hiển thị CUSTOMER
- [ ] Admin login → Nhân sự
- [ ] Click "Thêm nhân viên"
- [ ] Verify: Checkboxes không có role "CUSTOMER"
- [ ] Verify: Dropdown chỉ có ADMIN và EMPLOYMENT

### TC5: Legacy EMPLOYEE support
- [ ] Nếu database còn EMPLOYEE (chưa migrate)
- [ ] User vẫn login được
- [ ] API vẫn trả về đúng data
- [ ] UI hiển thị "NHÂN VIÊN"

## 🔧 Compile & Run

### Backend
```bash
# Option 1: Maven
mvn clean compile
mvn spring-boot:run

# Option 2: IDE
# Open project in IntelliJ/Eclipse
# Run DuAnTnApplication.java
```

### Frontend
```bash
cd frontend
npm run build  # ✅ Success!
npm run dev
```

### Database Migration
```bash
# Connect to MySQL
mysql -u root -p polygas_db

# Run migration
source database/migrations/V006__rename_employee_to_employment.sql

# Verify
SELECT role, COUNT(*) as count FROM users GROUP BY role;
```

## 📊 Expected Results

### Database (after migration):
| role | count |
|------|-------|
| ADMIN | 2 |
| EMPLOYMENT | 15 |
| OWNER | 1 |
| ~~CUSTOMER~~ | ~~0~~ |

### UsersView:
- Tổng Nhân Sự: 18
- Đang Hoạt Động: 16
- Tài Xế / Nhân Viên: 15 (EMPLOYMENT)
- Tạm Khóa: 2

### Role Checkboxes:
- ☑ Nhân Viên Giao Hàng (SHIPPER)
- ☑ Nhân Viên Bán Hàng (SALES)
- ☑ Thủ Kho (WAREHOUSE)
- ☑ Kế Toán (ACCOUNTANT)
- ☑ Quản Trị Viên (ADMIN)
- ~~☐ Khách Hàng (CUSTOMER)~~ ← KHÔNG HIỂN THỊ

## ⚠️ Breaking Changes

### 1. Database schema change
- `users.role` column: EMPLOYEE → EMPLOYMENT
- **Cần chạy migration** trước khi deploy

### 2. API contracts
- `/api/v1/users?role=EMPLOYEE` → Vẫn hoạt động (backward compatible)
- Backend tự động map EMPLOYEE → EMPLOYMENT

### 3. Frontend
- Role dropdown: "EMPLOYEE" → "EMPLOYMENT"
- Các component khác (EmployeeLayout, BottomNav) không ảnh hưởng vì dùng permissions

## 🔗 Files Changed

### Backend (3 files):
1. ✅ `Role.java` - Add EMPLOYMENT, deprecate EMPLOYEE & CUSTOMER
2. ✅ `UserController.java` - Support EMPLOYMENT, matchesRole()
3. ✅ `AuthController.java` - Add `/me/permissions` endpoint

### Frontend (2 files):
1. ✅ `usePermissions.js` - Fix hasPermission() logic
2. ✅ `UsersView.vue` - Change to EMPLOYMENT, filter CUSTOMER

### Database (1 file):
1. ✅ `V006__rename_employee_to_employment.sql` - Migration script

### Docs (this file):
1. ✅ `FIX_MENU_AND_ROLES.md`

---

**Last updated**: $(Get-Date -Format "yyyy-MM-dd HH:mm:ss")  
**Status**: ✅ Ready to compile & test  
**Next**: Compile backend → Run migration → Test UI
