# WebSocket Real-time Permission System - Implementation Summary

## 🎯 Mục tiêu
Khi admin thay đổi quyền của user, menu của user đó sẽ tự động cập nhật mà không cần logout hoặc F5.

## ✅ Đã hoàn thành

### Backend (Java Spring Boot)

1. **WebSocketConfig.java** - Cấu hình WebSocket endpoint
   - Path: `src/main/java/poly/duantn/config/WebSocketConfig.java`
   - Endpoint: `/api/ws` (SockJS fallback enabled)
   - Topics: `/topic/permissions-updated/{userId}` và `/topic/permissions-updated-all`

2. **PermissionBroadcastService.java** - Service phát broadcast
   - Path: `src/main/java/poly/duantn/service/PermissionBroadcastService.java`
   - Method: `broadcastPermissionUpdate(UUID userId)` - Gửi đến user cụ thể
   - Method: `broadcastPermissionUpdateToAll()` - Gửi đến tất cả users

3. **SecurityConfig.java** - Cho phép WebSocket không cần JWT
   - Path: `src/main/java/poly/duantn/security/SecurityConfig.java`
   - Added: `.requestMatchers("/api/ws/**").permitAll()`

4. **Dependencies** (pom.xml)
   ```xml
   <dependency>
       <groupId>org.springframework.boot</groupId>
       <artifactId>spring-boot-starter-websocket</artifactId>
   </dependency>
   <dependency>
       <groupId>org.springframework</groupId>
       <artifactId>spring-messaging</artifactId>
   </dependency>
   ```

### Frontend (Vue 3 + Vite)

1. **websocketService.js** - Quản lý WebSocket connection
   - Path: `frontend/src/services/websocketService.js`
   - Functions: `connectWebSocket(userId)`, `disconnectWebSocket()`
   - Auto-reconnect với exponential backoff (max 5 attempts)
   - Subscribe cả user topic và global topic

2. **auth.js** - Tích hợp WebSocket vào auth flow
   - Path: `frontend/src/stores/auth.js`
   - `setUser()` - Tự động connect WebSocket khi login
   - `clearUser()` - Tự động disconnect khi logout
   - `loadUserPermissions()` - Load quyền từ API

3. **index.html** - Polyfills cho SockJS/Stomp
   ```javascript
   window.global = window;
   window.process = window.process || { env: { NODE_ENV: 'production' } };
   if (typeof Buffer === 'undefined') {
       window.Buffer = { isBuffer: () => false };
   }
   ```

4. **vite.config.js** - WebSocket proxy
   - Enabled `ws: true` cho proxy
   - Configure error/request/response logging

5. **Dependencies** (package.json)
   ```json
   {
       "@stomp/stompjs": "^7.5.0",
       "sockjs-client": "^1.6.1"
   }
   ```

## 🔧 Các thay đổi quan trọng

### Fix "global is not defined" error
- **Nguyên nhân**: SockJS/Stomp expect Node.js `global` object
- **Giải pháp**: Add polyfills to `index.html` head section
- **Files changed**: 
  - `frontend/index.html` - Added polyfills
  - `frontend/vite.config.js` - Enabled WebSocket proxy

### WebSocket endpoint path
- **Ban đầu**: `/ws` (sai - không qua proxy)
- **Đã sửa**: `/api/ws` (đúng - qua Vite proxy)
- **Files changed**:
  - `websocketService.js` - Changed to `http://localhost:8080/api/ws`
  - `WebSocketConfig.java` - Changed endpoint to `/api/ws`

### Security configuration
- **Thêm**: WebSocket endpoint vào whitelist
- **File**: `SecurityConfig.java`
- **Change**: `.requestMatchers("/api/ws/**").permitAll()`

## 🧪 Cách test

### 1. Test với HTML debug page
1. Mở file `frontend/websocket-test.html` trong browser
2. Nhập User ID (UUID của user trong database)
3. Nhấn "Kết nối WebSocket"
4. Xem console log để kiểm tra kết nối

### 2. Test flow hoàn chỉnh
1. **Start backend**: Chạy Spring Boot app (port 8080)
2. **Start frontend**: `npm run dev` (port 5173)
3. **Login** với user thường (không phải admin)
4. **Mở DevTools Console** - Kiểm tra log "✅ WebSocket connected"
5. **Login admin** ở tab khác
6. **Admin thay đổi quyền** của user
7. **Xem menu user** tự động cập nhật

### 3. Test commands
```bash
# Frontend
cd frontend
npm install
npm run build  # Verify no errors
npm run dev    # Start dev server

# Backend (nếu có Maven)
mvn clean compile -DskipTests
mvn spring-boot:run
```

## 🐛 Troubleshooting

### "global is not defined"
✅ **Fixed** - Added polyfills to index.html

### UI không hiện
- **Check**: Browser console for errors
- **Solution**: Hard refresh (Ctrl+Shift+R)
- **Clear cache**: DevTools → Network → Disable cache

### WebSocket không connect
1. Check backend đang chạy ở port 8080
2. Check endpoint path: `/api/ws`
3. Check SecurityConfig permitAll `/api/ws/**`
4. Check browser console logs
5. Test với `websocket-test.html`

### Permission không update
1. Check WebSocket connected (console log)
2. Check RoleController gọi `permissionBroadcastService.broadcastPermissionUpdate()`
3. Check userId đúng (UUID format)
4. Check topic subscription: `/topic/permissions-updated/{userId}`

## 📋 Checklist cho admin

Khi tạo user mới hoặc sửa quyền:

1. [ ] RoleController phải inject `PermissionBroadcastService`
2. [ ] Sau khi update permissions, gọi `broadcastPermissionUpdate(userId)`
3. [ ] Hoặc gọi `broadcastPermissionUpdateToAll()` nếu update role permissions

## 🔗 Related files

### Backend
- `src/main/java/poly/duantn/config/WebSocketConfig.java`
- `src/main/java/poly/duantn/service/PermissionBroadcastService.java`
- `src/main/java/poly/duantn/security/SecurityConfig.java`
- `src/main/java/poly/duantn/controller/RoleController.java` (cần update)
- `pom.xml`

### Frontend
- `frontend/src/services/websocketService.js`
- `frontend/src/stores/auth.js`
- `frontend/src/composables/usePermissions.js`
- `frontend/src/views/employee/EmployeeLayout.vue`
- `frontend/src/components/mobile/BottomNav.vue`
- `frontend/index.html`
- `frontend/vite.config.js`
- `frontend/package.json`
- `frontend/websocket-test.html` (test tool)

## 📝 Notes

- WebSocket connection được tạo khi user login (trong `setUser()`)
- Connection tự động disconnect khi logout (trong `clearUser()`)
- Auto-reconnect với exponential backoff nếu connection bị mất
- Permissions được cache trong `authState.permissions` (reactive)
- Menu components sử dụng `hasPermission()` để check quyền
- ADMIN và OWNER bypass mọi permission check

## 🎯 Next steps

1. ✅ Fix "global is not defined" error
2. ✅ Update WebSocket endpoint path
3. ✅ Add WebSocket to SecurityConfig whitelist
4. ⏳ **Compile backend** (cần Maven hoặc IDE)
5. ⏳ **Test WebSocket connection**
6. ⏳ **Update RoleController** để broadcast khi admin thay đổi quyền
7. ⏳ **Test full flow**: Admin change permissions → User menu updates
8. ⏳ **Implement admin UI** để assign roles khi tạo user mới (UsersView.vue)

---

**Last updated**: $(Get-Date -Format "yyyy-MM-dd HH:mm:ss")
**Status**: Ready for testing (backend cần compile lại)
