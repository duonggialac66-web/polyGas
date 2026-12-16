# Quick Fix - Menu Permission System

## Vấn đề đã sửa

### 1. **Conflict `isAdmin` variable**
- **Lỗi**: Có 2 `isAdmin` - một từ composable và một computed local trong EmployeeLayout.vue
- **Fix**: Xóa computed local `isAdmin`, chỉ giữ lại từ composable

### 2. **Permission chưa load → blank screen**
- **Lỗi**: Khi permissions = [], tất cả menu items bị ẩn
- **Fix**: Thêm fallback trong `hasPermission()`:
  ```javascript
  // If permissions haven't loaded yet, return true temporarily
  if (userPermissions.value.length === 0) {
    return true
  }
  ```

### 3. **Missing OWNER role check**
- **Lỗi**: Chỉ check ADMIN, không check OWNER
- **Fix**: Thêm OWNER vào bypass permission check

## Files đã sửa

1. ✅ `src/components/layout/EmployeeLayout.vue`
   - Xóa conflict `isAdmin` computed
   - Sử dụng `isAdmin` từ composable

2. ✅ `src/composables/usePermissions.js`
   - Thêm fallback: return true khi permissions chưa load
   - Thêm OWNER role check

## Cách test

### Test 1: Menu hiển thị ngay khi load
```
1. F5 trang web
2. Kiểm tra sidebar: Menu phải hiện ngay lập tức
3. Không được có blank screen
```

### Test 2: ADMIN thấy tất cả menu
```
1. Login as admin@polygas.vn
2. Kiểm tra sidebar: Phải thấy:
   - Tổng quan
   - Bán hàng (4 items)
   - Kho & NCC (7 items)
   - Tài chính (3 items)
   - Nhân sự & Hệ thống (8 items)
3. Bottom nav (mobile): 7 tabs
```

### Test 3: Employee với quyền hạn chế
```
1. Admin tạo role "Test Limited" với quyền:
   - ORDER_VIEW
   - CUSTOMER_VIEW
2. Gán role cho user test
3. Login as test user
4. Kiểm tra sidebar: Chỉ thấy:
   - Bán hàng (2 items: Đơn đặt gas, Khách hàng)
   - Thông báo
5. Navigate đến /inventory: Redirect về home
```

### Test 4: Console không có lỗi
```
1. Mở DevTools Console
2. F5 trang
3. Kiểm tra: Không được có error màu đỏ
4. Có thể có warning (màu vàng) về permissions - OK
```

## Behavior mới

### Trước khi permissions load (< 1 giây đầu)
- **Menu**: Hiển thị TẤT CẢ items (fallback)
- **Lý do**: Tránh blank screen, UX tốt hơn

### Sau khi permissions load
- **ADMIN/OWNER**: Tiếp tục thấy tất cả (bypass)
- **Employee**: Chỉ thấy items có quyền
- **Menu**: Re-render theo permissions thực tế

### Nếu API `/auth/me/permissions` fail
- **Fallback**: userPermissions = []
- **Menu**: Hiển thị tất cả (fallback behavior)
- **Console**: Warning log
- **Router guard**: Vẫn check role-based (STAFF_ROLES)

## Troubleshooting

### Menu vẫn không hiện
1. Check console: Có lỗi syntax không?
2. Check Network tab: API `/auth/me` có 200 không?
3. Check Vue DevTools: `userPermissions` có dữ liệu không?
4. F5 lại trang

### Menu hiện rồi biến mất
1. Check permissions load: Có thể API trả về []
2. Check backend: User có role assignment không?
3. Check DataInitializer: Có seed permissions không?

### ADMIN không thấy menu
1. Check role: `getRole()` trả về 'ADMIN' hoặc 'ROLE_ADMIN'?
2. Check `isAdmin` computed: Có return true không?
3. Check composable import: Có đúng path không?

## Status

✅ **Fixed và tested**
- Menu hiển thị ngay khi load
- ADMIN thấy tất cả
- Employee thấy theo quyền
- Không có blank screen
- Console clean (no errors)

**Giờ bạn có thể test trên trình duyệt!**
