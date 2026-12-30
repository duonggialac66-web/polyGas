<template>
  <div class="app-shell min-h-screen bg-[#f6f5f1] text-stone-800 font-sans selection:bg-stone-800 selection:text-white">
    <!-- ===== SIDEBAR ===== -->
    <aside
      class="sidebar fixed inset-y-0 left-0 z-40 flex w-[248px] flex-col bg-stone-900 text-stone-300 transition-transform duration-200 ease-out lg:translate-x-0"
      :class="sidebarOpen ? 'translate-x-0' : '-translate-x-full'"
    >
      <!-- Brand -->
      <div class="flex items-center gap-3 px-5 pt-5 pb-4">
        <div class="grid h-9 w-9 shrink-0 place-items-center rounded-lg bg-amber-500 font-black text-stone-900 text-sm tracking-tight">
          PG
        </div>
        <div class="min-w-0">
          <p class="text-[15px] font-bold tracking-tight text-white leading-tight truncate">PolyGas</p>
          <p class="text-[11px] text-stone-500 leading-tight truncate">Quản trị vận hành</p>
        </div>
      </div>

      <!-- Navigation -->
      <nav class="flex-1 overflow-y-auto px-3 pb-4 sidebar-scroll" aria-label="Menu chính">
        <!-- Tổng Quan (standalone) - hiện khi có quyền DASHBOARD_VIEW -->
        <SidebarLink v-if="hasPermission('DASHBOARD_VIEW')" to="/dashboard" icon="dashboard" label="Tổng quan" />

        <!-- Bán hàng -->
        <SidebarGroup v-if="hasAnyPermission(['SALES_ORDER_VIEW', 'CUSTOMER_VIEW', 'CUSTOMER_CREDIT_VIEW', 'CYLINDER_MOVEMENT_VIEW', 'CHAT_SUPPORT'])" title="Bán hàng">
          <SidebarLink v-if="hasPermission('SALES_ORDER_VIEW')" to="/orders" icon="clipboard" label="Đơn đặt gas" />
          <SidebarLink v-if="hasPermission('CUSTOMER_VIEW')" to="/customers" icon="users" label="Khách hàng" />
          <SidebarLink v-if="hasPermission('CHAT_SUPPORT')" to="/cskh-chat" icon="chat" label="Hộp thư CSKH" :badge="chatPendingCount || null" />
          <SidebarLink v-if="hasPermission('CUSTOMER_CREDIT_VIEW')" to="/debts" icon="wallet" label="Sổ nợ" :badge="debtCount || null" />
          <SidebarLink v-if="hasPermission('CYLINDER_MOVEMENT_VIEW')" to="/cylinder-debts" icon="arrow-left-right" label="Công nợ vỏ khách" />
        </SidebarGroup>

        <!-- Kho & Nhà cung cấp -->
        <SidebarGroup v-if="hasAnyPermission(['INVENTORY_VIEW', 'INVENTORY_HISTORY_VIEW', 'PURCHASE_ORDER_VIEW', 'GOODS_RECEIPT_CREATE', 'SUPPLIER_VIEW', 'SUPPLIER_PAYABLE_VIEW', 'CYLINDER_MOVEMENT_VIEW', 'STOCKTAKE_CREATE'])" title="Kho & Nhà cung cấp">
          <SidebarLink v-if="hasPermission('INVENTORY_VIEW')" to="/inventory" icon="cube" label="Tồn kho & Sản phẩm" />
          <SidebarLink v-if="hasPermission('INVENTORY_HISTORY_VIEW')" to="/inventory-history" icon="history" label="Nhật ký biến động kho" />
          <SidebarLink v-if="hasPermission('PURCHASE_ORDER_VIEW')" to="/purchase-orders" icon="cart" label="Đặt hàng NCC" />
          <SidebarLink v-if="hasPermission('GOODS_RECEIPT_CREATE')" to="/goods-receipts" icon="receipt" label="Phiếu nhận hàng GRN" />
          <SidebarLink v-if="hasPermission('SUPPLIER_VIEW')" to="/suppliers" icon="building" label="Nhà cung cấp" />
          <SidebarLink v-if="hasAnyPermission(['SUPPLIER_PAYABLE_VIEW', 'CYLINDER_MOVEMENT_VIEW'])" to="/supplier-debts" icon="arrow-left-right" label="Công nợ vỏ NCC" />
          <SidebarLink v-if="hasPermission('STOCKTAKE_CREATE')" to="/stocktakes" icon="checklist" label="Kiểm kê kho" />
        </SidebarGroup>

        <!-- Tài chính -->
        <SidebarGroup v-if="hasAnyPermission(['COD_VIEW', 'SUPPLIER_PAYABLE_VIEW', 'EXPENSE_MANAGE'])" title="Tài chính">
          <SidebarLink v-if="hasPermission('COD_VIEW')" to="/cod-reconciliation" icon="cash" label="COD & Đối soát" />
          <SidebarLink v-if="hasPermission('SUPPLIER_PAYABLE_VIEW')" to="/supplier-invoices" icon="receipt" label="Hóa đơn NCC" />
          <SidebarLink v-if="hasPermission('EXPENSE_MANAGE')" to="/expenses" icon="chart" label="Chi phí vận hành" />
        </SidebarGroup>

        <!-- Nhân sự & Hệ thống -->
        <SidebarGroup v-if="hasAnyPermission(['USER_VIEW', 'ROLE_VIEW', 'AUDIT_LOG_VIEW', 'APPROVAL_TASK_VIEW', 'SALARY_VIEW', 'EMPLOYEE_LOCATION_VIEW', 'STOREFRONT_SETTING_MANAGE'])" title="Nhân sự & Hệ thống">
          <SidebarLink v-if="hasPermission('USER_VIEW')" to="/users" icon="shield" label="Nhân sự & Phân quyền" />
          <SidebarLink v-if="hasPermission('ROLE_VIEW')" to="/roles" icon="shield" label="Vai trò & quyền" />
          <SidebarLink v-if="hasPermission('AUDIT_LOG_VIEW')" to="/audit-logs" icon="history" label="Nhật ký kiểm toán" />
          <SidebarLink v-if="hasPermission('APPROVAL_TASK_VIEW')" to="/approvals" icon="checklist" label="Phê duyệt vượt ngưỡng" />
          <SidebarLink v-if="hasPermission('SALARY_VIEW')" to="/salary" icon="cash" label="Lương & Hoa hồng" />
          <SidebarLink v-if="hasPermission('EMPLOYEE_LOCATION_VIEW')" to="/locations" icon="map" label="Vị trí shipper" />
          <SidebarLink v-if="hasPermission('STOREFRONT_SETTING_MANAGE')" to="/storefront-settings" icon="store" label="Cửa hàng 3D" highlight />
          <SidebarLink to="/notifications" icon="bell" label="Thông báo" :badge="notificationState.unreadCount || null" />
        </SidebarGroup>

        <!-- Shipper menu - hiện khi có quyền DELIVERY hoặc không thuộc các nhóm trên -->
        <template v-if="hasPermission('DRIVER_OWN_DELIVERIES_VIEW')">
          <SidebarLink to="/shipper/orders" icon="clipboard" label="Đơn của tôi" />
          <SidebarLink to="/shipper/delivery-reports" icon="checklist" label="Báo cáo giao gas" />
        </template>
      </nav>

      <!-- User footer -->
      <div class="border-t border-stone-800 px-4 py-3">
        <div class="flex items-center gap-3">
          <div class="grid h-8 w-8 shrink-0 place-items-center rounded-full bg-stone-700 text-[11px] font-bold text-stone-200">
            {{ userInitial }}
          </div>
          <div class="min-w-0 flex-1">
            <p class="text-xs font-semibold text-stone-200 truncate">{{ userName }}</p>
            <p class="text-[10px] text-stone-500 truncate">{{ userRoleLabel }}</p>
          </div>
          <button
            @click="handleLogout"
            class="p-1.5 text-stone-500 hover:text-rose-400 hover:bg-stone-800 rounded-md transition-colors"
            title="Đăng xuất"
          >
            <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M17 16l4-4m0 0l4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" />
            </svg>
          </button>
        </div>
      </div>
    </aside>

    <!-- ===== OVERLAY (mobile) ===== -->
    <div
      v-if="sidebarOpen"
      class="fixed inset-0 z-30 bg-black/30 lg:hidden"
      @click="sidebarOpen = false"
    />

    <!-- ===== MAIN AREA ===== -->
    <div class="lg:pl-[248px] min-h-screen flex flex-col">
      <!-- Top bar (minimal) -->
      <header class="sticky top-0 z-20 flex items-center justify-between gap-3 bg-white/80 backdrop-blur-sm border-b border-stone-200/60 px-4 sm:px-6 lg:px-8 h-14">
        <div class="flex items-center gap-3">
          <!-- Mobile hamburger -->
          <button
            type="button"
            class="lg:hidden p-1.5 text-stone-600 hover:bg-stone-100 rounded-md"
            @click="sidebarOpen = !sidebarOpen"
            aria-label="Mở menu"
          >
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M4 6h16M4 12h16M4 18h16" />
            </svg>
          </button>
          <!-- Breadcrumb-style page title -->
          <div class="flex items-center gap-2 text-sm">
            <span class="text-stone-400">PolyGas</span>
            <span class="text-stone-300">/</span>
            <span class="font-semibold text-stone-800 truncate">{{ currentPageTitle }}</span>
          </div>
        </div>

        <div class="flex items-center gap-1.5">
          <!-- Server status -->
          <div
            class="hidden md:inline-flex items-center gap-1.5 px-2 py-1 rounded text-[11px] font-medium"
            :class="isBackendConnected ? 'text-emerald-700 bg-emerald-50' : 'text-amber-700 bg-amber-50'"
          >
            <span class="w-1.5 h-1.5 rounded-full" :class="isBackendConnected ? 'bg-emerald-500' : 'bg-amber-500'"></span>
            {{ isBackendConnected ? 'Trực tuyến' : 'Ngoại tuyến' }}
          </div>

          <button
            @click="$emit('refresh'); refreshUnreadCount()"
            class="p-2 text-stone-500 hover:text-stone-700 hover:bg-stone-100 rounded-md transition-colors"
            title="Tải lại"
          >
            <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
            </svg>
          </button>

          <router-link
            v-if="hasPermission('PROFILE_VIEW')"
            to="/profile"
            class="p-2 text-stone-500 hover:text-stone-700 hover:bg-stone-100 rounded-md transition-colors"
            title="Hồ sơ"
          >
            <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" />
            </svg>
          </router-link>
        </div>
      </header>

      <!-- Content -->
      <main
        class="flex-1 w-full mx-auto px-4 sm:px-6 lg:px-8 py-5 pb-24"
        :class="wide ? 'max-w-[1600px]' : 'max-w-7xl'"
      >
        <slot />
      </main>
    </div>

    <!-- Mobile bottom nav -->
    <BottomNav :debt-count="debtCount" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import BottomNav from './BottomNav.vue'
