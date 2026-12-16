import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

export const SETTLEMENT_STATUS_META = {
  OPEN: { label: 'Đang mở', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  PENDING_CONFIRM: { label: 'Chờ xác nhận', classes: 'bg-sky-50 text-sky-700 border-sky-200' },
  CONFIRMED: { label: 'Đã xác nhận', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  REJECTED: { label: 'Đã từ chối', classes: 'bg-rose-50 text-rose-700 border-rose-200' }
}

export function settlementStatusMeta(status) {
  return SETTLEMENT_STATUS_META[status] || {
    label: status || '—',
    classes: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

/**
 * Phase 3: Phiếu đối soát ca thu tiền COD
 * Backend: /api/v1/cash-settlements
 */
export const cashSettlementService = {
  /** POST /api/v1/cash-settlements — Mở phiếu đối soát { shipperId, settlementDate, note } */
  async create(payload) {
    const res = await apiClient.post('/cash-settlements', payload)
    return unwrap(res)
  },

  /** POST /api/v1/cash-settlements/{id}/reconcile { actualAmount, reason } */
  async reconcile(id, payload) {
    const res = await apiClient.post(`/cash-settlements/${id}/reconcile`, payload)
    return unwrap(res)
  },

  /** POST /api/v1/cash-settlements/{id}/confirm */
  async confirm(id) {
    const res = await apiClient.post(`/cash-settlements/${id}/confirm`)
    return unwrap(res)
  },

  /** POST /api/v1/cash-settlements/{id}/reject { reason } */
  async reject(id, reason = '') {
    const res = await apiClient.post(`/cash-settlements/${id}/reject`, { reason })
    return unwrap(res)
  },

  /** GET /api/v1/cash-settlements?status=&from=&to= */
  async search(params = {}) {
    const query = {}
    if (params.status) query.status = params.status
    if (params.from) query.from = params.from
    if (params.to) query.to = params.to
    const res = await apiClient.get('/cash-settlements', { params: query })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/cash-settlements/{id} */
  async getById(id) {
    const res = await apiClient.get(`/cash-settlements/${id}`)
    return unwrap(res)
  }
}

export default cashSettlementService
