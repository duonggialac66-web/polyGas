import { createRouter, createWebHistory } from 'vue-router'
import LoginView from '../views/LoginView.vue'
import RegisterView from '../views/RegisterView.vue'
import DashboardView from '../views/DashboardView.vue'
import EmploymentView from '../views/EmploymentView.vue'
import InventoryView from '../views/InventoryView.vue'
import CustomersView from '../views/CustomersView.vue'
import DebtsView from '../views/DebtsView.vue'
import ExpensesView from '../views/ExpensesView.vue'
import AdminViewReport from '../views/AdminViewReport.vue'
import UsersView from '../views/UsersView.vue'
import CustomerPortalView from '../views/CustomerPortalView.vue'
import {
  isLoggedIn,
  getUserRole,
  isAdminRole,
  hasPermission,
  getDefaultHomeRoute
} from '../services/api.js'

const routes = [
  // ===== PUBLIC ROUTES (không cần đăng nhập) =====
  {
    path: '/login',
    name: 'Login',
    component: LoginView,
    meta: { title: 'Đăng Nhập - PolyGas Enterprise', requiresGuest: true }
  },
  {
    path: '/register',
    name: 'Register',
    component: RegisterView,
    meta: { title: 'Đăng Ký Khách Hàng - PolyGas Enterprise', requiresGuest: true }
  },

  // ===== PROTECTED ROUTES (cần đăng nhập) =====
  {
    path: '/',
    redirect: () => {
      if (!isLoggedIn()) return '/login'
      return getDefaultHomeRoute()
    }
  },
  {
    path: '/customer-portal',
    name: 'CustomerPortal',
    component: CustomerPortalView,
    meta: {
      title: 'Cổng Khách Hàng - PolyGas Enterprise',
      requiresAuth: true,
      roles: ['CUSTOMER']
    }
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: DashboardView,
    meta: {
      title: 'Trung Tâm Điều Hành - PolyGas Enterprise',
      requiresAuth: true,
      roles: ['ADMIN', 'MANAGER'],
      requiredPermission: 'VIEW_DASHBOARD'
    }
  },
  {
    path: '/inventory',
    name: 'Inventory',
    component: InventoryView,
    meta: {
      title: 'Quản Lý Kho Gas & Vỏ Rỗng - PolyGas',
      requiresAuth: true,
      roles: ['ADMIN', 'MANAGER', 'EMPLOYEE'],
      requiredPermission: 'MANAGE_INVENTORY'
    }
  },
  {
    path: '/admin/view_report',
    alias: '/admin/view-report',
    name: 'AdminViewReport',
    component: AdminViewReport,
    meta: {
      title: 'Đối Soát Thu Chi & Báo Cáo Ca - PolyGas',
      requiresAuth: true,
      roles: ['ADMIN', 'MANAGER'],
      requiredPermission: 'VIEW_REPORTS'
    }
  },
  {
    path: '/users',
    name: 'Users',
    component: UsersView,
    meta: {
      title: 'Quản Lý Nhân Sự & Phân Quyền - PolyGas Enterprise',
      requiresAuth: true,
      roles: ['ADMIN', 'MANAGER'],
      requiredPermission: 'MANAGE_EMPLOYEES'
    }
  },
  {
    path: '/employment',
    name: 'Employment',
    component: EmploymentView,
    meta: {
      title: 'Báo Cáo Giao Gas - PolyGas Enterprise',
      requiresAuth: true,
      roles: ['ADMIN', 'MANAGER', 'EMPLOYEE']
    }
  },
  {
    path: '/customers',
    name: 'Customers',
    component: CustomersView,
    meta: {
      title: 'Danh Bạ Khách Hàng - PolyGas',
      requiresAuth: true,
      roles: ['ADMIN', 'MANAGER', 'EMPLOYEE'],
      requiredPermission: 'MANAGE_CUSTOMERS'
    }
  },
  {
    path: '/debts',
    name: 'Debts',
    component: DebtsView,
    meta: {
      title: 'Sổ Nợ Cần Thu - PolyGas',
      requiresAuth: true,
      roles: ['ADMIN', 'MANAGER', 'EMPLOYEE']
    }
  },
  {
    path: '/expenses',
    name: 'Expenses',
    component: ExpensesView,
    meta: {
      title: 'Chi Phí Vận Hành - PolyGas',
      requiresAuth: true,
      roles: ['ADMIN', 'MANAGER', 'EMPLOYEE']
    }
  },

  // ===== CATCH ALL =====
  {
    path: '/:pathMatch(.*)*',
    redirect: '/login'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  linkActiveClass: 'active'
})

// ===== Navigation Guard =====
router.beforeEach((to, from, next) => {
  if (to.meta && to.meta.title) {
    document.title = to.meta.title
  }

  const loggedIn = isLoggedIn()

  if (to.meta.requiresAuth && !loggedIn) {
    return next({ name: 'Login' })
  }

  if (to.meta.requiresGuest && loggedIn) {
    return next(getDefaultHomeRoute())
  }

  const role = getUserRole()
  if (to.meta && to.meta.roles && !to.meta.roles.includes(role)) {
    return next(getDefaultHomeRoute())
  }

  // Kiểm tra quyền giới hạn cho Quản lý (MANAGER); ADMIN luôn có toàn quyền
  if (role === 'MANAGER' && !isAdminRole() && to.meta?.requiredPermission) {
    if (!hasPermission(to.meta.requiredPermission)) {
      return next(getDefaultHomeRoute())
    }
  }

  next()
})

export default router
