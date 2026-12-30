/**
 * PolyGas Permission Translation System
 *
 * Dịch tên quyền và 10 cụm quyền chuẩn hóa từ PermissionCode.java sang tiếng Việt.
 * Nguồn: src/main/java/poly/duantn/entity/enums/PermissionCode.java
 */

export const MODULE_ORDER = [
  'Tổng quan & Báo cáo',
  'Đơn hàng (Bán hàng)',
  'Giao hàng & Điều phối',
  'Kho & Nhập hàng',
  'Sản phẩm & Nhà cung cấp',
  'Vỏ bình',
  'Khách hàng & Giá riêng',
  'Thanh toán & COD',
  'Tài chính & Lương',
  'Hệ thống & Phân quyền'
]

export const MODULE_TRANSLATIONS = Object.fromEntries(MODULE_ORDER.map(m => [m, m]))

export const PERMISSION_TRANSLATIONS = {
  // 1. Tổng quan & Báo cáo
  'DASHBOARD_VIEW': 'Xem tổng quan điều hành',
  'FINANCIAL_DASHBOARD_VIEW': 'Xem tổng quan tài chính',
  'DELIVERY_REPORT_VIEW': 'Xem báo cáo giao gas',

  // 2. Đơn hàng (Bán hàng)
  'SALES_ORDER_VIEW': 'Xem danh sách đơn đặt gas & danh sách shipper',
  'SALES_ORDER_CREATE': 'Tạo mới đơn đặt gas',
  'SALES_ORDER_UPDATE': 'Cập nhật thông tin & trạng thái đơn bán',
  'SALES_ORDER_CONFIRM': 'Báo giá & xác nhận đơn bán',
  'SALES_ORDER_CANCEL': 'Hủy đơn đặt gas',

  // 3. Giao hàng & Điều phối
  'DELIVERY_ASSIGN': 'Phân công shipper giao hàng',
  'DRIVER_OWN_DELIVERIES_VIEW': 'Xem đơn hàng được giao cho chính mình',
  'DELIVERY_RESULT_UPDATE': 'Nhận đơn, hoàn thành giao & lập báo cáo giao gas',
  'EMPLOYEE_LOCATION_VIEW': 'Xem bản đồ vị trí shipper',
  'EMPLOYEE_LOCATION_UPDATE': 'Cập nhật vị trí GPS cá nhân',

  // 4. Kho & Nhập hàng
  'INVENTORY_VIEW': 'Xem tồn kho & danh sách sản phẩm',
  'INVENTORY_HISTORY_VIEW': 'Xem nhật ký biến động kho',
  'PURCHASE_ORDER_VIEW': 'Xem đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_CREATE': 'Tạo đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_UPDATE': 'Cập nhật đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_SUBMIT': 'Trình duyệt đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_APPROVE': 'Duyệt đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_CANCEL': 'Hủy đơn đặt hàng nhà cung cấp',
  'GOODS_RECEIPT_CREATE': 'Tạo phiếu nhận hàng (GRN)',
  'GOODS_RECEIPT_COUNT': 'Kiểm đếm phiếu nhận hàng',
  'GOODS_RECEIPT_INSPECT': 'Kiểm tra chất lượng phiếu nhận hàng',
  'GOODS_RECEIPT_CONFIRM': 'Xác nhận nhập kho phiếu nhận hàng',
  'STOCKTAKE_CREATE': 'Tạo phiếu kiểm kê kho',
  'STOCKTAKE_COUNT': 'Nhập số lượng kiểm kê kho',
  'INVENTORY_ADJUST_APPROVE': 'Duyệt điều chỉnh tồn kho kiểm kê',

  // 5. Sản phẩm & Nhà cung cấp
  'PRODUCT_CREATE': 'Tạo sản phẩm/loại bình',
  'PRODUCT_UPDATE': 'Cập nhật sản phẩm/loại bình',
  'PRODUCT_DEACTIVATE': 'Ngừng sử dụng/xóa sản phẩm',
  'SUPPLIER_VIEW': 'Xem nhà cung cấp & mặt hàng NCC',
  'SUPPLIER_CREATE': 'Tạo nhà cung cấp',
  'SUPPLIER_UPDATE': 'Cập nhật nhà cung cấp & mặt hàng NCC',
  'SUPPLIER_PAYABLE_VIEW': 'Xem hóa đơn & công nợ phải trả NCC',
  'SUPPLIER_PAYMENT_RECORD': 'Ghi nhận thanh toán nhà cung cấp',

  // 6. Vỏ bình
  'CYLINDER_MOVEMENT_VIEW': 'Xem công nợ & giao dịch vỏ bình',
  'CYLINDER_MOVEMENT_RECORD': 'Ghi nhận giao dịch vỏ bình',
  'CYLINDER_RECONCILE': 'Đối chiếu công nợ vỏ bình',

  // 7. Khách hàng & Giá riêng
  'CUSTOMER_VIEW': 'Xem danh bạ khách hàng',
  'CUSTOMER_CREATE': 'Tạo khách hàng mới',
  'CUSTOMER_UPDATE': 'Cập nhật thông tin khách hàng',
  'CUSTOMER_CREDIT_VIEW': 'Xem sổ nợ cần thu của khách hàng',
  'CHAT_SUPPORT': 'Hỗ trợ chat & tư vấn khách hàng trực tuyến',

  // 8. Thanh toán & COD
  'PAYMENT_RECORD': 'Ghi nhận thu tiền / trả nợ khách hàng',
  'COD_VIEW': 'Xem tiền COD & dữ liệu ca',
  'COD_RECONCILE': 'Mở phiếu & đối soát tiền COD',
  'COD_SETTLEMENT_CONFIRM': 'Xác nhận / từ chối phiếu đối soát COD',
  'COD_SHIFT_CLOSE': 'Chốt ca giao hàng & gửi đối soát COD',

  // 9. Tài chính & Lương
  'COST_VIEW': 'Xem giá vốn',
  'PROFIT_VIEW': 'Xem lợi nhuận',
  'EXPENSE_MANAGE': 'Ghi nhận & quản lý chi phí vận hành',
  'SALARY_VIEW': 'Xem bảng lương & hoa hồng',
  'SALARY_MANAGE': 'Tính lương, thưởng phạt & chốt lương tháng',

  // 10. Hệ thống & Phân quyền
  'PROFILE_VIEW': 'Xem & cập nhật hồ sơ cá nhân',
  'USER_VIEW': 'Xem danh sách nhân sự nội bộ',
  'USER_CREATE': 'Tạo tài khoản nhân sự',
  'USER_UPDATE': 'Cập nhật tài khoản nhân sự',
  'USER_DISABLE': 'Khóa/mở khóa tài khoản',
  'ROLE_VIEW': 'Xem vai trò & phân quyền',
  'ROLE_CREATE': 'Tạo vai trò mới',
  'ROLE_UPDATE': 'Cập nhật quyền của vai trò',
  'ROLE_ASSIGN': 'Gán/thu hồi vai trò người dùng',
  'PERMISSION_CATALOG_VIEW': 'Xem danh mục quyền',
  'AUDIT_LOG_VIEW': 'Xem nhật ký kiểm toán hệ thống (chỉ đọc)',
  'APPROVAL_TASK_VIEW': 'Xem yêu cầu phê duyệt vượt ngưỡng',
  'APPROVAL_DECISION_SUBMIT': 'Duyệt/từ chối yêu cầu vượt ngưỡng',
  'STOREFRONT_SETTING_MANAGE': 'Quản lý cấu hình cổng cửa hàng 3D',
  'FILE_UPLOAD': 'Tải tệp/ảnh lên hệ thống'
}

