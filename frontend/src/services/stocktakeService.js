import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/** Nhãn + màu trạng thái phiếu kiểm kê */
export const STOCKTAKE_STATUS_META = {
  DRAFT: { label: 'Bản nháp', classes: 'bg-slate-100 text-slate-700 border-slate-200' },
  IN_PROGRESS: { label: 'Đang kiểm kê', classes: 'bg-amber-50 text-amber-700 border-amber-200' },
  COMPLETED: { label: 'Hoàn thành', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  CANCELLED: { label: 'Đã hủy', classes: 'bg-rose-50 text-rose-700 border-rose-200' }
}

export function stocktakeStatusMeta(status) {
  return STOCKTAKE_STATUS_META[status] || { label: status || '—', classes: 'bg-slate-100 text-slate-600 border-slate-200' }
}

/**
 * Service quản lý phiếu kiểm kê kho định kỳ
 * Backend: /api/v1/stocktakes (ADMIN + EMPLOYEE)
 */
export const stocktakeService = {
  /**
   * Danh sách phiếu kiểm kê (lọc trạng thái, khoảng ngày, từ khoá)
   * GET /api/v1/stocktakes
   */
  async getStocktakes({ status = '', fromDate = '', toDate = '', keyword = '' } = {}) {
    const params = {}
    if (status) params.status = status
    if (fromDate) params.fromDate = fromDate
    if (toDate) params.toDate = toDate
    if (keyword && keyword.trim()) params.keyword = keyword.trim()
    const res = await apiClient.get('/stocktakes', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/stocktakes/{id} */
  async getStocktakeById(id) {
    const res = await apiClient.get(`/stocktakes/${id}`)
    return unwrap(res)
  },

  /** POST /api/v1/stocktakes */
  async createStocktake(payload) {
    const res = await apiClient.post('/stocktakes', payload)
    return unwrap(res)
  },

  /** PUT /api/v1/stocktakes/{id} (chỉ khi phiếu chưa hoàn thành/hủy) */
  async updateStocktake(id, payload) {
    const res = await apiClient.put(`/stocktakes/${id}`, payload)
    return unwrap(res)
  },

  /**
   * Chốt phiếu kiểm kê: cân bằng tồn kho theo số đếm thực tế
   * PATCH /api/v1/stocktakes/{id}/complete
   */
  async completeStocktake(id, reason = '') {
    const res = await apiClient.patch(`/stocktakes/${id}/complete`, { reason })
    return unwrap(res)
  },

  /** PATCH /api/v1/stocktakes/{id}/cancel (bắt buộc lý do) */
  async cancelStocktake(id, reason) {
    const res = await apiClient.patch(`/stocktakes/${id}/cancel`, { reason })
    return unwrap(res)
  },

  /** DELETE /api/v1/stocktakes/{id} (không xoá được phiếu đã hoàn thành) */
  async deleteStocktake(id, reason = '') {
    const res = await apiClient.delete(`/stocktakes/${id}`, {
      params: reason ? { reason } : {}
    })
    return unwrap(res)
  }
}

export default stocktakeService
