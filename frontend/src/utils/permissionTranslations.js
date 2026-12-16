/**
 * PolyGas Permission Translation System
 * 
 * Dịch tên quyền và module từ PermissionCode enum (backend) sang tiếng Việt
 * Nguồn: src/main/java/poly/duantn/entity/enums/PermissionCode.java
 */

// ===== MODULE TRANSLATIONS =====
export const MODULE_TRANSLATIONS = {
  'Dashboard': 'Bảng điều khiển',
  'Người dùng': 'Người dùng',
  'Phân quyền': 'Phân quyền',
  'Phê duyệt': 'Phê duyệt',
  'Sản phẩm': 'Sản phẩm',
  'Nhà cung cấp': 'Nhà cung cấp',
  'Mua hàng': 'Mua hàng',
  'Nhận hàng': 'Nhận hàng',
  'Kho': 'Kho',
  'Giá': 'Giá',
  'Khách hàng': 'Khách hàng',
  'Bán hàng': 'Bán hàng',
  'Giao hàng': 'Giao hàng',
  'Vỏ bình': 'Vỏ bình',
  'Thanh toán': 'Thanh toán',
  'Tài chính': 'Tài chính',
  'Báo cáo': 'Báo cáo',
  'Kiểm toán': 'Kiểm toán',
  'Nhân sự': 'Nhân sự',

  // English module names (for fallback)
  'USER': 'Người dùng',
  'ROLE': 'Vai trò',
  'CUSTOMER': 'Khách hàng',
  'PRODUCT': 'Sản phẩm',
  'INVENTORY': 'Kho hàng',
  'ORDER': 'Đơn hàng',
  'DELIVERY': 'Giao hàng',
  'PAYMENT': 'Thanh toán',
  'CYLINDER': 'Vỏ bình',
  'SUPPLIER': 'Nhà cung cấp',
  'PURCHASE_ORDER': 'Đơn đặt hàng',
  'GOODS_RECEIPT': 'Phiếu nhập kho',
  'INVOICE': 'Hóa đơn',
  'AUDIT_LOG': 'Nhật ký kiểm toán',
  'APPROVAL': 'Phê duyệt',
  'DASHBOARD': 'Bảng điều khiển',
  'PRICING': 'Định giá',
  'SALES': 'Bán hàng',
  'FINANCE': 'Tài chính',
  'REPORT': 'Báo cáo',
  'HR': 'Nhân sự'
}

