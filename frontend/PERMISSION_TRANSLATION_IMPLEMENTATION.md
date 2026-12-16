# Hệ Thống Dịch Quyền - Báo Cáo Triển Khai

## Tổng Quan

Đã triển khai hoàn chỉnh hệ thống dịch quyền (permissions) và tên module từ tiếng Anh sang tiếng Việt cho ứng dụng PolyGas frontend (Vue 3).

**Mục tiêu:** Hiển thị tên quyền và module bằng tiếng Việt thay vì mã kỹ thuật tiếng Anh cho người dùng cuối.

---

## Files Đã Tạo Mới

### 1. Core Translation System

#### `src/utils/permissionTranslations.js`
**Mục đích:** File chính chứa tất cả bản dịch và các hàm tiện ích

**Nội dung:**
- `MODULE_TRANSLATIONS`: 20+ module names (USER → Người dùng, INVENTORY → Kho hàng, etc.)
- `PERMISSION_TRANSLATIONS`: 120+ permission codes với bản dịch đầy đủ từ `PermissionCode.java`
- `ACTION_TRANSLATIONS`: 20+ action names (VIEW → Xem, CREATE → Tạo, etc.)
- Các hàm:
  - `translatePermission(code)`: Dịch mã quyền sang tiếng Việt
  - `translateModule(module)`: Dịch tên module
  - `groupPermissionsByModule(permissions)`: Nhóm quyền theo module
  - `formatPermissionDisplay()`: Format hiển thị quyền
  - `getAllPermissionsGrouped()`: Lấy tất cả quyền đã nhóm

**Ví dụ:**
```javascript
translatePermission('USER_CREATE')           // "Tạo người dùng"
translatePermission('INVENTORY_ADJUST_APPROVE') // "Duyệt điều chỉnh tồn kho"
translateModule('USER')                      // "Người dùng"
```

---

### 2. Vue Composable

#### `src/composables/usePermissions.js`
**Mục đích:** Composable để kiểm tra quyền và sử dụng translations trong components

**Chức năng:**
- Quản lý state của user permissions
- Kiểm tra quyền: `hasPermission()`, `hasAnyPermission()`, `hasAllPermissions()`
- Check admin role
- Export tất cả translation utilities

**Cách dùng:**
```vue
<script setup>
import { usePermissions } from '@/composables/usePermissions.js'

const { 
  hasPermission, 
  translatePermission,
  isAdmin 
} = usePermissions()

const canCreate = hasPermission('USER_CREATE')
</script>
```

---

### 3. Vue Directive

#### `src/directives/permission.js`
**Mục đích:** Directive `v-permission` để conditional rendering dựa trên quyền

**Cách dùng:**
```vue
<!-- Single permission -->
<button v-permission="'USER_CREATE'">Tạo</button>

<!-- Any permission -->
<div v-permission="['USER_VIEW', 'USER_CREATE']">...</div>

<!-- All permissions required -->
<div v-permission.all="['USER_CREATE', 'USER_UPDATE']">...</div>
```

**Đặc điểm:**
- Tự động ẩn element nếu không có quyền
- Support single hoặc array of permissions
- Modifier `.all` để yêu cầu tất cả quyền

---

### 4. Vue Components

#### `src/components/PermissionBadge.vue`
**Mục đích:** Component hiển thị badge cho một quyền đơn lẻ

**Props:**
- `permissionCode` (required): Mã quyền
- `showCode`: Hiện cả mã code bên cạnh tên tiếng Việt
- `showCodeInline`: Hiện code inline trong badge
- `variant`: Style variant (default, primary, success, warning, danger)

**Ví dụ:**
```vue
<PermissionBadge permission-code="USER_CREATE" />
<PermissionBadge permission-code="INVENTORY_VIEW" variant="success" show-code />
```

#### `src/components/PermissionList.vue`
**Mục đích:** Component hiển thị danh sách quyền (có thể nhóm theo module)

**Props:**
- `permissions`: Array of permission codes
- `grouped`: Nhóm theo module hay không (default: true)
- `showCode`: Hiện code
- `variant`: Badge variant
- `emptyText`: Text khi empty

