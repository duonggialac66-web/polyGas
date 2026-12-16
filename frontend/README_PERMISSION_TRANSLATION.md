# 🌐 PolyGas Permission Translation System

> **Hệ thống dịch quyền từ tiếng Anh sang tiếng Việt cho PolyGas Frontend**

## 📖 Bắt Đầu Nhanh

### Người Dùng / QA
👉 **Đọc:** [`TRANSLATION_SYSTEM_SUMMARY.md`](./TRANSLATION_SYSTEM_SUMMARY.md)
- Tổng quan hệ thống
- Screenshots
- Testing guide

### Developers
👉 **Đọc:** [`QUICK_REFERENCE_PERMISSIONS.md`](./QUICK_REFERENCE_PERMISSIONS.md)
- Cheat sheet
- Code examples
- Common patterns

### Technical Lead / Architects
👉 **Đọc:** [`PERMISSION_TRANSLATION_IMPLEMENTATION.md`](./PERMISSION_TRANSLATION_IMPLEMENTATION.md)
- Complete implementation details
- Architecture decisions
- Full API reference

---

## 📚 Documentation Index

| File | Mô Tả | Đối Tượng |
|------|-------|-----------|
| **[TRANSLATION_SYSTEM_SUMMARY.md](./TRANSLATION_SYSTEM_SUMMARY.md)** | Tóm tắt hoàn chỉnh, overview | Tất cả mọi người |
| **[QUICK_REFERENCE_PERMISSIONS.md](./QUICK_REFERENCE_PERMISSIONS.md)** | Cheat sheet, examples nhanh | Developers |
| **[PERMISSION_TRANSLATION_IMPLEMENTATION.md](./PERMISSION_TRANSLATION_IMPLEMENTATION.md)** | Chi tiết kỹ thuật đầy đủ | Tech leads, architects |
| **[src/utils/PERMISSION_TRANSLATIONS_README.md](./src/utils/PERMISSION_TRANSLATIONS_README.md)** | API documentation chi tiết | Developers |
| **[CHANGELOG_PERMISSIONS.md](./CHANGELOG_PERMISSIONS.md)** | Version history, changes | All |

---

## ⚡ Quick Examples

### 1. Hiển thị tên quyền

```vue
<script setup>
import { translatePermission } from '@/utils/permissionTranslations.js'
</script>

<template>
  <span>{{ translatePermission('USER_CREATE') }}</span>
  <!-- Output: "Tạo người dùng" -->
</template>
```

### 2. Sử dụng Component

```vue
<script setup>
import PermissionBadge from '@/components/PermissionBadge.vue'
</script>

<template>
  <PermissionBadge permission-code="USER_CREATE" />
</template>
```

### 3. Conditional Rendering

```vue
<template>
  <button v-permission="'USER_CREATE'">Tạo người dùng</button>
</template>
```

---

## 🗂️ File Structure

```
frontend/
├── src/
│   ├── utils/
│   │   ├── permissionTranslations.js         ⭐ CORE - Translation system
│   │   └── PERMISSION_TRANSLATIONS_README.md  📖 API documentation
│   │
│   ├── composables/
│   │   └── usePermissions.js                 🎣 Permission composable
│   │
│   ├── directives/
│   │   └── permission.js                     🔧 v-permission directive
│   │
│   ├── components/
│   │   ├── PermissionBadge.vue               🎨 Badge component
│   │   ├── PermissionList.vue                🎨 List component
│   │   └── examples/
│   │       └── PermissionExamples.vue        📖 Demo component
│   │
│   ├── views/
│   │   └── RolesView.vue                     ✅ Updated with translations
│   │
│   └── main.js                               ✅ Directive registered
│
├── scripts/
│   └── validateTranslations.js               ✅ Validation script
│
├── README_PERMISSION_TRANSLATION.md           📄 This file - START HERE
├── TRANSLATION_SYSTEM_SUMMARY.md              📊 Complete summary
├── QUICK_REFERENCE_PERMISSIONS.md             📋 Developer cheat sheet
├── PERMISSION_TRANSLATION_IMPLEMENTATION.md   📚 Technical documentation
└── CHANGELOG_PERMISSIONS.md                   📝 Version history
```

---

## 🚀 Usage

### Import và Sử Dụng

```javascript
// 1. Translation functions
import { 
  translatePermission, 
  translateModule,
  groupPermissionsByModule 
} from '@/utils/permissionTranslations.js'

// 2. Composable
import { usePermissions } from '@/composables/usePermissions.js'

// 3. Components
import PermissionBadge from '@/components/PermissionBadge.vue'
import PermissionList from '@/components/PermissionList.vue'
```

### Directive

```vue
<!-- Auto-registered globally -->
<button v-permission="'USER_CREATE'">Tạo</button>
```

---

## 🎯 Key Features

✅ **120+ Permissions Translated**
- Tất cả permissions từ `PermissionCode.java`
- Mapping 1:1 với backend

✅ **Smart Grouping**
- Tự động nhóm theo module
- Vietnamese module names

✅ **Developer Friendly**
- Vue 3 Composition API
- TypeScript ready
- Reusable components

