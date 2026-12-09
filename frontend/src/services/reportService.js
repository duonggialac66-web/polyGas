import apiClient from './api'

/**
 * Bóc tách ApiResponse envelope { success, message, data } của backend
 */
function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Service báo cáo nhập hàng NCC & giá nhập tham chiếu (chỉ đọc)
 * Backend: /api/v1/reports (ADMIN + EMPLOYEE)
 */
export const reportService = {
  /**
   * Báo cáo nhập hàng theo từng nhà cung cấp
   * GET /api/v1/reports/purchases?from=&to=&supplierId=&includeUnreceived=
   */
  async getPurchaseReport({ from = '', to = '', supplierId = '', includeUnreceived = false } = {}) {
    const params = { includeUnreceived: Boolean(includeUnreceived) }
    if (from) params.from = from
    if (to) params.to = to
    if (supplierId) params.supplierId = supplierId

    const res = await apiClient.get('/reports/purchases', { params })
    return unwrap(res) || null
  },

  /**
   * Giá nhập gần nhất của mọi loại bình (đơn NCC đã nhập kho mới nhất)
   * GET /api/v1/reports/latest-import-prices
   */
  async getLatestImportPrices() {
    const res = await apiClient.get('/reports/latest-import-prices')
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /**
   * Map inventoryId → thông tin giá nhập gần nhất, tiện tra cứu theo từng loại bình
   */
  async getLatestImportPriceMap() {
    const list = await reportService.getLatestImportPrices()
    return list.reduce((acc, item) => {
      if (item?.inventoryId) acc[item.inventoryId] = item
      return acc
    }, {})
  }
}

export default reportService