// ===== FULL PERMISSION TRANSLATIONS (from PermissionCode.java) =====
export const PERMISSION_TRANSLATIONS = {
  // Dashboard
  'DASHBOARD_VIEW': 'Xem dashboard tổng hợp',
  'FINANCIAL_DASHBOARD_VIEW': 'Xem dashboard tài chính',

  // Users
  'USER_VIEW': 'Xem danh sách người dùng',
  'USER_CREATE': 'Tạo người dùng',
  'USER_UPDATE': 'Cập nhật người dùng',
  'USER_DISABLE': 'Khóa/mở khóa tài khoản',

  // Roles
  'ROLE_VIEW': 'Xem vai trò',
  'ROLE_CREATE': 'Tạo vai trò',
  'ROLE_UPDATE': 'Cập nhật vai trò',
  'ROLE_ASSIGN': 'Gán/thu hồi vai trò người dùng',
  'PERMISSION_CATALOG_VIEW': 'Xem danh mục quyền',

  // Approvals
  'APPROVAL_POLICY_VIEW': 'Xem chính sách phê duyệt',
  'APPROVAL_POLICY_MANAGE': 'Cấu hình chính sách phê duyệt',
  'APPROVAL_TASK_VIEW': 'Xem yêu cầu chờ duyệt',
  'APPROVAL_DECISION_SUBMIT': 'Duyệt/từ chối yêu cầu',

  // Products
  'PRODUCT_VIEW': 'Xem sản phẩm/loại bình',
  'PRODUCT_CREATE': 'Tạo sản phẩm/loại bình',
  'PRODUCT_UPDATE': 'Cập nhật sản phẩm/loại bình',
  'PRODUCT_DEACTIVATE': 'Ngừng sử dụng/xóa sản phẩm',

  // Suppliers
  'SUPPLIER_VIEW': 'Xem nhà cung cấp',
  'SUPPLIER_CREATE': 'Tạo nhà cung cấp',
  'SUPPLIER_UPDATE': 'Cập nhật nhà cung cấp',
  'SUPPLIER_PAYABLE_VIEW': 'Xem công nợ phải trả nhà cung cấp',
  'SUPPLIER_PAYMENT_RECORD': 'Ghi nhận thanh toán nhà cung cấp',

  // Purchasing
  'PURCHASE_REQUEST_CREATE': 'Tạo đề nghị mua hàng',
  'PURCHASE_REQUEST_VIEW': 'Xem đề nghị mua hàng',
  'PURCHASE_ORDER_VIEW': 'Xem đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_CREATE': 'Tạo đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_UPDATE': 'Cập nhật đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_SUBMIT': 'Trình duyệt đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_APPROVE': 'Duyệt đơn đặt hàng nhà cung cấp',
  'PURCHASE_ORDER_CANCEL': 'Hủy đơn đặt hàng nhà cung cấp',
  'DELIVERY_SCHEDULE_MANAGE': 'Quản lý lịch giao nhà cung cấp',

  // Receiving
  'GOODS_RECEIPT_CREATE': 'Tạo phiếu nhận hàng',
  'GOODS_RECEIPT_COUNT': 'Kiểm đếm phiếu nhận hàng',
  'GOODS_RECEIPT_INSPECT': 'Kiểm tra chất lượng phiếu nhận hàng',
  'GOODS_RECEIPT_CONFIRM': 'Xác nhận phiếu nhận hàng',
  'RECEIPT_DISCREPANCY_MANAGE': 'Xử lý chênh lệch nhận hàng',
  'SUPPLIER_RETURN_APPROVE': 'Duyệt trả hàng nhà cung cấp',

  // Inventory
  'INVENTORY_VIEW': 'Xem tồn kho',
  'INVENTORY_HISTORY_VIEW': 'Xem nhật ký kho',
  'INVENTORY_TRANSFER_CREATE': 'Tạo phiếu chuyển kho',
  'INVENTORY_TRANSFER_CONFIRM': 'Xác nhận phiếu chuyển kho',
  'STOCKTAKE_CREATE': 'Tạo phiếu kiểm kê',
  'STOCKTAKE_COUNT': 'Nhập số lượng kiểm kê',
  'INVENTORY_ADJUST_REQUEST': 'Đề nghị điều chỉnh tồn kho',
  'INVENTORY_ADJUST_APPROVE': 'Duyệt điều chỉnh tồn kho',

  // Pricing
  'PRICE_LIST_VIEW': 'Xem bảng giá',
  'PRICE_LIST_UPDATE': 'Cập nhật bảng giá',
  'CUSTOMER_PRICE_VIEW': 'Xem giá riêng khách hàng',
  'CUSTOMER_PRICE_CREATE': 'Tạo giá riêng khách hàng',
  'CUSTOMER_PRICE_UPDATE': 'Cập nhật giá riêng khách hàng',
  'PRICE_EXCEPTION_REQUEST': 'Đề nghị giá ngoại lệ',
  'PRICE_EXCEPTION_APPROVE': 'Duyệt giá ngoại lệ',
  'COST_VIEW': 'Xem giá vốn',
  'MARGIN_ALERT_CONFIGURE': 'Cấu hình cảnh báo biên lợi nhuận',

  // Customers
  'CUSTOMER_VIEW': 'Xem khách hàng',
  'CUSTOMER_CREATE': 'Tạo khách hàng',
  'CUSTOMER_UPDATE': 'Cập nhật khách hàng',
  'CUSTOMER_CREDIT_VIEW': 'Xem hạn mức công nợ khách hàng',
  'CUSTOMER_CREDIT_UPDATE': 'Cập nhật hạn mức công nợ khách hàng',

  // Sales
  'SALES_ORDER_CREATE': 'Tạo đơn bán hàng',
  'SALES_ORDER_VIEW': 'Xem đơn bán hàng',
  'SALES_ORDER_UPDATE': 'Cập nhật đơn bán hàng',
  'SALES_ORDER_CONFIRM': 'Xác nhận đơn bán hàng',
  'SALES_ORDER_CANCEL': 'Hủy đơn bán hàng',
  'SALES_RETURN_CREATE': 'Tạo phiếu trả hàng',
  'SALES_RETURN_APPROVE': 'Duyệt phiếu trả hàng',

  // Delivery
  'DELIVERY_ASSIGN': 'Phân công giao hàng',
  'DELIVERY_TRIP_CREATE': 'Tạo chuyến giao hàng',
  'DELIVERY_TRIP_UPDATE': 'Cập nhật chuyến giao hàng',
  'DRIVER_HANDOVER_CONFIRM': 'Xác nhận bàn giao hàng cho tài xế',
  'DELIVERY_RESULT_UPDATE': 'Cập nhật kết quả giao hàng',
  'DELIVERY_RETURN_RECEIVE': 'Nhận hàng hoàn về kho',
  'DRIVER_OWN_DELIVERIES_VIEW': 'Xem đơn được giao cho chính mình',

  // Cylinders
  'CYLINDER_MOVEMENT_VIEW': 'Xem giao dịch vỏ bình',
  'CYLINDER_MOVEMENT_RECORD': 'Ghi nhận giao dịch vỏ bình',
  'CYLINDER_RECONCILE': 'Đối chiếu công nợ vỏ',
  'CYLINDER_ADJUST_APPROVE': 'Duyệt điều chỉnh công nợ vỏ',

  // Payments
  'PAYMENT_RECORD': 'Ghi nhận thu tiền',
  'PAYMENT_VERIFY': 'Xác minh thanh toán',
  'COD_VIEW': 'Xem tiền COD',
  'COD_RECONCILE': 'Đối soát COD',
  'COD_SETTLEMENT_CONFIRM': 'Xác nhận phiếu đối soát COD',
  'CASH_TRANSACTION_CREATE': 'Tạo giao dịch tiền mặt',
  'CASH_TRANSACTION_APPROVE': 'Duyệt giao dịch tiền mặt',
  'BANK_TRANSACTION_VIEW': 'Xem giao dịch ngân hàng',
  'BANK_TRANSACTION_RECONCILE': 'Đối soát giao dịch ngân hàng',

  // Finance
  'REVENUE_VIEW': 'Xem doanh thu',
  'COGS_VIEW': 'Xem giá vốn hàng bán',
  'PROFIT_VIEW': 'Xem lợi nhuận',
  'RECEIVABLE_VIEW': 'Xem công nợ phải thu',
  'PAYABLE_VIEW': 'Xem công nợ phải trả',
  'EXPENSE_MANAGE': 'Quản lý chi phí',

  // Reports
  'INVENTORY_REPORT_VIEW': 'Xem báo cáo kho',
  'SALES_REPORT_VIEW': 'Xem báo cáo bán hàng',
  'DELIVERY_REPORT_VIEW': 'Xem báo cáo giao hàng',
  'FINANCE_REPORT_VIEW': 'Xem báo cáo tài chính',

  // Audit
  'AUDIT_LOG_VIEW': 'Xem nhật ký kiểm toán',
  'AUDIT_LOG_EXPORT': 'Xuất nhật ký kiểm toán',

  // HR / Operations
  'SALARY_VIEW': 'Xem lương/hoa hồng',
  'SALARY_MANAGE': 'Quản lý lương/hoa hồng',
  'EMPLOYEE_LOCATION_VIEW': 'Xem vị trí nhân viên',
  'EMPLOYEE_LOCATION_UPDATE': 'Cập nhật vị trí nhân viên',
  'STOREFRONT_SETTING_MANAGE': 'Quản lý nội dung cổng khách hàng',
  'FILE_UPLOAD': 'Tải tệp lên'
}

