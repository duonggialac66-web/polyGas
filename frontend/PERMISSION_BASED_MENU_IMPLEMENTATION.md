# Hệ Thống Menu Dựa Trên Phân Quyền

## Tổng quan
Hệ thống menu đã được nâng cấp từ **role-based** (chỉ check ADMIN/EMPLOYEE) sang **permission-based** (check từng quyền chi tiết). 

Khi ADMIN phân quyền cho user, menu sẽ tự động chỉ hiển thị các chức năng mà user có quyền xem.

## Các thay đổi đã thực hiện

### 1. Backend Integration
**File:** `src/stores/auth.js`
- Thêm `authState.permissions` để lưu danh sách quyền của user
- Thêm `loadUserPermissions()` để gọi API `/api/v1/auth/me/permissions`
- `initAuth()` tự động load permissions sau khi user đăng nhập
- `setUser()` và `clearUser()` đồng bộ permissions với composable

### 2. Permission Composable
**File:** `src/composables/usePermissions.js`
- `hasPermission(permission)`: Check user có quyền cụ thể không
- `hasAnyPermission([...permissions])`: Check user có ít nhất 1 trong các quyền
- `hasAllPermissions([...permissions])`: Check user có đủ tất cả các quyền
- `isAdmin()`: ADMIN/OWNER bypass tất cả permission check
- Permissions được cache trong `userPermissions` ref

### 3. Sidebar Menu
**File:** `src/components/layout/EmployeeLayout.vue`

**Trước đây:**
```vue
<template v-if="isAdmin">
  <SidebarLink to="/dashboard" label="Tổng quan" />
  <SidebarLink to="/users" label="Nhân sự" />
  ...
</template>
<template v-else>
  <SidebarLink to="/shipper/orders" label="Đơn của tôi" />
  ...
</template>
```

**Bây giờ:**
```vue
<SidebarLink v-if="hasPermission('DASHBOARD_VIEW')" 
  to="/dashboard" label="Tổng quan" />
<SidebarLink v-if="hasPermission('USER_VIEW')" 
  to="/users" label="Nhân sự & Phân quyền" />
<SidebarLink v-if="hasPermission('DELIVERY_VIEW')" 
  to="/shipper/orders" label="Đơn của tôi" />
```

**SidebarGroup cũng có v-if:**
```vue
<SidebarGroup v-if="hasAnyPermission(['ORDER_VIEW', 'CUSTOMER_VIEW', ...])" 
  title="Bán hàng">
  <SidebarLink v-if="hasPermission('ORDER_VIEW')" ... />
  <SidebarLink v-if="hasPermission('CUSTOMER_VIEW')" ... />
</SidebarGroup>
```

### 4. Bottom Navigation (Mobile)
**File:** `src/components/layout/BottomNav.vue`

**Trước đây:** Grid cố định 4 cột, hiển thị theo role

**Bây giờ:**
- Dynamic grid columns dựa trên số lượng tabs có quyền xem
- Mỗi tab có `v-if="hasPermission(...)"`
- `visibleTabsCount` computed để tính số cột động

### 5. Router Guard
**File:** `src/router/index.js`

**Thêm meta field:**
```javascript
{
  path: '/dashboard',
  meta: {
    requiresAuth: true,
    permission: 'DASHBOARD_VIEW'  // ← Thêm này
  }
}
```

**Router guard check permission:**
```javascript
router.beforeEach(async (to, from, next) => {
  // ... existing auth checks ...
  
  // Check permission for route
  if (to.meta && to.meta.permission) {
    const requiredPermission = to.meta.permission
    const role = getRole()
    
    // ADMIN/OWNER bypass
    if (role !== 'ADMIN' && role !== 'ROLE_ADMIN' && 
        role !== 'OWNER' && role !== 'ROLE_OWNER') {
      if (!hasPermission(requiredPermission)) {
        console.warn(`Access denied: missing permission ${requiredPermission}`)
        return next(homeForRole())
      }
    }
  }
  
  next()
})
```

## Mapping Permission → Menu Item