export const PERMISSION_MODULES = {
  // 1. Tổng quan & Báo cáo
  'DASHBOARD_VIEW': 'Tổng quan & Báo cáo',
  'FINANCIAL_DASHBOARD_VIEW': 'Tổng quan & Báo cáo',
  'DELIVERY_REPORT_VIEW': 'Tổng quan & Báo cáo',

  // 2. Đơn hàng (Bán hàng)
  'SALES_ORDER_VIEW': 'Đơn hàng (Bán hàng)',
  'SALES_ORDER_CREATE': 'Đơn hàng (Bán hàng)',
  'SALES_ORDER_UPDATE': 'Đơn hàng (Bán hàng)',
  'SALES_ORDER_CONFIRM': 'Đơn hàng (Bán hàng)',
  'SALES_ORDER_CANCEL': 'Đơn hàng (Bán hàng)',

  // 3. Giao hàng & Điều phối
  'DELIVERY_ASSIGN': 'Giao hàng & Điều phối',
  'DRIVER_OWN_DELIVERIES_VIEW': 'Giao hàng & Điều phối',
  'DELIVERY_RESULT_UPDATE': 'Giao hàng & Điều phối',
  'EMPLOYEE_LOCATION_VIEW': 'Giao hàng & Điều phối',
  'EMPLOYEE_LOCATION_UPDATE': 'Giao hàng & Điều phối',

  // 4. Kho & Nhập hàng
  'INVENTORY_VIEW': 'Kho & Nhập hàng',
  'INVENTORY_HISTORY_VIEW': 'Kho & Nhập hàng',
  'PURCHASE_ORDER_VIEW': 'Kho & Nhập hàng',
  'PURCHASE_ORDER_CREATE': 'Kho & Nhập hàng',
  'PURCHASE_ORDER_UPDATE': 'Kho & Nhập hàng',
  'PURCHASE_ORDER_SUBMIT': 'Kho & Nhập hàng',
  'PURCHASE_ORDER_APPROVE': 'Kho & Nhập hàng',
  'PURCHASE_ORDER_CANCEL': 'Kho & Nhập hàng',
  'GOODS_RECEIPT_CREATE': 'Kho & Nhập hàng',
  'GOODS_RECEIPT_COUNT': 'Kho & Nhập hàng',
  'GOODS_RECEIPT_INSPECT': 'Kho & Nhập hàng',
  'GOODS_RECEIPT_CONFIRM': 'Kho & Nhập hàng',
  'STOCKTAKE_CREATE': 'Kho & Nhập hàng',
  'STOCKTAKE_COUNT': 'Kho & Nhập hàng',
  'INVENTORY_ADJUST_APPROVE': 'Kho & Nhập hàng',

  // 5. Sản phẩm & Nhà cung cấp
  'PRODUCT_CREATE': 'Sản phẩm & Nhà cung cấp',
  'PRODUCT_UPDATE': 'Sản phẩm & Nhà cung cấp',
  'PRODUCT_DEACTIVATE': 'Sản phẩm & Nhà cung cấp',
  'SUPPLIER_VIEW': 'Sản phẩm & Nhà cung cấp',
  'SUPPLIER_CREATE': 'Sản phẩm & Nhà cung cấp',
  'SUPPLIER_UPDATE': 'Sản phẩm & Nhà cung cấp',
  'SUPPLIER_PAYABLE_VIEW': 'Sản phẩm & Nhà cung cấp',
  'SUPPLIER_PAYMENT_RECORD': 'Sản phẩm & Nhà cung cấp',

  // 6. Vỏ bình
  'CYLINDER_MOVEMENT_VIEW': 'Vỏ bình',
  'CYLINDER_MOVEMENT_RECORD': 'Vỏ bình',
  'CYLINDER_RECONCILE': 'Vỏ bình',

  // 7. Khách hàng & Giá riêng
  'CUSTOMER_VIEW': 'Khách hàng & Giá riêng',
  'CUSTOMER_CREATE': 'Khách hàng & Giá riêng',
  'CUSTOMER_UPDATE': 'Khách hàng & Giá riêng',
  'CUSTOMER_CREDIT_VIEW': 'Khách hàng & Giá riêng',
  'CHAT_SUPPORT': 'Khách hàng & Giá riêng',

  // 8. Thanh toán & COD
  'PAYMENT_RECORD': 'Thanh toán & COD',
  'COD_VIEW': 'Thanh toán & COD',
  'COD_RECONCILE': 'Thanh toán & COD',
  'COD_SETTLEMENT_CONFIRM': 'Thanh toán & COD',
  'COD_SHIFT_CLOSE': 'Thanh toán & COD',

  // 9. Tài chính & Lương
  'COST_VIEW': 'Tài chính & Lương',
  'PROFIT_VIEW': 'Tài chính & Lương',
  'EXPENSE_MANAGE': 'Tài chính & Lương',
  'SALARY_VIEW': 'Tài chính & Lương',
  'SALARY_MANAGE': 'Tài chính & Lương',

  // 10. Hệ thống & Phân quyền
  'PROFILE_VIEW': 'Hệ thống & Phân quyền',
  'USER_VIEW': 'Hệ thống & Phân quyền',
  'USER_CREATE': 'Hệ thống & Phân quyền',
  'USER_UPDATE': 'Hệ thống & Phân quyền',
  'USER_DISABLE': 'Hệ thống & Phân quyền',
  'ROLE_VIEW': 'Hệ thống & Phân quyền',
  'ROLE_CREATE': 'Hệ thống & Phân quyền',
  'ROLE_UPDATE': 'Hệ thống & Phân quyền',
  'ROLE_ASSIGN': 'Hệ thống & Phân quyền',
  'PERMISSION_CATALOG_VIEW': 'Hệ thống & Phân quyền',
  'AUDIT_LOG_VIEW': 'Hệ thống & Phân quyền',
  'APPROVAL_TASK_VIEW': 'Hệ thống & Phân quyền',
  'APPROVAL_DECISION_SUBMIT': 'Hệ thống & Phân quyền',
  'STOREFRONT_SETTING_MANAGE': 'Hệ thống & Phân quyền',
  'FILE_UPLOAD': 'Hệ thống & Phân quyền'
}