**Ví dụ:**
```vue
<PermissionList :permissions="rolePermissions" :grouped="true" />
```

#### `src/components/examples/PermissionExamples.vue`
**Mục đích:** Demo component với đầy đủ ví dụ sử dụng

**Nội dung:**
- 8 examples khác nhau
- Code snippets
- Interactive demos

---

### 5. Documentation

#### `src/utils/PERMISSION_TRANSLATIONS_README.md`
**Mục đích:** Hướng dẫn chi tiết sử dụng hệ thống

**Nội dung:**
- Overview và cấu trúc files
- Hướng dẫn sử dụng từng tính năng
- Code examples
- Best practices
- Troubleshooting
- Danh sách đầy đủ translations

#### `frontend/PERMISSION_TRANSLATION_IMPLEMENTATION.md`
**Mục đích:** Báo cáo triển khai (file này)

---

## Files Đã Chỉnh Sửa

### 1. `src/main.js`
**Thay đổi:** Đăng ký directive `v-permission`

```javascript
import permission from './directives/permission.js'

app.directive('permission', permission)
```

---

### 2. `src/views/RolesView.vue`
**Thay đổi:** Hiển thị quyền bằng tiếng Việt

**Chi tiết:**
1. Import translation utilities:
   ```javascript
   import { translatePermission, groupPermissionsByModule } from '../utils/permissionTranslations.js'
   import PermissionList from '../components/PermissionList.vue'
   ```

2. Thêm computed property:
   ```javascript
   const permissionsGrouped = computed(() => {
     if (!permissions.value.length) return {}
     return groupPermissionsByModule(permissions.value)
   })
   ```

3. Cập nhật template:
   - **Tab "Vai trò"**: Hiển thị tên quyền tiếng Việt thay vì code
     ```vue
     <span :title="p">{{ translatePermission(p) }}</span>
     ```
   
   - **Tab "Danh mục quyền"**: Nhóm theo module với tên tiếng Việt
     ```vue
     <div v-for="(perms, module) in permissionsGrouped" :key="module">
       <h4>{{ module }}</h4>
       <span v-for="perm in perms" :key="perm.code">
         {{ perm.name }}
       </span>
     </div>
     ```
   
   - **Modal phân quyền**: Nhóm checkboxes theo module
     ```vue
     <div v-for="(perms, module) in permissionsGrouped" :key="module">
       <h4>{{ module }}</h4>
       <label v-for="perm in perms" :key="perm.code">
         <input type="checkbox" :value="perm.code" v-model="roleModal.form.permissions" />
         <div>{{ perm.name }}</div>
         <div class="text-xs">{{ perm.code }}</div>
       </label>
     </div>
     ```

**Trước:**
```
USER_VIEW
USER_CREATE
INVENTORY_ADJUST_APPROVE
```

**Sau:**
```
Module: Người dùng
  - Xem người dùng (USER_VIEW)
  - Tạo người dùng (USER_CREATE)

Module: Kho
  - Duyệt điều chỉnh tồn kho (INVENTORY_ADJUST_APPROVE)
```

---

## Danh Sách Translations

### Module Names (20+ modules)

| English | Tiếng Việt |
|---------|-----------|
| USER | Người dùng |
| ROLE | Vai trò |
| CUSTOMER | Khách hàng |
| PRODUCT | Sản phẩm |
| INVENTORY | Kho hàng |
| ORDER | Đơn hàng |
| DELIVERY | Giao hàng |
| PAYMENT | Thanh toán |
| CYLINDER | Vỏ bình |
| SUPPLIER | Nhà cung cấp |
| PURCHASE_ORDER | Đơn đặt hàng |
| GOODS_RECEIPT | Phiếu nhập kho |
| INVOICE | Hóa đơn |
| AUDIT_LOG | Nhật ký kiểm toán |
| APPROVAL | Phê duyệt |
| DASHBOARD | Bảng điều khiển |
| PRICING | Định giá |
| SALES | Bán hàng |
| FINANCE | Tài chính |
| REPORT | Báo cáo |
| HR | Nhân sự |

### Action Names (20+ actions)