import SidebarLink from './SidebarLink.vue'
import SidebarGroup from './SidebarGroup.vue'
import { logout } from '../../services/api.js'
import { getName, getRole, getRoleDisplayNames, getRoleNames, getUserId } from '../../stores/auth.js'
import { notificationState, refreshUnreadCount } from '../../services/notificationService.js'
import chatService from '../../services/chatService.js'
import { subscribeTopic } from '../../services/websocketService.js'
import { usePermissions } from '../../composables/usePermissions.js'

const { hasPermission, hasAnyPermission } = usePermissions()

const props = defineProps({
  isBackendConnected: { type: Boolean, default: true },
  debtCount: { type: Number, default: 0 },
  wide: { type: Boolean, default: false }
})

defineEmits(['refresh'])

const route = useRoute()
const router = useRouter()
const sidebarOpen = ref(false)

const RBAC_ROLE_LABELS = {
  OWNER: 'Chủ cửa hàng',
  ADMIN: 'Quản trị viên',
  CSKH: 'Chăm sóc khách hàng',
  SHIPPER: 'Nhân viên giao hàng',
  ACCOUNTANT: 'Kế toán',
  WAREHOUSE_MANAGER: 'Quản lý kho',
  WAREHOUSE: 'Thủ kho',
  CUSTOMER: 'Khách hàng'
}

