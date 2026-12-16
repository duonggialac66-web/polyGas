# Hệ Thống Dịch Quyền Sang Tiếng Việt (Permission Translation System)

## Tổng Quan

Hệ thống dịch quyền PolyGas cung cấp các công cụ để:
- Dịch mã quyền (permission codes) từ tiếng Anh sang tiếng Việt
- Dịch tên module từ tiếng Anh sang tiếng Việt
- Nhóm quyền theo module để hiển thị rõ ràng hơn
- Kiểm tra quyền của người dùng
- Ẩn/hiện các phần tử UI dựa trên quyền

## Các File Chính

### 1. `permissionTranslations.js`
Chứa tất cả các bản dịch và hàm tiện ích.

### 2. `usePermissions.js` (Composable)
Vue composable để kiểm tra quyền và sử dụng các hàm dịch.

### 3. `permission.js` (Directive)
Vue directive `v-permission` để ẩn/hiện elements dựa trên quyền.

## Cách Sử Dụng

### A. Dịch Permission Code

```vue
<script setup>
import { translatePermission } from '@/utils/permissionTranslations.js'

const permissionCode = 'USER_CREATE'
const vietnameseName = translatePermission(permissionCode)
// Kết quả: "Tạo người dùng"
</script>

<template>
  <div>{{ translatePermission('INVENTORY_VIEW') }}</div>
  <!-- Hiển thị: "Xem tồn kho" -->
</template>
```

### B. Dịch Module Name

```javascript
import { translateModule } from '@/utils/permissionTranslations.js'

const module = translateModule('USER')      // "Người dùng"
const module2 = translateModule('INVENTORY') // "Kho hàng"
```

### C. Nhóm Permissions Theo Module

```vue
<script setup>
import { ref, computed } from 'vue'
import { groupPermissionsByModule } from '@/utils/permissionTranslations.js'

const permissions = ref([
  'USER_VIEW',
  'USER_CREATE',
  'INVENTORY_VIEW',
  'INVENTORY_ADJUST_APPROVE'
])

const grouped = computed(() => groupPermissionsByModule(permissions.value))
// Kết quả:
// {
//   "Người dùng": [
//     { code: "USER_VIEW", name: "Xem người dùng" },
//     { code: "USER_CREATE", name: "Tạo người dùng" }
//   ],
//   "Kho": [
//     { code: "INVENTORY_VIEW", name: "Xem tồn kho" },
//     { code: "INVENTORY_ADJUST_APPROVE", name: "Duyệt điều chỉnh tồn kho" }
//   ]
// }
</script>

<template>
  <div v-for="(perms, module) in grouped" :key="module">
    <h3>{{ module }}</h3>
    <ul>
      <li v-for="perm in perms" :key="perm.code">
        {{ perm.name }} ({{ perm.code }})
      </li>
    </ul>
  </div>
</template>
```

### D. Sử Dụng Composable `usePermissions`

```vue
<script setup>
import { usePermissions } from '@/composables/usePermissions.js'

const {
  hasPermission,
  hasAnyPermission,
  hasAllPermissions,
  translatePermission,
  isAdmin
} = usePermissions()

// Kiểm tra quyền đơn lẻ
const canCreateUser = hasPermission('USER_CREATE')

// Kiểm tra có ít nhất 1 quyền
const canViewOrCreate = hasAnyPermission(['USER_VIEW', 'USER_CREATE'])

// Kiểm tra có tất cả quyền
const canFullAccess = hasAllPermissions(['USER_VIEW', 'USER_CREATE', 'USER_UPDATE'])
</script>

<template>
  <button v-if="canCreateUser">Tạo người dùng</button>
  
  <div v-if="isAdmin">Admin only content</div>
</template>
```

### E. Sử Dụng Directive `v-permission`

