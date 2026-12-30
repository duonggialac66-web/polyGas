import apiClient from './api'

function unwrap(res) {
  return res?.data !== undefined ? res.data : res
}

export const AUDIT_ENTITY_LABELS = {
  CustomerOrder: 'Đơn đặt gas',
  DeliveryReport: 'Phiếu giao gas',
  Customer: 'Khách hàng',
  Inventory: 'Kho & Sản phẩm',
  PurchaseOrder: 'Đơn đặt NCC',
  GoodsReceiptNote: 'Phiếu nhận hàng GRN',
  Stocktake: 'Kiểm kê kho',
  Supplier: 'Nhà cung cấp',
  SupplierItem: 'Mặt hàng / Giá NCC',
  SupplierInvoice: 'Hóa đơn NCC',
  SupplierCylinderTransaction: 'Vỏ bình NCC',
  CylinderTransaction: 'Giao dịch vỏ khách',
  CylinderDebt: 'Đối soát vỏ khách',
  Payment: 'Thu tiền COD',
  Debt: 'Sổ nợ khách hàng',
  CashSettlement: 'Đối soát / Chốt ca COD',
  Expense: 'Chi phí vận hành',
  SalaryConfig: 'Cấu hình hoa hồng',
  SalaryFormula: 'Công thức lương',
  SalaryMonthlyInput: 'Công & Thưởng tháng',
  Salary: 'Bảng lương',
  ApprovalRequest: 'Phê duyệt vượt ngưỡng',
  RoleDefinition: 'Vai trò hệ thống',
  UserRole: 'Phân quyền nhân sự'
}

