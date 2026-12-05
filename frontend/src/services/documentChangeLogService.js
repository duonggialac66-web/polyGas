import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

/** Nhãn + màu cho loại chứng từ được ghi nhật ký */
export const DOCUMENT_TYPE_META = {
  INVENTORY: { label: 'Tồn kho bình gas', badge: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  STOCKTAKE: { label: 'Phiếu kiểm kê', badge: 'bg-indigo-50 text-indigo-700 border-indigo-200' },
  PURCHASE_ORDER: { label: 'Phiếu đặt hàng NCC', badge: 'bg-sky-50 text-sky-700 border-sky-200' },
  CUSTOMER_ORDER: { label: 'Đơn khách hàng', badge: 'bg-amber-50 text-amber-700 border-amber-200' },
  CUSTOMER_PRICE: { label: 'Giá riêng khách', badge: 'bg-fuchsia-50 text-fuchsia-700 border-fuchsia-200' },
  SUPPLIER: { label: 'Nhà cung cấp', badge: 'bg-teal-50 text-teal-700 border-teal-200' },
  DELIVERY_REPORT: { label: 'Báo cáo giao gas', badge: 'bg-blue-50 text-blue-700 border-blue-200' }
}

export function documentTypeMeta(type) {
  return DOCUMENT_TYPE_META[type] || {
    label: type || 'Khác',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

/** Nhãn + màu cho loại hành động */
export const ACTION_TYPE_META = {
  CREATE: { label: 'Tạo mới', badge: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  UPDATE: { label: 'Cập nhật', badge: 'bg-sky-50 text-sky-700 border-sky-200' },
  ADJUST: { label: 'Điều chỉnh kho', badge: 'bg-blue-50 text-blue-700 border-blue-200' },
  COMPLETE: { label: 'Chốt / Hoàn thành', badge: 'bg-indigo-50 text-indigo-700 border-indigo-200' },
  CANCEL: { label: 'Huỷ', badge: 'bg-amber-50 text-amber-700 border-amber-200' },
  DELETE: { label: 'Xoá', badge: 'bg-rose-50 text-rose-700 border-rose-200' }
}

export function actionTypeMeta(type) {
  return ACTION_TYPE_META[type] || {
    label: type || 'Khác',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

/** Nhãn tiếng Việt cho các khoá xuất hiện trong old/new JSON */
export const CHANGE_FIELD_LABELS = {
  containerType: 'Loại bình',
  fullQuantity: 'Số bình đầy',
  emptyQuantity: 'Số vỏ rỗng',
  warningThreshold: 'Ngưỡng cảnh báo',
  defaultMinPrice: 'Giá chuẩn',
  currentPrice: 'Giá bán riêng',
  previousPrice: 'Giá trước đó',
  status: 'Trạng thái',
  notes: 'Ghi chú',
  reason: 'Lý do',
  stocktakeDate: 'Ngày kiểm kê',
  totalDiffFull: 'Lệch bình đầy',
  totalDiffEmpty: 'Lệch vỏ rỗng',
  name: 'Tên',
  phone: 'Số điện thoại',
  address: 'Địa chỉ'
}

/**
 * Service nhật ký thay đổi dữ liệu (audit trail)
 * Backend: /api/v1/change-logs
 */
export const documentChangeLogService = {
  /**
   * GET /api/v1/change-logs?documentType=&documentId=&actionType=&performedById=&fromDate=&toDate=&keyword=
   */
  async getChangeLogs(params = {}) {
    const res = await apiClient.get('/change-logs', { params })
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  },

  /** GET /api/v1/change-logs/{id} */
  async getChangeLogById(id) {
    const res = await apiClient.get(`/change-logs/${id}`)
    return unwrap(res)
  },

  /** GET /api/v1/change-logs/document/{documentType}/{documentId} */
  async getByDocument(documentType, documentId) {
    const res = await apiClient.get(`/change-logs/document/${documentType}/${documentId}`)
    const data = unwrap(res)
    return Array.isArray(data) ? data : []
  }
}

export default documentChangeLogService