| English | Tiếng Việt |
|---------|-----------|
| VIEW | Xem |
| CREATE | Tạo |
| UPDATE | Cập nhật |
| DELETE | Xóa |
| APPROVE | Phê duyệt |
| REJECT | Từ chối |
| CANCEL | Hủy |
| CONFIRM | Xác nhận |
| SUBMIT | Gửi |
| ASSIGN | Gán |
| REVOKE | Thu hồi |
| EXPORT | Xuất |
| IMPORT | Nhập |
| MANAGE | Quản lý |
| ADJUST | Điều chỉnh |
| RECORD | Ghi nhận |
| RECONCILE | Đối soát |
| VERIFY | Xác minh |
| INSPECT | Kiểm tra |
| COUNT | Kiểm đếm |

### Full Permission Translations (120+ permissions)

Tất cả 120+ permissions từ `PermissionCode.java` đều đã được dịch. Một số ví dụ:

| Permission Code | Tiếng Việt |
|----------------|-----------|
| USER_VIEW | Xem danh sách người dùng |
| USER_CREATE | Tạo người dùng |
| ROLE_ASSIGN | Gán/thu hồi vai trò người dùng |
| INVENTORY_ADJUST_APPROVE | Duyệt điều chỉnh tồn kho |
| CUSTOMER_CREDIT_UPDATE | Cập nhật hạn mức công nợ khách hàng |
| PURCHASE_ORDER_APPROVE | Duyệt đơn đặt hàng nhà cung cấp |
| GOODS_RECEIPT_CONFIRM | Xác nhận phiếu nhận hàng |
| DELIVERY_ASSIGN | Phân công giao hàng |
| COD_SETTLEMENT_CONFIRM | Xác nhận phiếu đối soát COD |
| AUDIT_LOG_VIEW | Xem nhật ký kiểm toán |

**Xem file `src/utils/permissionTranslations.js` để có danh sách đầy đủ.**

---

## Cách Sử Dụng

### 1. Hiển thị tên quyền tiếng Việt

```vue
<script setup>
import { translatePermission } from '@/utils/permissionTranslations.js'
</script>

<template>
  <div>{{ translatePermission('USER_CREATE') }}</div>
  <!-- Hiển thị: "Tạo người dùng" -->
</template>
```

### 2. Sử dụng PermissionBadge component

```vue
<script setup>
import PermissionBadge from '@/components/PermissionBadge.vue'
</script>

<template>
  <PermissionBadge permission-code="USER_CREATE" />
  <PermissionBadge permission-code="INVENTORY_VIEW" variant="success" />
</template>
```

### 3. Hiển thị danh sách quyền theo module

```vue
<script setup>
import PermissionList from '@/components/PermissionList.vue'

const userPermissions = [
  'USER_VIEW', 'USER_CREATE',
  'INVENTORY_VIEW', 'INVENTORY_ADJUST'
]
</script>

<template>
  <PermissionList :permissions="userPermissions" :grouped="true" />
</template>
```

### 4. Conditional rendering với v-permission

```vue
<template>
  <!-- Chỉ hiện nếu có quyền -->
  <button v-permission="'USER_CREATE'">Tạo người dùng</button>
  
  <!-- Hiện nếu có ít nhất 1 quyền -->
  <div v-permission="['USER_VIEW', 'USER_CREATE']">...</div>
  
  <!-- Hiện nếu có đủ tất cả quyền -->
  <div v-permission.all="['USER_CREATE', 'USER_UPDATE']">...</div>
</template>
```

### 5. Kiểm tra quyền trong logic

```vue
<script setup>
import { usePermissions } from '@/composables/usePermissions.js'

const { hasPermission, isAdmin } = usePermissions()

if (hasPermission('USER_CREATE')) {
  // User can create
}

if (isAdmin.value) {
  // Admin access
}
</script>
```

---

## Kiểm Tra & Demo

### Xem Demo Component

Để xem tất cả ví dụ và demo:

1. Thêm route vào `src/router/index.js`:
   ```javascript
   {
     path: '/permission-examples',
     name: 'PermissionExamples',
     component: () => import('@/components/examples/PermissionExamples.vue')
   }
   ```