export const AUDIT_ACTION_LABELS = {
  ORDER_CREATE: 'Tạo đơn đặt gas',
  ORDER_UPDATE: 'Cập nhật đơn đặt gas',
  ORDER_STATUS_UPDATE: 'Cập nhật trạng thái / điều phối đơn',
  ORDER_PRICE_QUOTE: 'Báo giá đơn đặt gas',
  ORDER_DELETE: 'Xóa đơn đặt gas',
  ORDER_ACCEPT: 'Shipper nhận giao đơn',
  ORDER_COMPLETE: 'Shipper hoàn thành giao đơn',
  CUSTOMER_CREATE: 'Tạo khách hàng mới',
  CUSTOMER_UPDATE: 'Cập nhật thông tin khách hàng',
  CUSTOMER_ACCOUNT_STATUS_UPDATE: 'Khóa / mở khóa tài khoản khách',
  DELIVERY_REPORT_CREATE: 'Lập phiếu báo cáo giao gas',
  CYLINDER_TRANSACTION_RECORD: 'Ghi nhận giao dịch vỏ khách',
  CYLINDER_RECONCILE: 'Đối chiếu công nợ vỏ khách',
  SUPPLIER_CYLINDER_TRANSACTION: 'Giao dịch vỏ bình nhà cung cấp',
  INVENTORY_CREATE: 'Thêm loại bình gas mới',
  INVENTORY_UPDATE: 'Cập nhật cấu hình & giá kho',
  INVENTORY_DELETE: 'Xóa loại bình khỏi kho',
  PO_CREATE: 'Tạo đơn đặt hàng NCC',
  PO_UPDATE: 'Cập nhật đơn đặt hàng NCC',
  PO_STATUS_UPDATE: 'Đổi trạng thái đơn đặt NCC',
  PO_SUBMIT: 'Trình duyệt đơn đặt NCC',
  PO_APPROVE: 'Duyệt đơn đặt NCC',
  PO_SUPPLIER_RESPONSE: 'Ghi nhận phản hồi từ NCC',
  PO_CANCEL: 'Hủy đơn đặt NCC',
  PO_DELETE: 'Xóa đơn đặt NCC',
  GRN_CREATE: 'Tạo phiếu nhận hàng GRN',
  GRN_COUNT: 'Kiểm đếm phiếu nhận hàng GRN',
  GRN_INSPECT: 'Kiểm tra chất lượng GRN',
  GRN_CONFIRM: 'Xác nhận nhập kho GRN',
  GRN_CANCEL: 'Hủy phiếu nhận hàng GRN',
  STOCKTAKE_CREATE: 'Tạo phiếu kiểm kê kho',
  STOCKTAKE_COUNT: 'Nhập số liệu kiểm kê kho',
  STOCKTAKE_COMPLETE: 'Hoàn thành & cân bằng kiểm kê',
  STOCKTAKE_CANCEL: 'Hủy phiếu kiểm kê kho',
  SUPPLIER_CREATE: 'Thêm nhà cung cấp',
  SUPPLIER_UPDATE: 'Cập nhật nhà cung cấp',
  SUPPLIER_DELETE: 'Xóa / ngừng nhà cung cấp',
  SUPPLIER_ITEM_CREATE: 'Thêm mặt hàng / giá NCC',
  SUPPLIER_ITEM_UPDATE: 'Cập nhật mặt hàng / giá NCC',
  SUPPLIER_ITEM_DELETE: 'Xóa mặt hàng NCC',
  SUPPLIER_INVOICE_CREATE: 'Tạo hóa đơn NCC',
  SUPPLIER_INVOICE_RECORD: 'Ghi sổ công nợ hóa đơn NCC',
  SUPPLIER_INVOICE_PAY: 'Thanh toán hóa đơn NCC',
  SUPPLIER_INVOICE_CANCEL: 'Hủy hóa đơn NCC',
  PAYMENT_RECORD: 'Ghi nhận thu tiền COD',
  PAYMENT_SUBMIT: 'Nộp tiền thu về quỹ',
  DEBT_PAYMENT_RECORD: 'Thu tiền công nợ khách hàng',
  COD_SETTLEMENT_CREATE: 'Mở phiếu đối soát COD',
  COD_SETTLEMENT_RECONCILE: 'Đối soát tiền thực nộp COD',
  COD_SETTLEMENT_CONFIRM: 'Xác nhận phiếu đối soát COD',
  COD_SETTLEMENT_REJECT: 'Từ chối phiếu đối soát COD',
  SHIFT_CLOSE: 'Chốt ca giao hàng',
  EXPENSE_CREATE: 'Ghi nhận chi phí vận hành',
  SALARY_CONFIG_UPDATE: 'Cập nhật cấu hình hoa hồng',
  SALARY_FORMULA_UPDATE: 'Cập nhật công thức tính lương',
  SALARY_INPUT_UPDATE: 'Nhập ngày công & thưởng tháng',
  SALARY_CALCULATE: 'Tính bảng lương tháng',
  SALARY_FINALIZE: 'Chốt khóa kỳ lương tháng',
  APPROVAL_APPROVE: 'Phê duyệt yêu cầu vượt ngưỡng',
  APPROVAL_REJECT: 'Từ chối yêu cầu vượt ngưỡng',
  ROLE_CREATE: 'Tạo vai trò mới',
  ROLE_UPDATE: 'Cập nhật quyền của vai trò',
  ROLE_DELETE: 'Xóa / ngừng hoạt động vai trò',
  USER_ROLE_ASSIGN: 'Gán vai trò cho nhân sự',
  USER_ROLE_REVOKE: 'Thu hồi vai trò nhân sự',
  USER_ROLE_UPDATE: 'Cập nhật danh sách vai trò nhân sự'
}

export function auditEntityLabel(entityType) {
  return AUDIT_ENTITY_LABELS[entityType] || entityType || '—'
}

export function auditActionLabel(actionCode) {
  if (!actionCode) return '—'
  return AUDIT_ACTION_LABELS[actionCode] || actionCode
}

export function isAccessDeniedReason(reason) {
  if (!reason) return false
  return String(reason).includes('AccessDeniedException')
}

