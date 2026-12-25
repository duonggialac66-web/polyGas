import { reactive } from 'vue'
import apiClient from '../services/api.js'
import { setUserPermissions, resetPermissions } from '../composables/usePermissions.js'
import { connectWebSocket, disconnectWebSocket } from '../services/websocketService.js'

/**
 * Auth state reactive trong bộ nhớ (thay thế hoàn toàn localStorage cho token/role/username/name).
 */
export const authState = reactive({
  user: null,
  permissions: [],
  initialized: false
})

let initPromise = null

export function setUser(userData) {
  if (!userData || !userData.username) {
    authState.user = null
    authState.permissions = []
    setUserPermissions([])
    disconnectWebSocket()
  } else {
    authState.user = {
      id: userData.id || userData.userId,
      username: userData.username || '',
      name: userData.name || userData.username || '',
      role: userData.role || '',
      roleNames: Array.isArray(userData.roleNames) ? userData.roleNames : [],
      roleDisplayNames: Array.isArray(userData.roleDisplayNames) ? userData.roleDisplayNames : []
    }
    // Set permissions if provided
    if (userData.permissions && Array.isArray(userData.permissions)) {
      authState.permissions = userData.permissions
      setUserPermissions(userData.permissions)
    }
    
    // Connect WebSocket for real-time permission updates
    if (authState.user.id) {
      connectWebSocket(authState.user.id)
    }
  }
  authState.initialized = true
  return authState.user
}

export function clearUser() {
  disconnectWebSocket()
  authState.user = null
  authState.permissions = []
  authState.initialized = true
  // Đăng xuất → xoá quyền và đánh dấu "chưa nạp" để lần đăng nhập sau nạp lại
  resetPermissions()
}

export function updateUserName(name) {
  if (authState.user) {
    authState.user = {
      ...authState.user,
      name: name || authState.user.username || ''
    }
  }
}

export function isLoggedIn() {
  return Boolean(authState.user && authState.user.username)
}

export function getRole() {
  return authState.user?.role || ''
}

export function getRoleNames() {
  return authState.user?.roleNames || []
}

export function getRoleDisplayNames() {
  return authState.user?.roleDisplayNames || []
}

export function getUsername() {
  return authState.user?.username || ''
}

export function getName() {
  return authState.user?.name || ''
}

export function getUserId() {
  return authState.user?.id || ''
}

export function getPermissions() {
  return authState.permissions || []
}

/**
 * Load user permissions from backend
 */
export async function loadUserPermissions() {
  if (!isLoggedIn()) return []
  
  try {
    const res = await apiClient.get('/auth/me/permissions', { skipAuthRedirect: true })
    const permissions = res?.data || []
    authState.permissions = permissions
    setUserPermissions(permissions)
    console.log('✅ Loaded permissions:', permissions.length, 'permissions')
    return permissions
  } catch (error) {
    console.warn('Failed to load user permissions:', error)
    // Nạp lỗi → coi như không có quyền (đánh dấu đã nạp để UI không kẹt trạng thái chờ)
    setUserPermissions([])
    return []
  }
}

/**
 * Gọi GET /api/v1/auth/me đúng 1 lần khi khởi động để khôi phục phiên từ Cookie HttpOnly.
 * Nếu trả về 401 hoặc lỗi xác thực → coi là chưa đăng nhập (không redirect).
 */
export async function initAuth() {
  if (authState.initialized) {
    return authState.user
  }
  if (initPromise) {
    return initPromise
  }

  initPromise = apiClient
    .get('/auth/me', { skipAuthRedirect: true })
    .then(async (res) => {
      const data = res?.data !== undefined ? res.data : res
      if (data && data.username) {
        const user = setUser(data)
        // Load permissions after setting user
        await loadUserPermissions()
        return user
      }
      clearUser()
      return null
    })
    .catch(() => {
      clearUser()
      return null
    })
    .finally(() => {
      authState.initialized = true
      initPromise = null
    })

  return initPromise
}
