import { reactive } from 'vue'
import apiClient from '../services/api.js'

/**
 * Auth state reactive trong bộ nhớ (thay thế hoàn toàn localStorage cho token/role/username/name).
 */
export const authState = reactive({
  user: null,
  initialized: false
})

let initPromise = null

export function setUser(userData) {
  if (!userData || !userData.username) {
    authState.user = null
  } else {
    authState.user = {
      username: userData.username || '',
      name: userData.name || userData.username || '',
      role: userData.role || ''
    }
  }
  authState.initialized = true
  return authState.user
}

export function clearUser() {
  authState.user = null
  authState.initialized = true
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

export function getUsername() {
  return authState.user?.username || ''
}

export function getName() {
  return authState.user?.name || ''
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
    .then((res) => {
      const data = res?.data !== undefined ? res.data : res
      if (data && data.username) {
        return setUser(data)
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
