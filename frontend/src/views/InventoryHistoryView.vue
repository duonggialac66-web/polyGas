<template>
  <EmployeeLayout :wide="true" @refresh="fetchTransactions">
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Lịch Sử Biến Động Kho</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Nhật ký kho</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Tra cứu toàn bộ giao dịch nhập, xuất, điều chỉnh, kiểm kê và hoàn hàng theo loại bình, chứng từ.</p>
      </div>
      <router-link
        to="/inventory"
        class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors self-start sm:self-auto"
      >
        &larr; Về quản lý kho
      </router-link>
    </div>

    <div v-if="toast.message" class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-4 py-2.5 text-xs" :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'">
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng bản ghi</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ page.totalElements }} <span class="text-xs font-normal text-slate-500">dòng</span></div>
        <div class="text-[10px] text-slate-400 mt-1">Khớp bộ lọc hiện tại</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Nhập kho (trang)</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">{{ countOnPage('IMPORT') }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Giao dịch tăng tồn</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-rose-700 uppercase mb-1">Xuất kho (trang)</div>
        <div class="text-2xl font-bold font-mono text-rose-700">{{ countOnPage('EXPORT') }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Giao dịch giảm tồn</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Điều chỉnh / Kiểm kê (trang)</div>
        <div class="text-2xl font-bold font-mono text-amber-700">{{ countOnPage('ADJUST') + countOnPage('STOCKTAKE') }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Đối chiếu tồn thực tế</div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col lg:flex-row lg:items-end gap-2">
      <label class="flex flex-col gap-1 flex-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Loại bình</span>
        <input v-model="filters.containerType" @keyup.enter="applyFilter" type="text" placeholder="VD: Bình 12kg Đỏ" class="px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white" />
      </label>
      <label class="flex flex-col gap-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Loại giao dịch</span>
        <select v-model="filters.type" @change="applyFilter" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 text-slate-700">
          <option value="">Tất cả</option>
          <option v-for="(meta, key) in INVENTORY_TX_TYPE_META" :key="key" :value="key">{{ meta.label }}</option>
        </select>
      </label>
      <label class="flex flex-col gap-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Từ ngày</span>
        <input v-model="filters.from" @change="applyFilter" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800" />
      </label>
      <label class="flex flex-col gap-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Đến ngày</span>
        <input v-model="filters.to" @change="applyFilter" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800" />
      </label>
      <button @click="resetFilters" class="px-3 py-1.5 text-[11px] font-semibold text-slate-600 hover:text-slate-900 border border-slate-200 hover:bg-slate-50 rounded-lg transition-colors">Xoá lọc</button>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải nhật ký kho...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="transactions.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa có giao dịch kho nào</p>
      <p class="text-xs text-slate-500 mt-1">Nhật ký sẽ tự động ghi nhận khi nhập hàng, giao hàng hoặc kiểm kê.</p>
    </div>

    <!-- Table -->
    <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Thời gian</th>
              <th class="py-2.5 px-4">Loại bình</th>
              <th class="py-2.5 px-4">Loại giao dịch</th>
              <th class="py-2.5 px-4 text-center">Biến động</th>
              <th class="py-2.5 px-4 text-center">Tồn trước → sau</th>
              <th class="py-2.5 px-4">Chứng từ</th>
              <th class="py-2.5 px-4">Người thực hiện</th>
              <th class="py-2.5 px-4">Ghi chú</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="tx in transactions" :key="tx.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-2.5 px-4 font-mono text-[11px] text-slate-600 whitespace-nowrap">{{ formatDateTime(tx.createdAt) }}</td>
              <td class="py-2.5 px-4 font-semibold text-slate-800">{{ tx.containerType || '—' }}</td>
              <td class="py-2.5 px-4">
                <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-bold" :class="inventoryTxMeta(tx.type).classes">
                  {{ tx.typeLabel || inventoryTxMeta(tx.type).label }}
                </span>
              </td>
              <td class="py-2.5 px-4 text-center font-mono font-bold" :class="tx.direction === 'OUT' || tx.quantity < 0 ? 'text-rose-600' : 'text-emerald-600'">
                {{ tx.quantity > 0 ? '+' : '' }}{{ tx.quantity }}
              </td>
              <td class="py-2.5 px-4 text-center font-mono text-slate-600 whitespace-nowrap">
                {{ tx.beforeQuantity ?? '—' }} <span class="text-slate-300">→</span> <span class="font-bold text-slate-800">{{ tx.afterQuantity ?? '—' }}</span>
              </td>
              <td class="py-2.5 px-4">
                <div class="font-semibold text-slate-700">{{ inventoryReferenceLabel(tx.referenceType, tx.referenceTypeLabel) }}</div>
                <div class="text-[10px] font-mono text-slate-400">{{ tx.referenceId || '—' }}</div>
              </td>
              <td class="py-2.5 px-4 font-mono text-slate-600">{{ tx.performedByUsername || '—' }}</td>
              <td class="py-2.5 px-4 text-slate-500 max-w-[220px] truncate" :title="tx.note">{{ tx.note || '—' }}</td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Pagination -->
      <div class="flex flex-col sm:flex-row items-center justify-between gap-2 px-4 py-3 border-t border-slate-100 bg-slate-50 text-[11px] text-slate-600">
        <div>
          Trang <strong class="text-slate-900">{{ (page.page ?? 0) + 1 }}</strong> / {{ Math.max(page.totalPages || 1, 1) }} · Tổng <strong>{{ page.totalElements || 0 }}</strong> bản ghi
        </div>
        <div class="flex items-center gap-2">
          <select v-model.number="filters.size" @change="applyFilter" class="px-2 py-1 text-[11px] bg-white border border-slate-200 rounded-md">
            <option :value="20">20 / trang</option>
            <option :value="50">50 / trang</option>
            <option :value="100">100 / trang</option>
          </select>
          <button @click="goPage((page.page ?? 0) - 1)" :disabled="!page.hasPrevious" class="px-2.5 py-1 rounded-md border border-slate-200 bg-white disabled:opacity-40 hover:bg-slate-100 font-semibold">Trước</button>
          <button @click="goPage((page.page ?? 0) + 1)" :disabled="!page.hasNext" class="px-2.5 py-1 rounded-md border border-slate-200 bg-white disabled:opacity-40 hover:bg-slate-100 font-semibold">Sau</button>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import inventoryLogService, {
  INVENTORY_TX_TYPE_META,
  inventoryTxMeta,
  inventoryReferenceLabel
} from '../services/inventoryLogService.js'
import { formatDateTime } from '../utils/shop.js'

const loading = ref(false)
const transactions = ref([])
const page = ref({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0, hasNext: false, hasPrevious: false })
const toast = reactive({ message: '', type: 'success' })
const filters = reactive({ containerType: '', type: '', from: '', to: '', page: 0, size: 20 })

const currentPage = computed(() => page.value?.page ?? 0)

function countOnPage(type) {
  return transactions.value.filter(tx => tx.type === type).length
}

async function fetchTransactions() {
  loading.value = true
  try {
    const result = await inventoryLogService.search({
      containerType: filters.containerType,
      type: filters.type,
      from: filters.from,
      to: filters.to,
      page: filters.page,
      size: filters.size
    })
    page.value = result
    transactions.value = result.content || []
  } catch (err) {
    toast.message = err.message || 'Không tải được nhật ký kho'
    toast.type = 'error'
    transactions.value = []
  } finally {
    loading.value = false
  }
}

function applyFilter() {
  filters.page = 0
  fetchTransactions()
}

function resetFilters() {
  filters.containerType = ''
  filters.type = ''
  filters.from = ''
  filters.to = ''
  filters.page = 0
  fetchTransactions()
}

function goPage(nextPage) {
  if (nextPage < 0) return
  filters.page = nextPage
  fetchTransactions()
}

onMounted(fetchTransactions)
</script>
