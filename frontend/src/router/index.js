import { createRouter, createWebHistory } from 'vue-router'
import { setAuthRedirectResolver } from '../services/api.js'
import { authState, getRole as getAuthRole, initAuth, isLoggedIn } from '../stores/auth.js'
import { hasPermission } from '../composables/usePermissions.js'

// Tách bundle theo route (lazy-load) để bundle đầu vào nhẹ, trang nội bộ tải khi cần
const LoginView = () => import('../views/LoginView.vue')
const NotFoundView = () => import('../views/NotFoundView.vue')
const ForbiddenView = () => import('../views/ForbiddenView.vue')
const DashboardView = () => import('../views/DashboardView.vue')
const InventoryView = () => import('../views/InventoryView.vue')
const SupplierView = () => import('../views/SupplierView.vue')
const SupplierDebtView = () => import('../views/SupplierDebtView.vue')
const PurchaseOrderView = () => import('../views/PurchaseOrderView.vue')
const StocktakeView = () => import('../views/StocktakeView.vue')
const OrderManagementView = () => import('../views/OrderManagementView.vue')
const NotificationView = () => import('../views/NotificationView.vue')
const EmployeeLocationView = () => import('../views/EmployeeLocationView.vue')
const ProfileView = () => import('../views/ProfileView.vue')
const CustomersView = () => import('../views/CustomersView.vue')
const DebtsView = () => import('../views/DebtsView.vue')
const ExpensesView = () => import('../views/ExpensesView.vue')
const UsersView = () => import('../views/UsersView.vue')
const StorefrontSettingsView = () => import('../views/StorefrontSettingsView.vue')
const SalaryView = () => import('../views/SalaryView.vue')
const ShopHomeView = () => import('../views/shop/ShopHomeView.vue')
const ShopProductView = () => import('../views/shop/ShopProductView.vue')
const ShopCartView = () => import('../views/shop/ShopCartView.vue')
const ShopOrdersView = () => import('../views/shop/ShopOrdersView.vue')
const ShopProfileView = () => import('../views/shop/ShopProfileView.vue')
const ShopRegisterView = () => import('../views/shop/ShopRegisterView.vue')
const ShipperOrdersView = () => import('../views/shop/ShipperOrdersView.vue')
const DeliveryReportsView = () => import('../views/DeliveryReportsView.vue')
const AdminDeliveryReportsView = () => import('../views/AdminDeliveryReportsView.vue')
const InventoryHistoryView = () => import('../views/InventoryHistoryView.vue')
const GoodsReceiptView = () => import('../views/GoodsReceiptView.vue')
const CodReconciliationView = () => import('../views/CodReconciliationView.vue')
const CylinderDebtView = () => import('../views/CylinderDebtView.vue')
const EmptyShellPurchaseView = () => import('../views/EmptyShellPurchaseView.vue')
const SupplierInvoiceView = () => import('../views/SupplierInvoiceView.vue')
const ApprovalsView = () => import('../views/ApprovalsView.vue')
const RolesView = () => import('../views/RolesView.vue')

function getRole() {
  return getAuthRole()
}

function isCustomerRole() {
  const role = getRole()
  return role === 'CUSTOMER' || role === 'ROLE_CUSTOMER'
}

/**
 * Trang mặc định theo vai trò/quyền sau khi đăng nhập.
 * Chỉ trả về route mà người dùng thực sự có quyền truy cập, để tránh vòng lặp chuyển hướng.
 */
function homeForRole() {
  if (!isLoggedIn()) return { name: 'Login' }
  if (isCustomerRole()) return { name: 'ShopHome' }
  // Chọn trang mặc định theo đúng quyền thực tế được cấp (không theo vai trò legacy)
  if (hasPermission('DASHBOARD_VIEW')) return { name: 'Dashboard' }
  if (hasPermission('SALES_ORDER_VIEW')) return { name: 'Orders' }
  // Shipper: có quyền xem đơn được giao cho chính mình
  if (hasPermission('DRIVER_OWN_DELIVERIES_VIEW')) return { name: 'ShipperOrders' }
  if (hasPermission('INVENTORY_VIEW')) return { name: 'Inventory' }
  if (hasPermission('CUSTOMER_VIEW')) return { name: 'Customers' }
  if (hasPermission('EXPENSE_MANAGE')) return { name: 'Expenses' }
  if (hasPermission('COD_VIEW')) return { name: 'CodReconciliation' }
  if (hasPermission('SUPPLIER_PAYABLE_VIEW')) return { name: 'SupplierInvoices' }
  if (hasPermission('DELIVERY_REPORT_VIEW')) return { name: 'AdminDeliveryReports' }
  // Trang an toàn, không yêu cầu quyền riêng
  return { name: 'Notifications' }
}