export const AUDIT_FIELD_LABELS = {
  // Lương & Hoa hồng
  month: 'Kỳ lương',
  formulaId: 'Công thức lương',
  formulaName: 'Tên công thức',
  formulaExpression: 'Biểu thức tính lương',
  effectiveDate: 'Ngày hiệu lực',
  isActive: 'Đang kích hoạt',
  isFinalized: 'Trạng thái chốt',
  finalized: 'Trạng thái chốt',
  finalizedAt: 'Thời điểm chốt',
  finalizedBy: 'Người chốt lương',
  totalNetSalary: 'Tổng thực lĩnh',
  totalNetPayroll: 'Tổng quỹ lương thực lĩnh',
  totalPayroll: 'Tổng quỹ lương',
  totalGrossSalary: 'Tổng thu nhập',
  totalBaseSalary: 'Tổng lương cơ bản',
  totalCommission: 'Tổng hoa hồng',
  totalBonus: 'Tổng thưởng',
  totalDeduction: 'Tổng khấu trừ',
  totalEmployees: 'Số nhân viên',
  employeeCount: 'Số nhân viên',
  workingDays: 'Ngày công',
  workDays: 'Ngày công',
  overtime: 'Tăng ca',
  overtimeFactor: 'Hệ số tăng ca',
  bonus: 'Thưởng',
  deduction: 'Khấu trừ',
  baseSalary: 'Lương cơ bản',
  calculatedSalary: 'Lương tính được',
  estimatedSalary: 'Lương tạm tính',
  commission: 'Hoa hồng',
  commissionTotal: 'Tổng hoa hồng',
  commissionPerUnit: 'Hoa hồng / bình',
  commissionPerCylinder: 'Hoa hồng / bình',
  unitCommissionTotal: 'Hoa hồng theo sản lượng',
  commissionDetails: 'Chi tiết hoa hồng',
  milestoneAchieved: 'Đạt mốc sản lượng',
  milestoneBonusThreshold: 'Ngưỡng thưởng sản lượng',
  milestoneBonusAmount: 'Tiền thưởng đạt mốc',
  netSalary: 'Thực lĩnh',
  employeeId: 'Nhân viên',
  employeeName: 'Tên nhân viên',
  employeeUsername: 'Tài khoản nhân viên',
  employeeRole: 'Vai trò nhân viên',

  // Đơn hàng, Báo giá & Giao hàng
  customerId: 'Khách hàng',
  customerName: 'Tên khách hàng',
  customerPhone: 'SĐT khách hàng',
  customerTier: 'Phân hạng khách',
  customerOrderId: 'Mã đơn hàng',
  orderId: 'Mã đơn hàng',
  orderCode: 'Số đơn hàng',
  orderDate: 'Ngày đặt hàng',
  deliveryReportId: 'Phiếu giao hàng',
  reportDate: 'Ngày lập phiếu',
  deliveryAddress: 'Địa chỉ giao',
  latitude: 'Vĩ độ (GPS)',
  longitude: 'Kinh độ (GPS)',
  deliveryCount: 'Số lượt giao',
  deliveryResult: 'Kết quả giao hàng',
  deliveryResultLabel: 'Kết quả giao hàng',
  failureReason: 'Lý do thất bại',
  cancelReason: 'Lý do hủy',
  assignedEmployeeId: 'Shipper phụ trách',
  assignedEmployeeName: 'Tên shipper phụ trách',
  shipperId: 'Mã shipper',
  shipperName: 'Tên shipper',
  performedByName: 'Người thực hiện',
  performedByUsername: 'Tài khoản thực hiện',
  totalCylinders: 'Tổng số bình',
  totalCylindersDelivered: 'Tổng bình đã giao',

  // Vỏ bình & Giao dịch vỏ
  type: 'Loại giao dịch',
  typeLabel: 'Loại giao dịch',
  transactionType: 'Loại giao dịch',
  transactionTypeLabel: 'Loại giao dịch',
  condition: 'Tình trạng vỏ',
  conditionLabel: 'Tình trạng vỏ',
  quantity: 'Số lượng',
  quantityChange: 'Biến động số lượng',
  balanceAfter: 'Số dư sau giao dịch',
  returnedShells: 'Vỏ trả về',
  damagedShells: 'Vỏ hỏng',
  damagedEmptyQty: 'Số vỏ hỏng',
  emptyReturnedQty: 'Vỏ trả về',
  emptyExchangedQty: 'Vỏ đổi',
  emptyOwedQty: 'Vỏ nợ phát sinh',
  owedEmptyQty: 'Số vỏ đang nợ',
  owedQty: 'Số vỏ đang nợ',
  debtQuantity: 'Số vỏ nợ',
  debtShells: 'Số vỏ nợ',
  debtLabel: 'Trạng thái nợ vỏ',
  shellStatus: 'Tình trạng trả vỏ',
  allowEmptyDebt: 'Cho phép nợ vỏ',
  actualQuantity: 'Số lượng thực tế',
  lastQuantityChange: 'Biến động gần nhất',
  lastTransactionAt: 'Giao dịch gần nhất',
  lastTransactionLabel: 'Loại giao dịch gần nhất',
  lastUpdated: 'Cập nhật gần nhất',
  transactionTime: 'Thời gian giao dịch',
  transactionCount: 'Số giao dịch',

  // Giá, Kho & Nhà cung cấp
  containerType: 'Loại bình',
  cylinderType: 'Loại bình / vỏ',
  gasTypeName: 'Tên loại gas',
  inventoryId: 'Mặt hàng kho',
  itemId: 'Mã mặt hàng',
  unitPrice: 'Đơn giá',
  originalUnitPrice: 'Đơn giá gốc',
  subtotal: 'Tạm tính',
  total: 'Tổng cộng',
  totalAmount: 'Tổng tiền',
  totalCost: 'Tổng giá vốn',
  totalProfit: 'Tổng lợi nhuận',
  warningThreshold: 'Ngưỡng cảnh báo',
  defaultMinPrice: 'Giá bán tham khảo',
  supplierId: 'Nhà cung cấp',
  supplierName: 'Tên nhà cung cấp',
  supplierPhone: 'SĐT nhà cung cấp',
  contactPerson: 'Người liên hệ',
  goodsReceiptId: 'Phiếu nhận hàng',
  purchaseOrderId: 'Đơn đặt NCC',
  purchaseOrderCode: 'Mã đơn đặt NCC',
  responseType: 'Loại phản hồi',
  expectedDate: 'Ngày giao dự kiến',
  quoteItems: 'Báo giá mặt hàng',
  deliveries: 'Đợt giao hàng',
  supplierResponses: 'Phản hồi từ NCC',
  invoiceNumber: 'Số hóa đơn',
  invoiceDate: 'Ngày hóa đơn',

  // Tiền bạc & COD
  actualReceived: 'Thực thu',
  cashReceived: 'Thu tiền mặt',
  transferReceived: 'Thu chuyển khoản',
  collectedAmount: 'Số tiền đã thu',
  collectedAt: 'Thời điểm thu tiền',
  collectedById: 'Mã người thu',
  collectedByName: 'Người thu tiền',
  collectionStatus: 'Trạng thái thu tiền',
  collectionStatusLabel: 'Trạng thái thu tiền',
  submittedAmount: 'Số tiền nộp quỹ',
  totalCollected: 'Tổng đã thu',
  totalExpenses: 'Tổng chi phí',
  amount: 'Số tiền',
  amountPaid: 'Số tiền đã trả',
  remainingDebt: 'Công nợ còn lại',
  paymentMethod: 'Hình thức thanh toán',
  paymentStatus: 'Trạng thái thanh toán',
  paymentCount: 'Số lượt thanh toán',
  method: 'Phương thức',
  methodLabel: 'Phương thức thanh toán',
  referenceNumber: 'Mã tham chiếu',
  receiptUrl: 'Ảnh chứng từ / biên lai',
  settlementId: 'Mã phiếu đối soát',
  settlementDate: 'Ngày đối soát',
  expectedAmount: 'Tiền dự kiến',
  actualAmount: 'Tiền thực nộp',
  difference: 'Chênh lệch',
  differenceLabel: 'Trạng thái chênh lệch',
  confirmedAt: 'Thời điểm xác nhận',
  confirmedById: 'Mã người xác nhận',
  confirmedByName: 'Người xác nhận',
  recordedById: 'Mã người ghi nhận',
  recordedByName: 'Người ghi nhận',
  idempotencyKey: 'Khóa chống trùng giao dịch',

  // Phân quyền & Chung
  roleIds: 'Danh sách vai trò',
  roleId: 'Mã vai trò',
  roleCode: 'Mã vai trò',
  roleName: 'Tên vai trò',
  code: 'Mã vai trò',
  systemRole: 'Vai trò hệ thống',
  protectedRole: 'Vai trò được bảo vệ',
  validFrom: 'Hiệu lực từ',
  validTo: 'Hết hiệu lực đến',
  permissions: 'Danh sách quyền',
  status: 'Trạng thái',
  statusLabel: 'Nhãn trạng thái',
  accountStatus: 'Trạng thái tài khoản',
  lockReason: 'Lý do khóa tài khoản',
  success: 'Kết quả',
  message: 'Thông báo',
  reason: 'Lý do',
  note: 'Ghi chú',
  notes: 'Ghi chú',
  name: 'Tên',
  username: 'Tên đăng nhập',
  phone: 'Số điện thoại',
  address: 'Địa chỉ',
  description: 'Mô tả',
  createdById: 'Mã người tạo',
  createdByName: 'Người tạo',
  createdByUsername: 'Tài khoản người tạo',
  createdAt: 'Thời gian tạo',
  updatedAt: 'Cập nhật lúc',
  occurredAt: 'Thời điểm',
  timestamp: 'Thời gian',
  id: 'Mã định danh',
  items: 'Danh sách mặt hàng',
  employees: 'Danh sách nhân viên',
  breakdowns: 'Chi tiết lương nhân viên',
  payroll: 'Bảng lương'
}

