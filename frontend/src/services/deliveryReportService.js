import apiClient from './api.js'

const deliveryReportService = {
  /**
   * Tạo phiếu báo cáo giao gas mới
   */
  createReport(data) {
    return apiClient.post('/api/v1/shipper/delivery-reports', data)
  },

  /**
   * Lấy danh sách báo cáo giao gas của shipper hiện tại
   */
  getMyReports() {
    return apiClient.get('/api/v1/shipper/delivery-reports/my-reports')
  },

  /**
   * Lấy chi tiết một báo cáo giao gas
   */
  getReportById(reportId) {
    return apiClient.get(`/api/v1/shipper/delivery-reports/${reportId}`)
  }
}

export default deliveryReportService
