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

  /** Lấy phiếu giao gas theo mã đơn đặt hàng */
  getReportsByOrder(orderId) {
    return apiClient.get(`/shipper/delivery-reports/order/${orderId}`)
  }
}

export default deliveryReportService