// Vai trò được phép vào các màn hình nội bộ (không dành cho khách hàng)
const STAFF_ROLES = ['OWNER', 'ROLE_OWNER', 'ADMIN', 'ROLE_ADMIN', 'EMPLOYEE', 'ROLE_EMPLOYEE']

const routes = [
  // ===== PUBLIC ROUTES (không cần đăng nhập) =====
  {
    path: '/login',
    name: 'Login',
    component: LoginView,
    meta: { title: 'Đăng Nhập - PolyGas Enterprise', requiresGuest: true }
  },
  {
    // Tài khoản nội bộ do ADMIN cấp qua màn hình Nhân Sự, không cho tự đăng ký công khai
    path: '/register',
    redirect: '/shop/register'
  },

  // ===== CỔNG KHÁCH HÀNG (storefront) =====
  {
    path: '/shop',
    name: 'ShopHome',
    component: ShopHomeView,
    meta: { title: 'PolyGas - Đặt gas online' }
  },
  {
    path: '/shop/product/:id',
    name: 'ShopProduct',
    component: ShopProductView,
    meta: { title: 'Chi Tiết Bình Gas - PolyGas' }
  },
  {
    path: '/shop/cart',
    name: 'ShopCart',
    component: ShopCartView,
    meta: { title: 'Giỏ Hàng & Đặt Gas - PolyGas' }
  },
  {
    path: '/shop/register',
    name: 'ShopRegister',
    component: ShopRegisterView,
    meta: { title: 'Đăng Ký Tài Khoản Khách Hàng - PolyGas', requiresGuest: true }
  },
  {
    path: '/shop/orders',
    name: 'ShopOrders',
    component: ShopOrdersView,
    meta: { title: 'Đơn Gas Của Tôi - PolyGas', requiresAuth: true, roles: ['CUSTOMER', 'ROLE_CUSTOMER'] }
  },
  {
    path: '/shop/profile',
    name: 'ShopProfile',
    component: ShopProfileView,
    meta: { title: 'Hồ Sơ Khách Hàng - PolyGas', requiresAuth: true, roles: ['CUSTOMER', 'ROLE_CUSTOMER'] }
  },

  // ===== PROTECTED ROUTES (cần đăng nhập) =====
  {
    path: '/',
    redirect: () => homeForRole()
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: DashboardView,
    meta: { 
      title: 'Trung Tâm Điều Hành - PolyGas Enterprise', 
      requiresAuth: true,
      permission: 'DASHBOARD_VIEW'
    }
  },
  {
    path: '/inventory',
    name: 'Inventory',
    component: InventoryView,
    meta: {
      title: 'Quản Lý Kho Gas & Vỏ Rỗng - PolyGas',
      requiresAuth: true,
      permission: 'INVENTORY_VIEW'
    }
  },
  {
    path: '/suppliers',
    name: 'Suppliers',
    component: SupplierView,
    meta: { title: 'Nhà Cung Cấp Gas - PolyGas Enterprise', requiresAuth: true, permission: 'SUPPLIER_VIEW' }
  },
  {
    path: '/supplier-debts',
    name: 'SupplierDebts',
    component: SupplierDebtView,
    meta: {
      title: 'Sổ Công Nợ Vỏ Nhà Cung Cấp - PolyGas Enterprise',
      requiresAuth: true,
      permissions: ['SUPPLIER_PAYABLE_VIEW', 'CYLINDER_MOVEMENT_VIEW']
    }
  },
  {
    path: '/purchase-orders',
    name: 'PurchaseOrders',
    component: PurchaseOrderView,
    meta: { title: 'Đơn Đặt Hàng Nhà Cung Cấp - PolyGas Enterprise', requiresAuth: true, permission: 'PURCHASE_ORDER_VIEW' }
  },
  {
    path: '/stocktakes',
    name: 'Stocktakes',
    component: StocktakeView,
    meta: { title: 'Phiếu Kiểm Kê Kho - PolyGas Enterprise', requiresAuth: true, permission: 'STOCKTAKE_CREATE' }
  },
  {
    path: '/orders',
    name: 'Orders',
    component: OrderManagementView,
    meta: { title: 'Điều Phối Đơn Đặt Gas - PolyGas Enterprise', requiresAuth: true, permission: 'SALES_ORDER_VIEW' }
  },
  {
    path: '/users',
    name: 'Users',
    component: UsersView,
    meta: {
      title: 'Quản Lý Nhân Sự & Phân Quyền - PolyGas Enterprise',
      requiresAuth: true,
      permission: 'USER_VIEW'
    }
  },
  {
    path: '/salary',
    name: 'Salary',
    component: SalaryView,
    meta: {
      title: 'Quản Lý Lương & Hoa Hồng - PolyGas Enterprise',
      requiresAuth: true,
      permission: 'SALARY_VIEW'
    }
  },
  {
    path: '/storefront-settings',
    name: 'StorefrontSettings',
    component: StorefrontSettingsView,
    meta: {
      title: 'Cấu Hình Cổng Cửa Hàng - PolyGas Enterprise',
      requiresAuth: true,
      permission: 'STOREFRONT_SETTING_MANAGE'
    }
  },
  {
    path: '/customers',
    name: 'Customers',
    component: CustomersView,
    meta: { title: 'Danh Bạ Khách Hàng - PolyGas', requiresAuth: true, permission: 'CUSTOMER_VIEW' }
  },
  {
    path: '/notifications',
    name: 'Notifications',
    component: NotificationView,
    meta: { title: 'Trung Tâm Thông Báo - PolyGas', requiresAuth: true }
  },
  {
    path: '/locations',
    name: 'EmployeeLocations',
    component: EmployeeLocationView,
    meta: {
      title: 'Bản Đồ Vị Trí Shipper - PolyGas Enterprise',
      requiresAuth: true,
      permissions: ['EMPLOYEE_LOCATION_VIEW', 'EMPLOYEE_LOCATION_UPDATE']
    }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: ProfileView,
    meta: { title: 'Hồ Sơ Cá Nhân - PolyGas Enterprise', requiresAuth: true }
  },
  {
    path: '/debts',
    name: 'Debts',
    component: DebtsView,
    meta: { title: 'Sổ Nợ Cần Thu - PolyGas', requiresAuth: true, permission: 'CUSTOMER_CREDIT_VIEW' }
  },
  {
    path: '/expenses',
    name: 'Expenses',
    component: ExpensesView,
    meta: { title: 'Chi Phí Vận Hành - PolyGas', requiresAuth: true, permission: 'EXPENSE_MANAGE' }
  },
  {
    path: '/inventory-history',
    name: 'InventoryHistory',
    component: InventoryHistoryView,
    meta: { title: 'Lịch Sử Biến Động Kho - PolyGas Enterprise', requiresAuth: true, permission: 'INVENTORY_HISTORY_VIEW' }
  },
  {
    path: '/goods-receipts',
    name: 'GoodsReceipts',
    component: GoodsReceiptView,
    meta: { title: 'Phiếu Nhận Hàng (GRN) - PolyGas Enterprise', requiresAuth: true, permission: 'GOODS_RECEIPT_CREATE' }
  },
  {
    path: '/cod-reconciliation',
    name: 'CodReconciliation',
    component: CodReconciliationView,
    meta: { title: 'COD & Đối Soát Tiền Mặt - PolyGas Enterprise', requiresAuth: true, permission: 'COD_VIEW' }
  },
  {
    path: '/cylinder-debts',
    name: 'CylinderDebts',
    component: CylinderDebtView,
    meta: { title: 'Công Nợ Vỏ Bình Khách Hàng - PolyGas Enterprise', requiresAuth: true, permission: 'CYLINDER_MOVEMENT_VIEW' }
  },
  {
    path: '/empty-shell-purchases',
    name: 'EmptyShellPurchases',
    component: EmptyShellPurchaseView,
    meta: {
      title: 'Mua Vỏ Bình Rỗng - PolyGas Enterprise',
      requiresAuth: true,
      permissions: ['GOODS_RECEIPT_CREATE', 'INVENTORY_ADJUST_APPROVE', 'SUPPLIER_PAYABLE_VIEW']
    }
  },
  {
    path: '/supplier-invoices',
    name: 'SupplierInvoices',
    component: SupplierInvoiceView,
    meta: { title: 'Hóa Đơn Nhà Cung Cấp - PolyGas Enterprise', requiresAuth: true, permission: 'SUPPLIER_PAYABLE_VIEW' }
  },
  {
    path: '/approvals',
    name: 'Approvals',
    component: ApprovalsView,
    meta: { title: 'Phê Duyệt Vượt Ngưỡng - PolyGas Enterprise', requiresAuth: true, permission: 'APPROVAL_TASK_VIEW' }
  },
  {
    path: '/roles',
    name: 'Roles',
    component: RolesView,
    meta: { title: 'Vai Trò & Danh Mục Quyền - PolyGas Enterprise', requiresAuth: true, permission: 'ROLE_VIEW' }
  },
  {
    path: '/admin/delivery-reports',
    name: 'AdminDeliveryReports',
    component: AdminDeliveryReportsView,
    meta: { title: 'Quản Lý Báo Cáo Giao Gas - PolyGas', requiresAuth: true, permission: 'DELIVERY_REPORT_VIEW' }
  },
  {
    path: '/shipper/orders',
    name: 'ShipperOrders',
    component: ShipperOrdersView,
    meta: { title: 'Đơn Hàng Shipper - PolyGas', requiresAuth: true, permission: 'DRIVER_OWN_DELIVERIES_VIEW' }
  },
  {
    path: '/shipper/delivery-reports',
    name: 'DeliveryReports',
    component: DeliveryReportsView,
    meta: { title: 'Báo Cáo Giao Gas - PolyGas', requiresAuth: true, permission: 'DELIVERY_REPORT_VIEW' }
  },

  // ===== CATCH ALL =====
  {
    // Trang 403: KHÔNG có meta.permission / meta.roles nên guard sẽ không chặn lại,
    // tránh vòng lặp chuyển hướng khi người dùng thiếu quyền.
    path: '/403',
    name: 'Forbidden',
    component: ForbiddenView,
    meta: { title: 'Không Có Quyền Truy Cập - PolyGas', requiresAuth: true }
  },
  {
    path: '/:pathMatch(.*)*',
    name: 'NotFound',
    component: NotFoundView,
    meta: { title: 'Không Tìm Thấy Trang - PolyGas' }
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  linkActiveClass: 'active'
})