export const AUDIT_VALUE_LABELS = {
  GIVE_OUT: 'Giao vỏ cho khách',
  RETURN_IN: 'Thu vỏ về kho',
  EXCHANGE: 'Đổi vỏ',
  ADJUST: 'Điều chỉnh',
  GOOD: 'Vỏ tốt',
  DAMAGED: 'Vỏ hỏng',
  FOREIGN: 'Vỏ lạ',
  CASH: 'Tiền mặt',
  TRANSFER: 'Chuyển khoản',
  MIXED: 'Tiền mặt + Chuyển khoản',
  PAID: 'Đã thanh toán',
  DEBT: 'Ghi nợ',
  PARTIAL: 'Thanh toán một phần',
  PENDING: 'Chờ xử lý',
  QUOTE_REQUESTED: 'Chờ báo giá',
  QUOTED: 'Đã báo giá',
  CONFIRMED: 'Đã xác nhận',
  CONFIRM: 'Xác nhận',
  REJECT: 'Từ chối',
  COUNTER: 'Thương lượng',
  NEGOTIATE: 'Thương lượng',
  AWAITING_SUPPLIER: 'Chờ NCC xác nhận',
  ASSIGNED: 'Đã phân công',
  DELIVERING: 'Đang giao hàng',
  DELIVERED: 'Đã giao đủ',
  PARTIALLY_DELIVERED: 'Giao một phần',
  FAILED: 'Giao thất bại',
  RETURNED: 'Đã hoàn hàng',
  COMPLETED: 'Hoàn thành',
  CANCELLED: 'Đã hủy',
  REJECTED: 'Đã từ chối',
  APPROVED: 'Đã duyệt',
  DRAFT: 'Bản nháp',
  SUBMITTED: 'Đã trình duyệt',
  RECEIVED: 'Đã nhận hàng',
  FINALIZED: 'Đã chốt',
  OPEN: 'Đang mở',
  MATCHED: 'Khớp số liệu',
  DISCREPANCY: 'Có chênh lệch',
  ACTIVE: 'Đang hoạt động',
  INACTIVE: 'Đã khóa / Ngừng'
}