| Menu Item | Permission Code | Module |
|-----------|----------------|---------|
| Tổng quan | `DASHBOARD_VIEW` | Dashboard |
| Đơn đặt gas | `ORDER_VIEW` | Bán hàng |
| Khách hàng | `CUSTOMER_VIEW` | Bán hàng |
| Sổ nợ | `CUSTOMER_CREDIT_VIEW` | Bán hàng |
| Công nợ vỏ khách | `CYLINDER_DEBT_VIEW` | Bán hàng |
| Tồn kho & Sản phẩm | `INVENTORY_VIEW` | Kho & NCC |
| Nhật ký biến động kho | `INVENTORY_TRANSACTION_VIEW` | Kho & NCC |
| Đặt hàng NCC | `PURCHASE_ORDER_VIEW` | Kho & NCC |
| Phiếu nhận hàng GRN | `GOODS_RECEIPT_VIEW` | Kho & NCC |
| Nhà cung cấp | `SUPPLIER_VIEW` | Kho & NCC |
| Công nợ vỏ NCC | `SUPPLIER_CYLINDER_DEBT_VIEW` | Kho & NCC |
| Kiểm kê kho | `STOCKTAKE_VIEW` | Kho & NCC |
| COD & Đối soát | `PAYMENT_VIEW` | Tài chính |
| Hóa đơn NCC | `INVOICE_VIEW` | Tài chính |
| Chi phí vận hành | `EXPENSE_VIEW` | Tài chính |
| Nhân sự & Phân quyền | `USER_VIEW` | Hệ thống |
| Vai trò & quyền | `ROLE_VIEW` | Hệ thống |
| Phê duyệt vượt ngưỡng | `APPROVAL_VIEW` | Hệ thống |
| Nhật ký kiểm toán | `AUDIT_LOG_VIEW` | Hệ thống |
| Lương & Hoa hồng | `SALARY_VIEW` | Hệ thống |
| Vị trí shipper | `EMPLOYEE_LOCATION_VIEW` | Hệ thống |
| Cửa hàng 3D | `STOREFRONT_SETTINGS_VIEW` | Hệ thống |
| Đơn của tôi (Shipper) | `DELIVERY_VIEW` | Shipper |
| Báo cáo giao gas | `DELIVERY_VIEW` | Shipper |

## Luồng hoạt động

### 1. User đăng nhập
```
1. POST /api/v1/auth/login
   ← {token, username, role, name}
   
2. setUser(userData)
   → authState.user = {...}
   
3. loadUserPermissions()
   → GET /api/v1/auth/me/permissions
   ← ["ORDER_VIEW", "CUSTOMER_VIEW", "INVENTORY_VIEW", ...]
   
4. setUserPermissions(permissions)
   → usePermissions.userPermissions = [...]
   
5. Router redirect to homeForRole()
```

### 2. Render menu
```
1. EmployeeLayout.vue mounted
2. <SidebarLink v-if="hasPermission('ORDER_VIEW')">
3. hasPermission() checks:
   - Is ADMIN/OWNER? → return true
   - Is 'ORDER_VIEW' in userPermissions? → return true/false
4. v-if determines visibility
```

### 3. Navigation
```
1. User clicks menu item
2. router.beforeEach() triggered
3. Check to.meta.permission
4. If no permission → redirect to homeForRole()
5. If has permission → next() (allow navigation)
```

### 4. Admin phân quyền
```
1. Admin vào /roles
2. Tạo role mới hoặc cập nhật role
3. Assign role cho user
4. Backend cập nhật user_role_assignment
5. User logout/login hoặc F5
6. loadUserPermissions() fetch permissions mới
7. Menu tự động cập nhật theo permissions mới
```

## Testing

### Test Case 1: Admin có tất cả quyền
```
1. Login as admin@polygas.vn
2. Kiểm tra sidebar: Phải thấy tất cả menu items
3. Kiểm tra bottom nav (mobile): Phải thấy 7 tabs
4. Navigate đến bất kỳ route nào: Thành công
```

