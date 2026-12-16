# 🧪 Hướng dẫn Test WebSocket Real-time Permissions

## Các thay đổi đã thực hiện

### 1. **Fix lỗi "global is not defined"** ✅
- **File**: `frontend/index.html`
- **Thêm**: Polyfills cho SockJS/Stomp
  ```javascript
  window.global = window;
  window.process = window.process || { env: { NODE_ENV: 'production' } };
  window.Buffer = { isBuffer: () => false };
  ```

### 2. **Cấu hình WebSocket endpoint đúng** ✅
- **Backend**: `WebSocketConfig.java` - Endpoint `/api/ws`
- **Frontend**: `websocketService.js` - Connect tới `http://localhost:8080/api/ws`
- **Vite**: `vite.config.js` - Enable WebSocket proxy (`ws: true`)

### 3. **Cho phép WebSocket qua Security** ✅
- **File**: `SecurityConfig.java`
- **Thêm**: `.requestMatchers("/api/ws/**").permitAll()`

### 4. **Backend gọi broadcast** ✅
- **File**: `RoleController.java`
- **Đã có**: 
  - `broadcastPermissionUpdate(userId)` khi assign/revoke role
  - `broadcastPermissionUpdateToAll()` khi update role permissions

## 📋 Các bước test

### Bước 1: Build frontend
```powershell
cd d:\jv5\DuAnTN\frontend
npm run build
```
**Expected**: Build successful, no errors

### Bước 2: Start backend
1. Mở project trong IDE (IntelliJ IDEA / Eclipse / VS Code)
2. Chạy Spring Boot application
3. Hoặc dùng Maven (nếu có):
   ```bash
   mvn spring-boot:run
   ```
4. **Expected**: Backend running on `http://localhost:8080`

### Bước 3: Start frontend dev server
```powershell
cd d:\jv5\DuAnTN\frontend
npm run dev
```
**Expected**: Frontend running on `http://localhost:5173`

### Bước 4: Test WebSocket connection với debug tool

#### Option A: Dùng websocket-test.html
1. Mở `frontend/websocket-test.html` trong browser
2. Nhập User ID (UUID từ database)
   - Ví dụ: `123e4567-e89b-12d3-a456-426614174000`
3. Click "Kết nối WebSocket"
4. **Expected logs**:
   ```
   ✅ SockJS socket created
   ✅ STOMP client created
   ✅ STOMP connected!
   ✅ Subscribed to /topic/permissions-updated/{userId}
   ✅ Subscribed to global topic
   ```

#### Option B: Dùng browser DevTools
1. Mở `http://localhost:5173`
2. Login với user thường (không phải admin)
3. Mở **DevTools Console** (F12)
4. **Expected logs**:
   ```
   ✅ WebSocket connected
   ✅ Loaded permissions: X permissions
   ```

### Bước 5: Test full flow - Real-time menu update

1. **Tab 1**: Login user thường (ví dụ: `user1`)
   - Username: `user1`
   - Xem menu hiện tại
   - Mở **DevTools Console**

2. **Tab 2**: Login admin
   - Username: `admin`
   - Vào **Nhân sự → Vai trò & Quyền**
   - Tìm user `user1`
   - Thay đổi quyền (ví dụ: thêm quyền "Xem đơn hàng")
   - Click **Lưu**

3. **Tab 1** (user1): Quan sát
   - **Console log expected**:
     ```
     📢 Permission update received
     🔄 Reloading permissions...
     ✅ Permissions reloaded - menu will update automatically
     ```
   - **Menu**: Tự động xuất hiện "Đơn hàng" (không cần F5!)

### Bước 6: Verify trong database

```sql
-- Lấy user ID
SELECT id, username FROM users WHERE username = 'user1';

-- Check roles của user
SELECT u.username, r.name, ur.valid_from, ur.revoked_at
FROM user_roles ur
JOIN users u ON ur.user_id = u.id
JOIN role_definitions r ON ur.role_id = r.id
WHERE u.username = 'user1'
  AND ur.revoked_at IS NULL;

-- Check permissions của role
SELECT r.name, rp.permission_code
FROM role_permissions rp
JOIN role_definitions r ON rp.role_id = r.id
WHERE r.code = 'SHIPPER';
```

## 🐛 Troubleshooting