const CURRENCY_FIELD_KEYS = new Set([
  'amount', 'totalAmount', 'actualReceived', 'amountPaid', 'remainingDebt',
  'cashReceived', 'transferReceived', 'collectedAmount', 'submittedAmount',
  'totalCollected', 'totalExpenses', 'totalProfit', 'unitPrice', 'originalUnitPrice',
  'totalNetSalary', 'totalNetPayroll', 'totalPayroll', 'totalGrossSalary',
  'totalBaseSalary', 'totalCommission', 'totalBonus', 'totalDeduction',
  'baseSalary', 'calculatedSalary', 'estimatedSalary', 'bonus', 'deduction',
  'commission', 'commissionTotal', 'commissionPerUnit', 'commissionPerCylinder',
  'unitCommissionTotal', 'milestoneBonusAmount', 'netSalary',
  'expectedAmount', 'actualAmount', 'difference', 'defaultMinPrice',
  'totalCost', 'subtotal', 'total', 'taxAmount', 'beforeTaxAmount'
])

const WIN1252_REVERSE_MAP = {
  0x20ac: 0x80, // €
  0x201a: 0x82, // ‚
  0x0192: 0x83, // ƒ
  0x201e: 0x84, // „
  0x2026: 0x85, // …
  0x2020: 0x86, // †
  0x2021: 0x87, // ‡
  0x02c6: 0x88, // ˆ
  0x2030: 0x89, // ‰
  0x0160: 0x8a, // Š
  0x2039: 0x8b, // ‹
  0x0152: 0x8c, // Œ
  0x017d: 0x8e, // Ž
  0x2018: 0x91, // ‘
  0x2019: 0x92, // ’
  0x201c: 0x93, // “
  0x201d: 0x94, // ”
  0x2022: 0x95, // •
  0x2013: 0x96, // –
  0x2014: 0x97, // —
  0x02dc: 0x98, // ˜
  0x2122: 0x99, // ™
  0x0161: 0x9a, // š
  0x203a: 0x9b, // ›
  0x0153: 0x9c, // œ
  0x017e: 0x9e, // ž
  0x0178: 0x9f  // Ÿ
}

