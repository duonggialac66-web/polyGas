<template>
  <div class="min-h-screen bg-slate-50 text-slate-800 flex flex-col font-sans selection:bg-slate-800 selection:text-white">
    <!-- Corporate Top Navigation Bar -->
    <header class="sticky top-0 z-30 bg-white border-b border-slate-200 px-4 sm:px-8 py-3">
      <div class="max-w-7xl mx-auto flex items-center justify-between gap-3">
        <!-- Logo & Enterprise Brand -->
        <div class="flex items-center gap-3 shrink-0">
          <div class="w-8 h-8 rounded-lg bg-slate-900 flex items-center justify-center text-white font-black text-sm tracking-wider">
            PG
          </div>
          <div>
            <div class="flex items-center gap-2">
              <span class="text-sm font-bold tracking-tight text-slate-900">PolyGas</span>
              <span class="px-1.5 py-0.5 rounded text-[10px] font-semibold tracking-wider uppercase bg-slate-100 text-slate-600 border border-slate-200">Enterprise</span>
            </div>
            <p class="text-[11px] text-slate-500 font-medium">Hệ Thống Quản Trị Vận Hành Gas</p>
          </div>
        </div>

        <!-- Center: Quick Navigation for Desktop/Admin (cuộn ngang khi màn hình hẹp) -->
        <nav class="hidden md:flex flex-1 mx-2 items-center gap-1 min-w-0 overflow-x-auto whitespace-nowrap text-xs font-semibold text-slate-600">
          <template v-if="isAdmin">
            <router-link to="/dashboard" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Tổng Quan
            </router-link>
            <router-link to="/orders" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Đơn Khách
            </router-link>
            <router-link to="/inventory" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Kho Gas
            </router-link>
            <router-link to="/suppliers" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors inline-flex items-center gap-1" active-class="text-slate-900 bg-slate-100 font-bold">
              <span>Nhà Cung Cấp</span>
              <span
                v-if="cylinderDebtState.supplierDebtsCount > 0"
                class="px-1.5 py-0.2 rounded-full bg-rose-100 text-rose-700 text-[10px] font-bold"
                title="Số nhà cung cấp đang nợ vỏ"
              >{{ cylinderDebtState.supplierDebtsCount }}</span>
            </router-link>
            <router-link to="/purchase-orders" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Đặt Hàng NCC
            </router-link>
            <router-link to="/stocktakes" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Kiểm Kê
            </router-link>
            <router-link to="/admin/view_report" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Đối Soát
            </router-link>
            <router-link to="/users" class="px-2.5 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Nhân Sự
            </router-link>
            <router-link to="/salary" class="px-2.5 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Lương
            </router-link>
            <router-link to="/employment" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Giao Hàng
            </router-link>
            <router-link to="/locations" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Vị Trí
            </router-link>
            <router-link to="/customers" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors inline-flex items-center gap-1" active-class="text-slate-900 bg-slate-100 font-bold">
              <span>Khách Hàng</span>
              <span
                v-if="cylinderDebtState.customerDebtsCount > 0"
                class="px-1.5 py-0.2 rounded-full bg-amber-100 text-amber-800 text-[10px] font-bold"
                title="Số khách hàng đang giữ vỏ"
              >{{ cylinderDebtState.customerDebtsCount }}</span>
            </router-link>
            <router-link to="/customer-prices" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Giá Riêng
            </router-link>
            <router-link to="/expenses" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Chi Phí
            </router-link>
            <router-link to="/change-logs" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Nhật Ký
            </router-link>
          </template>
          <template v-else>
            <router-link to="/orders" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Đơn Khách
            </router-link>
            <router-link to="/employment" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Báo Cáo Giao Gas
            </router-link>
            <router-link to="/locations" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Vị Trí
            </router-link>
            <router-link to="/customers" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors inline-flex items-center gap-1" active-class="text-slate-900 bg-slate-100 font-bold">
              <span>Danh Bạ Khách</span>
              <span
                v-if="cylinderDebtState.customerDebtsCount > 0"
                class="px-1.5 py-0.2 rounded-full bg-amber-100 text-amber-800 text-[10px] font-bold"
              >{{ cylinderDebtState.customerDebtsCount }}</span>
            </router-link>
            <router-link to="/debts" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Sổ Nợ Cần Thu
            </router-link>
            <router-link to="/expenses" class="px-3 py-1.5 rounded-md hover:text-slate-900 hover:bg-slate-100 transition-colors" active-class="text-slate-900 bg-slate-100 font-bold">
              Chi Phí Vận Hành
            </router-link>
          </template>
        </nav>

        <!-- Right: Status & User Info -->
        <div class="flex items-center gap-3 shrink-0">
          <!-- Backend Connection Badge -->
          <div 
            class="hidden sm:inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-xs font-medium border"
            :class="isBackendConnected 
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200' 
              : 'bg-amber-50 text-amber-700 border-amber-200'"
          >
            <span class="w-1.5 h-1.5 rounded-full" :class="isBackendConnected ? 'bg-emerald-600' : 'bg-amber-500'"></span>
            <span>{{ isBackendConnected ? 'Máy chủ: Đang hoạt động' : 'Máy chủ: Ngoại tuyến' }}</span>
          </div>

          <!-- Notification Bell -->
          <router-link
            to="/notifications"
            class="relative p-1.5 text-slate-500 hover:text-slate-800 hover:bg-slate-100 rounded-lg transition-colors border border-slate-200"
            title="Thông báo"
          >
            <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M15 17h5l-1.4-1.4A2 2 0 0118 14.2V11a6 6 0 10-12 0v3.2c0 .53-.21 1.04-.59 1.41L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9" />
            </svg>
            <span
              v-if="notificationState.unreadCount > 0"
              class="absolute -top-1.5 -right-1.5 min-w-[16px] h-4 px-1 rounded-full bg-rose-600 text-white text-[10px] leading-4 font-bold text-center"
            >
              {{ notificationState.unreadCount > 99 ? '99+' : notificationState.unreadCount }}
            </span>
          </router-link>

          <!-- Refresh Button -->
          <button 
            @click="$emit('refresh'); refreshUnreadCount(); refreshCylinderDebtCounts()" 
            class="p-1.5 text-slate-500 hover:text-slate-800 hover:bg-slate-100 rounded-lg transition-colors border border-slate-200" 
            title="Tải lại dữ liệu"
          >
            <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
            </svg>
          </button>

          <!-- User Profile & Logout -->
          <div class="flex items-center gap-2.5 pl-3 border-l border-slate-200">
            <router-link
              to="/profile"
              class="flex items-center gap-2 rounded-lg px-1 py-0.5 hover:bg-slate-100 transition-colors"
              title="Hồ sơ cá nhân & đổi mật khẩu"
            >
              <div class="w-7 h-7 rounded-md bg-slate-900 text-white flex items-center justify-center font-bold text-xs">
                {{ userInitial }}
              </div>
              <div class="hidden sm:block text-left">
                <div class="text-xs font-semibold text-slate-800 leading-tight">{{ userName }}</div>
                <div class="text-[10px] text-slate-500 font-mono">{{ userRole }}</div>
              </div>
            </router-link>
            <button 
              @click="handleLogout"
              class="p-1.5 text-slate-500 hover:text-rose-600 hover:bg-rose-50 rounded-lg transition-colors ml-1"
              title="Đăng xuất khỏi hệ thống"
            >
              <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                <path stroke-linecap="round" stroke-linejoin="round" d="M17 16l4-4m0 0l-4-4m4 4H7m6 4v1a3 3 0 01-3 3H6a3 3 0 01-3-3V7a3 3 0 013-3h4a3 3 0 013 3v1" />
              </svg>
            </button>
          </div>
        </div>
      </div>
    </header>

    <!-- Main Workspace -->
    <main class="flex-1 w-full mx-auto px-4 sm:px-8 py-6 pb-24" :class="wide ? 'max-w-7xl' : 'max-w-6xl'">
      <slot />
    </main>

    <!-- Professional Bottom Navigation for Mobile / Quick Access -->
    <BottomNav :debt-count="debtCount" />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import BottomNav from './BottomNav.vue'