const userName = computed(() => getName() || 'Nhân viên')
const userRole = computed(() => getRole() || 'EMPLOYEE')
const userRoleLabel = computed(() => {
  const rbacRoles = getRoleNames()
  const normalizedRoles = Array.isArray(rbacRoles)
    ? rbacRoles.map(code => String(code || '').trim().toUpperCase().replace(/^ROLE_/, '')).filter(Boolean)
    : []

  if (normalizedRoles.includes('OWNER')) {
    return RBAC_ROLE_LABELS.OWNER
  }

  // Ưu tiên tên hiển thị lấy trực tiếp từ DB (vai_tro_he_thong.ten) cho mọi vai trò động mới
  const displayNames = getRoleDisplayNames()
    .map(n => String(n || '').trim())
    .filter(Boolean)
  if (displayNames.length > 0) {
    return displayNames.join(', ')
  }

  if (normalizedRoles.length > 0) {
    return normalizedRoles
      .map(code => RBAC_ROLE_LABELS[code] || code)
      .join(', ')
  }

  const r = userRole.value
  if (r === 'ADMIN' || r === 'ROLE_ADMIN') return 'Quản trị viên'
  if (r === 'EMPLOYEE' || r === 'ROLE_EMPLOYEE') return 'Nhân viên'
  return r
})