2. Truy cập: `http://localhost:5173/permission-examples`

### Test RolesView

1. Khởi động ứng dụng: `npm run dev`
2. Đăng nhập với tài khoản admin
3. Truy cập `/roles`
4. Kiểm tra:
   - Tab "Vai trò": Quyền hiển thị bằng tiếng Việt
   - Tab "Danh mục quyền": Quyền nhóm theo module tiếng Việt
   - Modal tạo/sửa vai trò: Checkboxes nhóm theo module

---

## Tương Thích Backend

Hệ thống dịch frontend **hoàn toàn tương thích** với backend:

- Backend: `src/main/java/poly/duantn/entity/enums/PermissionCode.java`
- Frontend: `src/utils/permissionTranslations.js`

Tất cả 120+ permission codes từ backend đều đã được map và dịch trong frontend.

### Khi Backend Thêm Permission Mới

Chỉ cần cập nhật `PERMISSION_TRANSLATIONS` trong `permissionTranslations.js`:

```javascript
export const PERMISSION_TRANSLATIONS = {
  // ... existing ...
  
  // New permission
  'NEW_FEATURE_VIEW': 'Xem tính năng mới',
  'NEW_FEATURE_CREATE': 'Tạo tính năng mới',
}
```

---

## Best Practices

1. **Luôn dùng `translatePermission()` khi hiển thị cho user**
   ```vue
   ✅ <span>{{ translatePermission(permission) }}</span>
   ❌ <span>{{ permission }}</span>
   ```

2. **Nhóm permissions theo module khi có nhiều quyền**
   ```vue
   ✅ <PermissionList :permissions="list" :grouped="true" />
   ❌ Hiển thị flat list dài không nhóm
   ```

3. **Dùng directive `v-permission` cho UI conditional**
   ```vue
   ✅ <button v-permission="'USER_CREATE'">Tạo</button>
   ✅ <button v-if="hasPermission('USER_CREATE')">Tạo</button>
   ```

4. **Hiển thị code trong tooltip/secondary text cho developer**
   ```vue
   <PermissionBadge 
     permission-code="USER_CREATE" 
     show-code 
     show-code-inline 
   />
   ```

5. **Giữ đồng bộ với backend**
   - Khi backend update `PermissionCode.java`
   - Cập nhật ngay `permissionTranslations.js`

---

## Tổng Kết

### ✅ Hoàn Thành

- [x] Tạo hệ thống dịch với 120+ permissions
- [x] Tạo 20+ module translations
- [x] Tạo 20+ action translations
- [x] Tạo Vue composable `usePermissions`
- [x] Tạo Vue directive `v-permission`
- [x] Tạo component `PermissionBadge`
- [x] Tạo component `PermissionList`
- [x] Cập nhật `RolesView.vue` với translations
- [x] Đăng ký directive trong `main.js`
- [x] Tạo documentation đầy đủ
- [x] Tạo example component

### 📊 Thống Kê

- **Files tạo mới:** 7
- **Files chỉnh sửa:** 2
- **Permissions translated:** 120+
- **Modules translated:** 20+
- **Actions translated:** 20+
- **Components:** 3
- **Utilities:** 2
- **Documentation:** 2

### 🎯 Kết Quả

Người dùng cuối giờ đây thấy:
- **"Xem người dùng"** thay vì "USER_VIEW"
- **"Tạo đơn đặt hàng"** thay vì "PURCHASE_ORDER_CREATE"
- **"Duyệt điều chỉnh tồn kho"** thay vì "INVENTORY_ADJUST_APPROVE"

Quyền được **nhóm theo module** với tên tiếng Việt rõ ràng:
- **Người dùng**, **Kho hàng**, **Khách hàng**, v.v.

---

## Liên Hệ & Support

Nếu có thắc mắc về hệ thống:
1. Đọc `src/utils/PERMISSION_TRANSLATIONS_README.md`
2. Xem demo tại `/permission-examples`
3. Liên hệ team phát triển

---

**Ngày hoàn thành:** 2024
**Phiên bản:** 1.0
**Status:** ✅ Production Ready