✅ **Well Documented**
- 4 documentation files
- Code examples
- Best practices

✅ **Production Ready**
- Tested and validated
- No breaking changes
- Backward compatible

---

## 📊 Translations Coverage

| Category | Count | Status |
|----------|-------|--------|
| **Permissions** | 120+ | ✅ Complete |
| **Modules** | 20+ | ✅ Complete |
| **Actions** | 20+ | ✅ Complete |
| **Components** | 3 | ✅ Complete |
| **Documentation** | 4 files | ✅ Complete |

---

## 🧪 Testing

### 1. Run Validation

```bash
npm run validate:translations
```

Expected output:
```
✅ Translated: 120/120
🎉 All permissions are translated!
```

### 2. Manual Testing

1. Start dev server: `npm run dev`
2. Login as admin
3. Visit: `http://localhost:5173/roles`
4. Check:
   - ✅ Permissions in Vietnamese
   - ✅ Grouped by Vietnamese modules
   - ✅ Tooltips show codes

### 3. Demo Page

Visit: `http://localhost:5173/permission-examples`
(Add route if not exists - see implementation docs)

---

## 📖 Examples

### Example 1: Display Permission Name

```vue
<script setup>
import { translatePermission } from '@/utils/permissionTranslations.js'

const permission = 'INVENTORY_ADJUST_APPROVE'
const name = translatePermission(permission)
// Result: "Duyệt điều chỉnh tồn kho"
</script>
```

### Example 2: Check Permission

```vue
<script setup>
import { usePermissions } from '@/composables/usePermissions.js'

const { hasPermission } = usePermissions()

const canCreate = hasPermission('USER_CREATE')
</script>

<template>
  <button v-if="canCreate">Tạo người dùng</button>
</template>
```

### Example 3: Permission List Component

```vue
<script setup>
import PermissionList from '@/components/PermissionList.vue'

const permissions = ['USER_VIEW', 'USER_CREATE', 'USER_UPDATE']
</script>

<template>
  <PermissionList :permissions="permissions" :grouped="true" />
</template>
```

---

## 🔧 Maintenance

### Adding New Permissions

When backend adds new permission:

1. Open: `src/utils/permissionTranslations.js`
2. Add to `PERMISSION_TRANSLATIONS`:
   ```javascript
   'NEW_PERMISSION_CODE': 'Tên tiếng Việt',
   ```
3. Validate: `npm run validate:translations`
4. Done! ✅

### Adding New Modules

```javascript
// src/utils/permissionTranslations.js
export const MODULE_TRANSLATIONS = {
  'NEW_MODULE': 'Tên Module Tiếng Việt',
}
```

---

## 🆘 Support

### Need Help?

1. **Quick Start:** Read [`QUICK_REFERENCE_PERMISSIONS.md`](./QUICK_REFERENCE_PERMISSIONS.md)
2. **Full Docs:** Read [`PERMISSION_TRANSLATION_IMPLEMENTATION.md`](./PERMISSION_TRANSLATION_IMPLEMENTATION.md)
3. **API Docs:** Read [`src/utils/PERMISSION_TRANSLATIONS_README.md`](./src/utils/PERMISSION_TRANSLATIONS_README.md)
4. **Demo:** Visit `/permission-examples`

### Common Issues

**Q: Permission không dịch được?**
- Check permission code có đúng không
- Check có trong `PERMISSION_TRANSLATIONS` chưa
- Run `npm run validate:translations`

**Q: Directive không hoạt động?**
- Check đã register trong `main.js` chưa
- Check user permissions đã được set chưa

**Q: Muốn thêm translation mới?**
- Edit `src/utils/permissionTranslations.js`
- Add to appropriate `*_TRANSLATIONS` object
- Validate with script

---

## 📈 Statistics

- **Total Files Created:** 9
- **Total Files Modified:** 3
- **Lines of Code:** 1500+
- **Permissions Translated:** 120+
- **Modules Translated:** 20+
- **Actions Translated:** 20+
- **Components Created:** 3
- **Documentation Pages:** 4

---

## ✅ Checklist

### For Developers
- [ ] Read Quick Reference
- [ ] Test on RolesView
- [ ] Try example components
- [ ] Use in your features

### For QA
- [ ] Test RolesView UI
- [ ] Verify translations
- [ ] Check tooltips
- [ ] Test permission visibility

### For PM
- [ ] Review summary
- [ ] Approve implementation
- [ ] Plan rollout

---

## 🎉 Status

**Version:** 1.0.0  
**Date:** December 2024  
**Status:** ✅ **PRODUCTION READY**

---

## 🚀 Get Started

1. **Read:** [`TRANSLATION_SYSTEM_SUMMARY.md`](./TRANSLATION_SYSTEM_SUMMARY.md)
2. **Quick Ref:** [`QUICK_REFERENCE_PERMISSIONS.md`](./QUICK_REFERENCE_PERMISSIONS.md)
3. **Test:** Visit `/roles` and check Vietnamese translations
4. **Validate:** Run `npm run validate:translations`
5. **Start Using:** Import and use in your components!

---

**Happy Coding! 🎨**

*For detailed documentation, choose the appropriate file from the index above.*
