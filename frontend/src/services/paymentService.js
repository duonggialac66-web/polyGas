import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

export const PAYMENT_METHOD_META = {
  CASH: { label: 'Tiền mặt', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  TRANSFER: { label: 'Chuyển khoản', classes: 'bg-sky-50 text-sky-700 border-sky-200' },
  CARD: { label: 'Thẻ', classes: 'bg-violet-50 text-violet-700 border-violet-200' }
}

export const PAYMENT_COLLECTION_META = {
  COLLECTED_BY_SHIPPER: { label: 'Shipper đã thu', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  SUBMITTED: { label: 'Đã nộp quỹ', classes: 'bg-sky-50 text-sky-700 border-sky-200' },
  RECONCILED: { label: 'Đã đối soát', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  DISCREPANCY: { label: 'Có chênh lệch', classes: 'bg-rose-50 text-rose-700 border-rose-200' }
}

export function paymentCollectionMeta(status) {
  return PAYMENT_COLLECTION_META[status] || {
    label: status || '—',
    classes: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

/**
 * Phase 3: Ghi nhận thu tiền COD của shipper
 * Backend: /api/v1/payments
 */
export const paymentService = {
  /**
   * POST /api/v1/payments
   * payload: { orderId, amount, method, referenceNumber, note, idempotencyKey }
   */
  async record(payload) {
    const res = await apiClient.post('/payments', payload)
    return unwrap(res)
  },

  /** POST /api/v1/payments/{id}/submit?submittedAmount= */
  async submitToFund(id, submittedAmount) {
    const params = {}
    if (submittedAmount !== undefined && submittedAmount !== null && submittedAmount !== '') {
      params.submittedAmount = submittedAmount
    }
    const res = await apiClient.post(`/payments/${id}/submit`, null, { params })
    return unwrap(res)
  },

  /** GET /api/v1/payments?orderId= */
  async getByOrder(orderId) {
    const res = await apiClient.get('/payments', { params: { orderId } })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/payments/unreconciled?shipperId= */
  async getUnreconciled(shipperId) {
    const res = await apiClient.get('/payments/unreconciled', { params: { shipperId } })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  }
}

export default paymentService