### Lỗi: "global is not defined"
✅ **Fixed** - Đã thêm polyfills vào `index.html`

**Nếu vẫn lỗi**:
1. Hard refresh: `Ctrl + Shift + R` (Windows) hoặc `Cmd + Shift + R` (Mac)
2. Clear browser cache:
   - Chrome: DevTools → Network → Disable cache ☑
3. Rebuild frontend: `npm run build`

### WebSocket không connect
**Logs expected**: `✅ WebSocket connected`

**Nếu không thấy log**:
1. Check backend đang chạy: `http://localhost:8080`
2. Check endpoint: DevTools → Network → WS (WebSocket tab)
   - Should see: `ws://localhost:8080/api/ws/xxx/websocket`
3. Check SecurityConfig đã permitAll `/api/ws/**`
4. Test với `websocket-test.html` để isolate issue

### Permission không update
**Logs expected**: `📢 Permission update received`

**Nếu không thấy log**:
1. Check RoleController có gọi `permissionBroadcastService.broadcastPermissionUpdate(userId)`
2. Check userId đúng format UUID
3. Check topic subscription: `/topic/permissions-updated/{userId}`
4. Check backend logs:
   ```
   Broadcasted permission update to user: {userId}
   ```

### UI không render
**Logs expected**: Không có errors trong console

**Nếu có errors**:
1. Check syntax errors trong Vue components
2. Check missing imports
3. Check v-if conditions
4. Rebuild: `npm run build`

### CORS errors
**Symptoms**: `Access-Control-Allow-Origin` errors

**Solutions**:
1. Check `SecurityConfig.java` - `corsConfigurationSource()`
2. Check `application.properties`:
   ```properties
   app.cors.allowed-origins=http://localhost:5173
   ```
3. Check WebSocketConfig - `setAllowedOriginPatterns("*")`

## ✅ Success criteria

Khi test thành công, bạn sẽ thấy:

1. ✅ Frontend build không có errors
2. ✅ Backend compile không có errors  
3. ✅ WebSocket connected log trong console
4. ✅ Permissions loaded log
5. ✅ Khi admin thay đổi quyền:
   - Backend log: `Broadcasted permission update to user: xxx`
   - Frontend log: `📢 Permission update received`
   - Frontend log: `✅ Permissions reloaded`
   - **Menu tự động cập nhật** (không cần F5!)

## 🎯 Test cases

| Test Case | Steps | Expected Result |
|-----------|-------|-----------------|
| TC1: Login | User login → Check console | ✅ WebSocket connected |
| TC2: Logout | User logout → Check console | ✅ WebSocket disconnected |
| TC3: Admin assigns role | Admin assigns "Shipper" to user1 | user1's menu adds shipper permissions |
| TC4: Admin revokes role | Admin revokes "Shipper" from user1 | user1's menu removes shipper permissions |
| TC5: Admin updates role | Admin adds permission to "Shipper" role | All shippers' menu updates |
| TC6: Reconnect | Kill backend → Restart backend | Frontend auto-reconnects (5 attempts) |
| TC7: Multiple users | 2 users online → Admin changes both | Both menus update simultaneously |

## 📝 Notes

- WebSocket connection được tạo khi **login**
- Connection tự động **disconnect** khi **logout**
- **Auto-reconnect** với exponential backoff (1s, 2s, 4s, 8s, 16s max)
- Max reconnect attempts: **5 times**
- Sau đó log warning: `⚠️ Max reconnect attempts reached`

## 🔗 Files để kiểm tra

Nếu cần debug, check các files sau:

### Backend
1. `src/main/java/poly/duantn/config/WebSocketConfig.java`
2. `src/main/java/poly/duantn/service/PermissionBroadcastService.java`
3. `src/main/java/poly/duantn/controller/RoleController.java`
4. `src/main/java/poly/duantn/security/SecurityConfig.java`

### Frontend
1. `frontend/src/services/websocketService.js`
2. `frontend/src/stores/auth.js`
3. `frontend/src/composables/usePermissions.js`
4. `frontend/index.html`
5. `frontend/vite.config.js`

### Test tools
1. `frontend/websocket-test.html` - Debug WebSocket connection
2. Browser DevTools → Console
3. Browser DevTools → Network → WS (WebSocket tab)

---

**Last updated**: 2024-01-XX
**Status**: Ready for testing ✅
**Next**: Compile backend và test
