import apiClient from './api'

/**
 * Service giao tiếp API Chi phí vận hành (/api/v1/expenses)
 */
export const expenseService = {
  /**
   * Shipper ghi nhận chi phí phát sinh trong ngày (amount > 0)
   * @param {Object} expenseData { employeeId, expenseDate, description, amount, notes }
   */
  create(expenseData) {
    return apiClient.post('/expenses', expenseData)
  },

  /** Alias cho views cũ */
  createExpense(expenseData) {
    return this.create(expenseData)
  },

  /**
   * Xem các khoản chi trong ngày của shipper
   * @param {string} employeeId ID nhân viên
   * @param {string} date Ngày (YYYY-MM-DD, tùy chọn)
   */
  getDaily(employeeId, date) {
    return apiClient.get('/expenses/daily', {
      params: { employeeId, date }
    })
  },

  /** Alias: lấy chi phí hôm nay (không theo employeeId — dùng cho Dashboard Admin) */
  getTodayExpenses(date) {
    return apiClient.get('/expenses/daily', {
      params: { date }
    })
  },

  /** Alias: lấy chi phí theo ngày (không theo employeeId — dùng cho ExpensesView) */
  getExpensesByDate(date) {
    return apiClient.get('/expenses/daily', {
      params: { date }
    })
  }
}

export default expenseService
