<template>
  <EmployeeLayout :wide="true" @refresh="loadAll">
    <div class="space-y-5">
      <!-- ===== Header ===== -->
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <div class="flex items-center gap-2">
            <h1 class="text-xl font-bold tracking-tight text-slate-900">Nhật Ký Kho</h1>
            <span class="px-1.5 py-0.5 rounded text-[10px] font-semibold uppercase tracking-wider bg-slate-900 text-white">Sổ kho</span>
          </div>
          <p class="text-xs text-slate-500 mt-1">
            Mọi biến động bình đầy / vỏ rỗng đều được ghi tự động: nhập từ NCC, xuất bán, điều chỉnh tay và chốt kiểm kê.
          </p>
        </div>
        <div class="flex items-center gap-2">
          <div class="relative">
            <input
              v-model="filters.keyword"
              @keyup.enter="applyFilters"
              type="text"
              placeholder="Tìm loại bình, mã chứng từ, ghi chú..."
              class="w-64 pl-8 pr-3 py-2 text-xs rounded-lg border border-slate-200 bg-white text-slate-700 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-300"
            />
            <svg class="w-4 h-4 text-slate-400 absolute left-2.5 top-2" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M21 21l-4.35-4.35M17 11a6 6 0 11-12 0 6 6 0 0112 0z" />
            </svg>
          </div>
          <button
            @click="applyFilters"
            :disabled="loading"
            class="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-semibold rounded-lg border border-slate-200 bg-white text-slate-700 hover:bg-slate-50 disabled:opacity-60 transition-colors"
          >
            <svg class="w-4 h-4" :class="{ 'animate-spin': loading }" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
            </svg>
            Lọc dữ liệu
          </button>
        </div>
      </div>

      <!-- ===== Bộ lọc ===== -->
      <div class="rounded-xl border border-slate-200 bg-white px-4 py-3 space-y-3">
        <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-3">
          <div>
            <label class="block text-[11px] font-semibold text-slate-600 mb-1">Loại bình</label>
            <select
              v-model="filters.inventoryId"
              @change="applyFilters"
              class="w-full rounded-lg border border-slate-200 px-2.5 py-2 text-xs text-slate-700 focus:outline-none focus:ring-2 focus:ring-slate-300"
            >
              <option value="">Tất cả loại bình</option>
              <option v-for="inv in inventories" :key="inv.id" :value="inv.id">{{ inv.containerType }}</option>
            </select>
          </div>
          <div>
            <label class="block text-[11px] font-semibold text-slate-600 mb-1">Từ ngày</label>
            <input
              v-model="filters.from"
              type="date"
              @change="applyFilters"
              class="w-full rounded-lg border border-slate-200 px-2.5 py-2 text-xs text-slate-700 focus:outline-none focus:ring-2 focus:ring-slate-300"
            />
          </div>
          <div>
            <label class="block text-[11px] font-semibold text-slate-600 mb-1">Đến ngày</label>
            <input
              v-model="filters.to"
              type="date"
              @change="applyFilters"
              class="w-full rounded-lg border border-slate-200 px-2.5 py-2 text-xs text-slate-700 focus:outline-none focus:ring-2 focus:ring-slate-300"
            />
          </div>
          <div class="flex items-end">
            <button
              @click="resetFilters"
              class="w-full px-3 py-2 text-xs font-semibold rounded-lg border border-slate-200 bg-slate-50 text-slate-600 hover:bg-slate-100 transition-colors"
            >
              Đặt lại bộ lọc
            </button>
          </div>
        </div>

        <div class="flex flex-wrap items-center gap-x-6 gap-y-2">
          <div class="flex items-center gap-1.5">
            <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-400">Loại giao dịch</span>
            <button
              v-for="opt in txOptions"
              :key="opt.value"
              @click="pickTransactionType(opt.value)"
              class="px-2 py-0.5 rounded-md border text-[10px] font-semibold transition-colors"
              :class="filters.transactionType === opt.value ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
            >
              {{ opt.label }}
            </button>
          </div>
          <div class="flex items-center gap-1.5">
            <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-400">Chiều tồn</span>
            <button
              v-for="opt in qtyOptions"
              :key="opt.value"
              @click="pickQuantityType(opt.value)"
              class="px-2 py-0.5 rounded-md border text-[10px] font-semibold transition-colors"
              :class="filters.quantityType === opt.value ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
            >
              {{ opt.label }}
            </button>
          </div>
        </div>
      </div>

      <!-- ===== KPI kỳ đang xem ===== -->
      <div class="grid grid-cols-2 lg:grid-cols-4 gap-3">
        <div class="rounded-xl border border-slate-200 bg-white p-4">
          <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Bình đầy nhập</p>
          <p class="mt-1 text-2xl font-bold text-emerald-700">+{{ formatNumber(kpi.fullIn) }}</p>
          <p class="text-[10px] text-slate-400">Xuất {{ formatNumber(kpi.fullOut) }} bình</p>
        </div>
        <div class="rounded-xl border border-slate-200 bg-white p-4">
          <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Vỏ rỗng thu về</p>
          <p class="mt-1 text-2xl font-bold text-sky-700">+{{ formatNumber(kpi.emptyIn) }}</p>
          <p class="text-[10px] text-slate-400">Xuất {{ formatNumber(kpi.emptyOut) }} vỏ</p>
        </div>
        <div class="rounded-xl border border-slate-200 bg-white p-4">
          <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Tồn cuối kỳ (đầy / vỏ)</p>
          <p class="mt-1 text-2xl font-bold text-slate-900">{{ formatNumber(kpi.fullClosing) }} <span class="text-xs font-medium text-slate-500">/ {{ formatNumber(kpi.emptyClosing) }}</span></p>
          <p class="text-[10px] text-slate-400">{{ periodLabel }}</p>
        </div>
        <div class="rounded-xl border border-slate-200 bg-white p-4">
          <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Dòng phát sinh</p>
          <p class="mt-1 text-2xl font-bold text-slate-900">{{ formatNumber(rows.length) }}</p>
          <p class="text-[10px] text-slate-400">Tối đa 500 dòng gần nhất</p>
        </div>
      </div>

      <!-- ===== Tổng hợp tồn đầu / cuối kỳ ===== -->
      <div class="rounded-xl border border-slate-200 bg-white overflow-hidden">
        <div class="px-4 py-3 border-b border-slate-100 flex items-center justify-between">
          <h2 class="text-sm font-bold text-slate-900">Tổng hợp tồn kho {{ periodLabel }}</h2>
          <span class="text-[10px] text-slate-400">Tồn đầu/cuối kỳ tính lùi từ tồn hiện tại theo nhật ký</span>
        </div>

        <div v-if="summaryLoading" class="p-8 text-center text-xs text-slate-500">Đang tổng hợp...</div>
        <div v-else-if="summary.length === 0" class="p-8 text-center text-xs text-slate-500">Chưa có loại bình nào trong kho.</div>
        <div v-else class="overflow-x-auto">
          <table class="w-full text-left text-xs">
            <thead class="bg-slate-50 text-slate-500 uppercase text-[10px] tracking-wider">
              <tr>
                <th class="px-4 py-2.5 font-semibold">Loại bình</th>
                <th class="px-4 py-2.5 font-semibold text-right">Đầy đầu kỳ</th>
                <th class="px-4 py-2.5 font-semibold text-right">Nhập</th>
                <th class="px-4 py-2.5 font-semibold text-right">Xuất</th>
                <th class="px-4 py-2.5 font-semibold text-right">Đầy cuối kỳ</th>
                <th class="px-4 py-2.5 font-semibold text-right">Vỏ đầu kỳ</th>
                <th class="px-4 py-2.5 font-semibold text-right">Thu về</th>
                <th class="px-4 py-2.5 font-semibold text-right">Xuất vỏ</th>
                <th class="px-4 py-2.5 font-semibold text-right">Vỏ cuối kỳ</th>
                <th class="px-4 py-2.5 font-semibold text-center">Dòng</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="row in summary" :key="row.containerType" class="hover:bg-slate-50/70 transition-colors">
                <td class="px-4 py-2.5 font-semibold text-slate-800">{{ row.containerType }}</td>
                <td class="px-4 py-2.5 text-right text-slate-600">{{ formatNumber(row.fullOpening) }}</td>
                <td class="px-4 py-2.5 text-right font-semibold text-emerald-700">+{{ formatNumber(row.fullIn) }}</td>
                <td class="px-4 py-2.5 text-right font-semibold text-rose-600">-{{ formatNumber(row.fullOut) }}</td>
                <td class="px-4 py-2.5 text-right font-bold text-slate-900">{{ formatNumber(row.fullClosing) }}</td>
                <td class="px-4 py-2.5 text-right text-slate-600">{{ formatNumber(row.emptyOpening) }}</td>
                <td class="px-4 py-2.5 text-right font-semibold text-emerald-700">+{{ formatNumber(row.emptyIn) }}</td>
                <td class="px-4 py-2.5 text-right font-semibold text-rose-600">-{{ formatNumber(row.emptyOut) }}</td>
                <td class="px-4 py-2.5 text-right font-bold text-slate-900">{{ formatNumber(row.emptyClosing) }}</td>
                <td class="px-4 py-2.5 text-center text-slate-500">{{ row.transactionCount }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- ===== Chi tiết nhật ký ===== -->
      <div class="rounded-xl border border-slate-200 bg-white overflow-hidden">
        <div class="px-4 py-3 border-b border-slate-100 flex items-center justify-between">
          <h2 class="text-sm font-bold text-slate-900">Chi tiết phát sinh</h2>
          <span v-if="error" class="text-[11px] text-rose-600">{{ error }}</span>
        </div>

        <div v-if="loading && rows.length === 0" class="p-10 text-center text-xs text-slate-500">Đang tải nhật ký kho...</div>

        <div v-else-if="rows.length === 0" class="p-10 text-center">
          <p class="text-sm font-semibold text-slate-700">Chưa có phát sinh phù hợp</p>
          <p class="text-xs text-slate-500 mt-1">
            Nhật ký sẽ có dữ liệu khi nhập hàng NCC, chốt đơn khách, lập phiếu giao gas, điều chỉnh kho hoặc chốt kiểm kê.
          </p>
        </div>

        <div v-else class="overflow-x-auto">
          <table class="w-full text-left text-xs">
            <thead class="bg-slate-50 text-slate-500 uppercase text-[10px] tracking-wider">
              <tr>
                <th class="px-4 py-2.5 font-semibold">Thời gian</th>
                <th class="px-4 py-2.5 font-semibold">Loại bình</th>
                <th class="px-4 py-2.5 font-semibold">Nghiệp vụ</th>
                <th class="px-4 py-2.5 font-semibold">Chiều</th>
                <th class="px-4 py-2.5 font-semibold text-right">Biến động</th>
                <th class="px-4 py-2.5 font-semibold text-right">Trước → Sau</th>
                <th class="px-4 py-2.5 font-semibold">Chứng từ</th>
                <th class="px-4 py-2.5 font-semibold">Người thực hiện</th>
                <th class="px-4 py-2.5 font-semibold">Ghi chú</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="row in rows" :key="row.id" class="hover:bg-slate-50/70 transition-colors">
                <td class="px-4 py-2.5 text-slate-600 whitespace-nowrap">{{ formatDateTime(row.createdAt) }}</td>
                <td class="px-4 py-2.5 font-semibold text-slate-800">{{ row.containerType || '—' }}</td>
                <td class="px-4 py-2.5">
                  <span class="inline-flex items-center gap-1.5 px-2 py-0.5 rounded border text-[10px] font-semibold" :class="stockTxMeta(row.transactionType).chip">
                    <span class="w-1.5 h-1.5 rounded-full" :class="stockTxMeta(row.transactionType).dot"></span>
                    {{ row.transactionTypeLabel || row.transactionType }}
                  </span>
                </td>
                <td class="px-4 py-2.5">
                  <span class="px-2 py-0.5 rounded border text-[10px] font-semibold" :class="stockQtyMeta(row.quantityType).chip">
                    {{ row.quantityTypeLabel || row.quantityType }}
                  </span>
                </td>
                <td class="px-4 py-2.5 text-right font-bold" :class="row.quantityChange > 0 ? 'text-emerald-700' : 'text-rose-600'">
                  {{ row.quantityChange > 0 ? '+' : '' }}{{ formatNumber(row.quantityChange) }}
                </td>
                <td class="px-4 py-2.5 text-right text-slate-500 whitespace-nowrap">
                  {{ formatNumber(row.quantityBefore) }} → <span class="font-semibold text-slate-700">{{ formatNumber(row.quantityAfter) }}</span>
                </td>
                <td class="px-4 py-2.5">
                  <span v-if="row.referenceId" class="px-1.5 py-0.5 rounded bg-slate-100 text-slate-600 text-[10px] font-medium">{{ row.referenceId }}</span>
                  <span v-else class="text-slate-400">—</span>
                </td>
                <td class="px-4 py-2.5 text-slate-600">{{ row.performedByName || row.performedByUsername || 'Hệ thống' }}</td>
                <td class="px-4 py-2.5 text-slate-500 max-w-[260px] truncate" :title="row.notes || ''">{{ row.notes || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import { inventoryService } from '../services/inventoryService'
import { formatDateTime, stockLedgerService, stockQtyMeta, stockTxMeta } from '../services/stockLedgerService'

const inventories = ref([])
const rows = ref([])
const summary = ref([])
const loading = ref(false)
const summaryLoading = ref(false)
const error = ref('')

function toIsoDate(date) {
  const pad = (n) => String(n).padStart(2, '0')
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

const today = new Date()
const firstOfMonth = new Date(today.getFullYear(), today.getMonth(), 1)

const filters = reactive({
  inventoryId: '',
  transactionType: '',
  quantityType: '',
  from: toIsoDate(firstOfMonth),
  to: toIsoDate(today),
  keyword: ''
})

const txOptions = [
  { value: '', label: 'Tất cả' },
  { value: 'IMPORT', label: 'Nhập NCC' },
  { value: 'SALE', label: 'Xuất bán' },
  { value: 'ADJUST', label: 'Điều chỉnh' },
  { value: 'STOCKTAKE', label: 'Kiểm kê' }
]

const qtyOptions = [
  { value: '', label: 'Tất cả' },
  { value: 'FULL', label: 'Bình đầy' },
  { value: 'EMPTY', label: 'Vỏ rỗng' }
]

const periodLabel = computed(() => {
  if (!filters.from && !filters.to) return 'toàn bộ thời gian'
  return `${formatShort(filters.from)} - ${formatShort(filters.to)}`
})

const kpi = computed(() => {
  const totals = summary.value.reduce(
    (acc, r) => {
      acc.fullIn += r.fullIn || 0
      acc.fullOut += r.fullOut || 0
      acc.emptyIn += r.emptyIn || 0
      acc.emptyOut += r.emptyOut || 0
      acc.fullClosing += r.fullClosing || 0
      acc.emptyClosing += r.emptyClosing || 0
      return acc
    },
    { fullIn: 0, fullOut: 0, emptyIn: 0, emptyOut: 0, fullClosing: 0, emptyClosing: 0 }
  )
  return totals
})

function formatShort(value) {
  if (!value) return '...'
  const [y, m, d] = value.split('-')
  return `${d}/${m}/${y}`
}

function formatNumber(value) {
  const num = Number(value) || 0
  return num.toLocaleString('vi-VN')
}

function pickTransactionType(value) {
  filters.transactionType = value
  applyFilters()
}

function pickQuantityType(value) {
  filters.quantityType = value
  applyFilters()
}

async function loadInventories() {
  try {
    const res = await inventoryService.getInventories()
    inventories.value = res?.data || []
  } catch (e) {
    inventories.value = []
  }
}

async function loadLedger() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await stockLedgerService.getLedger({
      inventoryId: filters.inventoryId || undefined,
      transactionType: filters.transactionType || undefined,
      quantityType: filters.quantityType || undefined,
      from: filters.from || undefined,
      to: filters.to || undefined,
      keyword: filters.keyword
    })
  } catch (e) {
    error.value = e?.response?.data?.message || e?.message || 'Không tải được nhật ký kho'
  } finally {
    loading.value = false
  }
}

async function loadSummary() {
  summaryLoading.value = true
  try {
    summary.value = await stockLedgerService.getSummary({
      from: filters.from || undefined,
      to: filters.to || undefined
    })
  } catch (e) {
    summary.value = []
  } finally {
    summaryLoading.value = false
  }
}

function applyFilters() {
  loadLedger()
  loadSummary()
}

function resetFilters() {
  const now = new Date()
  filters.inventoryId = ''
  filters.transactionType = ''
  filters.quantityType = ''
  filters.from = toIsoDate(new Date(now.getFullYear(), now.getMonth(), 1))
  filters.to = toIsoDate(now)
  filters.keyword = ''
  applyFilters()
}

function loadAll() {
  loadInventories()
  applyFilters()
}

onMounted(loadAll)
</script>
