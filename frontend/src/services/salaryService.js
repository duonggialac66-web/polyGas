import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Service quản lý Cấu hình hoa hồng, Công thức SpEL, Tính lương & Chốt kỳ lương
 * Backend: /api/v1/salary
 */
export const salaryService = {
  /** GET /api/v1/salary/configs */
  async getConfigs() {
    const res = await apiClient.get('/salary/configs')
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** PUT /api/v1/salary/configs */
  async saveConfig(payload) {
    const res = await apiClient.put('/salary/configs', payload)
    return unwrap(res)
  },

  /** GET /api/v1/salary/formulas */
  async getFormulas() {
    const res = await apiClient.get('/salary/formulas')
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** PUT /api/v1/salary/formulas */
  async saveFormula(payload) {
    const res = await apiClient.put('/salary/formulas', payload)
    return unwrap(res)
  },

  /** GET /api/v1/salary/payroll?month=YYYY-MM */
  async getMonthlyPayroll(month) {
    const res = await apiClient.get('/salary/payroll', {
      params: month ? { month } : {}
    })
    return unwrap(res)
  },

  /** POST /api/v1/salary/inputs */
  async saveMonthlyInput(payload) {
    const res = await apiClient.post('/salary/inputs', payload)
    return unwrap(res)
  },

  /** POST /api/v1/salary/calculate */
  async calculatePayroll(month, formulaId = null) {
    const body = { month }
    if (formulaId) body.formulaId = formulaId
    const res = await apiClient.post('/salary/calculate', body)
    return unwrap(res)
  },

  /** POST /api/v1/salary/finalize */
  async finalizePayroll(month, formulaId = null) {
    const body = { month }
    if (formulaId) body.formulaId = formulaId
    const res = await apiClient.post('/salary/finalize', body)
    return unwrap(res)
  },

  /** GET /api/v1/salary/my-commission?month=YYYY-MM */
  async getMyCommission(month = '') {
    const res = await apiClient.get('/salary/my-commission', {
      params: month ? { month } : {}
    })
    return unwrap(res)
  }
}

export default salaryService
