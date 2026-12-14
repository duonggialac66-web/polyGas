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
          <p class="text-[11px] text-stone-500 leading-tight truncate">{{ isAdmin ? 'Quản trị vận hành' : 'Giao hàng & vận hành' }}</p>
        </div>
      </div>

      <!-- Navigation -->
      <nav class="flex-1 overflow-y-auto px-3 pb-4 sidebar-scroll" aria-label="Menu chính">
        <template v-if="isAdmin">
          <!-- Tổng Quan (standalone) -->
          <SidebarLink to="/dashboard" icon="dashboard" label="Tổng quan" />

          <SidebarGroup title="Bán hàng">
            <SidebarLink to="/orders" icon="clipboard" label="Đơn đặt gas" />
            <SidebarLink to="/shippers" icon="truck" label="Quản lý shipper" />
            <SidebarLink to="/customers" icon="users" label="Khách hàng" />
            <SidebarLink to="/debts" icon="wallet" label="Sổ nợ" :badge="debtCount || null" />
          </SidebarGroup>

          <SidebarGroup title="Kho & Nhà cung cấp">
            <SidebarLink to="/inventory" icon="cube" label="Tồn kho & Sản phẩm" />
            <SidebarLink to="/purchase-orders" icon="cart" label="Đặt hàng NCC" />
            <SidebarLink to="/suppliers" icon="building" label="Nhà cung cấp" />
            <SidebarLink to="/supplier-debts" icon="arrow-left-right" label="Công nợ vỏ NCC" />
            <SidebarLink to="/stocktakes" icon="checklist" label="Kiểm kê kho" />
          </SidebarGroup>

          <SidebarGroup title="Tài chính">
            <SidebarLink to="/expenses" icon="cash" label="Chi phí vận hành" />
          </SidebarGroup>

          <SidebarGroup title="Nhân sự & Hệ thống">
            <SidebarLink to="/users" icon="shield" label="Nhân sự & Phân quyền" />
            <SidebarLink to="/salary" icon="cash" label="Lương & Hoa hồng" />
            <SidebarLink to="/locations" icon="map" label="Vị trí shipper" />
            <SidebarLink to="/storefront-settings" icon="store" label="Cửa hàng 3D" highlight />
            <SidebarLink to="/notifications" icon="bell" label="Thông báo" :badge="notificationState.unreadCount || null" />
          </SidebarGroup>
        </template>

        <template v-else>
          <SidebarLink to="/shipper/work" icon="truck" label="Công việc của tôi" />
          <SidebarLink to="/shipper/orders" icon="clipboard" label="Đơn được phân công" />
          <SidebarLink to="/shipper/delivery-reports" icon="checklist" label="Báo cáo giao gas" />
          <SidebarLink to="/customers" icon="users" label="Khách hàng" />
          <SidebarLink to="/debts" icon="wallet" label="Sổ nợ" :badge="debtCount || null" />
          <SidebarLink to="/expenses" icon="cash" label="Chi phí" />
          <SidebarLink to="/inventory" icon="cube" label="Kho gas" />
          <SidebarLink to="/notifications" icon="bell" label="Thông báo" :badge="notificationState.unreadCount || null" />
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
            class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-md p-2 text-stone-500 hover:text-rose-400 hover:bg-stone-800 transition-colors"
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
      <header class="sticky top-0 z-20 flex items-center justify-between gap-3 bg-white/80 backdrop-blur-sm border-b border-stone-200/60 px-4 sm:px-6 h-14">
        <div class="flex min-w-0 flex-1 items-center gap-3">
          <!-- Mobile hamburger -->
          <button
            type="button"
            class="lg:hidden shrink-0 inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-md p-2 text-stone-600 hover:bg-stone-100"
            @click="sidebarOpen = !sidebarOpen"
            aria-label="Mở menu"
          >
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M4 6h16M4 12h16M4 18h16" />
            </svg>
          </button>
          <!-- Breadcrumb-style page title -->
          <div class="flex min-w-0 items-center gap-2 text-sm">
            <span class="shrink-0 text-stone-400">PolyGas</span>
            <span class="shrink-0 text-stone-300">/</span>
            <span class="min-w-0 font-semibold text-stone-800 truncate">{{ currentPageTitle }}</span>
          </div>
        </div>

        <div class="flex shrink-0 items-center gap-1.5">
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
            class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-md p-2 text-stone-500 hover:text-stone-700 hover:bg-stone-100 transition-colors"
            title="Tải lại"
          >
            <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
            </svg>
          </button>

          <router-link
            to="/profile"
            class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-md p-2 text-stone-500 hover:text-stone-700 hover:bg-stone-100 transition-colors"
            title="Hồ sơ"
          >
            <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M16 7a4 4 0 11-8 0 4 4 0 018 0zM12 14a7 7 0 00-7 7h14a7 7 0 00-7-7z" />
            </svg>
          </router-link>
        </div>
      </header>

      <!-- Content -->
      <main class="flex-1 px-4 sm:px-6 py-5 pb-24" :class="wide ? 'max-w-6xl' : 'max-w-5xl'">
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
import { authState, getName, getRole } from '../../stores/auth.js'
import { notificationState, refreshUnreadCount } from '../../services/notificationService.js'

