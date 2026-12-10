<template>
  <nav class="fixed bottom-0 inset-x-0 bg-white border-t border-slate-200 z-40 py-1.5 px-4 shadow-sm md:hidden">
    <!-- MENU DÀNH CHO ADMIN -->
    <div v-if="isAdmin" class="max-w-md mx-auto grid grid-cols-5 gap-1 items-center">
      <!-- Admin Tab 1: Tổng Quan -->
      <router-link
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

      <!-- Admin Tab 2: Đơn Khách -->
      <router-link
        to="/orders"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/orders') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2" />
        </svg>
        <span class="text-[10px] tracking-tight">Đơn Khách</span>
      </router-link>

      <!-- Admin Tab 3: Kho Gas -->
      <router-link
        to="/inventory"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/inventory') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
        </svg>
        <span class="text-[10px] tracking-tight">Kho Gas</span>
      </router-link>

      <!-- Admin Tab 4: Khách Hàng -->
      <router-link
        to="/customers"
        class="flex flex-col items-center py-1.5 px-1 rounded-lg transition-colors duration-150 group"
        :class="isActive('/customers') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M17 20h5v-2a3 3 0 00-5.356-1.857M17 20H7m10 0v-2c0-.656-.126-1.283-.356-1.857M7 20H2v-2a3 3 0 015.356-1.857M7 20v-2c0-.656.126-1.283.356-1.857m0 0a5.002 5.002 0 019.288 0M15 7a3 3 0 11-6 0 3 3 0 016 0z" />
        </svg>
        <span class="text-[10px] tracking-tight">Khách Hàng</span>
      </router-link>

      <!-- Admin Tab 5: Cửa Hàng 3D -->
      <router-link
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
    </div>

    <!-- MENU DÀNH CHO NHÂN VIÊN (SHIPPER/EMPLOYEE) THEO ĐÚNG SRS -->
    <div v-else class="max-w-md mx-auto grid grid-cols-4 gap-1 items-center">
      <!-- Employee Tab 1: Đơn Khách -->
      <router-link
        to="/orders"
        class="flex flex-col items-center py-1.5 px-2 rounded-lg transition-colors duration-150 group"
        :class="isActive('/orders') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M9 5H7a2 2 0 00-2 2v12a2 2 0 002 2h10a2 2 0 002-2V7a2 2 0 00-2-2h-2M9 5a2 2 0 002 2h2a2 2 0 002-2M9 5a2 2 0 012-2h2a2 2 0 012 2" />
        </svg>
        <span class="text-[11px] tracking-tight">Đơn Khách</span>
      </router-link>

      <!-- Employee Tab 2: Danh Bạ Khách Hàng -->
      <router-link
        to="/customers"
        class="flex flex-col items-center py-1.5 px-2 rounded-lg transition-colors duration-150 group"
        :class="isActive('/customers') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M17.657 16.657L13.414 20.9a1.998 1.998 0 01-2.827 0l-4.244-4.243a8 8 0 1111.314 0z" />
          <path stroke-linecap="round" stroke-linejoin="round" d="M15 11a3 3 0 11-6 0 3 3 0 016 0z" />
        </svg>
        <span class="text-[11px] tracking-tight">Khách Hàng</span>
      </router-link>

      <!-- Employee Tab 3: Kho Gas -->
      <router-link
        to="/inventory"
        class="flex flex-col items-center py-1.5 px-2 rounded-lg transition-colors duration-150 group"
        :class="isActive('/inventory') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M20 7l-8-4-8 4m16 0l-8 4m8-4v10l-8 4m0-10L4 7m8 4v10M4 7v10l8 4" />
        </svg>
        <span class="text-[11px] tracking-tight">Kho Gas</span>
      </router-link>

      <!-- Employee Tab 4: Chi Phí Vận Hành -->
      <router-link
        to="/expenses"
        class="flex flex-col items-center py-1.5 px-2 rounded-lg transition-colors duration-150 group"
        :class="isActive('/expenses') 
          ? 'text-slate-900 font-bold bg-slate-100' 
          : 'text-slate-600 hover:text-slate-900 hover:bg-slate-50'"
      >
        <svg class="w-5 h-5 mb-0.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M17 9V7a2 2 0 00-2-2H5a2 2 0 00-2 2v6a2 2 0 002 2h2m2 4h10a2 2 0 002-2v-6a2 2 0 00-2-2H9a2 2 0 00-2 2v6a2 2 0 002 2zm7-5a2 2 0 11-4 0 2 2 0 014 0z" />
        </svg>
        <span class="text-[11px] tracking-tight">Chi Phí</span>
      </router-link>
    </div>
  </nav>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const userRole = computed(() => localStorage.getItem('role') || 'EMPLOYEE')
const isAdmin = computed(() => userRole.value === 'ADMIN' || userRole.value === 'ROLE_ADMIN')

function isActive(path) {
  return route.path === path || route.path.startsWith(path + '/')
}
</script>
