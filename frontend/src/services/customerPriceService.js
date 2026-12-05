import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Service quản lý bảng giá riêng theo khách hàng
 * Backend: /api/v1/customer-prices
 */
export const customerPriceService = {
  /**
   * Danh sách giá riêng (lọc theo khách hàng và/hoặc loại bình)
   * GET /api/v1/customer-prices
   */
  async getCustomerPrices({ customerId = '', inventoryId = '' } = {}) {
    const params = {}
    if (customerId) params.customerId = customerId
    if (inventoryId) params.inventoryId = inventoryId
    const res = await apiClient.get('/customer-prices', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/customer-prices/{id} */
  async getCustomerPriceById(id) {
    const res = await apiClient.get(`/customer-prices/${id}`)
    return unwrap(res)
  },

  /**
   * Tra cứu giá áp dụng thực tế (giá riêng nếu có, ngược lại giá chuẩn)
   * GET /api/v1/customer-prices/resolve?customerId=&inventoryId=
   */
  async resolvePrice({ customerId, inventoryId }) {
    const res = await apiClient.get('/customer-prices/resolve', { params: { customerId, inventoryId } })
    return unwrap(res)
  },

  /** POST /api/v1/customer-prices */
  async createCustomerPrice(payload) {
    const res = await apiClient.post('/customer-prices', payload)
    return unwrap(res)
  },

  /** PUT /api/v1/customer-prices/{id} */
  async updateCustomerPrice(id, payload) {
    const res = await apiClient.put(`/customer-prices/${id}`, payload)
    return unwrap(res)
  },

  /** PUT /api/v1/customer-prices/upsert (tạo mới hoặc cập nhật theo cặp khách × bình) */
  async upsertCustomerPrice(payload) {
    const res = await apiClient.put('/customer-prices/upsert', payload)
    return unwrap(res)
  },

  /** DELETE /api/v1/customer-prices/{id} → khách quay về dùng giá chuẩn */
  async deleteCustomerPrice(id) {
    const res = await apiClient.delete(`/customer-prices/${id}`)
    return unwrap(res)
  }
}

export default customerPriceService
