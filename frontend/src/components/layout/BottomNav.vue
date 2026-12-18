<template>
  <nav class="fixed bottom-0 inset-x-0 bg-white border-t border-slate-200 z-40 py-1.5 px-4 shadow-sm md:hidden">
    <!-- MENU DÀNH CHO USER CÓ QUYỀN -->
    <div class="max-w-md mx-auto grid gap-1 items-center" :style="{ gridTemplateColumns: `repeat(${visibleTabsCount}, minmax(0, 1fr))` }">
      <!-- Tab: Tổng Quan -->
      <router-link
        v-if="hasPermission('DASHBOARD_VIEW')"
        to="/dashboard"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/dashboard') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M3 12l2-2m0 0l7-7 7 7M5 10v10a1 1 0 001 1h3m10-11l2 2m-2-2v10a1 1 0 01-1 1h-3m-6 0a1 1 0 001-1v-4a1 1 0 011-1h2a1 1 0 011 1v4a1 1 0 001 1m-6 0h6" />
        </svg>
        <span class="text-[10px] tracking-tight">Tổng Quan</span>
      </router-link>

      <!-- Tab: Đơn Khách / Đơn của tôi -->
      <router-link
        v-if="canViewSalesOrders || canViewOwnDeliveries"
        :to="ordersTarget"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive(ordersTarget) 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2" />
        </svg>
        <span class="text-[10px] tracking-tight">{{ ordersLabel }}</span>
      </router-link>

      <!-- Tab: Khách Hàng -->
      <router-link
        v-if="hasPermission('CUSTOMER_VIEW')"
        to="/customers"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/customers') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" />
          <path stroke-linecap="round" stroke-linejoin="round" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" />
        </svg>
        <span class="text-[10px] tracking-tight">Khách</span>
      </router-link>

      <!-- Tab: Kho Gas -->
      <router-link
        v-if="hasPermission('INVENTORY_VIEW')"
        to="/inventory"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/inventory') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
        </svg>
        <span class="text-[10px] tracking-tight">Kho</span>
      </router-link>

      <!-- Tab: Sổ Nợ -->
      <router-link
        v-if="hasPermission('CUSTOMER_CREDIT_VIEW')"
        to="/debts"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group relative"
        :class="isActive('/debts') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <div class="relative">
          <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M12 8c-1.657 0-3 .895-3 2s1.343 2 3 2 3 .895 3 2-1.343 2-3 2m0-8c1.11 0 2.08.402 2.599 1M12 8V7m0 1v8m0 0v1m0-1c-1.11 0-2.08-.402-2.599-1M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          <span v-if="debtCount > 0" class="absolute -top-1 -right-2 px-1.5 py-0.2 bg-rose-600 text-white text-[9px] font-bold rounded-full leading-tight">
            {{ debtCount }}
          </span>
        </div>
        <span class="text-[10px] tracking-tight">Nợ</span>
      </router-link>

      <!-- Tab: Chi Phí -->
      <router-link
        v-if="hasPermission('EXPENSE_MANAGE')"
        to="/expenses"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/expenses') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M17 9V7a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2m2 4h10a2 2 0 002-2v-6a2 2 0 00-2-2H9a2 2 0 00-2 2v6a2 2 0 002 2zm7-5a2 2 0 11-4 0 2 2 0 014 0z" />
        </svg>
        <span class="text-[10px] tracking-tight">Chi Phí</span>
      </router-link>

      <!-- Tab: Báo Cáo Giao Gas -->
      <router-link
        v-if="hasPermission('DELIVERY_REPORT_VIEW')"
        :to="reportsTarget"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive(reportsTarget) 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M9 17v-6m3 6v-4m3 4V7M5 21h14a2 2 0 002-2V5a2 2 0 00-2-2H5a2 2 0 00-2 2v14a2 2 0 002 2z" />
        </svg>
        <span class="text-[10px] tracking-tight">Báo cáo</span>
      </router-link>

      <!-- Tab: Cửa Hàng 3D (chỉ admin) -->
      <router-link
        v-if="hasPermission('STOREFRONT_SETTING_MANAGE')"
        to="/storefront-settings"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/storefront-settings') 
          ? 'text-orange-700 font-bold bg-orange-50' 
          : 'text-slate-600 hover:text-orange-700 hover:bg-orange-50/60'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M3 9l9-6 9 6v11a2 2 0 01-2 2H5a2 2 0 01-2-2z" />
        </svg>
        <span class="text-[10px] tracking-tight">Cửa Hàng</span>
      </router-link>

      <!-- Tab: Thông báo (mọi tài khoản đã đăng nhập) -->
      <router-link
        to="/notifications"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/notifications') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <span class="relative">
          <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M15 17h5l-1.405-1.405A2.032 2.032 0 0118 14.158V11a6.002 6.002 0 00-4-5.659V5a2 2 0 10-4 0v.341C7.67 6.165 6 8.388 6 11v3.159c0 .538-.214 1.055-.595 1.436L4 17h5m6 0v1a3 3 0 11-6 0v-1m6 0H9" />
          </svg>
          <span v-if="notificationState.unreadCount > 0" class="absolute -top-1 -right-2 min-w-[15px] px-1 bg-rose-600 text-white text-[9px] font-bold rounded-full leading-tight text-center">
            {{ notificationState.unreadCount > 99 ? '99+' : notificationState.unreadCount }}
          </span>
        </span>
        <span class="text-[10px] tracking-tight">Thông báo</span>
      </router-link>
    </div>
  </nav>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import { usePermissions } from '../../composables/usePermissions.js'
import { notificationState } from '../../services/notificationService.js'

defineProps({
  debtCount: {
    type: Number,
    default: 0
  }
})

const route = useRoute()
const { hasPermission } = usePermissions()

// Tab đơn hàng: hiển thị theo quyền thực tế, không dựa vào vai trò legacy
const canViewSalesOrders = computed(() => hasPermission('SALES_ORDER_VIEW'))
const canViewOwnDeliveries = computed(() => hasPermission('DRIVER_OWN_DELIVERIES_VIEW'))
const ordersTarget = computed(() => (canViewSalesOrders.value ? '/orders' : '/shipper/orders'))
const ordersLabel = computed(() => (canViewSalesOrders.value ? 'Đơn Khách' : 'Đơn Tôi'))
const reportsTarget = computed(() => (canViewSalesOrders.value ? '/admin/delivery-reports' : '/shipper/delivery-reports'))

// Count visible tabs dynamically
const visibleTabsCount = computed(() => {
  let count = 0
  if (hasPermission('DASHBOARD_VIEW')) count++
  if (canViewSalesOrders.value || canViewOwnDeliveries.value) count++
  if (hasPermission('CUSTOMER_VIEW')) count++
  if (hasPermission('INVENTORY_VIEW')) count++
  if (hasPermission('CUSTOMER_CREDIT_VIEW')) count++
  if (hasPermission('EXPENSE_MANAGE')) count++
  if (hasPermission('DELIVERY_REPORT_VIEW')) count++
  if (hasPermission('STOREFRONT_SETTING_MANAGE')) count++
  count++ // Thông báo luôn hiển thị
  return Math.max(count, 4) // Minimum 4 columns
})

function isActive(path) {
  return route.path === path || route.path.startsWith(path + '/')
}
</script>