const props = defineProps({
  isBackendConnected: { type: Boolean, default: true },
  debtCount: { type: Number, default: 0 },
  wide: { type: Boolean, default: false }
})

defineEmits(['refresh'])

const route = useRoute()
const router = useRouter()
const sidebarOpen = ref(false)
const loggingOut = ref(false)

// Giữ lại tên/vai trò gần nhất để giao diện không nháy sang menu nhân viên trong lúc
// authState.user bị xóa trước khi điều hướng sang /login sau khi đăng xuất.
const lastKnownUser = ref({ name: getName(), role: getRole() })
watch(
  () => authState.user,
  (user) => {
    if (user && (user.role || user.name || user.username)) {
      lastKnownUser.value = {
        name: user.name || user.username || '',
        role: user.role || ''
      }
    }
  }
)

const userName = computed(() => getName() || lastKnownUser.value.name || 'Nhân viên')
const userRole = computed(() => getRole() || lastKnownUser.value.role || 'EMPLOYEE')
const isAdmin = computed(() => userRole.value === 'ADMIN' || userRole.value === 'ROLE_ADMIN')
const userRoleLabel = computed(() => {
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
  '/debts': 'Sổ nợ',
  '/expenses': 'Chi phí',
  '/users': 'Nhân sự',
  '/salary': 'Lương & Hoa hồng',
  '/locations': 'Vị trí shipper',
  '/storefront-settings': 'Cửa hàng 3D',
  '/notifications': 'Thông báo',
  '/profile': 'Hồ sơ',
  '/shippers': 'Quản lý shipper',
  '/shipper/work': 'Công việc của tôi',
  '/shipper/orders': 'Đơn được phân công',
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
  if (loggingOut.value) return
  loggingOut.value = true
  try {
    await logout()
    await router.replace('/login')
  } finally {
    loggingOut.value = false
  }
}

watch(() => route.path, () => { sidebarOpen.value = false })

let notificationTimer = null

onMounted(() => {
  refreshUnreadCount()
  notificationTimer = setInterval(refreshUnreadCount, 60000)
})

onBeforeUnmount(() => {
  if (notificationTimer) clearInterval(notificationTimer)
})
</script>

<style scoped>
.sidebar-scroll::-webkit-scrollbar { width: 4px; }
.sidebar-scroll::-webkit-scrollbar-track { background: transparent; }
.sidebar-scroll::-webkit-scrollbar-thumb { background: rgba(255,255,255,0.08); border-radius: 2px; }
.sidebar-scroll::-webkit-scrollbar-thumb:hover { background: rgba(255,255,255,0.15); }
</style>
