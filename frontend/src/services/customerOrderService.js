import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Nhãn + tông màu + thứ tự bước của từng trạng thái đơn đặt gas.
 * `step` dùng để vẽ thanh tiến trình trong modal chi tiết.
 */
export const CUSTOMER_ORDER_STATUS_META = {
  QUOTE_REQUESTED: {
    label: 'Chờ cập nhật giá',
    short: 'Chờ cập nhật giá',
    badge: 'bg-amber-50 text-amber-700 border-amber-200',
    dot: 'bg-amber-500',
    step: 0
  },
  QUOTED: {
    label: 'Đã báo giá',
    short: 'Đã báo giá',
    badge: 'bg-violet-50 text-violet-700 border-violet-200',
    dot: 'bg-violet-500',
    step: 1
  },
  CONFIRMED: {
    label: 'Đã xác nhận',
    short: 'Đã xác nhận',
    badge: 'bg-teal-50 text-teal-700 border-teal-200',
    dot: 'bg-teal-500',
    step: 2
  },
  PENDING: {
    label: 'Chờ phân công',
    short: 'Chờ phân công',
    badge: 'bg-sky-50 text-sky-700 border-sky-200',
    dot: 'bg-sky-500',
    step: 2
  },
  ASSIGNED: {
    label: 'Đã phân công shipper',
    short: 'Đã phân công',
    badge: 'bg-indigo-50 text-indigo-700 border-indigo-200',
    dot: 'bg-indigo-500',
    step: 3
  },
  DELIVERING: {
    label: 'Đang giao hàng',
    short: 'Đang giao',
    badge: 'bg-blue-50 text-blue-700 border-blue-200',
    dot: 'bg-blue-500',
    step: 4
  },
  COMPLETED: {
    label: 'Hoàn thành',
    short: 'Hoàn thành',
    badge: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    dot: 'bg-emerald-500',
    step: 5
  },
  FAILED: {
    label: 'Giao thất bại',
    short: 'Giao thất bại',
    badge: 'bg-rose-50 text-rose-700 border-rose-200',
    dot: 'bg-rose-500',
    step: -1
  },
  REJECTED: {
    label: 'Đã từ chối',
    short: 'Đã từ chối',
    badge: 'bg-rose-50 text-rose-700 border-rose-200',
    dot: 'bg-rose-500',
    step: -1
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

/** Các bước hiển thị trên thanh tiến trình */
export const ORDER_PROGRESS_STEPS = [
  { value: 'QUOTE_REQUESTED', label: 'Đặt hàng' },
  { value: 'PENDING', label: 'Cập nhật giá' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'COMPLETED', label: 'Hoàn thành' }
]

/** Trạng thái thanh toán báo cáo giao gas */
export const PAYMENT_STATUS_META = {
  PAID: {
    label: 'Đã thu tiền',
    badge: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    dot: 'bg-emerald-500'
  },
  DEBT: {
    label: 'Ghi nợ',
    badge: 'bg-rose-50 text-rose-700 border-rose-200',
    dot: 'bg-rose-500'
  },
  TRANSFER: {
    label: 'Chuyển khoản',
    badge: 'bg-blue-50 text-blue-700 border-blue-200',
    dot: 'bg-blue-500'
  }
}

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
   * Nhân viên/admin tạo đơn hộ khách (khách liên hệ trực tiếp) — có thể nhập giá ngay.
   * POST /api/v1/customer-orders
   */
  async createOrder(payload) {
    const res = await apiClient.post('/customer-orders', payload)
    return unwrap(res)
  },

  /**
   * Danh sách nhân viên có vai trò giao hàng SHIPPER (dùng cho dropdown phân công).
   * GET /api/v1/customer-orders/assignable-shippers
   */
  async getAssignableShippers() {
    const res = await apiClient.get('/customer-orders/assignable-shippers')
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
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
  },

  /** POST /api/v1/customer-orders/{id}/quote — Admin báo giá */
  async submitQuote(id, payload) {
    const res = await apiClient.post(`/customer-orders/${id}/quote`, payload)
    return unwrap(res)
  },

  /** PUT /api/v1/customer-orders/{id}/accept — Shipper nhận đơn */
  async acceptOrder(id) {
    const res = await apiClient.put(`/customer-orders/${id}/accept`)
    return unwrap(res)
  },

  /** PUT /api/v1/customer-orders/{id}/complete — Shipper hoàn thành đơn */
  async completeOrder(id, payload) {
    const res = await apiClient.put(`/customer-orders/${id}/complete`, payload)
    return unwrap(res)
  },

  /** GET /api/v1/customer-orders/shipper/orders — Lấy đơn của shipper hiện tại */
  async getShipperOrders(params = {}) {
    const res = await apiClient.get('/customer-orders/shipper/orders', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  }
}

export default customerOrderService