function decodeWin1252Utf8Chunk(chunk) {
  const bytes = new Uint8Array(chunk.length)
  for (let i = 0; i < chunk.length; i += 1) {
    const cp = chunk.charCodeAt(i)
    if (cp <= 0xff) {
      bytes[i] = cp
    } else if (WIN1252_REVERSE_MAP[cp] !== undefined) {
      bytes[i] = WIN1252_REVERSE_MAP[cp]
    } else {
      throw new Error('Non-Win1252 char')
    }
  }
  return new TextDecoder('utf-8', { fatal: true }).decode(bytes)
}

/**
 * Sửa chuỗi UTF-8 bị đọc nhầm theo bảng mã Windows-1252/Latin-1 (mojibake) nếu gặp trong dữ liệu cũ.
 */
export function decodeMojibake(text) {
  if (typeof text !== 'string' || !text) return text
  if (!/[ÃÂÆáºá»Ä]/.test(text)) return text
  try {
    return decodeWin1252Utf8Chunk(text)
  } catch {
    // Fallback theo từng từ nếu có khoảng trắng/ký tự bị chuẩn hóa mất dấu NBSP (vd: "thÃ nh" -> "thành")
    return text
      .split(/(\s+)/)
      .map((part) => {
        if (!/[ÃÂÆáºá»Ä]/.test(part)) return part
        try {
          return decodeWin1252Utf8Chunk(part)
        } catch {
          return part
        }
      })
      .join('')
      .replace(/thÃ\s+nh/g, 'thành')
      .replace(/\bTÃnh\b/g, 'Tính')
  }
}

