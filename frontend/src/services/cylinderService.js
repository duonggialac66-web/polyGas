import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

export const CUSTOMER_CYLINDER_TX_META = {
  GIVE_OUT: { label: 'Giao vỏ cho khách', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  RETURN_IN: { label: 'Thu vỏ về', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  EXCHANGE: { label: 'Đổi vỏ', classes: 'bg-sky-50 text-sky-700 border-sky-200' },
  ADJUST: { label: 'Điều chỉnh công nợ', classes: 'bg-slate-100 text-slate-700 border-slate-200' }
}

export function customerCylinderTxMeta(type) {
  return CUSTOMER_CYLINDER_TX_META[type] || {
    label: type || '—',
    classes: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

export const CYLINDER_CONDITION_META = {
  GOOD: 'Vỏ tốt',
  DAMAGED: 'Vỏ hỏng',
  FOREIGN: 'Vỏ lạ'
}

/**
 * Phase 4: Công nợ vỏ khách hàng & sổ giao dịch vỏ
 * Backend: /api/v1/cylinders
 */
export const cylinderService = {
  /** GET /api/v1/cylinders/debts?customerId= */
  async getDebts(customerId = '') {
    const params = {}
    if (customerId) params.customerId = customerId
    const res = await apiClient.get('/cylinders/debts', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/cylinders/transactions?customerId=&type= */
  async getTransactions(customerId, type = '') {
    const params = { customerId }
    if (type) params.type = type
    const res = await apiClient.get('/cylinders/transactions', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /**
   * POST /api/v1/cylinders/transactions
   * payload: { customerId, orderId, inventoryId, cylinderType, condition, type, quantity, amount, note, idempotencyKey }
   */
  async record(payload) {
    const res = await apiClient.post('/cylinders/transactions', payload)
    return unwrap(res)
  },

  /** POST /api/v1/cylinders/reconcile { customerId, cylinderType, actualQuantity, reason } */
  async reconcile(payload) {
    const res = await apiClient.post('/cylinders/reconcile', payload)
    return unwrap(res)
  }
}

export default cylinderService
