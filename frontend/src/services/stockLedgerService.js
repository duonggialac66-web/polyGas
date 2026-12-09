import apiClient from './api'

/**
 * Bóc tách ApiResponse envelope { success, message, data } của backend
 */
function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/**
 * Nhãn & màu badge cho từng loại phát sinh nhật ký kho
 */
export const STOCK_TX_META = {
  IMPORT: {
    label: 'Nhập từ NCC',
    chip: 'bg-emerald-50 text-emerald-700 border-emerald-200',
    dot: 'bg-emerald-500'
  },
  SALE: {
    label: 'Xuất bán',
    chip: 'bg-sky-50 text-sky-700 border-sky-200',
    dot: 'bg-sky-500'
  },
  ADJUST: {
    label: 'Điều chỉnh',
    chip: 'bg-amber-50 text-amber-700 border-amber-200',
    dot: 'bg-amber-500'
  },
  STOCKTAKE: {
    label: 'Kiểm kê',
    chip: 'bg-violet-50 text-violet-700 border-violet-200',
    dot: 'bg-violet-500'
  }
}

export function stockTxMeta(type) {
  return (
    STOCK_TX_META[type] || {
      label: type || 'Khác',
      chip: 'bg-slate-100 text-slate-600 border-slate-200',
      dot: 'bg-slate-400'
    }
  )
}

/**
 * Nhãn cho chiều tồn kho
 */
export const STOCK_QTY_META = {
  FULL: { label: 'Bình đầy', chip: 'bg-slate-900 text-white border-slate-900' },
  EMPTY: { label: 'Vỏ rỗng', chip: 'bg-slate-100 text-slate-600 border-slate-200' }
}

export function stockQtyMeta(type) {
  return STOCK_QTY_META[type] || STOCK_QTY_META.FULL
}

/**
 * Định dạng ngày giờ hiển thị: 05/12/2026 14:30
 */
export function formatDateTime(value) {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return '—'
  const pad = (n) => String(n).padStart(2, '0')
  return `${pad(d.getDate())}/${pad(d.getMonth() + 1)}/${d.getFullYear()} ${pad(d.getHours())}:${pad(d.getMinutes())}`
}

/**
 * Service nhật ký kho (chỉ đọc)
 * Backend: /api/v1/stock-transactions (ADMIN + EMPLOYEE)
 */
export const stockLedgerService = {
  /**
   * Danh sách biến động kho, mới nhất trước
   * GET /api/v1/stock-transactions
   */
  async getLedger({ inventoryId, transactionType, quantityType, from, to, keyword } = {}) {
    const params = {}
    if (inventoryId) params.inventoryId = inventoryId
    if (transactionType) params.transactionType = transactionType
    if (quantityType) params.quantityType = quantityType
    if (from) params.from = from
    if (to) params.to = to
    if (keyword && keyword.trim()) params.keyword = keyword.trim()

    const res = await apiClient.get('/stock-transactions', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /**
   * Tổng hợp tồn đầu kỳ / nhập / xuất / tồn cuối kỳ theo loại bình
   * GET /api/v1/stock-transactions/summary?from=&to=
   */
  async getSummary({ from, to } = {}) {
    const params = {}
    if (from) params.from = from
    if (to) params.to = to

    const res = await apiClient.get('/stock-transactions/summary', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  }
}

export default stockLedgerService