// ===== ACTION TRANSLATIONS =====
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

/**
 * Dịch tên quyền sang tiếng Việt
 * @param {string} permissionCode - Mã quyền (vd: USER_VIEW, INVENTORY_ADJUST_APPROVE)
 * @returns {string} Tên quyền tiếng Việt
 */
export function translatePermission(permissionCode) {
  if (!permissionCode) return ''
  
  // Remove PERM_ prefix if exists
  const code = permissionCode.replace(/^PERM_/, '')
  
  // Exact match first
  if (PERMISSION_TRANSLATIONS[code]) {
    return PERMISSION_TRANSLATIONS[code]
  }
  
  // Try to build translation from parts
  const parts = code.split('_')
  if (parts.length >= 2) {
    const action = parts[parts.length - 1]
    const module = parts.slice(0, -1).join('_')
    
    const actionVi = ACTION_TRANSLATIONS[action] || action
    const moduleVi = MODULE_TRANSLATIONS[module] || module
    
    return `${actionVi} ${moduleVi.toLowerCase()}`
  }
  
  // Return original if no translation found
  return code
}

/**
 * Dịch tên module sang tiếng Việt
 * @param {string} module - Tên module (vd: USER, INVENTORY, DASHBOARD)
 * @returns {string} Tên module tiếng Việt
 */
export function translateModule(module) {
  if (!module) return ''
  return MODULE_TRANSLATIONS[module] || module
}

/**
 * Nhóm quyền theo module
 * @param {string[]} permissions - Mảng mã quyền
 * @returns {Object} Object với key là module, value là mảng quyền
 */
export function groupPermissionsByModule(permissions) {
  const grouped = {}
  
  permissions.forEach(permission => {
    const code = permission.replace(/^PERM_/, '')
    const parts = code.split('_')
    
    // Extract module (everything except last action word)
    let module = 'Khác'
    if (parts.length >= 2) {
      const possibleModule = parts.slice(0, -1).join('_')
      module = translateModule(possibleModule) || possibleModule
    }
    
    if (!grouped[module]) {
      grouped[module] = []
    }
    
    grouped[module].push({
      code: permission,
      name: translatePermission(permission)
    })
  })
  
  return grouped
}

/**
 * Format permission code for display (with Vietnamese translation)
 * @param {string} permissionCode - Permission code
 * @param {boolean} showCode - Whether to show the code alongside translation
 * @returns {string} Formatted permission display
 */
export function formatPermissionDisplay(permissionCode, showCode = false) {
  const translation = translatePermission(permissionCode)
  if (showCode) {
    return `${translation} (${permissionCode})`
  }
  return translation
}

/**
 * Get all permissions organized by module with translations
 * @returns {Object} Permissions grouped by Vietnamese module names
 */
export function getAllPermissionsGrouped() {
  const allPermissions = Object.keys(PERMISSION_TRANSLATIONS)
  return groupPermissionsByModule(allPermissions)
}

export default {
  MODULE_TRANSLATIONS,
  PERMISSION_TRANSLATIONS,
  ACTION_TRANSLATIONS,
  translatePermission,
  translateModule,
  groupPermissionsByModule,
  formatPermissionDisplay,
  getAllPermissionsGrouped
}