```vue
<template>
  <!-- Hiển thị nếu có quyền USER_CREATE -->
  <button v-permission="'USER_CREATE'">Tạo người dùng</button>
  
  <!-- Hiển thị nếu có ít nhất 1 trong các quyền -->
  <div v-permission="['USER_VIEW', 'USER_CREATE']">
    Nội dung cho người có quyền xem HOẶC tạo
  </div>
  
  <!-- Hiển thị nếu có TẤT CẢ các quyền (sử dụng modifier .all) -->
  <div v-permission.all="['USER_CREATE', 'USER_UPDATE']">
    Nội dung cho người có đầy đủ quyền tạo VÀ sửa
  </div>
</template>
```

## Danh Sách Translations

### Module Names (English → Vietnamese)

```javascript
{
  'USER': 'Người dùng',
  'ROLE': 'Vai trò',
  'CUSTOMER': 'Khách hàng',
  'PRODUCT': 'Sản phẩm',
  'INVENTORY': 'Kho hàng',
  'ORDER': 'Đơn hàng',
  'DELIVERY': 'Giao hàng',
  'PAYMENT': 'Thanh toán',
  'CYLINDER': 'Vỏ bình',
  'SUPPLIER': 'Nhà cung cấp',
  'PURCHASE_ORDER': 'Đơn đặt hàng',
  'GOODS_RECEIPT': 'Phiếu nhập kho',
  'INVOICE': 'Hóa đơn',
  'AUDIT_LOG': 'Nhật ký kiểm toán',
  'APPROVAL': 'Phê duyệt',
  'DASHBOARD': 'Bảng điều khiển',
  'PRICING': 'Định giá',
  'SALES': 'Bán hàng',
  'FINANCE': 'Tài chính',
  'REPORT': 'Báo cáo',
  'HR': 'Nhân sự'
}
```

### Action Names (English → Vietnamese)

```javascript
{
  'VIEW': 'Xem',
  'CREATE': 'Tạo',
  'UPDATE': 'Cập nhật',
  'DELETE': 'Xóa',
  'APPROVE': 'Phê duyệt',
  'REJECT': 'Từ chối',
  'CANCEL': 'Hủy',
  'CONFIRM': 'Xác nhận',
  'SUBMIT': 'Gửi',
  'ASSIGN': 'Gán',
  'REVOKE': 'Thu hồi',
  'EXPORT': 'Xuất',
  'IMPORT': 'Nhập',
  'MANAGE': 'Quản lý',
  'ADJUST': 'Điều chỉnh',
  'RECORD': 'Ghi nhận',
  'RECONCILE': 'Đối soát',
  'VERIFY': 'Xác minh',
  'INSPECT': 'Kiểm tra',
  'COUNT': 'Kiểm đếm',
  'CONFIGURE': 'Cấu hình',
  'DEACTIVATE': 'Ngừng kích hoạt',
  'DISABLE': 'Khóa',
  'ENABLE': 'Mở khóa'
}
```

## Ví Dụ Thực Tế

### 1. Component Hiển Thị Danh Sách Quyền

```vue
<script setup>
import { ref, computed } from 'vue'
import { groupPermissionsByModule, translatePermission } from '@/utils/permissionTranslations.js'

const permissions = ref([
  'USER_VIEW', 'USER_CREATE', 'USER_UPDATE',
  'INVENTORY_VIEW', 'INVENTORY_ADJUST_APPROVE',
  'CUSTOMER_VIEW', 'CUSTOMER_CREATE'
])

const grouped = computed(() => groupPermissionsByModule(permissions.value))
</script>

<template>
  <div class="permissions-list">
    <div v-for="(perms, module) in grouped" :key="module" class="module-group">
      <h3>{{ module }}</h3>
      <div class="permission-badges">
        <span 
          v-for="perm in perms" 
          :key="perm.code" 
          class="badge"
          :title="perm.code"
        >
          {{ perm.name }}
        </span>
      </div>
    </div>
  </div>
</template>
```

### 2. Form Phân Quyền Vai Trò

