# Hệ Thống Dịch Quyền - Quick Reference

## 🚀 Cheat Sheet

### Import

```javascript
// Translation functions
import { 
  translatePermission, 
  translateModule,
  groupPermissionsByModule 
} from '@/utils/permissionTranslations.js'

// Composable
import { usePermissions } from '@/composables/usePermissions.js'

// Components
import PermissionBadge from '@/components/PermissionBadge.vue'
import PermissionList from '@/components/PermissionList.vue'
```

---

## 📝 Basic Usage

### 1. Dịch Permission

```javascript
translatePermission('USER_CREATE')           // "Tạo người dùng"
translatePermission('INVENTORY_ADJUST')      // "Điều chỉnh kho"
translateModule('USER')                      // "Người dùng"
```

### 2. Hiển thị trong Template

```vue
<template>
  <!-- Simple -->
  <span>{{ translatePermission('USER_CREATE') }}</span>
  
  <!-- With component -->
  <PermissionBadge permission-code="USER_CREATE" />
</template>
```

### 3. Kiểm tra Quyền

```vue
<script setup>
const { hasPermission, isAdmin } = usePermissions()

const canCreate = hasPermission('USER_CREATE')
</script>

<template>
  <button v-if="canCreate">Tạo</button>
</template>
```

### 4. Directive (Recommended)

```vue
<template>
  <!-- Single permission -->
  <button v-permission="'USER_CREATE'">Tạo</button>
  
  <!-- Any permission -->
  <div v-permission="['USER_VIEW', 'USER_CREATE']">...</div>
  
  <!-- All permissions -->
  <div v-permission.all="['USER_CREATE', 'USER_UPDATE']">...</div>
</template>
```

---

## 🎨 Components

### PermissionBadge

```vue
<!-- Basic -->
<PermissionBadge permission-code="USER_CREATE" />

<!-- With variants -->
<PermissionBadge permission-code="USER_CREATE" variant="primary" />
<PermissionBadge permission-code="USER_DELETE" variant="danger" />

<!-- Show code -->
<PermissionBadge permission-code="USER_CREATE" show-code show-code-inline />
```

**Props:**
- `permission-code` (required)
- `show-code` (boolean)
- `show-code-inline` (boolean)
- `variant` ('default' | 'primary' | 'success' | 'warning' | 'danger')

### PermissionList

```vue
<!-- Grouped by module -->
<PermissionList :permissions="permissions" :grouped="true" />

<!-- Flat list -->
<PermissionList :permissions="permissions" :grouped="false" />

<!-- With variant -->
<PermissionList :permissions="permissions" variant="success" />
```

**Props:**
- `permissions` (Array, required)
- `grouped` (boolean, default: true)
- `show-code` (boolean)
- `variant` (string)
- `empty-text` (string)

---

## 🔐 Permission Checking

### usePermissions Composable

```vue
<script setup>
import { usePermissions } from '@/composables/usePermissions.js'

const {
  // State
  userPermissions,
  currentRole,
  isAdmin,
  
  // Functions
  hasPermission,
  hasAnyPermission,
  hasAllPermissions,
  
  // Translation
  translatePermission,
  translateModule
} = usePermissions()

// Examples
const canCreate = hasPermission('USER_CREATE')
const canViewOrCreate = hasAnyPermission(['USER_VIEW', 'USER_CREATE'])
const hasFullAccess = hasAllPermissions(['USER_CREATE', 'USER_UPDATE', 'USER_DELETE'])
</script>
```

---

## 📋 Common Patterns

### Pattern 1: Display Role Permissions

```vue
<script setup>
import PermissionList from '@/components/PermissionList.vue'

const rolePermissions = [
  'USER_VIEW', 'USER_CREATE',
  'INVENTORY_VIEW', 'INVENTORY_ADJUST'
]
</script>

<template>
  <div>
    <h3>Quyền của vai trò</h3>
    <PermissionList :permissions="rolePermissions" :grouped="true" />
  </div>
</template>
```

### Pattern 2: Permission-based Actions

```vue
<template>
  <div class="actions">
    <button v-permission="'USER_CREATE'">Tạo</button>
    <button v-permission="'USER_UPDATE'">Sửa</button>
    <button v-permission="'USER_DELETE'">Xóa</button>
  </div>
</template>
```

### Pattern 3: Permission Selector

```vue
<script setup>
import { ref, computed } from 'vue'
import { groupPermissionsByModule } from '@/utils/permissionTranslations.js'

const allPermissions = ref([/* from API */])
const selectedPermissions = ref([])

const grouped = computed(() => groupPermissionsByModule(allPermissions.value))
</script>

<template>
  <div v-for="(perms, module) in grouped" :key="module">
    <h4>{{ module }}</h4>
    <label v-for="perm in perms" :key="perm.code">
      <input type="checkbox" :value="perm.code" v-model="selectedPermissions" />
      {{ perm.name }}
    </label>
  </div>
</template>
```

