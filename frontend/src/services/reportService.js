import { reactive } from 'vue'
import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Trạng thái đếm vỏ nợ dùng chung cho badge trên thanh điều hướng (T3.3)
 */
export const cylinderDebtState = reactive({
  supplierDebtsCount: 0,
  customerDebtsCount: 0,
  totalSupplierOwedEmpty: 0,
  totalCustomerOwedEmpty: 0,
  loading: false
})

export const reportService = {
  /**
   * T3.1: Báo cáo lợi nhuận gộp theo sản phẩm
   * GET /api/v1/reports/gross-profit?from=&to=
   */
  async getGrossProfit({ from, to } = {}) {
    const params = {}
    if (from) params.from = from
    if (to) params.to = to
    const res = await apiClient.get('/reports/gross-profit', { params })
    return unwrap(res)
  },

  /**
   * T3.2: Biểu đồ biến động xuất/nhập kho 12 tháng
   * GET /api/v1/reports/stock-movement?containerType=&months=12
   */
  async getStockMovement({ containerType, months = 12 } = {}) {
    const params = { months }
    if (containerType && containerType !== 'ALL') {
      params.containerType = containerType
    }
    const res = await apiClient.get('/reports/stock-movement', { params })
    return unwrap(res)
  },

  /**
   * T3.3: Danh sách cảnh báo vỏ nợ của NCC & Khách hàng
   * GET /api/v1/reports/cylinder-debts
   */
  async getCylinderDebts() {
    const res = await apiClient.get('/reports/cylinder-debts')
    const data = unwrap(res)
    syncCylinderDebtState(data)
    return data
  },

  /**
   * T3.4: Báo cáo tổng hợp theo nhân viên theo tháng
   * GET /api/v1/reports/employees?month=YYYY-MM
   */
  async getEmployeePerformance(month) {
    const params = month ? { month } : {}
    const res = await apiClient.get('/reports/employees', { params })
    return unwrap(res)
  },

  /**
   * T3.5: Số liệu tổng hợp thực tế cho Dashboard Admin
   * GET /api/v1/dashboard/summary?date=YYYY-MM-DD
   */
  async getDashboardSummary(date) {
    const params = date ? { date } : {}
    const res = await apiClient.get('/dashboard/summary', { params })
    return unwrap(res)
  }
}

export function syncCylinderDebtState(data) {
  if (!data) return
  cylinderDebtState.supplierDebtsCount = Number(data.totalSupplierDebtsCount) || 0
  cylinderDebtState.customerDebtsCount = Number(data.totalCustomerDebtsCount) || 0
  cylinderDebtState.totalSupplierOwedEmpty = Number(data.totalSupplierOwedEmpty) || 0
  cylinderDebtState.totalCustomerOwedEmpty = Number(data.totalCustomerOwedEmpty) || 0
}

export async function refreshCylinderDebtCounts() {
  if (!localStorage.getItem('token')) {
    cylinderDebtState.supplierDebtsCount = 0
    cylinderDebtState.customerDebtsCount = 0
    return null
  }
  const role = localStorage.getItem('role') || ''
  if (role === 'CUSTOMER' || role === 'ROLE_CUSTOMER') {
    return null
  }
  cylinderDebtState.loading = true
  try {
    return await reportService.getCylinderDebts()
  } catch (err) {
    console.warn('Không lấy được cảnh báo vỏ nợ:', err?.message || err)
    return null
  } finally {
    cylinderDebtState.loading = false
  }
}

export default reportService
