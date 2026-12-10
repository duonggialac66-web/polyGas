<template>
  <div class="flex min-h-screen flex-col bg-slate-50 text-slate-800">
    <header class="border-b border-slate-200 bg-white">
      <div class="mx-auto flex h-14 w-full max-w-5xl items-center gap-3 px-4 sm:px-6">
        <span class="flex h-8 w-8 items-center justify-center rounded-lg bg-slate-900 text-xs font-black tracking-wider text-white">
          PG
        </span>
        <span class="text-sm font-bold tracking-tight text-slate-900">PolyGas</span>
        <span class="rounded border border-slate-200 bg-slate-100 px-1.5 py-0.5 text-[10px] font-semibold uppercase tracking-wider text-slate-600">
          Enterprise
        </span>
      </div>
    </header>

    <main class="flex flex-1 items-center justify-center px-4 py-12">
      <div class="w-full max-w-md rounded-2xl border border-slate-200 bg-white p-8 text-center shadow-sm">
        <div class="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-slate-100 text-slate-500">
          <ShopIcon name="search" size="lg" />
        </div>

        <p class="mt-5 text-xs font-bold uppercase tracking-[0.2em] text-slate-400">Lỗi 404</p>
        <h1 class="mt-1 text-xl font-bold tracking-tight text-slate-900">Không tìm thấy trang này</h1>
        <p class="mt-2 text-sm leading-relaxed text-slate-500">
          Đường dẫn bạn mở không tồn tại hoặc đã được thay đổi. Hãy quay về trang làm việc chính để tiếp tục.
        </p>

        <div class="mt-6 flex flex-col gap-2">
          <router-link
            :to="homePath"
            class="inline-flex items-center justify-center gap-2 rounded-lg bg-slate-900 px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-slate-800"
          >
            <ShopIcon name="home" size="sm" />
            <span>Về trang chủ</span>
          </router-link>

          <router-link
            v-if="isCustomer"
            to="/shop/orders"
            class="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 transition-colors hover:bg-slate-50"
          >
            <ShopIcon name="receipt" size="sm" />
            <span>Đơn gas của tôi</span>
          </router-link>

          <router-link
            v-else-if="isLoggedIn"
            to="/shipper/orders"
            class="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 transition-colors hover:bg-slate-50"
          >
            <ShopIcon name="clipboard" size="sm" />
            <span>Đơn của tôi</span>
          </router-link>

          <router-link
            v-else
            to="/login"
            class="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 transition-colors hover:bg-slate-50"
          >
            <ShopIcon name="user" size="sm" />
            <span>Đăng nhập</span>
          </router-link>
        </div>
      </div>
    </main>

    <footer class="border-t border-slate-200 bg-white py-4 text-center text-[11px] text-slate-400">
      PolyGas Enterprise · Hệ thống quản trị vận hành gas
    </footer>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import { isLoggedIn as hasSession } from '../services/api.js'
import { getRole } from '../stores/auth.js'

const isLoggedIn = computed(() => hasSession())
const role = computed(() => getRole())
const isCustomer = computed(() => role.value === 'CUSTOMER' || role.value === 'ROLE_CUSTOMER')

const homePath = computed(() => {
  if (!isLoggedIn.value) return '/shop'
  if (isCustomer.value) return '/shop'
  if (role.value === 'ADMIN' || role.value === 'ROLE_ADMIN') return '/dashboard'
  return '/shipper/orders'
})
</script>
