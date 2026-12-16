import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

export const INVENTORY_TX_TYPE_META = {
  IMPORT: { label: 'Nhập kho', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200', sign: '+' },
  EXPORT: { label: 'Xuất kho', classes: 'bg-rose-50 text-rose-700 border-rose-200', sign: '-' },
  ADJUST: { label: 'Điều chỉnh', classes: 'bg-amber-50 text-amber-700 border-amber-200', sign: '' },
  RETURN_IN: { label: 'Hàng trả về', classes: 'bg-sky-50 text-sky-700 border-sky-200', sign: '+' },
  RETURN_OUT: { label: 'Hàng trả đi', classes: 'bg-orange-50 text-orange-700 border-orange-200', sign: '-' },
  TRANSFER: { label: 'Chuyển kho', classes: 'bg-violet-50 text-violet-700 border-violet-200', sign: '' },
  STOCKTAKE: { label: 'Kiểm kê', classes: 'bg-slate-100 text-slate-700 border-slate-200', sign: '' }
}

export function inventoryTxMeta(type) {
  return INVENTORY_TX_TYPE_META[type] || {
    label: type || '—',
    classes: 'bg-slate-100 text-slate-600 border-slate-200',
    sign: ''
  }
}

export const INVENTORY_REFERENCE_META = {
  PURCHASE_ORDER: 'Đơn đặt hàng NCC',
  GOODS_RECEIPT: 'Phiếu nhận hàng',
  CUSTOMER_ORDER: 'Đơn hàng khách',
  DELIVERY_REPORT: 'Báo cáo giao hàng',
  STOCKTAKE: 'Kiểm kê',
  MANUAL: 'Thủ công'
}

export function inventoryReferenceLabel(refType, fallback) {
  return fallback || INVENTORY_REFERENCE_META[refType] || refType || '—'
}

/**
 * Phase 1: Nhật ký biến động kho (read-only)
 * Backend: /api/v1/inventory/transactions
 */
export const inventoryLogService = {
  /**
   * GET /api/v1/inventory/transactions?containerType=&from=&to=&type=&page=&size=
   * Trả về PageResponse { content, page, size, totalElements, totalPages, hasNext, hasPrevious }
   */
  async search(params = {}) {
    const query = {}
    if (params.containerType) query.containerType = params.containerType
    if (params.from) query.from = params.from
    if (params.to) query.to = params.to
    if (params.type) query.type = params.type
    query.page = params.page ?? 0
    query.size = params.size ?? 20
    const res = await apiClient.get('/inventory/transactions', { params: query })
    const data = unwrap(res)
    if (data && Array.isArray(data.content)) return data
    return { content: [], page: 0, size: query.size, totalElements: 0, totalPages: 0, hasNext: false, hasPrevious: false }
  },

  /** GET /api/v1/inventory/transactions/{id} */
  async getById(id) {
    const res = await apiClient.get(`/inventory/transactions/${id}`)
    return unwrap(res)
  }
}

export default inventoryLogService
