import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Service quản lý ánh xạ NCC - Mặt hàng (loại bình cung cấp)
 * Backend: /api/v1/supplier-items
 */
export const supplierItemService = {
  /**
   * Lấy danh sách loại hàng mà NCC cung cấp
   * GET /api/v1/supplier-items?supplierId=X
   */
  async getBySupplier(supplierId) {
    const res = await apiClient.get('/supplier-items', { params: { supplierId } })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /**
   * Thêm mới ánh xạ NCC - Mặt hàng
   * POST /api/v1/supplier-items
   */
  async create(payload) {
    const res = await apiClient.post('/supplier-items', payload)
    return unwrap(res)
  },

  /**
   * Cập nhật ánh xạ (giá, lead time, trạng thái...)
   * PUT /api/v1/supplier-items/{id}
   */
  async update(id, payload) {
    const res = await apiClient.put(`/supplier-items/${id}`, payload)
    return unwrap(res)
  },

  /**
   * Xóa ánh xạ NCC - Mặt hàng
   * DELETE /api/v1/supplier-items/{id}
   */
  async delete(id) {
    const res = await apiClient.delete(`/supplier-items/${id}`)
    return unwrap(res)
  }
}

export default supplierItemService
