import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Phase 6B: Dashboard tổng hợp & tài chính
 * Backend: /api/v1/dashboard
 */
export const dashboardService = {
  /** GET /api/v1/dashboard/summary?startDate=&endDate= */
  async getSummary(params = {}) {
    const query = {}
    if (params.startDate) query.startDate = params.startDate
    if (params.endDate) query.endDate = params.endDate
    const res = await apiClient.get('/dashboard/summary', { params: query })
    return unwrap(res) || {}
  },

  /** GET /api/v1/dashboard/financial?startDate=&endDate= */
  async getFinancial(params = {}) {
    const query = {}
    if (params.startDate) query.startDate = params.startDate
    if (params.endDate) query.endDate = params.endDate
    const res = await apiClient.get('/dashboard/financial', { params: query })
    return unwrap(res) || {}
  }
}

export default dashboardService
