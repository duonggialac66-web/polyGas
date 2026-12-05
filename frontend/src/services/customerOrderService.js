import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Nhãn + tông màu + thứ tự bước của từng trạng thái đơn đặt gas.
 * `step` dùng để vẽ thanh tiến trình trong modal chi tiết.
 */
export const CUSTOMER_ORDER_STATUS_META = {
  PENDING: {
    label: 'Chờ xác nhận',
    short: 'Chờ xác nhận',
    badge: 'bg-amber-50 text-amber-700 border-amber-200',
    dot: 'bg-amber-500',
    step: 0
  },
  CONFIRMED: {
    label: 'Đã xác nhận',
    short: 'Đã xác nhận',
    badge: 'bg-sky-50 text-sky-700 border-sky-200',
    dot: 'bg-sky-500',
    step: 1
  },
  ASSIGNED: {
    label: 'Đã phân công shipper',
    short: 'Đã phân công',
    badge: 'bg-indigo-50 text-indigo-700 border-indigo-200',
    dot: 'bg-indigo-500',
    step: 2
  },
  DELIVERING: {
    label: 'Đang giao hàng',
    short: 'Đang giao',
    badge: 'bg-blue-50 text-blue-700 border-blue-200',
    dot: 'bg-blue-500',
    step: 3
  },
  COMPLETED: {
    label: 'Hoàn thành',
    short: 'Hoàn thành',
    badge: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    dot: 'bg-emerald-500',
    step: 4
  },
  CANCELLED: {
    label: 'Đã hủy',
    short: 'Đã hủy',
    badge: 'bg-rose-50 text-rose-700 border-rose-200',
    dot: 'bg-rose-500',
    step: -1
  }
}

export function orderStatusMeta(status) {
  return CUSTOMER_ORDER_STATUS_META[status] || {
    label: status || '—',
    short: status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200',
    dot: 'bg-slate-400',
    step: -1
  }
}

/** Các bước hiển thị trên thanh tiến trình (bỏ ASSIGNED để gọn) */
export const ORDER_PROGRESS_STEPS = [
  { value: 'PENDING', label: 'Đã đặt' },
  { value: 'CONFIRMED', label: 'Xác nhận' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'COMPLETED', label: 'Hoàn thành' }
]

/**
 * Service đơn đặt gas cho màn hình điều phối nội bộ (ADMIN/EMPLOYEE)
 * Backend: /api/v1/customer-orders
 */
export const customerOrderService = {
  /**
   * Danh sách đơn (staff thấy toàn bộ)
   * GET /api/v1/customer-orders?status=&customerId=&employeeId=
   */
  async getOrders(params = {}) {
    const res = await apiClient.get('/customer-orders', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/customer-orders/{id} */
  async getOrderById(id) {
    const res = await apiClient.get(`/customer-orders/${id}`)
    return unwrap(res)
  },

  /**
   * Đổi trạng thái / phân công shipper / huỷ đơn
   * PATCH /api/v1/customer-orders/{id}/status
   */
  async updateStatus(id, { status, assignedEmployeeId = null, cancelReason = null } = {}) {
    const payload = { status }
    if (assignedEmployeeId) payload.assignedEmployeeId = assignedEmployeeId
    if (cancelReason) payload.cancelReason = cancelReason
    const res = await apiClient.patch(`/customer-orders/${id}/status`, payload)
    return unwrap(res)
  },

  /** DELETE /api/v1/customer-orders/{id} — chỉ đơn PENDING/CANCELLED */
  async deleteOrder(id) {
    const res = await apiClient.delete(`/customer-orders/${id}`)
    return res
  }
}

export default customerOrderService
