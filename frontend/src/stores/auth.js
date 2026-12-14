import { reactive } from 'vue'
import apiClient from '../services/api.js'

/**
 * Auth state reactive trong bộ nhớ (thay thế hoàn toàn localStorage cho token/role/username/name).
 */
export const authState = reactive({
  user: null,
  initialized: false
})

// Ghi chú phiên không nhạy cảm (KHÔNG chứa JWT) để biết có nên gọi /auth/me hay không.
// JWT vẫn chỉ nằm trong Cookie HttpOnly; localStorage chỉ lưu mốc hết hạn + định danh hiển thị.
const SESSION_HINT_KEY = 'polygas_session'
const DEFAULT_SESSION_MS = 24 * 60 * 60 * 1000
let initPromise = null

function readSessionHint() {
  try {
    const raw = localStorage.getItem(SESSION_HINT_KEY)
    if (!raw) return null
    const parsed = JSON.parse(raw)
    return parsed && typeof parsed === 'object' ? parsed : null
  } catch {
    return null
  }
}

function resolveExpiresAt(loginResponse) {
  if (loginResponse?.token) {
    try {
      const payloadPart = String(loginResponse.token).split('.')[1]
      if (payloadPart) {
        const base64 = payloadPart.replace(/-/g, '+').replace(/_/g, '/')
        const payload = JSON.parse(atob(base64))
        if (payload?.exp) return Number(payload.exp) * 1000
      }
    } catch {
      // Token không đọc được exp → fallback expiresIn
    }
  }
  const ttl = Number(loginResponse?.expiresIn)
  return Date.now() + (Number.isFinite(ttl) && ttl > 0 ? ttl : DEFAULT_SESSION_MS)
}

export function saveSessionHint(loginResponse) {
  if (!loginResponse) return
  try {
    localStorage.setItem(
      SESSION_HINT_KEY,
      JSON.stringify({
        username: loginResponse.username || '',
        role: loginResponse.role || '',
        expiresAt: resolveExpiresAt(loginResponse)
      })
    )
  } catch {
    // localStorage bị chặn → coi như không có phiên cục bộ
  }
}

export function hasValidSessionHint() {
  const hint = readSessionHint()
  const expiresAt = Number(hint?.expiresAt)
  return Boolean(hint?.username && Number.isFinite(expiresAt) && expiresAt > Date.now())
}

export function clearSessionHint() {
  try {
    localStorage.removeItem(SESSION_HINT_KEY)
  } catch {
    // ignore
  }
}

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
  clearSessionHint()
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

  // Chưa có phiên hợp lệ trong localStorage → không gọi /auth/me (tránh 401 khi chưa đăng nhập)
  if (!hasValidSessionHint()) {
    clearUser()
    return null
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
