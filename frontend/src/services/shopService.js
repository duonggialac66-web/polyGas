import apiClient from './api'

/**
 * Service cho cổng khách hàng (role CUSTOMER)
 * - Catalog công khai: ai cũng xem được (kể cả chưa đăng nhập)
 * - Đơn đặt gas + hồ sơ: yêu cầu đăng nhập (JWT tự đính kèm từ apiClient)
 */
export const shopService = {
  /**
   * Danh sách sản phẩm bình gas công khai (kèm giá riêng nếu khách đã đăng nhập)
   * GET /api/v1/public/catalog?keyword=...
   */
  async getCatalog(keyword) {
    const params = keyword && keyword.trim() ? { keyword: keyword.trim() } : {}
    const res = await apiClient.get('/public/catalog', { params })
    const list = res?.data !== undefined ? res.data : Array.isArray(res) ? res : []
    return Array.isArray(list) ? list : []
  },

  /**
   * Chi tiết một sản phẩm
   * GET /api/v1/public/catalog/{id}
   */
  async getCatalogItem(inventoryId) {
    const res = await apiClient.get(`/public/catalog/${inventoryId}`)
    return res?.data !== undefined ? res.data : res
  },

  /**
   * Đơn đặt gas của chính khách hàng đang đăng nhập
   * GET /api/v1/customer-orders/my-orders?status=...
   */
  async getMyOrders(status) {
    const params = status ? { status } : {}
    const res = await apiClient.get('/customer-orders/my-orders', { params })
    const list = res?.data !== undefined ? res.data : Array.isArray(res) ? res : []
    return Array.isArray(list) ? list : []
  },

  /**
   * Tạo đơn đặt gas
   * POST /api/v1/customer-orders
   */
  async createOrder(payload) {
    const res = await apiClient.post('/customer-orders', payload)
    return res?.data !== undefined ? res.data : res
  },

  /**
   * Hủy đơn đang chờ xác nhận (khách chỉ được hủy đơn PENDING của mình)
   * PATCH /api/v1/customer-orders/{id}/status
   */
  async cancelOrder(orderId, reason) {
    const res = await apiClient.patch(`/customer-orders/${orderId}/status`, {
      status: 'CANCELLED',
      cancelReason: reason || 'Khách hàng tự hủy đơn'
    })
    return res?.data !== undefined ? res.data : res
  },

  /**
   * Khách hàng xác nhận hoặc từ chối báo giá
   * POST /api/v1/customer-orders/{id}/confirm  (accepted=true)
   * POST /api/v1/customer-orders/{id}/reject   (accepted=false)
   */
  async confirmQuote(orderId) {
    const res = await apiClient.post(`/customer-orders/${orderId}/confirm`)
    return res?.data !== undefined ? res.data : res
  },

  async rejectQuote(orderId) {
    const res = await apiClient.post(`/customer-orders/${orderId}/reject`)
    return res?.data !== undefined ? res.data : res
  },

  /**
   * Đăng ký tài khoản khách hàng mới (tạo User CUSTOMER + hồ sơ Customer, trả token luôn)
   * POST /api/v1/auth/register-customer
   */
  async registerCustomer(payload) {
    const res = await apiClient.post('/auth/register-customer', payload)
    return res?.data !== undefined ? res.data : res
  },

  /**
   * Hồ sơ khách hàng đang đăng nhập
   * GET /api/v1/customers/me
   */
  async getMyProfile() {
    const res = await apiClient.get('/customers/me')
    return res?.data !== undefined ? res.data : res
  },

  /**
   * Cập nhật hồ sơ / địa chỉ giao mặc định
   * PUT /api/v1/customers/me
   */
  async updateMyProfile(payload) {
    const res = await apiClient.put('/customers/me', payload)
    return res?.data !== undefined ? res.data : res
  }
}

export default shopService
