<template>
  <div class="min-h-screen bg-slate-50 text-slate-800 font-sans">
    <header class="bg-white border-b border-slate-200 px-4 sm:px-8 py-3.5 sticky top-0 z-20">
      <div class="max-w-5xl mx-auto flex items-center justify-between">
        <div class="flex items-center gap-3">
          <div class="w-8 h-8 rounded-lg bg-slate-900 flex items-center justify-center text-white font-black text-sm">
            PG
          </div>
          <div>
            <div class="text-sm font-bold text-slate-900">PolyGas Khách Hàng</div>
            <div class="text-[11px] text-slate-500">Xin chào, {{ userName }}</div>
          </div>
        </div>

        <button
          @click="handleLogout"
          class="px-3 py-1.5 text-xs font-semibold text-rose-600 hover:bg-rose-50 border border-rose-200 rounded-lg transition-colors"
        >
          Đăng xuất
        </button>
      </div>
    </header>

    <main class="max-w-5xl mx-auto px-4 sm:px-8 py-6 space-y-5">
      <div class="bg-white border border-slate-200 rounded-xl p-5 shadow-2xs">
        <div class="flex items-center justify-between gap-3 flex-wrap">
          <div>
            <h1 class="text-base font-bold text-slate-900">Danh Mục Bình Gas PolyGas</h1>
            <p class="text-xs text-slate-500 mt-0.5">
              Tài khoản khách hàng đã đăng nhập thành công. Giao diện đặt đơn trực tuyến sẽ được mở rộng hoàn chỉnh ở Giai đoạn 2.
            </p>
          </div>
          <span class="px-2.5 py-1 rounded-md text-[11px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200">
            CUSTOMER PORTAL
          </span>
        </div>
      </div>

      <div v-if="loading" class="text-center py-8 text-xs text-slate-500">
        Đang tải danh mục sản phẩm...
      </div>

      <div v-else class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div
          v-for="item in catalog"
          :key="item.inventoryId"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs flex flex-col justify-between"
        >
          <div>
            <div class="flex items-center justify-between mb-2">
              <span class="text-xs font-bold text-slate-900">{{ item.containerType }}</span>
              <span
                class="px-2 py-0.5 rounded text-[10px] font-semibold"
                :class="item.inStock ? 'bg-emerald-50 text-emerald-700' : 'bg-rose-50 text-rose-700'"
              >
                {{ item.inStock ? 'Còn hàng' : 'Tạm hết' }}
              </span>
            </div>
            <p class="text-[11px] text-slate-500 mb-3">
              {{ item.description || 'Bình gas chính hãng đạt chuẩn an toàn PolyGas' }}
            </p>
          </div>

          <div class="pt-3 border-t border-slate-100">
            <div class="text-[10px] text-slate-400">
              {{ item.customerPrice != null ? 'Giá ưu đãi riêng của bạn' : 'Giá tham khảo từ' }}
            </div>
            <div class="text-sm font-bold font-mono text-slate-900 mt-0.5">
              {{ formatCurrency(item.effectivePrice) }}
            </div>
          </div>
        </div>
      </div>
    </main>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import apiClient, { clearAuthStorage } from '../services/api.js'

const router = useRouter()
const userName = computed(() => localStorage.getItem('name') || 'Khách hàng')
const catalog = ref([])
const loading = ref(false)

function formatCurrency(val) {
  if (val === undefined || val === null) return 'Liên hệ'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val)
}

function handleLogout() {
  clearAuthStorage()
  router.push('/login')
}

onMounted(async () => {
  loading.value = true
  try {
    const res = await apiClient.get('/public/catalog')
    catalog.value = res?.data || res || []
  } catch (err) {
    console.error('Lỗi tải catalog:', err)
  } finally {
    loading.value = false
  }
})
</script>
