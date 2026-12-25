import apiClient from './api'

/**
 * Service giao tiếp API Khách hàng (/api/v1/customers)
 */
export const customerService = {
  /**
   * Lấy danh bạ toàn bộ khách hàng
   */
  getAll() {
    return apiClient.get('/customers')
  },

  /**
   * Tìm kiếm khách hàng siêu tốc (sử dụng NameHash chuẩn hóa)
   */
  search(keyword) {
    return apiClient.get('/customers/search', {
      params: { keyword }
    })
  },

  /**
   * Thêm khách hàng mới kèm tọa độ GPS
   * @param {Object} customerData { name, phone, address, latitude, longitude, notes }
   */
  create(customerData) {
    return apiClient.post('/customers', customerData)
  },

  /**
   * Lấy chi tiết khách hàng theo ID
   */
  getById(id) {
    return apiClient.get(`/customers/${id}`)
  },

  /**
   * Cập nhật khách hàng theo ID (admin)
   * @param {string} id UUID khách hàng
   * @param {Object} customerData dữ liệu cập nhật
   */
  update(id, customerData) {
    return apiClient.put(`/customers/${id}`, customerData)
  },

  // ===== Aliases cho views cũ =====

  /** Lấy danh sách khách (có keyword thì search, không thì getAll) */
  getCustomers(keyword) {
    if (keyword && keyword.trim()) {
      return this.search(keyword.trim()).then(res => res.data)
    }
    return this.getAll().then(res => res.data)
  },

  /** Alias cho create */
  createCustomer(customerData) {
    return this.create(customerData)
  },

  /** Alias cho update */
  updateCustomer(id, customerData) {
    return this.update(id, customerData)
  },

  /** Admin khóa / mở khóa tài khoản CUSTOMER gắn với khách hàng */
  toggleAccountStatus(id, lockReason = null) {
    const payload = lockReason && lockReason.trim() ? { lockReason: lockReason.trim() } : {}
    return apiClient.patch(`/customers/${id}/toggle-account-status`, payload)
  }
}

export default customerService