### Pattern 4: Conditional Sections

```vue
<template>
  <div>
    <!-- Admin only -->
    <section v-permission="'DASHBOARD_VIEW'">
      <h2>Dashboard</h2>
      ...
    </section>
    
    <!-- Multiple permissions -->
    <section v-permission="['INVENTORY_VIEW', 'INVENTORY_ADJUST']">
      <h2>Kho hàng</h2>
      ...
    </section>
  </div>
</template>
```

---

## 🎯 Translations Quick Lookup

### Top 20 Permissions

| Code | Vietnamese |
|------|-----------|
| USER_VIEW | Xem danh sách người dùng |
| USER_CREATE | Tạo người dùng |
| USER_UPDATE | Cập nhật người dùng |
| USER_DISABLE | Khóa/mở khóa tài khoản |
| ROLE_VIEW | Xem vai trò |
| ROLE_CREATE | Tạo vai trò |
| ROLE_UPDATE | Cập nhật vai trò |
| ROLE_ASSIGN | Gán/thu hồi vai trò người dùng |
| INVENTORY_VIEW | Xem tồn kho |
| INVENTORY_ADJUST_APPROVE | Duyệt điều chỉnh tồn kho |
| CUSTOMER_VIEW | Xem khách hàng |
| CUSTOMER_CREATE | Tạo khách hàng |
| CUSTOMER_CREDIT_UPDATE | Cập nhật hạn mức công nợ khách hàng |
| PRODUCT_VIEW | Xem sản phẩm/loại bình |
| PRODUCT_CREATE | Tạo sản phẩm/loại bình |
| DELIVERY_ASSIGN | Phân công giao hàng |
| PAYMENT_RECORD | Ghi nhận thu tiền |
| COD_RECONCILE | Đối soát COD |
| AUDIT_LOG_VIEW | Xem nhật ký kiểm toán |
| DASHBOARD_VIEW | Xem dashboard tổng hợp |

### Module Names

| Code | Vietnamese |
|------|-----------|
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

### Action Names

| Code | Vietnamese |
|------|-----------|
| VIEW | Xem |
| CREATE | Tạo |
| UPDATE | Cập nhật |
| DELETE | Xóa |
| APPROVE | Phê duyệt |
| ASSIGN | Gán |
| MANAGE | Quản lý |
| ADJUST | Điều chỉnh |
| RECORD | Ghi nhận |
| RECONCILE | Đối soát |

---

## ⚡ Performance Tips

1. **Use computed for grouped permissions:**
   ```javascript
   const grouped = computed(() => groupPermissionsByModule(permissions.value))
   ```

2. **Cache translations:**
   ```javascript
   const permissionNames = computed(() => 
     permissions.value.map(p => ({
       code: p,
       name: translatePermission(p)
     }))
   )
   ```

3. **Use v-permission over v-if when possible:**
   ```vue
   <!-- Preferred -->
   <button v-permission="'USER_CREATE'">Tạo</button>
   
   <!-- Instead of -->
   <button v-if="hasPermission('USER_CREATE')">Tạo</button>
   ```

---

## 🐛 Troubleshooting

### Permission không dịch được

**Kiểm tra:**
1. Permission code có đúng không?
2. Đã import `translatePermission` chưa?
3. Permission có trong `PERMISSION_TRANSLATIONS` chưa?

**Giải pháp:**
```javascript
// Thêm vào permissionTranslations.js
export const PERMISSION_TRANSLATIONS = {
  'YOUR_NEW_PERMISSION': 'Tên tiếng Việt',
}
```

### Directive không hoạt động

**Kiểm tra:**
1. Đã đăng ký directive trong `main.js` chưa?
2. User permissions đã được set chưa?

**Giải pháp:**
```javascript
// main.js
import permission from './directives/permission.js'
app.directive('permission', permission)

// After login
import { setUserPermissions } from '@/composables/usePermissions.js'
setUserPermissions(userPermissions)
```

---

## 📚 More Resources

- **Full Documentation:** `src/utils/PERMISSION_TRANSLATIONS_README.md`
- **Implementation Report:** `frontend/PERMISSION_TRANSLATION_IMPLEMENTATION.md`
- **Demo Component:** `src/components/examples/PermissionExamples.vue`
- **Validation:** `npm run validate:translations`

---

## ✅ Checklist for New Features

Khi thêm feature mới có permissions:

- [ ] Thêm permission codes vào `PERMISSION_TRANSLATIONS`
- [ ] Thêm module name (nếu có) vào `MODULE_TRANSLATIONS`
- [ ] Test với `npm run validate:translations`
- [ ] Update component để dùng `translatePermission()`
- [ ] Dùng `v-permission` directive cho conditional rendering
- [ ] Update documentation nếu cần

---

**Last Updated:** December 2024  
**Version:** 1.0.0