setAuthRedirectResolver(() => Boolean(router.currentRoute.value?.meta?.requiresAuth))

// ===== Navigation Guard =====
router.beforeEach(async (to, from, next) => {
  // Đảm bảo đã khôi phục auth state từ GET /auth/me trước khi chạy guard lần đầu
  if (!authState.initialized) {
    await initAuth()
  }

  // Cập nhật title tab
  if (to.meta && to.meta.title) {
    document.title = to.meta.title
  }

  const loggedIn = isLoggedIn()

  // Route cần đăng nhập mà chưa login → về trang login
  if (to.meta.requiresAuth && !loggedIn) {
    return next({ name: 'Login' })
  }

  // Route chỉ dành cho guest (login/register) mà đã login → điều hướng theo role
  if (to.meta.requiresGuest && loggedIn) {
    return next(homeForRole())
  }

  // Route giới hạn vai trò (ví dụ: chỉ ADMIN)
  if (to.meta && to.meta.roles && !to.meta.roles.includes(getRole())) {
    return next(homeForRole())
  }

  // Route giới hạn quyền (permission-based access control) — hoàn toàn theo quyền được cấp
  // Hỗ trợ meta.permissions (OR nhiều quyền) và meta.permission (một quyền)
  const requiredPermissions = to.meta?.permissions?.length
    ? to.meta.permissions
    : (to.meta?.permission ? [to.meta.permission] : null)
  if (requiredPermissions) {
    const allowed = requiredPermissions.some(permission => hasPermission(permission))
    if (!allowed) {
      console.warn(`Access denied: missing permission ${requiredPermissions.join(' | ')}`)
      // Thiếu quyền → chuyển tới trang 403 thay vì quay về trang mặc định.
      // Trang mặc định có thể trùng với chính trang bị từ chối → gây vòng lặp vô hạn.
      return next({ name: 'Forbidden', query: { redirect: to.fullPath } })
    }
  }

  next()
})

export default router
