import apiClient from './api.js'

const deliveryReportService = {
  /**
   * Tạo phiếu báo cáo giao gas mới
   */
  createReport(data) {
    return apiClient.post('/shipper/delivery-reports', data)
  },

  /**
   * Lấy danh sách báo cáo giao gas của shipper hiện tại
   */
  getMyReports() {
    return apiClient.get('/shipper/delivery-reports/my-reports')
  },

  /**
   * Lấy chi tiết một báo cáo giao gas
   */
  getReportById(reportId) {
    return apiClient.get(`/shipper/delivery-reports/${reportId}`)
  },

  /**
   * Admin: Lấy tất cả báo cáo với bộ lọc
   * @param {Object} filters - { employeeId, reportDate, fromDate, toDate }
   */
  getAllReports(filters = {}) {
    const params = {}
    if (filters.employeeId) params.employeeId = filters.employeeId
    if (filters.reportDate) params.reportDate = filters.reportDate
    if (filters.fromDate) params.fromDate = filters.fromDate
    if (filters.toDate) params.toDate = filters.toDate
    return apiClient.get('/shipper/delivery-reports/all', { params })
  },

  /** Lấy phiếu giao gas theo mã đơn đặt hàng */
  getReportsByOrder(orderId) {
    return apiClient.get(`/shipper/delivery-reports/order/${orderId}`)
  }
}

export default deliveryReportService