export const ACTION_TRANSLATIONS = {
  'VIEW': 'Xem',
  'CREATE': 'Tạo',
  'UPDATE': 'Cập nhật',
  'DELETE': 'Xóa',
  'APPROVE': 'Phê duyệt',
  'REJECT': 'Từ chối',
  'CANCEL': 'Hủy',
  'CONFIRM': 'Xác nhận',
  'SUBMIT': 'Gửi',
  'ASSIGN': 'Gán',
  'REVOKE': 'Thu hồi',
  'EXPORT': 'Xuất',
  'IMPORT': 'Nhập',
  'MANAGE': 'Quản lý',
  'ADJUST': 'Điều chỉnh',
  'RECORD': 'Ghi nhận',
  'RECONCILE': 'Đối soát',
  'VERIFY': 'Xác minh',
  'INSPECT': 'Kiểm tra',
  'COUNT': 'Kiểm đếm',
  'CONFIGURE': 'Cấu hình',
  'DEACTIVATE': 'Ngừng kích hoạt',
  'DISABLE': 'Khóa',
  'ENABLE': 'Mở khóa'
}

export function translatePermission(permissionCode) {
  if (!permissionCode) return ''
  const code = permissionCode.replace(/^PERM_/, '')
  if (PERMISSION_TRANSLATIONS[code]) {
    return PERMISSION_TRANSLATIONS[code]
  }
  const parts = code.split('_')
  if (parts.length >= 2) {
    const action = parts[parts.length - 1]
    const module = parts.slice(0, -1).join('_')
    const actionVi = ACTION_TRANSLATIONS[action] || action
    const moduleVi = MODULE_TRANSLATIONS[module] || module
    return `${actionVi} ${moduleVi.toLowerCase()}`
  }
  return code
}

