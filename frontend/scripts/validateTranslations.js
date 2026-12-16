/**
 * Validation script to check if all permissions from backend
 * are translated in frontend
 * 
 * Run with: node scripts/validateTranslations.js
 */

import { PERMISSION_TRANSLATIONS } from '../src/utils/permissionTranslations.js'

// All permissions from PermissionCode.java
const BACKEND_PERMISSIONS = [
  // Dashboard
  'DASHBOARD_VIEW',
  'FINANCIAL_DASHBOARD_VIEW',
  
  // Users
  'USER_VIEW',
  'USER_CREATE',
  'USER_UPDATE',
  'USER_DISABLE',
  
  // Roles
  'ROLE_VIEW',
  'ROLE_CREATE',
  'ROLE_UPDATE',
  'ROLE_ASSIGN',
  'PERMISSION_CATALOG_VIEW',
  
  // Approvals
  'APPROVAL_POLICY_VIEW',
  'APPROVAL_POLICY_MANAGE',
  'APPROVAL_TASK_VIEW',
  'APPROVAL_DECISION_SUBMIT',
  
  // Products
  'PRODUCT_VIEW',
  'PRODUCT_CREATE',
  'PRODUCT_UPDATE',
  'PRODUCT_DEACTIVATE',
  
  // Suppliers
  'SUPPLIER_VIEW',
  'SUPPLIER_CREATE',
  'SUPPLIER_UPDATE',
  'SUPPLIER_PAYABLE_VIEW',
  'SUPPLIER_PAYMENT_RECORD',
  
  // Purchasing
  'PURCHASE_REQUEST_CREATE',
  'PURCHASE_REQUEST_VIEW',
  'PURCHASE_ORDER_VIEW',
  'PURCHASE_ORDER_CREATE',
  'PURCHASE_ORDER_UPDATE',
  'PURCHASE_ORDER_SUBMIT',
  'PURCHASE_ORDER_APPROVE',
  'PURCHASE_ORDER_CANCEL',
  'DELIVERY_SCHEDULE_MANAGE',
  
  // Receiving
  'GOODS_RECEIPT_CREATE',
  'GOODS_RECEIPT_COUNT',
  'GOODS_RECEIPT_INSPECT',
  'GOODS_RECEIPT_CONFIRM',
  'RECEIPT_DISCREPANCY_MANAGE',
  'SUPPLIER_RETURN_APPROVE',
  
  // Inventory
  'INVENTORY_VIEW',
  'INVENTORY_HISTORY_VIEW',
  'INVENTORY_TRANSFER_CREATE',
  'INVENTORY_TRANSFER_CONFIRM',
  'STOCKTAKE_CREATE',
  'STOCKTAKE_COUNT',
  'INVENTORY_ADJUST_REQUEST',
  'INVENTORY_ADJUST_APPROVE',
  
  // Pricing
  'PRICE_LIST_VIEW',
  'PRICE_LIST_UPDATE',
  'CUSTOMER_PRICE_VIEW',
  'CUSTOMER_PRICE_CREATE',
  'CUSTOMER_PRICE_UPDATE',
  'PRICE_EXCEPTION_REQUEST',
  'PRICE_EXCEPTION_APPROVE',
  'COST_VIEW',
  'MARGIN_ALERT_CONFIGURE',
  
  // Customers
  'CUSTOMER_VIEW',
  'CUSTOMER_CREATE',
  'CUSTOMER_UPDATE',
  'CUSTOMER_CREDIT_VIEW',
  'CUSTOMER_CREDIT_UPDATE',
  
  // Sales
  'SALES_ORDER_CREATE',
  'SALES_ORDER_VIEW',
  'SALES_ORDER_UPDATE',
  'SALES_ORDER_CONFIRM',
  'SALES_ORDER_CANCEL',
  'SALES_RETURN_CREATE',
  'SALES_RETURN_APPROVE',
  
  // Delivery
  'DELIVERY_ASSIGN',
  'DELIVERY_TRIP_CREATE',
  'DELIVERY_TRIP_UPDATE',
  'DRIVER_HANDOVER_CONFIRM',
  'DELIVERY_RESULT_UPDATE',
  'DELIVERY_RETURN_RECEIVE',
  'DRIVER_OWN_DELIVERIES_VIEW',
  
  // Cylinders
  'CYLINDER_MOVEMENT_VIEW',
  'CYLINDER_MOVEMENT_RECORD',
  'CYLINDER_RECONCILE',
  'CYLINDER_ADJUST_APPROVE',
  
  // Payments
  'PAYMENT_RECORD',
  'PAYMENT_VERIFY',
  'COD_VIEW',
  'COD_RECONCILE',
  'COD_SETTLEMENT_CONFIRM',
  'COD_SHIFT_CLOSE',
  'CASH_TRANSACTION_CREATE',
  'CASH_TRANSACTION_APPROVE',
  'BANK_TRANSACTION_VIEW',
  'BANK_TRANSACTION_RECONCILE',
  
  // Finance
  'REVENUE_VIEW',
  'COGS_VIEW',
  'PROFIT_VIEW',
  'RECEIVABLE_VIEW',
  'PAYABLE_VIEW',
  'EXPENSE_MANAGE',
  
  // Reports
  'INVENTORY_REPORT_VIEW',
  'SALES_REPORT_VIEW',
  'DELIVERY_REPORT_VIEW',
  'FINANCE_REPORT_VIEW',
  
  // Audit
  'AUDIT_LOG_VIEW',
  'AUDIT_LOG_EXPORT',
  
  // HR / Operations
  'SALARY_VIEW',
  'SALARY_MANAGE',
  'EMPLOYEE_LOCATION_VIEW',
  'EMPLOYEE_LOCATION_UPDATE',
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
  console.log('\nSample translations:')
  translated.slice(0, 10).forEach(perm => {
    console.log(`  ${perm} → ${PERMISSION_TRANSLATIONS[perm]}`)
  })
  process.exit(0)
}
