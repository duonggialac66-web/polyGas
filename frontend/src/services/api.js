import axios from 'axios'
import { clearUser, isLoggedIn as checkUserLoggedIn, saveSessionHint, setUser } from '../stores/auth.js'

const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1'

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
    'Accept': 'application/json'
  },
  timeout: 10000
})

let authRedirectResolver = null
export function setAuthRedirectResolver(resolver) {
  authRedirectResolver = resolver
}

function isProtectedCurrentLocation() {
  if (typeof authRedirectResolver === 'function') {
    return Boolean(authRedirectResolver())
  }
  const path = window.location.pathname || ''
  if (
    path.startsWith('/login') ||
    path.startsWith('/register') ||
    path.startsWith('/shop/register') ||
    path === '/shop' ||
    path.startsWith('/shop/product') ||
    path === '/shop/cart'
  ) {
    return false
  }
  return true
}

// ===== RESPONSE INTERCEPTOR =====
// Trích xuất ApiResponse chuẩn, giữ fieldErrors để hiển thị dưới ô input
apiClient.interceptors.response.use(
  (response) => {
    // Backend trả về ApiResponse<T> → trả thẳng response.data cho caller
    return response.data
  },
  (error) => {
    const resData = error.response?.data
    const message = resData?.message || error.message || 'Lỗi kết nối máy chủ'
    const customError = new Error(message)
    customError.response = error.response
    customError.status = error.response?.status
    // fieldErrors: map {field: message} từ GlobalExceptionHandler (validation lỗi)
    customError.fieldErrors =
      (resData && typeof resData.data === 'object' && !Array.isArray(resData.data))
        ? resData.data
        : {}

    // Cookie JWT hết hạn hoặc không hợp lệ → 401 → xóa auth state trong bộ nhớ
    if (error.response?.status === 401) {
      clearUser()
      const skipRedirect = Boolean(error.config?.skipAuthRedirect)
      if (!skipRedirect && isProtectedCurrentLocation()) {
        console.warn('[JWT] Phiên đăng nhập hết hạn hoặc không hợp lệ → chuyển về /login')
        window.location.href = '/login'
      }
    }

    // Kiểm tra phiên im lặng (/auth/me) trả 401 là trạng thái bình thường khi chưa đăng nhập → không log lỗi
    const isSilentAuthProbe =
      Boolean(error.config?.skipAuthRedirect) &&
      typeof error.config?.url === 'string' &&
      error.config.url.endsWith('/auth/me')
    if (!(isSilentAuthProbe && error.response?.status === 401)) {
      console.error('[API Error]', error.response?.status, message, customError.fieldErrors)
    }
    return Promise.reject(customError)
  }
)

// ===== HELPER =====
export function saveAuthData(loginResponse) {
  // loginResponse = { username, name, role, ... } (JWT nằm trong Cookie HttpOnly)
  if (!loginResponse) return
  saveSessionHint(loginResponse)
  setUser({
    username: loginResponse.username,
    name: loginResponse.name,
    role: loginResponse.role
  })
}

export function clearAuthStorage() {
  clearUser()
}

export async function logout() {
  try {
    await apiClient.post('/auth/logout', null, { skipAuthRedirect: true })
  } catch (err) {
    console.warn('[Auth] Lỗi khi gọi /auth/logout:', err?.message || err)
  } finally {
    clearUser()
  }
}

export function isLoggedIn() {
  return checkUserLoggedIn()
}

export default apiClient
