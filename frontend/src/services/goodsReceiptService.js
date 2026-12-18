import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

export const GRN_STATUS_META = {
  DRAFT: { label: 'Bản nháp', classes: 'bg-slate-100 text-slate-700 border-slate-200' },
  COUNTING: { label: 'Đang kiểm đếm', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  INSPECTED: { label: 'Đã kiểm tra', classes: 'bg-sky-50 text-sky-700 border-sky-200' },
  CONFIRMED: { label: 'Đã xác nhận', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  CANCELLED: { label: 'Đã hủy', classes: 'bg-rose-50 text-rose-700 border-rose-200' }
}

export function grnStatusMeta(status) {
  return GRN_STATUS_META[status] || {
    label: status || '—',
    classes: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

/**
 * Phase 2: Phiếu nhận hàng (Goods Receipt Note - GRN)
 * Backend: /api/v1/goods-receipts
 */
export const goodsReceiptService = {
  /** GET /api/v1/goods-receipts?status=&supplierId=&purchaseOrderId=&fromDate=&toDate= */
  async getAll(params = {}) {
    const query = {}
    if (params.status) query.status = params.status
    if (params.supplierId) query.supplierId = params.supplierId
    if (params.purchaseOrderId) query.purchaseOrderId = params.purchaseOrderId
    if (params.fromDate) query.fromDate = params.fromDate
    if (params.toDate) query.toDate = params.toDate
    const res = await apiClient.get('/goods-receipts', { params: query })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/goods-receipts/{id} */
  async getById(id) {
    const res = await apiClient.get(`/goods-receipts/${id}`)
    return unwrap(res)
  },

  /** POST /api/v1/goods-receipts — Tạo GRN từ PO (tuỳ chọn deliveryId theo đợt giao) */
  async create(purchaseOrderId, deliveryId = null) {
    const payload = { purchaseOrderId }
    if (deliveryId) payload.deliveryId = deliveryId
    const res = await apiClient.post('/goods-receipts', payload)
    return unwrap(res)
  },

  /**
   * PUT /api/v1/goods-receipts/{id}/count — Kiểm đếm thực nhận
   * @param {Array<{inventoryId: string, actualQuantity: number}>} items
   */
  async count(id, items) {
    const res = await apiClient.put(`/goods-receipts/${id}/count`, { items })
    return unwrap(res)
  },

  /**
   * PUT /api/v1/goods-receipts/{id}/inspect — Kiểm tra chất lượng
   * @param {Array<{itemId: string, good: number, damaged: number, wrongType: number, returned: number, emptyExchanged: number,
   *   emptyDisposition?: 'DEBT'|'BUY', emptyUnitPrice?: number, shortageReason?: string}>} items
   */
  async inspect(id, items) {
    const res = await apiClient.put(`/goods-receipts/${id}/inspect`, { items })
    return unwrap(res)
  },

  /** POST /api/v1/goods-receipts/{id}/confirm — Xác nhận nhập kho */
  async confirm(id) {
    const res = await apiClient.post(`/goods-receipts/${id}/confirm`)
    return unwrap(res)
  },

  /** POST /api/v1/goods-receipts/{id}/cancel — Hủy GRN { reason } */
  async cancel(id, reason = '') {
    const res = await apiClient.post(`/goods-receipts/${id}/cancel`, { reason })
    return unwrap(res)
  }
}

export default goodsReceiptService
