import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/** Nhãn + màu trạng thái đơn đặt hàng NCC */
export const PO_STATUS_META = {
  DRAFT: { label: 'Bản nháp', classes: 'bg-slate-100 text-slate-700 border-slate-200' },
  CONFIRMED: { label: 'Đã xác nhận', classes: 'bg-sky-50 text-sky-700 border-sky-200' },
  RECEIVED: { label: 'Đã nhập kho', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  CANCELLED: { label: 'Đã hủy', classes: 'bg-rose-50 text-rose-700 border-rose-200' }
}

export function poStatusMeta(status) {
  return PO_STATUS_META[status] || { label: status || '—', classes: 'bg-slate-100 text-slate-600 border-slate-200' }
}

/**
 * Service quản lý đơn đặt hàng nhà cung cấp
 * Backend: /api/v1/purchase-orders (ADMIN + EMPLOYEE)
 */
export const purchaseOrderService = {
  /**
   * Danh sách đơn đặt hàng (lọc theo trạng thái, NCC, khoảng ngày, từ khoá)
   * GET /api/v1/purchase-orders
   */
  async getPurchaseOrders({ status = '', supplierId = '', fromDate = '', toDate = '', keyword = '' } = {}) {
    const params = {}
    if (status) params.status = status
    if (supplierId) params.supplierId = supplierId
    if (fromDate) params.fromDate = fromDate
    if (toDate) params.toDate = toDate
    if (keyword && keyword.trim()) params.keyword = keyword.trim()
    const res = await apiClient.get('/purchase-orders', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/purchase-orders/{id} */
  async getPurchaseOrderById(id) {
    const res = await apiClient.get(`/purchase-orders/${id}`)
    return unwrap(res)
  },

  /** POST /api/v1/purchase-orders */
  async createPurchaseOrder(payload) {
    const res = await apiClient.post('/purchase-orders', payload)
    return unwrap(res)
  },

  /** PUT /api/v1/purchase-orders/{id} */
  async updatePurchaseOrder(id, payload) {
    const res = await apiClient.put(`/purchase-orders/${id}`, payload)
    return unwrap(res)
  },

  /**
   * Chuyển trạng thái đơn: DRAFT → CONFIRMED → RECEIVED, hoặc CANCELLED
   * PATCH /api/v1/purchase-orders/{id}/status
   */
  async updateStatus(id, status) {
    const res = await apiClient.patch(`/purchase-orders/${id}/status`, { status })
    return unwrap(res)
  },

  /** DELETE /api/v1/purchase-orders/{id} (chỉ DRAFT / CANCELLED) */
  async deletePurchaseOrder(id) {
    const res = await apiClient.delete(`/purchase-orders/${id}`)
    return unwrap(res)
  }
}

export default purchaseOrderService
