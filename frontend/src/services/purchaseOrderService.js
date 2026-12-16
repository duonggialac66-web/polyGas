import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/** Nhãn + màu trạng thái đơn đặt hàng NCC */
export const PO_STATUS_META = {
  DRAFT: { label: 'Bản nháp', classes: 'bg-slate-100 text-slate-700 border-slate-200' },
  SUBMITTED: { label: 'Chờ duyệt nội bộ', classes: 'bg-indigo-50 text-indigo-700 border-indigo-200' },
  AWAITING_SUPPLIER: { label: 'Chờ NCC xác nhận', classes: 'bg-violet-50 text-violet-700 border-violet-200' },
  CONFIRMED: { label: 'NCC đã xác nhận', classes: 'bg-sky-50 text-sky-700 border-sky-200' },
  PARTIALLY_RECEIVED: { label: 'Nhận một phần', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  RECEIVED: { label: 'Đã nhập kho', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  CLOSED: { label: 'Đã đóng', classes: 'bg-slate-100 text-slate-600 border-slate-200' },
  REJECTED: { label: 'NCC từ chối', classes: 'bg-rose-50 text-rose-700 border-rose-200' },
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
   * Chuyển trạng thái thủ công (legacy): PATCH /api/v1/purchase-orders/{id}/status
   */
  async updateStatus(id, status) {
    const res = await apiClient.patch(`/purchase-orders/${id}/status`, { status })
    return unwrap(res)
  },

  /** Trình duyệt nội bộ (DRAFT → SUBMITTED). POST /purchase-orders/{id}/submit */
  async submit(id) {
    const res = await apiClient.post(`/purchase-orders/${id}/submit`)
    return unwrap(res)
  },

  /** Duyệt nội bộ (SUBMITTED → AWAITING_SUPPLIER). POST /purchase-orders/{id}/approve */
  async approve(id) {
    const res = await apiClient.post(`/purchase-orders/${id}/approve`)
    return unwrap(res)
  },

  /** Ghi nhận phản hồi từ NCC (CONFIRM / REJECT / QUOTE). POST /purchase-orders/{id}/supplier-response */
  async recordSupplierResponse(id, payload) {
    const res = await apiClient.post(`/purchase-orders/${id}/supplier-response`, payload)
    return unwrap(res)
  },

  /** Lấy lịch sử giá NCC. GET /purchase-orders/supplier-price-history */
  async getSupplierPriceHistory(supplierId, inventoryId = '') {
    const params = { supplierId }
    if (inventoryId) params.inventoryId = inventoryId
    const res = await apiClient.get('/purchase-orders/supplier-price-history', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** Phase 2: Hủy đơn kèm lý do. POST /purchase-orders/{id}/cancel { reason } */
  async cancel(id, reason = '') {
    const res = await apiClient.post(`/purchase-orders/${id}/cancel`, { reason })
    return unwrap(res)
  },

  /** DELETE /api/v1/purchase-orders/{id} (chỉ DRAFT / CANCELLED) */
  async deletePurchaseOrder(id) {
    const res = await apiClient.delete(`/purchase-orders/${id}`)
    return unwrap(res)
  }
}

export default purchaseOrderService
