import apiClient from './api'

/**
 * Nhãn & màu cho vai trò / trạng thái tài khoản hiển thị trên trang hồ sơ
 */
export const ROLE_META = {
  ADMIN: { label: 'Quản trị viên', badge: 'bg-slate-900 text-white border-slate-900' },
  EMPLOYEE: { label: 'Nhân viên', badge: 'bg-sky-50 text-sky-700 border-sky-200' },
  CUSTOMER: { label: 'Khách hàng', badge: 'bg-amber-50 text-amber-700 border-amber-200' }
}

export function roleMeta(role) {
  const key = (role || '').replace('ROLE_', '')
  return ROLE_META[key] || { label: key || 'Không rõ', badge: 'bg-slate-100 text-slate-700 border-slate-200' }
}

export function statusMeta(status) {
  return status === 'INACTIVE'
    ? { label: 'Đã vô hiệu hoá', badge: 'bg-rose-50 text-rose-700 border-rose-200', dot: 'bg-rose-500' }
    : { label: 'Đang hoạt động', badge: 'bg-emerald-50 text-emerald-700 border-emerald-200', dot: 'bg-emerald-500' }
}

/**
 * Kiểm tra độ mạnh mật khẩu mới (đồng bộ với validate phía backend: tối thiểu 6 ký tự)
 */
export function passwordChecks(password) {
  const value = password || ''
  return [
    { label: 'Tối thiểu 6 ký tự', ok: value.length >= 6 },
    { label: 'Có chữ và số', ok: /[A-Za-z]/.test(value) && /\d/.test(value) },
    { label: 'Có ký tự đặc biệt', ok: /[^A-Za-z0-9]/.test(value) }
  ]
}

export const profileService = {
  /**
   * Lấy hồ sơ của chính người đang đăng nhập
   * GET /api/v1/auth/me (JWT đã được xác thực ở JwtAuthenticationFilter)
   */
  async getProfile() {
    const res = await apiClient.get('/auth/me')
    return res?.data !== undefined ? res.data : res
  },

  /**
   * Cập nhật họ tên / số điện thoại / ảnh đại diện của chính mình
   * PUT /api/v1/auth/me
   */
  async updateProfile(payload) {
    const res = await apiClient.put('/auth/me', payload)
    return res?.data !== undefined ? res.data : res
  },

  /**
   * Đổi mật khẩu — sau khi thành công mọi JWT cũ bị backend từ chối
   * POST /api/v1/auth/change-password
   */
  async changePassword(payload) {
    const res = await apiClient.post('/auth/change-password', payload)
    return res
  }
}

export default profileService
