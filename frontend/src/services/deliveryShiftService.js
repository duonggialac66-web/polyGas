import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/** Nhãn + màu trạng thái ca giao hàng */
export const DELIVERY_SHIFT_STATUS_META = {
  WAITING_CONFIRM: {
    label: 'Chờ shipper xác nhận',
    short: 'Chờ xác nhận',
    badge: 'bg-amber-50 text-amber-700 border-amber-200',
    dot: 'bg-amber-500'
  },
  IN_PROGRESS: {
    label: 'Đang giao hàng',
    short: 'Đang giao',
    badge: 'bg-blue-50 text-blue-700 border-blue-200',
    dot: 'bg-blue-500'
  },
  SUBMITTED: {
    label: 'Chờ admin duyệt báo cáo',
    short: 'Chờ duyệt',
    badge: 'bg-violet-50 text-violet-700 border-violet-200',
    dot: 'bg-violet-500'
  },
  ADJUSTMENT_REQUESTED: {
    label: 'Yêu cầu điều chỉnh',
    short: 'Cần điều chỉnh',
    badge: 'bg-rose-50 text-rose-700 border-rose-200',
    dot: 'bg-rose-500'
  },
  APPROVED: {
    label: 'Đã duyệt báo cáo',
    short: 'Đã duyệt',
    badge: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    dot: 'bg-emerald-500'
  }
}

export function shiftStatusMeta(status, fallbackLabel) {
  return DELIVERY_SHIFT_STATUS_META[status] || {
    label: fallbackLabel || status || '—',
    short: fallbackLabel || status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200',
    dot: 'bg-slate-400'
  }
}

/**
 * Service ca giao hàng / bàn giao shipper
 * Admin: /api/v1/admin/shippers, /api/v1/admin/delivery-shifts
 * Shipper: /api/v1/shipper/delivery-shifts
 */
export const deliveryShiftService = {
  // ===== ADMIN =====
  /** GET /api/v1/admin/shippers — danh sách shipper kèm thống kê */
  async getShipperSummaries() {
    const res = await apiClient.get('/admin/shippers')
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/admin/delivery-shifts?status=&shipperId=&fromDate=&toDate= */
  async getShifts(params = {}) {
    const res = await apiClient.get('/admin/delivery-shifts', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/admin/delivery-shifts/{id} */
  async getShiftById(id) {
    const res = await apiClient.get(`/admin/delivery-shifts/${id}`)
    return unwrap(res)
  },

  /** POST /api/v1/admin/delivery-shifts — lập phiếu bàn giao & phân công shipper */
  async createShift(payload) {
    const res = await apiClient.post('/admin/delivery-shifts', payload)
    return unwrap(res)
  },

  /** POST /api/v1/admin/delivery-shifts/{id}/approve — duyệt báo cáo */
  async approveShift(id) {
    const res = await apiClient.post(`/admin/delivery-shifts/${id}/approve`)
    return unwrap(res)
  },

  /** POST /api/v1/admin/delivery-shifts/{id}/request-adjustment */
  async requestAdjustment(id, reason) {
    const res = await apiClient.post(`/admin/delivery-shifts/${id}/request-adjustment`, { reason })
    return unwrap(res)
  },

  // ===== SHIPPER =====
  /** GET /api/v1/shipper/delivery-shifts — ca giao hàng của tôi */
  async getMyShifts() {
    const res = await apiClient.get('/shipper/delivery-shifts')
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/shipper/delivery-shifts/{id} */
  async getMyShiftById(id) {
    const res = await apiClient.get(`/shipper/delivery-shifts/${id}`)
    return unwrap(res)
  },

  /** POST /api/v1/shipper/delivery-shifts/{id}/confirm — xác nhận nhận ca */
  async confirmShift(id) {
    const res = await apiClient.post(`/shipper/delivery-shifts/${id}/confirm`)
    return unwrap(res)
  },

  /** POST /api/v1/shipper/delivery-shifts/{id}/submit-report */
  async submitReport(id, note) {
    const res = await apiClient.post(`/shipper/delivery-shifts/${id}/submit-report`, { note: note || null })
    return unwrap(res)
  },

  /** PUT /api/v1/shipper/delivery-shifts/{shiftId}/orders/{orderId}/adjust */
  async adjustOrderDelivery(shiftId, orderId, payload) {
    const res = await apiClient.put(`/shipper/delivery-shifts/${shiftId}/orders/${orderId}/adjust`, payload)
    return unwrap(res)
  }
}

export default deliveryShiftService