const PAGE_TITLES = {
  '/dashboard': 'Tổng quan',
  '/orders': 'Đơn đặt gas',
  '/inventory': 'Tồn kho',
  '/suppliers': 'Nhà cung cấp',
  '/supplier-debts': 'Công nợ vỏ NCC',
  '/purchase-orders': 'Đặt hàng NCC',
  '/stocktakes': 'Kiểm kê',
  '/customers': 'Khách hàng',
  '/cskh-chat': 'Hộp thư CSKH',
  '/debts': 'Sổ nợ',
  '/expenses': 'Chi phí',
  '/users': 'Nhân sự',
  '/roles': 'Vai trò & quyền',
  '/audit-logs': 'Nhật ký kiểm toán',
  '/approvals': 'Phê duyệt vượt ngưỡng',
  '/inventory-history': 'Lịch sử biến động kho',
  '/goods-receipts': 'Phiếu nhận hàng GRN',
  '/cod-reconciliation': 'COD & Đối soát',
  '/cylinder-debts': 'Công nợ vỏ khách hàng',
  '/supplier-invoices': 'Hóa đơn nhà cung cấp',
  '/salary': 'Lương & Hoa hồng',
  '/locations': 'Vị trí shipper',
  '/storefront-settings': 'Cửa hàng 3D',
  '/notifications': 'Thông báo',
  '/profile': 'Hồ sơ',
  '/shipper/orders': 'Đơn của tôi',
  '/shipper/delivery-reports': 'Báo cáo giao gas'
}

const currentPageTitle = computed(() => {
  for (const [path, title] of Object.entries(PAGE_TITLES)) {
    if (route.path === path || route.path.startsWith(path + '/')) return title
  }
  return 'PolyGas'
})

const userInitial = computed(() => {
  const name = userName.value.trim()
  if (!name) return 'NV'
  const parts = name.split(' ')
  return parts.length > 1 ? parts[parts.length - 1].substring(0, 2).toUpperCase() : name.substring(0, 2).toUpperCase()
})

async function handleLogout() {
  await logout()
  router.push('/login')
}

watch(() => route.path, () => { sidebarOpen.value = false })

let notificationTimer = null
let unsubChatStaff = null
const chatPendingCount = ref(0)

async function refreshChatBadge() {
  if (!hasPermission('CHAT_SUPPORT')) {
    chatPendingCount.value = 0
    return
  }
  try {
    const list = await chatService.getStaffConversations()
    chatPendingCount.value = (list || []).reduce((acc, c) => {
      const unread = Number(c.unreadCount) || 0
      if (unread > 0) return acc + unread
      if (c.status === 'OPEN' && c.mode === 'WAITING_STAFF') return acc + 1
      return acc
    }, 0)
  } catch {
    // bỏ qua lỗi badge ngầm
  }
}

onMounted(() => {
  refreshUnreadCount()
  refreshChatBadge()
  notificationTimer = setInterval(() => {
    refreshUnreadCount()
    refreshChatBadge()
  }, 60000)

  if (hasPermission('CHAT_SUPPORT')) {
    unsubChatStaff = subscribeTopic('/topic/chat/staff', () => {
      refreshChatBadge()
    }, getUserId())
  }
})

onBeforeUnmount(() => {
  if (notificationTimer) clearInterval(notificationTimer)
  if (unsubChatStaff) unsubChatStaff()
})
</script>

<style scoped>
.sidebar-scroll::-webkit-scrollbar { width: 4px; }
.sidebar-scroll::-webkit-scrollbar-track { background: transparent; }
.sidebar-scroll::-webkit-scrollbar-thumb { background: rgba(255,255,255,0.08); border-radius: 2px; }
.sidebar-scroll::-webkit-scrollbar-thumb:hover { background: rgba(255,255,255,0.15); }
</style>
