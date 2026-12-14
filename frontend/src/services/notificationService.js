import { reactive } from 'vue'
import apiClient from './api'
import { isLoggedIn } from '../stores/auth.js'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Trạng thái dùng chung cho chuông thông báo (badge trên header + trang danh sách).
 * Nhờ reactive dùng chung mà badge giảm ngay khi đánh dấu đã đọc, không cần F5.
 */
export const notificationState = reactive({
  unreadCount: 0,
  loadingCount: false
})

/** Nhãn + màu theo loại thông báo */
export const NOTIFICATION_TYPE_META = {
  ORDER: { label: 'Đơn hàng', classes: 'bg-sky-50 text-sky-700 border-sky-200' },
  ORDER_ASSIGNED: { label: 'Phân công đơn', classes: 'bg-indigo-50 text-indigo-700 border-indigo-200' },
  PRICE: { label: 'Giá riêng', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  STOCK: { label: 'Kho', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  DEBT: { label: 'Công nợ', classes: 'bg-rose-50 text-rose-700 border-rose-200' },
  SHIFT: { label: 'Ca giao hàng', classes: 'bg-indigo-50 text-indigo-700 border-indigo-200' },
  ORDER_FAILED: { label: 'Giao thất bại', classes: 'bg-rose-50 text-rose-700 border-rose-200' },
  SYSTEM: { label: 'Hệ thống', classes: 'bg-slate-100 text-slate-700 border-slate-200' }
}

export function notificationTypeMeta(type) {
  return NOTIFICATION_TYPE_META[type] || { label: type || 'Khác', classes: 'bg-slate-100 text-slate-600 border-slate-200' }
}

/**
 * Service thông báo người dùng
 * Backend: /api/v1/notifications
 */
export const notificationService = {
  /**
   * Danh sách thông báo của tài khoản đang đăng nhập
   * GET /api/v1/notifications?unreadOnly=
   */
  async getNotifications({ unreadOnly = false } = {}) {
    const res = await apiClient.get('/notifications', { params: unreadOnly ? { unreadOnly: true } : {} })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/notifications/unread-count */
  async getUnreadCount() {
    const res = await apiClient.get('/notifications/unread-count')
    const data = unwrap(res)
    return Number(data?.unreadCount) || 0
  },

  /** PUT /api/v1/notifications/{id}/read */
  async markAsRead(id) {
    const res = await apiClient.put(`/notifications/${id}/read`)
    return unwrap(res)
  },

  /** PUT /api/v1/notifications/read-all */
  async markAllAsRead() {
    const res = await apiClient.put('/notifications/read-all')
    return unwrap(res)
  }
}

/**
 * Cập nhật lại số thông báo chưa đọc vào state dùng chung.
 * Bỏ qua lỗi mạng để không ảnh hưởng màn hình đang dùng.
 */
export async function refreshUnreadCount() {
  if (!isLoggedIn()) {
    notificationState.unreadCount = 0
    return 0
  }
  notificationState.loadingCount = true
  try {
    notificationState.unreadCount = await notificationService.getUnreadCount()
  } catch (err) {
    console.warn('Không lấy được số thông báo chưa đọc:', err?.message || err)
  } finally {
    notificationState.loadingCount = false
  }
  return notificationState.unreadCount
}

/** Giảm badge ngay lập tức (dùng khi mark read thành công) */
export function decreaseUnreadCount(amount = 1) {
  notificationState.unreadCount = Math.max(0, notificationState.unreadCount - amount)
}

/** Đặt badge về 0 (dùng sau khi mark all read) */
export function resetUnreadCount() {
  notificationState.unreadCount = 0
}

export default notificationService
