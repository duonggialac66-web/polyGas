import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

export const APPROVAL_STATUS_META = {
  PENDING: { label: 'Chờ duyệt', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  APPROVED: { label: 'Đã duyệt', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  REJECTED: { label: 'Đã từ chối', classes: 'bg-rose-50 text-rose-700 border-rose-200' },
  CANCELLED: { label: 'Đã hủy', classes: 'bg-slate-100 text-slate-600 border-slate-200' }
}

export const APPROVAL_TYPE_LABELS = {
  PURCHASE_ORDER: 'Đơn đặt hàng NCC vượt ngưỡng',
  INVENTORY_ADJUSTMENT: 'Điều chỉnh tồn kho số lượng lớn',
  PRICE_EXCEPTION: 'Báo giá ngoại lệ',
  COD_RECONCILIATION_DISCREPANCY: 'Đối soát COD lệch lớn',
  SUPPLIER_PAYMENT: 'Thanh toán hóa đơn NCC giá trị cao'
}

export function approvalStatusMeta(status) {
  return APPROVAL_STATUS_META[status] || {
    label: status || '—',
    classes: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

/**
 * Phase 6B: Yêu cầu phê duyệt vượt ngưỡng
 * Backend: /api/v1/approvals
 */
export const approvalService = {
  /** GET /api/v1/approvals?status=&type= */
  async search(params = {}) {
    const query = {}
    if (params.status) query.status = params.status
    if (params.type) query.type = params.type
    const res = await apiClient.get('/approvals', { params: query })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** POST /api/v1/approvals/{id}/approve { comment } */
  async approve(id, comment) {
    const res = await apiClient.post(`/approvals/${id}/approve`, { comment })
    return unwrap(res)
  },

  /** POST /api/v1/approvals/{id}/reject { comment } */
  async reject(id, comment) {
    const res = await apiClient.post(`/approvals/${id}/reject`, { comment })
    return unwrap(res)
  }
}

export default approvalService
