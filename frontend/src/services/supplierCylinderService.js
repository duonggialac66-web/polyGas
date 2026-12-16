import apiClient from './api'

/**
 * Bóc tách ApiResponse envelope { success, message, data } của backend
 */
function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Nhãn & màu badge cho từng loại giao dịch sổ vỏ NCC
 */
export const CYLINDER_TX_META = {
  DEBT_IMPORT: {
    label: 'Nhập hàng - nợ vỏ',
    chip: 'bg-amber-50 text-amber-700 border-amber-200',
    dot: 'bg-amber-500'
  },
  RETURN: {
    label: 'Trả vỏ cho NCC',
    chip: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    dot: 'bg-emerald-500'
  },
  ADJUST: {
    label: 'Điều chỉnh số dư',
    chip: 'bg-slate-100 text-slate-600 border-slate-200',
    dot: 'bg-slate-400'
  }
}

export function cylinderTxMeta(type) {
  return (
    CYLINDER_TX_META[type] || {
      label: type || 'Khác',
      chip: 'bg-slate-100 text-slate-600 border-slate-200',
      dot: 'bg-slate-400'
    }
  )
}

/**
 * Service sổ công nợ vỏ bình với Nhà cung cấp
 * Backend: /api/v1/suppliers/**\/cylinders (ADMIN + EMPLOYEE)
 */
export const supplierCylinderService = {
  /**
   * Bảng đối chiếu công nợ vỏ của tất cả NCC (nợ nhiều xếp trước)
   * GET /api/v1/suppliers/cylinders/summary?keyword=
   */
  async getSummary(keyword = '') {
    const params = {}
    if (keyword && keyword.trim()) params.keyword = keyword.trim()
    const res = await apiClient.get('/suppliers/cylinders/summary', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /**
   * Lịch sử giao dịch vỏ của một NCC, mới nhất trước
   * GET /api/v1/suppliers/{supplierId}/cylinders
   */
  async getHistory(supplierId) {
    const res = await apiClient.get(`/suppliers/${supplierId}/cylinders`)
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /**
   * Số dư công nợ vỏ tách theo từng loại bình của một NCC
   * GET /api/v1/suppliers/{supplierId}/cylinders/balances
   */
  async getBalances(supplierId) {
    const res = await apiClient.get(`/suppliers/${supplierId}/cylinders/balances`)
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /**
   * Ghi nhận giao dịch vỏ thủ công (RETURN hoặc ADJUST)
   * POST /api/v1/suppliers/{supplierId}/cylinders
   */
  async recordTransaction(supplierId, payload) {
    const res = await apiClient.post(`/suppliers/${supplierId}/cylinders`, payload)
    return unwrap(res)
  },

  /**
   * Trả vỏ cho NCC: quantity là số vỏ trả (dương), backend nhận quantityChange âm
   */
  async returnCylinders(supplierId, quantity, notes = '', containerType = null) {
    return this.recordTransaction(supplierId, {
      transactionType: 'RETURN',
      quantityChange: -Math.abs(Number(quantity) || 0),
      containerType: containerType || null,
      notes: notes || null
    })
  },

  /**
   * Điều chỉnh số dư: quantityChange âm = giảm nợ, dương = tăng nợ
   */
  async adjustBalance(supplierId, quantityChange, notes = '', containerType = null) {
    return this.recordTransaction(supplierId, {
      transactionType: 'ADJUST',
      quantityChange: Number(quantityChange) || 0,
      containerType: containerType || null,
      notes: notes || null
    })
  }
}

export default supplierCylinderService
