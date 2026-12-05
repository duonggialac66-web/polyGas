import apiClient from './api'

/**
 * Bóc tách ApiResponse envelope { success, message, data } của backend
 */
function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Service quản lý Nhà cung cấp gas
 * Backend: /api/v1/suppliers (ADMIN + EMPLOYEE)
 */
export const supplierService = {
  /**
   * Danh sách nhà cung cấp (sắp xếp theo tên)
   * GET /api/v1/suppliers?activeOnly=&keyword=
   */
  async getSuppliers({ activeOnly = false, keyword = '' } = {}) {
    const params = {}
    if (activeOnly) params.activeOnly = true
    if (keyword && keyword.trim()) params.keyword = keyword.trim()
    const res = await apiClient.get('/suppliers', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /**
   * Chi tiết một nhà cung cấp
   * GET /api/v1/suppliers/{id}
   */
  async getSupplierById(id) {
    const res = await apiClient.get(`/suppliers/${id}`)
    return unwrap(res)
  },

  /**
   * Thêm nhà cung cấp
   * POST /api/v1/suppliers
   */
  async createSupplier(payload) {
    const res = await apiClient.post('/suppliers', payload)
    return unwrap(res)
  },

  /**
   * Cập nhật nhà cung cấp
   * PUT /api/v1/suppliers/{id}
   */
  async updateSupplier(id, payload) {
    const res = await apiClient.put(`/suppliers/${id}`, payload)
    return unwrap(res)
  },

  /**
   * Xoá nhà cung cấp (backend tự chuyển sang ngừng hoạt động nếu đã có đơn đặt hàng)
   * DELETE /api/v1/suppliers/{id}
   */
  async deleteSupplier(id) {
    const res = await apiClient.delete(`/suppliers/${id}`)
    return unwrap(res)
  }
}

export default supplierService
