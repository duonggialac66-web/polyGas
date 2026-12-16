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
        <div class="mx-auto flex h-14 w-14 items-center justify-center rounded-2xl bg-amber-50 text-amber-500">
          <ShopIcon name="shield" size="lg" />
        </div>

        <p class="mt-5 text-xs font-bold uppercase tracking-[0.2em] text-slate-400">Lỗi 403</p>
        <h1 class="mt-1 text-xl font-bold tracking-tight text-slate-900">Bạn không có quyền truy cập</h1>
        <p class="mt-2 text-sm leading-relaxed text-slate-500">
          Tài khoản của bạn không được cấp quyền để xem trang này. Nếu bạn cho rằng đây là nhầm lẫn,
          hãy liên hệ quản trị viên để được cấp quyền phù hợp.
        </p>

        <div class="mt-6 flex flex-col gap-2">
          <router-link
            :to="homePath"
            class="inline-flex items-center justify-center gap-2 rounded-lg bg-slate-900 px-4 py-2.5 text-sm font-semibold text-white transition-colors hover:bg-slate-800"
          >
            <ShopIcon name="home" size="sm" />
            <span>Về trang làm việc</span>
          </router-link>

          <button
            type="button"
            class="inline-flex items-center justify-center gap-2 rounded-lg border border-slate-200 bg-white px-4 py-2.5 text-sm font-semibold text-slate-700 transition-colors hover:bg-slate-50"
            @click="goBack"
          >
            <span>Quay lại</span>
          </button>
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
import { useRouter } from 'vue-router'
import ShopIcon from '../components/shop/ShopIcon.vue'
import { getRole } from '../stores/auth.js'

const router = useRouter()
const role = computed(() => getRole())

// Trang an toàn để quay về — không phụ thuộc permission nên sẽ không bị guard chặn lại.
const homePath = computed(() => {
  if (role.value === 'CUSTOMER' || role.value === 'ROLE_CUSTOMER') return '/shop'
  return '/notifications'
})

function goBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push(homePath.value)
  }
}
</script>
