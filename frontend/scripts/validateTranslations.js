/**
 * Validation script to check if all permissions from backend
 * are translated in frontend
 *
 * Run with: node scripts/validateTranslations.js
 */

import { PERMISSION_TRANSLATIONS } from '../src/utils/permissionTranslations.js'

const BACKEND_PERMISSIONS = [
  // 1. Tổng quan & Báo cáo
  'DASHBOARD_VIEW',
  'FINANCIAL_DASHBOARD_VIEW',
  'DELIVERY_REPORT_VIEW',

  // 2. Đơn hàng (Bán hàng)
  'SALES_ORDER_VIEW',
  'SALES_ORDER_CREATE',
  'SALES_ORDER_UPDATE',
  'SALES_ORDER_CONFIRM',
  'SALES_ORDER_CANCEL',

  // 3. Giao hàng & Điều phối
  'DELIVERY_ASSIGN',
  'DRIVER_OWN_DELIVERIES_VIEW',
  'DELIVERY_RESULT_UPDATE',
  'EMPLOYEE_LOCATION_VIEW',
  'EMPLOYEE_LOCATION_UPDATE',

  // 4. Kho & Nhập hàng
  'INVENTORY_VIEW',
  'INVENTORY_HISTORY_VIEW',
  'PURCHASE_ORDER_VIEW',
  'PURCHASE_ORDER_CREATE',
  'PURCHASE_ORDER_UPDATE',
  'PURCHASE_ORDER_SUBMIT',
  'PURCHASE_ORDER_APPROVE',
  'PURCHASE_ORDER_CANCEL',
  'GOODS_RECEIPT_CREATE',
  'GOODS_RECEIPT_COUNT',
  'GOODS_RECEIPT_INSPECT',
  'GOODS_RECEIPT_CONFIRM',
  'STOCKTAKE_CREATE',
  'STOCKTAKE_COUNT',
  'INVENTORY_ADJUST_APPROVE',

  // 5. Sản phẩm & Nhà cung cấp
  'PRODUCT_CREATE',
  'PRODUCT_UPDATE',
  'PRODUCT_DEACTIVATE',
  'SUPPLIER_VIEW',
  'SUPPLIER_CREATE',
  'SUPPLIER_UPDATE',
  'SUPPLIER_PAYABLE_VIEW',
  'SUPPLIER_PAYMENT_RECORD',

  // 6. Vỏ bình
  'CYLINDER_MOVEMENT_VIEW',
  'CYLINDER_MOVEMENT_RECORD',
  'CYLINDER_RECONCILE',

  // 7. Khách hàng & Giá riêng
  'CUSTOMER_VIEW',
  'CUSTOMER_CREATE',
  'CUSTOMER_UPDATE',
  'CUSTOMER_CREDIT_VIEW',
  'CHAT_SUPPORT',

  // 8. Thanh toán & COD
  'PAYMENT_RECORD',
  'COD_VIEW',
  'COD_RECONCILE',
  'COD_SETTLEMENT_CONFIRM',
  'COD_SHIFT_CLOSE',

  // 9. Tài chính & Lương
  'COST_VIEW',
  'PROFIT_VIEW',
  'EXPENSE_MANAGE',
  'SALARY_VIEW',
  'SALARY_MANAGE',

  // 10. Hệ thống & Phân quyền
  'PROFILE_VIEW',
  'USER_VIEW',
  'USER_CREATE',
  'USER_UPDATE',
  'USER_DISABLE',
  'ROLE_VIEW',
  'ROLE_CREATE',
  'ROLE_UPDATE',
  'ROLE_ASSIGN',
  'PERMISSION_CATALOG_VIEW',
  'AUDIT_LOG_VIEW',
  'APPROVAL_TASK_VIEW',
  'APPROVAL_DECISION_SUBMIT',
  'STOREFRONT_SETTING_MANAGE',
  'FILE_UPLOAD'
]

console.log('🔍 Validating Permission Translations...\n')

const missing = []
const translated = []

BACKEND_PERMISSIONS.forEach(permission => {
  if (PERMISSION_TRANSLATIONS[permission]) {
    translated.push(permission)
  } else {
    missing.push(permission)
  }
})

console.log(`✅ Translated: ${translated.length}/${BACKEND_PERMISSIONS.length}`)
console.log(`❌ Missing: ${missing.length}/${BACKEND_PERMISSIONS.length}\n`)

if (missing.length > 0) {
  console.log('Missing translations:')
  missing.forEach(perm => {
    console.log(`  - ${perm}`)
  })
  console.log('\n⚠️  Please add these translations to PERMISSION_TRANSLATIONS')
  process.exit(1)
} else {
  console.log('🎉 All permissions are translated!')
  process.exit(0)
}
