import { createRouter, createWebHistory } from 'vue-router'
import { setAuthRedirectResolver } from '../services/api.js'
import { authState, getRole as getAuthRole, initAuth, isLoggedIn } from '../stores/auth.js'

// Tách bundle theo route (lazy-load) để bundle đầu vào nhẹ, trang nội bộ tải khi cần
const LoginView = () => import('../views/LoginView.vue')
const NotFoundView = () => import('../views/NotFoundView.vue')
const DashboardView = () => import('../views/DashboardView.vue')
const EmploymentView = () => import('../views/EmploymentView.vue')
const InventoryView = () => import('../views/InventoryView.vue')
const SupplierView = () => import('../views/SupplierView.vue')
const SupplierDebtView = () => import('../views/SupplierDebtView.vue')
const StockLedgerView = () => import('../views/StockLedgerView.vue')
const PurchaseReportView = () => import('../views/PurchaseReportView.vue')
const PurchaseOrderView = () => import('../views/PurchaseOrderView.vue')
const StocktakeView = () => import('../views/StocktakeView.vue')
const OrderManagementView = () => import('../views/OrderManagementView.vue')
const CustomerPriceView = () => import('../views/CustomerPriceView.vue')
const NotificationView = () => import('../views/NotificationView.vue')
const ChangeLogView = () => import('../views/ChangeLogView.vue')
const EmployeeLocationView = () => import('../views/EmployeeLocationView.vue')
const ProfileView = () => import('../views/ProfileView.vue')
const CustomersView = () => import('../views/CustomersView.vue')
const DebtsView = () => import('../views/DebtsView.vue')
const ExpensesView = () => import('../views/ExpensesView.vue')
const AdminViewReport = () => import('../views/AdminViewReport.vue')
const UsersView = () => import('../views/UsersView.vue')
const StorefrontSettingsView = () => import('../views/StorefrontSettingsView.vue')
const SalaryView = () => import('../views/SalaryView.vue')
const ShopHomeView = () => import('../views/shop/ShopHomeView.vue')
const ShopProductView = () => import('../views/shop/ShopProductView.vue')
const ShopCartView = () => import('../views/shop/ShopCartView.vue')
const ShopOrdersView = () => import('../views/shop/ShopOrdersView.vue')
const ShopProfileView = () => import('../views/shop/ShopProfileView.vue')
const ShopRegisterView = () => import('../views/shop/ShopRegisterView.vue')

function getRole() {
  return getAuthRole()
}

function isAdminRole() {
  const role = getRole()
  return role === 'ADMIN' || role === 'ROLE_ADMIN'
}

function isCustomerRole() {
  const role = getRole()
  return role === 'CUSTOMER' || role === 'ROLE_CUSTOMER'
}

/** Trang mặc định theo vai trò sau khi đăng nhập */
function homeForRole() {
  if (isAdminRole()) return { name: 'Dashboard' }
  if (isCustomerRole()) return { name: 'ShopHome' }
  return { name: 'Employment' }
}

