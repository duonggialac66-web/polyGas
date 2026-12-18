import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Nghiệp vụ mua vỏ bình rỗng (cộng tồn vỏ rỗng + ghi nhận chi phí/công nợ NCC)
 * Backend: /api/v1/empty-shell-purchases
 */
export const emptyShellPurchaseService = {
  /** GET /api/v1/empty-shell-purchases?fromDate=&toDate=&supplierId= */
  async getAll({ fromDate = '', toDate = '', supplierId = '' } = {}) {
    const params = {}
    if (fromDate) params.fromDate = fromDate
    if (toDate) params.toDate = toDate
    if (supplierId) params.supplierId = supplierId
    const res = await apiClient.get('/empty-shell-purchases', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/empty-shell-purchases/{id} */
  async getById(id) {
    const res = await apiClient.get(`/empty-shell-purchases/${id}`)
    return unwrap(res)
  },

  /** POST /api/v1/empty-shell-purchases */
  async create(payload) {
    const res = await apiClient.post('/empty-shell-purchases', payload)
    return unwrap(res)
  }
}

export default emptyShellPurchaseService