export function parseJsonSafely(raw) {
  if (raw === null || raw === undefined || raw === '') return null
  let current = raw
  for (let i = 0; i < 3; i += 1) {
    if (typeof current === 'string') {
      const trimmed = current.trim()
      if (!trimmed) return null
      try {
        current = JSON.parse(trimmed)
      } catch {
        break
      }
    } else {
      break
    }
  }
  return current
}

function formatNumberVn(num) {
  return new Intl.NumberFormat('vi-VN').format(num)
}

function formatCurrencyVn(num) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(num)
}

function formatDateArray(arr) {
  if (!Array.isArray(arr) || arr.length < 3) return null
  if (!arr.slice(0, 3).every(n => typeof n === 'number' && Number.isFinite(n))) return null
  const [y, m, d, hh, mm] = arr
  if (y < 1900 || m < 1 || m > 12 || d < 1 || d > 31) return null
  const pad = n => String(n ?? 0).padStart(2, '0')
  if (arr.length >= 5 && typeof hh === 'number' && typeof mm === 'number') {
    return `${pad(hh)}:${pad(mm)} ${pad(d)}/${pad(m)}/${y}`
  }
  return `${pad(d)}/${pad(m)}/${y}`
}

function formatIsoDateString(val) {
  if (typeof val !== 'string') return null
  const trimmed = val.trim()
  const dtMatch = trimmed.match(/^(\d{4})-(\d{2})-(\d{2})[T ](\d{2}):(\d{2})/)
  if (dtMatch) {
    const [, y, m, d, hh, mm] = dtMatch
    return `${hh}:${mm} ${d}/${m}/${y}`
  }
  const dMatch = trimmed.match(/^(\d{4})-(\d{2})-(\d{2})$/)
  if (dMatch) {
    const [, y, m, d] = dMatch
    return `${d}/${m}/${y}`
  }
  return null
}

export function formatFriendlyValue(key, val) {
  if (val === null || val === undefined || val === '') {
    return 'Mặc định / Không có'
  }
  if (typeof val === 'boolean') {
    if (key === 'isFinalized' || key === 'finalized') return val ? 'Đã chốt' : 'Chưa chốt'
    if (key === 'success') return val ? 'Thành công' : 'Thất bại'
    return val ? 'Có' : 'Không'
  }
  if (Array.isArray(val)) {
    const formattedDate = formatDateArray(val)
    if (formattedDate) return formattedDate
    if (val.length === 0) return 'Không có'
    if (val.every(v => v === null || ['string', 'number', 'boolean'].includes(typeof v))) {
      return val.map(v => AUDIT_VALUE_LABELS[v] || decodeMojibake(String(v))).join(', ')
    }
    return `${val.length} mục chi tiết`
  }
  if (typeof val === 'number') {
    if (CURRENCY_FIELD_KEYS.has(key)) {
      return formatCurrencyVn(val)
    }
    return formatNumberVn(val)
  }
  if (typeof val === 'string') {
    const cleaned = decodeMojibake(val.trim())
    if (AUDIT_VALUE_LABELS[cleaned]) return AUDIT_VALUE_LABELS[cleaned]
    const formattedIso = formatIsoDateString(cleaned)
    if (formattedIso) return formattedIso
    return cleaned
  }
  if (typeof val === 'object') {
    if (val.name) return decodeMojibake(String(val.name))
    if (val.username) return String(val.username)
    const keys = Object.keys(val)
    return `${keys.length} thuộc tính`
  }
  return String(val)
}

export function auditFieldLabel(key) {
  return AUDIT_FIELD_LABELS[key] || key
}

/**
 * Chuyển dữ liệu audit thô thành danh sách cặp { key, label, value } dễ đọc bằng tiếng Việt.
 */