import { clearAuthStorage } from '../../services/api.js'
import { notificationState, refreshUnreadCount } from '../../services/notificationService.js'
import { cylinderDebtState, refreshCylinderDebtCounts } from '../../services/reportService.js'

defineProps({
  isBackendConnected: {
    type: Boolean,
    default: true
  },
  debtCount: {
    type: Number,
    default: 0
  },
  wide: {
    type: Boolean,
    default: false
  }
})

defineEmits(['refresh'])

const router = useRouter()

// Tên hiển thị là ref để cập nhật ngay sau khi người dùng sửa hồ sơ ở /profile
const userName = ref(localStorage.getItem('name') || 'Nhân viên')
const userRole = computed(() => localStorage.getItem('role') || 'EMPLOYEE')
const isAdmin = computed(() => userRole.value === 'ADMIN' || userRole.value === 'ROLE_ADMIN')

function syncProfileName() {
  userName.value = localStorage.getItem('name') || 'Nhân viên'
}

const userInitial = computed(() => {
  const name = userName.value.trim()
  if (!name) return 'NV'
  const parts = name.split(' ')
  return parts.length > 1 ? parts[parts.length - 1].substring(0, 2).toUpperCase() : name.substring(0, 2).toUpperCase()
})

function handleLogout() {
  clearAuthStorage()
  router.push('/login')
}

// Đồng bộ badge thông báo: lúc mở layout + mỗi 60s (nhẹ, không cần websocket)
let notificationTimer = null

onMounted(() => {
  refreshUnreadCount()
  refreshCylinderDebtCounts()
  notificationTimer = setInterval(() => {
    refreshUnreadCount()
    refreshCylinderDebtCounts()
  }, 60000)
  window.addEventListener('profile-updated', syncProfileName)
})

onBeforeUnmount(() => {
  if (notificationTimer) clearInterval(notificationTimer)
  window.removeEventListener('profile-updated', syncProfileName)
})
</script>