export function translateModule(module) {
  if (!module) return ''
  return MODULE_TRANSLATIONS[module] || module
}

export function resolvePermissionModule(code, backendModule) {
  if (backendModule) return backendModule
  const normalized = (code || '').replace(/^PERM_/, '')
  return PERMISSION_MODULES[normalized] || 'Khác'
}

export function groupPermissionsByModule(permissions) {
  const grouped = {}

  ;(permissions || []).forEach(item => {
    const isObject = item !== null && typeof item === 'object'
    const rawCode = isObject ? item.code : item
    if (!rawCode) return

    const code = String(rawCode).replace(/^PERM_/, '')
    const module = resolvePermissionModule(code, isObject ? item.module : null)
    const name = (isObject && item.description) || translatePermission(code)

    if (!grouped[module]) {
      grouped[module] = []
    }
    grouped[module].push({ code, name })
  })

  const ordered = {}
  Object.keys(grouped)
    .sort((a, b) => {
      const ia = MODULE_ORDER.indexOf(a)
      const ib = MODULE_ORDER.indexOf(b)
      return (ia === -1 ? MODULE_ORDER.length : ia) - (ib === -1 ? MODULE_ORDER.length : ib)
    })
    .forEach(module => { ordered[module] = grouped[module] })

  return ordered
}

export function formatPermissionDisplay(permissionCode, showCode = false) {
  const translation = translatePermission(permissionCode)
  if (showCode) {
    return `${translation} (${permissionCode})`
  }
  return translation
}

export default {
  MODULE_TRANSLATIONS,
  PERMISSION_TRANSLATIONS,
  PERMISSION_MODULES,
  MODULE_ORDER,
  ACTION_TRANSLATIONS,
  translatePermission,
  translateModule,
  resolvePermissionModule,
  groupPermissionsByModule,
  formatPermissionDisplay
}
