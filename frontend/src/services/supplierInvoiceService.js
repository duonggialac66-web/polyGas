import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

export const SUPPLIER_INVOICE_STATUS_META = {
  DRAFT: { label: 'Bản nháp', classes: 'bg-slate-100 text-slate-700 border-slate-200' },
  RECORDED: { label: 'Đã ghi nhận', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  PAID: { label: 'Đã thanh toán', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  CANCELLED: { label: 'Đã hủy', classes: 'bg-rose-50 text-rose-700 border-rose-200' }
}

export function supplierInvoiceStatusMeta(status) {
  return SUPPLIER_INVOICE_STATUS_META[status] || {
    label: status || '—',
    classes: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

/**
 * Phase 5: Hóa đơn nhà cung cấp + VAT + công nợ phải trả
 * Backend: /api/v1/supplier-invoices
 */
export const supplierInvoiceService = {
  /** POST /api/v1/supplier-invoices */
  async create(payload) {
    const res = await apiClient.post('/supplier-invoices', payload)
    return unwrap(res)
  },

  /**
   * GET /api/v1/supplier-invoices?status=&supplierId=&goodsReceiptId=&fromDate=&toDate=
   */
  async getAll(params = {}) {
    const query = {}
    if (params.status) query.status = params.status
    if (params.supplierId) query.supplierId = params.supplierId
    if (params.goodsReceiptId) query.goodsReceiptId = params.goodsReceiptId
    if (params.fromDate) query.fromDate = params.fromDate
    if (params.toDate) query.toDate = params.toDate
    const res = await apiClient.get('/supplier-invoices', { params: query })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/supplier-invoices/payables?supplierId= */
  async getPayables(supplierId = '') {
    const params = {}
    if (supplierId) params.supplierId = supplierId
    const res = await apiClient.get('/supplier-invoices/payables', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/supplier-invoices/payables/total?supplierId= */
  async getPayableTotal(supplierId = '') {
    const params = {}
    if (supplierId) params.supplierId = supplierId
    const res = await apiClient.get('/supplier-invoices/payables/total', { params })
    return Number(unwrap(res)) || 0
  },

  /** GET /api/v1/supplier-invoices/{id} */
  async getById(id) {
    const res = await apiClient.get(`/supplier-invoices/${id}`)
    return unwrap(res)
  },

  /** GET /api/v1/supplier-invoices/{id}/reconcile */
  async reconcile(id) {
    const res = await apiClient.get(`/supplier-invoices/${id}/reconcile`)
    return unwrap(res)
  },

  /** POST /api/v1/supplier-invoices/{id}/record */
  async record(id) {
    const res = await apiClient.post(`/supplier-invoices/${id}/record`)
    return unwrap(res)
  },

  /** POST /api/v1/supplier-invoices/{id}/pay */
  async pay(id) {
    const res = await apiClient.post(`/supplier-invoices/${id}/pay`)
    return unwrap(res)
  },

  /** POST /api/v1/supplier-invoices/{id}/cancel { reason } */
  async cancel(id, reason = '') {
    const res = await apiClient.post(`/supplier-invoices/${id}/cancel`, { reason })
    return unwrap(res)
  }
}

export default supplierInvoiceService