export function buildFriendlyAuditEntries(raw) {
  const parsed = parseJsonSafely(raw)
  if (parsed === null || parsed === undefined) return []

  const rows = []
  const seenKeys = new Set()

  const pushField = (key, val) => {
    if (val === undefined) return
    const label = auditFieldLabel(key)
    const dedup = `${key}:${label}`
    if (seenKeys.has(dedup)) return
    seenKeys.add(dedup)
    rows.push({
      key,
      label,
      value: formatFriendlyValue(key, val)
    })
  }

  const walkObject = (obj) => {
    if (!obj || typeof obj !== 'object' || Array.isArray(obj)) return
    // Nếu là ApiResponse { success, message, data, timestamp }, ưu tiên hiển thị phần kết quả + dữ liệu bên trong
    if ('success' in obj && 'data' in obj) {
      pushField('success', obj.success)
      if (obj.message) pushField('message', obj.message)
      if (obj.timestamp) pushField('timestamp', obj.timestamp)
      if (obj.data && typeof obj.data === 'object' && !Array.isArray(obj.data)) {
        Object.entries(obj.data).forEach(([k, v]) => pushField(k, v))
      } else if (Array.isArray(obj.data)) {
        pushField('items', obj.data)
      }
      return
    }
    Object.entries(obj).forEach(([k, v]) => pushField(k, v))
  }

  if (Array.isArray(parsed)) {
    const uuidItems = []
    parsed.forEach((item) => {
      if (item && typeof item === 'object' && !Array.isArray(item)) {
        walkObject(item)
      } else if (typeof item === 'string' && /^[0-9a-f]{8}-[0-9a-f]{4}-/i.test(item)) {
        uuidItems.push(item)
      } else if (item !== null && item !== undefined && item !== '') {
        pushField('thamSo', item)
      }
    })
    if (rows.length === 0 && uuidItems.length > 0) {
      pushField('id', uuidItems[0])
    }
  } else if (typeof parsed === 'object') {
    walkObject(parsed)
  } else {
    pushField('value', parsed)
  }

  return rows
}

export function summarizeFriendlyAudit(raw, maxItems = 3) {
  const entries = buildFriendlyAuditEntries(raw)
  if (entries.length === 0) return '—'
  // Ưu tiên bỏ qua trường id/timestamp quá dài khi hiển thị tóm tắt ngoài bảng
  const prioritized = entries.filter(e => !['id', 'timestamp', 'success'].includes(e.key))
  const list = (prioritized.length > 0 ? prioritized : entries).slice(0, maxItems)
  return list.map(e => `${e.label}: ${e.value}`).join(' · ')
}

export function auditActionBadge(actionCode = '') {
  const code = String(actionCode).toUpperCase()
  if (code.includes('DELETE') || code.includes('CANCEL') || code.includes('REJECT')) {
    return 'bg-rose-50 text-rose-700 border-rose-200'
  }
  if (code.includes('APPROVE') || code.includes('CONFIRM') || code.includes('FINALIZE') || code.includes('COMPLETE') || code.includes('PAY') || code.includes('SETTLEMENT')) {
    return 'bg-emerald-50 text-emerald-700 border-emerald-200'
  }
  if (code.includes('UPDATE') || code.includes('QUOTE') || code.includes('RECONCILE') || code.includes('ADJUST') || code.includes('ROLE')) {
    return 'bg-amber-50 text-amber-700 border-amber-200'
  }
  return 'bg-slate-100 text-slate-700 border-slate-200'
}

export const auditLogService = {
  /**
   * GET /api/v1/audit-logs (chỉ đọc)
   */
  async search(params = {}) {
    const query = {}
    if (params.actor) query.actor = params.actor.trim()
    if (params.actorUserId) query.actorUserId = params.actorUserId
    if (params.actionCode) query.actionCode = params.actionCode.trim()
    if (params.entityType) query.entityType = params.entityType
    if (params.entityId) query.entityId = params.entityId
    if (params.from) query.from = params.from
    if (params.to) query.to = params.to
    query.page = params.page ?? 0
    query.size = params.size ?? 20

    const res = await apiClient.get('/audit-logs', { params: query })
    const data = unwrap(res)
    if (data && Array.isArray(data.content)) {
      return data
    }
    return {
      content: [],
      page: 0,
      size: query.size,
      totalElements: 0,
      totalPages: 0,
      hasNext: false,
      hasPrevious: false
    }
  }
}

export default auditLogService
