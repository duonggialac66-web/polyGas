import apiClient from './api'

/**
 * Service giao tiếp API Chi phí vận hành (/api/v1/expenses)
 */
export const expenseService = {
  /**
   * Ghi nhận chi phí phát sinh (amount > 0).
   * Người tạo được backend lấy từ tài khoản đăng nhập.
   * @param {Object} expenseData { categoryId, expenseDate, description, amount, notes, receiptImageUrl }
   */
  create(expenseData) {
    return apiClient.post('/expenses', expenseData)
  },

  /** Alias cho views cũ */
  createExpense(expenseData) {
    return this.create(expenseData)
  },

  /**
   * Sửa khoản chi phí đang có hiệu lực
   * @param {string} id ID khoản chi phí
   * @param {Object} expenseData { categoryId, expenseDate, description, amount, notes, receiptImageUrl }
   */
  updateExpense(id, expenseData) {
    return apiClient.put(`/expenses/${id}`, expenseData)
  },

  /**
   * Hủy khoản chi phí (soft-cancel, bắt buộc lý do)
   * @param {string} id ID khoản chi phí
   * @param {string} reason Lý do hủy
   */
  cancelExpense(id, reason) {
    return apiClient.post(`/expenses/${id}/cancel`, { reason })
  },

  /**
   * Xem các khoản chi trong ngày của shipper
   * @param {string} employeeId ID nhân viên
   * @param {string} date Ngày (YYYY-MM-DD, tùy chọn)
   * @param {boolean} includeCancelled Có lấy cả khoản đã hủy hay không
   */
  getDaily(employeeId, date, includeCancelled = false) {
    return apiClient.get('/expenses/daily', {
      params: { employeeId, date, includeCancelled }
    })
  },

  /** Alias: lấy chi phí hôm nay (không theo employeeId — dùng cho Dashboard Admin) */
  getTodayExpenses(date) {
    return apiClient.get('/expenses/daily', {
      params: { date }
    })
  },

  /** Alias: lấy chi phí theo ngày (không theo employeeId — dùng cho ExpensesView) */
  getExpensesByDate(date, includeCancelled = false) {
    return apiClient.get('/expenses/daily', {
      params: { date, includeCancelled }
    })
  },

  /**
   * Lấy danh sách loại chi phí
   */
  getCategories() {
    return apiClient.get('/expense-categories')
  },

  /**
   * Tạo nhanh loại chi phí mới
   * @param {string} name Tên loại chi phí
   */
  createCategory(name) {
    return apiClient.post('/expense-categories', { name })
  }
}

export default expenseService