### Test Case 2: Employee chỉ có ORDER_VIEW
```
1. Admin gán role "Chỉ xem đơn hàng" cho user1
   - Quyền: ORDER_VIEW
2. Login as user1
3. Kiểm tra sidebar: Chỉ thấy "Đơn đặt gas" và "Thông báo"
4. Kiểm tra bottom nav: Chỉ thấy 1-2 tabs
5. Navigate đến /inventory: Redirect về /orders
6. Thử truy cập /users: Redirect về /orders
```

### Test Case 3: Shipper
```
1. Admin gán role "Shipper" cho user2
   - Quyền: DELIVERY_VIEW, CUSTOMER_VIEW, CYLINDER_DEBT_VIEW
2. Login as user2
3. Kiểm tra sidebar: Thấy "Đơn của tôi", "Báo cáo giao gas", "Khách hàng", "Công nợ vỏ khách"
4. Navigate đến /shipper/orders: Thành công
5. Thử truy cập /dashboard: Redirect về /shipper/orders
```

### Test Case 4: Thu hồi quyền
```
1. user1 đang có ORDER_VIEW + INVENTORY_VIEW
2. Admin thu hồi INVENTORY_VIEW
3. user1 F5 trang
4. loadUserPermissions() fetch lại
5. Menu "Tồn kho" biến mất
6. Thử navigate /inventory: Redirect
```

## Lưu ý quan trọng

### 1. ADMIN/OWNER bypass
- ADMIN và OWNER có quyền truy cập TẤT CẢ chức năng
- `hasPermission()` luôn return `true` cho ADMIN/OWNER
- Không cần gán permissions cụ thể cho ADMIN/OWNER

### 2. Cache permissions
- Permissions được cache trong `userPermissions` ref (reactive)
- Load lại khi:
  - User đăng nhập
  - User F5 trang (initAuth)
  - Có thể thêm logic refresh mỗi 5-10 phút nếu cần

### 3. Fallback
- Nếu API `/auth/me/permissions` fail → `userPermissions = []`
- User sẽ không thấy menu nào (trừ Thông báo)
- Console có warning

### 4. Performance
- Permissions được cache, không gọi API mỗi lần check
- `hasPermission()` chỉ là array.includes() → O(n) rất nhanh
- Vue v-if compile-time optimization

## Mở rộng trong tương lai

### 1. Field-level permissions
```vue
<button v-if="hasPermission('ORDER_DELETE')">Xóa đơn</button>
<input v-if="hasPermission('ORDER_PRICE_UPDATE')" v-model="price">
```

### 2. Dynamic button visibility
```vue
<PermissionButton 
  permission="INVENTORY_ADJUST" 
  @click="adjustInventory">
  Điều chỉnh tồn kho
</PermissionButton>
```

### 3. Conditional columns in table
```vue
<el-table-column v-if="hasPermission('CUSTOMER_CREDIT_VIEW')" 
  prop="creditLimit" label="Hạn mức"/>
```

## Troubleshooting

### Menu không hiển thị
1. Check console: có error khi load permissions?
2. Check localStorage: có token không?
3. Check API response: `/auth/me/permissions` trả về gì?
4. Check backend: User có được gán role chưa?
5. Check PermissionCode enum: Permission code có đúng không?

### Route bị redirect liên tục
1. Check router guard: có infinite loop không?
2. Check homeForRole(): có return đúng route không?
3. Check permission meta: có typo trong permission code không?

### ADMIN không thấy menu
1. Check `isAdmin()` computed: có return true không?
2. Check role: đúng là 'ADMIN' hay 'ROLE_ADMIN'?
3. Check hasPermission(): có bypass cho ADMIN không?

## Kết luận

Hệ thống menu dựa trên phân quyền đã hoàn tất với các tính năng:

✅ Menu sidebar động theo permissions  
✅ Bottom nav động theo permissions  
✅ Router guard check permissions  
✅ ADMIN/OWNER bypass tất cả checks  
✅ Cache permissions để performance tốt  
✅ Tự động load permissions khi login  
✅ Tương thích với hệ thống RBAC backend  
✅ Support 120+ permission codes  
✅ Responsive và mobile-friendly  
✅ Vietnamese translations sẵn sàng  

**Status: ✅ Production Ready**