```vue
<script setup>
import { ref, computed } from 'vue'
import { groupPermissionsByModule } from '@/utils/permissionTranslations.js'

const allPermissions = ref([/* tất cả permissions từ API */])
const selectedPermissions = ref([])

const grouped = computed(() => groupPermissionsByModule(allPermissions.value))
</script>

<template>
  <form>
    <div v-for="(perms, module) in grouped" :key="module">
      <h4>{{ module }}</h4>
      <div>
        <label v-for="perm in perms" :key="perm.code">
          <input 
            type="checkbox" 
            :value="perm.code" 
            v-model="selectedPermissions" 
          />
          {{ perm.name }}
        </label>
      </div>
    </div>
  </form>
</template>
```

### 3. Kiểm Soát Hiển Thị Các Nút Hành Động

```vue
<script setup>
import { usePermissions } from '@/composables/usePermissions.js'

const { hasPermission } = usePermissions()
</script>

<template>
  <div class="action-buttons">
    <button v-if="hasPermission('USER_CREATE')">
      Tạo người dùng
    </button>
    
    <button v-if="hasPermission('USER_UPDATE')">
      Cập nhật
    </button>
    
    <button v-if="hasPermission('USER_DISABLE')">
      Khóa tài khoản
    </button>
  </div>
</template>
```

## Thêm Permission Mới

Khi backend thêm permission mới vào `PermissionCode.java`, cần cập nhật:

1. **Cập nhật `PERMISSION_TRANSLATIONS` trong `permissionTranslations.js`:**

```javascript
export const PERMISSION_TRANSLATIONS = {
  // ... existing permissions ...
  
  // New permission
  'NEW_FEATURE_VIEW': 'Xem tính năng mới',
  'NEW_FEATURE_CREATE': 'Tạo tính năng mới',
  'NEW_FEATURE_UPDATE': 'Cập nhật tính năng mới',
  'NEW_FEATURE_DELETE': 'Xóa tính năng mới',
}
```

2. **Nếu có module mới, cập nhật `MODULE_TRANSLATIONS`:**

```javascript
export const MODULE_TRANSLATIONS = {
  // ... existing modules ...
  
  'NEW_MODULE': 'Tên Module Mới',
}
```

3. **Nếu có action mới, cập nhật `ACTION_TRANSLATIONS`:**

```javascript
export const ACTION_TRANSLATIONS = {
  // ... existing actions ...
  
  'NEW_ACTION': 'Hành động mới',
}
```

## Best Practices

1. **Luôn sử dụng hàm `translatePermission()` khi hiển thị permission code cho người dùng**
   - ❌ Không làm: `<span>{{ permission }}</span>`
   - ✅ Nên làm: `<span>{{ translatePermission(permission) }}</span>`

2. **Nhóm permissions theo module khi hiển thị danh sách dài**
   - Dễ đọc và tìm kiếm hơn

3. **Sử dụng directive `v-permission` cho UI conditional rendering**
   - Code gọn hơn so với `v-if="hasPermission(...)"`

4. **Hiển thị cả tên tiếng Việt và code (trong tooltip hoặc secondary text)**
   - Giúp developer debug dễ dàng hơn

5. **Giữ đồng bộ với backend**
   - Khi backend thay đổi `PermissionCode.java`, cập nhật ngay translation file

## Troubleshooting

### Permission không được dịch

**Nguyên nhân:** Chưa có trong `PERMISSION_TRANSLATIONS`

**Giải pháp:** Thêm translation vào file `permissionTranslations.js`

### Directive `v-permission` không hoạt động

**Nguyên nhân:** 
- Chưa đăng ký directive trong `main.js`
- Chưa set user permissions sau khi login

**Giải pháp:**
- Kiểm tra `main.js` có `app.directive('permission', permission)`
- Gọi `setUserPermissions()` sau khi login thành công

### Admin vẫn không thấy nội dung

**Nguyên nhân:** Logic kiểm tra role không chính xác

**Giải pháp:** Kiểm tra `getRole()` trả về đúng 'ADMIN' hay 'ROLE_ADMIN'

## Liên Hệ

Nếu có thắc mắc về hệ thống dịch quyền, vui lòng liên hệ team phát triển.