// Vai trò được phép vào các màn hình nội bộ (không dành cho khách hàng)
const STAFF_ROLES = ['ADMIN', 'ROLE_ADMIN', 'EMPLOYEE', 'ROLE_EMPLOYEE']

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
    redirect: () => {
      if (!isLoggedIn()) return '/login'
      return isAdminRole() ? '/dashboard' : isCustomerRole() ? '/shop' : '/employment'
    }
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: DashboardView,
    meta: { 
      title: 'Trung Tâm Điều Hành - PolyGas Enterprise', 
      requiresAuth: true,
      roles: ['ADMIN', 'ROLE_ADMIN']
    }
  },
  {
    path: '/inventory',
    name: 'Inventory',
    component: InventoryView,
    meta: {
      title: 'Quản Lý Kho Gas & Vỏ Rỗng - PolyGas',
      requiresAuth: true,
      roles: STAFF_ROLES
    }
  },
  {
    path: '/suppliers',
    name: 'Suppliers',
    component: SupplierView,
    meta: { title: 'Nhà Cung Cấp Gas - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/supplier-debts',
    name: 'SupplierDebts',
    component: SupplierDebtView,
    meta: { title: 'Sổ Công Nợ Vỏ Nhà Cung Cấp - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/stock-ledger',
    name: 'StockLedger',
    component: StockLedgerView,
    meta: { title: 'Nhật Ký Kho Bình Gas - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/purchase-orders',
    name: 'PurchaseOrders',
    component: PurchaseOrderView,
    meta: { title: 'Đơn Đặt Hàng Nhà Cung Cấp - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/purchase-report',
    name: 'PurchaseReport',
    component: PurchaseReportView,
    meta: { title: 'Báo Cáo Nhập Hàng Theo NCC - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/stocktakes',
    name: 'Stocktakes',
    component: StocktakeView,
    meta: { title: 'Phiếu Kiểm Kê Kho - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/orders',
    name: 'Orders',
    component: OrderManagementView,
    meta: { title: 'Điều Phối Đơn Đặt Gas - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/admin/view_report',
    alias: '/admin/view-report',
    name: 'AdminViewReport',
    component: AdminViewReport,
    meta: {
      title: 'Đối Soát Thu Chi & Báo Cáo Ca - PolyGas',
      requiresAuth: true,
      roles: ['ADMIN', 'ROLE_ADMIN']
    }
  },
  {
    path: '/users',
    name: 'Users',
    component: UsersView,
    meta: {
      title: 'Quản Lý Nhân Sự & Phân Quyền - PolyGas Enterprise',
      requiresAuth: true,
      roles: ['ADMIN', 'ROLE_ADMIN']
    }
  },
  {
    path: '/salary',
    name: 'Salary',
    component: SalaryView,
    meta: {
      title: 'Quản Lý Lương & Hoa Hồng - PolyGas Enterprise',
      requiresAuth: true,
      roles: ['ADMIN', 'ROLE_ADMIN']
    }
  },
  {
    path: '/employment',
    name: 'Employment',
    component: EmploymentView,
    meta: { title: 'Báo Cáo Giao Gas - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/storefront-settings',
    name: 'StorefrontSettings',
    component: StorefrontSettingsView,
    meta: {
      title: 'Cấu Hình Cổng Cửa Hàng - PolyGas Enterprise',
      requiresAuth: true,
      roles: ['ADMIN', 'ROLE_ADMIN']
    }
  },
  {
    path: '/customers',
    name: 'Customers',
    component: CustomersView,
    meta: { title: 'Danh Bạ Khách Hàng - PolyGas', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/customer-prices',
    name: 'CustomerPrices',
    component: CustomerPriceView,
    meta: { title: 'Bảng Giá Riêng Khách Hàng - PolyGas', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/notifications',
    name: 'Notifications',
    component: NotificationView,
    meta: { title: 'Trung Tâm Thông Báo - PolyGas', requiresAuth: true }
  },
  {
    path: '/change-logs',
    name: 'ChangeLogs',
    component: ChangeLogView,
    meta: { title: 'Nhật Ký Thay Đổi Dữ Liệu - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/locations',
    name: 'EmployeeLocations',
    component: EmployeeLocationView,
    meta: { title: 'Bản Đồ Vị Trí Shipper - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/profile',
    name: 'Profile',
    component: ProfileView,
    meta: { title: 'Hồ Sơ Cá Nhân - PolyGas Enterprise', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/debts',
    name: 'Debts',
    component: DebtsView,
    meta: { title: 'Sổ Nợ Cần Thu - PolyGas', requiresAuth: true, roles: STAFF_ROLES }
  },
  {
    path: '/expenses',
    name: 'Expenses',
    component: ExpensesView,
    meta: { title: 'Chi Phí Vận Hành - PolyGas', requiresAuth: true, roles: STAFF_ROLES }
  },

  // ===== CATCH ALL =====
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

  next()
})

export default router
