<template>
  <EmployeeLayout :wide="true" @refresh="loadAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Báo Cáo Nhập Hàng Theo Nhà Cung Cấp</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Nhập Hàng</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          Tổng hợp số đơn, bình đầy đã nhập, vỏ đổi trả, vỏ phát sinh nợ và giá trị nhập theo từng nhà cung cấp
        </p>
      </div>

      <router-link
        to="/purchase-orders"
        class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors self-start sm:self-auto"
      >
        <ShopIcon name="package" size="sm" />
        <span>Quản Lý Đơn Đặt Hàng</span>
      </router-link>
    </div>

    <!-- Toast -->
    <div
      v-if="toast.message"
      class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-4 py-2.5 text-xs"
      :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'"
    >
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPIs -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Tiền Nhập</div>
        <div class="text-xl font-bold font-mono text-slate-900 tracking-tight">{{ formatCurrency(report?.totalAmount) }}</div>
        <div class="text-[10px] text-slate-400 mt-1">{{ report?.supplierCount || 0 }} nhà cung cấp trong kỳ</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Số Đơn Nhập</div>
        <div class="text-xl font-bold font-mono text-slate-900 tracking-tight">
          {{ report?.orderCount || 0 }} <span class="text-xs font-normal text-slate-500">đơn</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đã nhập kho: {{ report?.receivedOrderCount || 0 }} đơn</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Bình Đầy Đã Nhập</div>
        <div class="text-xl font-bold font-mono text-emerald-700 tracking-tight">
          {{ report?.fullQuantity || 0 }} <span class="text-xs font-normal text-slate-500">bình</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đã trừ vỏ đổi: {{ report?.emptyExchangedQty || 0 }} vỏ</div>
      </div>

      <div class="bg-white border p-4 rounded-xl shadow-2xs" :class="(report?.emptyOwedQty || 0) > 0 ? 'border-amber-300 bg-amber-50/20' : 'border-slate-200'">
        <div class="text-[11px] font-semibold tracking-wider uppercase mb-1" :class="(report?.emptyOwedQty || 0) > 0 ? 'text-amber-700' : 'text-slate-500'">
          Vỏ Phát Sinh Nợ NCC
        </div>
        <div class="text-xl font-bold font-mono tracking-tight" :class="(report?.emptyOwedQty || 0) > 0 ? 'text-amber-700' : 'text-slate-900'">
          {{ report?.emptyOwedQty || 0 }} <span class="text-xs font-normal text-slate-500">vỏ</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">
          <router-link to="/supplier-debts" class="font-semibold text-amber-700 hover:underline">Xem sổ vỏ nợ</router-link>
        </div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white p-3 rounded-xl border border-slate-200 shadow-2xs mb-4 space-y-3">
      <div class="flex flex-wrap items-center gap-1.5">
        <span class="text-[10px] font-semibold text-slate-400 uppercase tracking-wider mr-1">Thời gian:</span>
        <button
          v-for="preset in presets"
          :key="preset.value"
          type="button"
          @click="applyPreset(preset.value)"
          class="px-2.5 py-1 rounded-md text-xs font-medium transition-colors"
          :class="datePreset === preset.value ? 'bg-slate-900 text-white' : 'bg-slate-100 text-slate-600 hover:bg-slate-200'"
        >
          {{ preset.label }}
        </button>
      </div>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <div>
          <label class="block text-[11px] font-semibold text-slate-600 mb-1">Từ Ngày</label>
          <input
            v-model="filters.from"
            type="date"
            class="w-full px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 font-mono"
            @change="datePreset = 'CUSTOM'"
          />
        </div>

        <div>
          <label class="block text-[11px] font-semibold text-slate-600 mb-1">Đến Ngày</label>
          <input
            v-model="filters.to"
            type="date"
            class="w-full px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 font-mono"
            @change="datePreset = 'CUSTOM'"
          />
        </div>

        <div>
          <label class="block text-[11px] font-semibold text-slate-600 mb-1">Nhà Cung Cấp</label>
          <select
            v-model="filters.supplierId"
            class="w-full px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 font-medium"
          >
            <option value="">Tất cả nhà cung cấp</option>
            <option v-for="s in suppliers" :key="s.id" :value="s.id">{{ s.name }}</option>
          </select>
        </div>

        <div class="flex items-end">
          <label class="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg border border-slate-200 bg-slate-50 text-[11px] font-semibold text-slate-700 select-none w-full">
            <input v-model="filters.includeUnreceived" type="checkbox" class="h-3.5 w-3.5 rounded border-slate-300 text-slate-900 focus:ring-slate-800" />
            Tính cả đơn chưa nhập kho
          </label>
        </div>
      </div>

      <p class="text-[11px] text-slate-500">
        Đang tổng hợp:
        <strong class="text-slate-800">{{ filters.includeUnreceived ? 'mọi đơn trừ đơn đã huỷ' : 'chỉ đơn đã nhập kho (RECEIVED)' }}</strong>
        <span v-if="report"> · {{ report.orderCount }} đơn</span>
      </p>
    </div>

    <!-- Supplier summary -->
    <div class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs mb-6">
      <div class="px-4 py-2.5 border-b border-slate-100 flex items-center justify-between">
        <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Tổng Hợp Theo Nhà Cung Cấp</h3>
        <span class="text-xs text-slate-500 font-medium">{{ report?.supplierCount || 0 }} nhà cung cấp</span>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Nhà Cung Cấp</th>
              <th class="py-2.5 px-3 text-center">Số Đơn</th>
              <th class="py-2.5 px-3 text-center">Bình Đầy</th>
              <th class="py-2.5 px-3 text-center">Vỏ Đổi</th>
              <th class="py-2.5 px-3 text-center">Vỏ Nợ</th>
              <th class="py-2.5 px-3 text-right">Tổng Tiền</th>
              <th class="py-2.5 px-3 text-right">Giá TB/Bình</th>
              <th class="py-2.5 px-3 text-right">Tỷ Trọng</th>
              <th class="py-2.5 px-3">Đơn Gần Nhất</th>
              <th class="py-2.5 px-3 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-if="loading">
              <td colspan="10" class="py-10 text-center text-slate-400">
                <span class="inline-block w-5 h-5 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin"></span>
              </td>
            </tr>
            <tr v-else-if="supplierRows.length === 0">
              <td colspan="10" class="py-10 text-center text-slate-400">
                Không có dữ liệu nhập hàng trong kỳ đã chọn.
              </td>
            </tr>
            <tr
              v-for="row in supplierRows"
              :key="row.supplierId || row.supplierName"
              class="hover:bg-slate-50/70 transition-colors"
            >
              <td class="py-3 px-4">
                <div class="font-bold text-slate-900">{{ row.supplierName || '—' }}</div>
                <div class="text-[11px] text-slate-500">{{ row.supplierPhone || 'Chưa có SĐT' }}</div>
              </td>
              <td class="py-3 px-3 text-center">
                <div class="font-mono font-bold text-slate-900">{{ row.orderCount || 0 }}</div>
                <div class="text-[10px] text-slate-500">nhận: {{ row.receivedOrderCount || 0 }}</div>
              </td>
              <td class="py-3 px-3 text-center font-mono font-bold text-emerald-700">{{ row.fullQuantity || 0 }}</td>
              <td class="py-3 px-3 text-center font-mono text-slate-600">{{ row.emptyExchangedQty || 0 }}</td>
              <td class="py-3 px-3 text-center">
                <span
                  v-if="(row.emptyOwedQty || 0) > 0"
                  class="inline-block px-2 py-0.5 rounded text-[10px] font-bold bg-amber-50 text-amber-700 border border-amber-200"
                >
                  {{ row.emptyOwedQty }} vỏ
                </span>
                <span v-else class="text-[10px] text-slate-400">Đủ vỏ</span>
              </td>
              <td class="py-3 px-3 text-right font-mono font-bold text-slate-900">{{ formatCurrency(row.totalAmount) }}</td>
              <td class="py-3 px-3 text-right font-mono font-bold text-sky-700">{{ avgPricePerBottle(row) }}</td>
              <td class="py-3 px-3 text-right font-mono text-slate-600">{{ sharePercent(row) }}</td>
              <td class="py-3 px-3 whitespace-nowrap text-slate-600">
                <div class="font-mono">{{ formatDate(row.lastReceivedDate || row.lastOrderDate) }}</div>
                <div v-if="row.lastReceivedDate && row.lastOrderDate && row.lastReceivedDate !== row.lastOrderDate" class="text-[10px] text-slate-400">
                  Đơn tạo: {{ formatDate(row.lastOrderDate) }}
                </div>
              </td>
              <td class="py-3 px-3 text-right whitespace-nowrap">
                <button
                  @click="openSupplierOrders(row)"
                  class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
                >
                  Xem đơn
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Latest import prices -->
    <div class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="px-4 py-2.5 border-b border-slate-100">
        <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Giá Nhập Gần Nhất Theo Loại Bình</h3>
        <p class="text-xs text-slate-500 mt-0.5">Lấy từ đơn NCC đã nhập kho mới nhất — dùng làm giá tham chiếu khi lập đơn đặt hàng</p>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Loại Bình Gas</th>
              <th class="py-2.5 px-3 text-right">Giá Nhập Gần Nhất</th>
              <th class="py-2.5 px-3">Nhà Cung Cấp</th>
              <th class="py-2.5 px-3">Mã Đơn</th>
              <th class="py-2.5 px-3 text-right">Ngày Nhập</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-if="prices.length === 0">
              <td colspan="5" class="py-10 text-center text-slate-400">
                Chưa có đơn nhập kho nào — giá nhập gần nhất sẽ hiển thị sau khi nhận đơn NCC đầu tiên.
              </td>
            </tr>
            <tr v-for="price in prices" :key="price.inventoryId" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-4 font-bold text-slate-900">{{ price.containerType || '—' }}</td>
              <td class="py-3 px-3 text-right font-mono font-bold text-emerald-700">{{ formatCurrency(price.unitPrice) }}</td>
              <td class="py-3 px-3 text-slate-700">{{ price.supplierName || '—' }}</td>
              <td class="py-3 px-3 font-mono text-slate-600">{{ price.orderCode || '—' }}</td>
              <td class="py-3 px-3 text-right font-mono text-slate-600">{{ formatDate(price.orderDate) }}</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Orders of one supplier -->
    <div
      v-if="ordersModal.isOpen"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeSupplierOrders"
    >
      <div class="bg-white w-full max-w-2xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div>
            <h3 class="text-sm font-bold text-slate-900">{{ ordersModal.supplierName || 'Đơn nhập hàng' }}</h3>
            <p class="text-[11px] text-slate-500">
              {{ ordersModal.orders.length }} đơn trong kỳ {{ formatDate(filters.from) }} – {{ formatDate(filters.to) }}
            </p>
          </div>
          <button @click="closeSupplierOrders" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <div v-if="ordersModal.loading" class="py-14 text-center">
          <span class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin"></span>
        </div>

        <div v-else class="p-5">
          <p v-if="ordersModal.orders.length === 0" class="py-6 text-center text-xs text-slate-400">
            Nhà cung cấp này không có đơn nào trong kỳ đã chọn.
          </p>

          <div v-else class="space-y-4">
            <div v-for="po in ordersModal.orders" :key="po.id" class="rounded-xl border border-slate-200 overflow-hidden">
              <div class="px-3 py-2 bg-slate-50 border-b border-slate-200 flex items-center justify-between">
                <div>
                  <span class="font-mono font-bold text-slate-900">{{ po.orderCode }}</span>
                  <span class="ml-2 text-[10px] text-slate-500">{{ formatDate(po.orderDate) }}</span>
                </div>
                <div class="flex items-center gap-2">
                  <span class="inline-block px-2 py-0.5 rounded text-[10px] font-semibold border" :class="poStatusMeta(po.status).classes">
                    {{ poStatusMeta(po.status).label }}
                  </span>
                  <span class="font-mono font-bold text-slate-900">{{ formatCurrency(po.totalAmount) }}</span>
                </div>
              </div>
              <table class="w-full text-left border-collapse text-[11px]">
                <thead>
                  <tr class="text-[9px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-100 bg-white">
                    <th class="py-1.5 px-3">Loại bình</th>
                    <th class="py-1.5 px-2 text-center">SL</th>
                    <th class="py-1.5 px-2 text-right">Đơn giá</th>
                    <th class="py-1.5 px-2 text-center">Vỏ đổi</th>
                    <th class="py-1.5 px-2 text-center">Vỏ nợ</th>
                    <th class="py-1.5 px-3 text-right">Thành tiền</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-50">
                  <tr v-for="item in (po.items || [])" :key="item.id">
                    <td class="py-1.5 px-3 font-semibold text-slate-800">{{ item.containerType || '—' }}</td>
                    <td class="py-1.5 px-2 text-center font-mono">{{ item.quantity }}</td>
                    <td class="py-1.5 px-2 text-right font-mono text-emerald-700">{{ formatCurrency(item.unitPrice) }}</td>
                    <td class="py-1.5 px-2 text-center font-mono text-slate-600">{{ item.emptyExchangedQty || 0 }}</td>
                    <td class="py-1.5 px-2 text-center font-mono" :class="(item.emptyOwedQty || 0) > 0 ? 'text-amber-700 font-bold' : 'text-slate-400'">
                      {{ item.emptyOwedQty || 0 }}
                    </td>
                    <td class="py-1.5 px-3 text-right font-mono font-bold">{{ formatCurrency(item.subtotal || item.quantity * item.unitPrice) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div class="flex items-center justify-between gap-2 pt-4">
            <router-link
              to="/purchase-orders"
              class="text-[11px] font-semibold text-slate-600 hover:text-slate-900 hover:underline"
            >
              Mở màn quản lý đơn đặt hàng
            </router-link>
            <button
              type="button"
              @click="closeSupplierOrders"
              class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors"
            >
              Đóng
            </button>
          </div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import reportService from '../services/reportService.js'
import purchaseOrderService, { poStatusMeta } from '../services/purchaseOrderService.js'
import supplierService from '../services/supplierService.js'
import { formatCurrency } from '../utils/shop.js'

const report = ref(null)
const prices = ref([])
const suppliers = ref([])
const loading = ref(false)
const datePreset = ref('MONTH')
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({
  from: firstDayOfMonth(),
  to: todayInput(),
  supplierId: '',
  includeUnreceived: false
})

const ordersModal = reactive({
  isOpen: false,
  loading: false,
  supplierName: '',
  orders: []
})

const supplierRows = computed(() => report.value?.suppliers || [])

const presets = [
  { value: 'MONTH', label: 'Tháng Này' },
  { value: 'QUARTER', label: '3 Tháng' },
  { value: 'ALL', label: 'Toàn Bộ' }
]

const ordersModalTotal = computed(() =>
  ordersModal.orders.reduce((sum, po) => sum + (Number(po.totalAmount) || 0), 0)
)

function pad(value) {
  return String(value).padStart(2, '0')
}

function toDateInput(date) {
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())}`
}

function todayInput() {
  return toDateInput(new Date())
}

function firstDayOfMonth() {
  const now = new Date()
  return toDateInput(new Date(now.getFullYear(), now.getMonth(), 1))
}

function formatDate(value) {
  if (!value) return '—'
  const [year, month, day] = String(value).split('-')
  if (!year || !month || !day) return value
  return `${day}/${month}/${year}`
}

function applyPreset(preset) {
  datePreset.value = preset
  const now = new Date()

  if (preset === 'MONTH') {
    filters.from = toDateInput(new Date(now.getFullYear(), now.getMonth(), 1))
    filters.to = toDateInput(now)
  } else if (preset === 'QUARTER') {
    filters.from = toDateInput(new Date(now.getFullYear(), now.getMonth() - 2, 1))
    filters.to = toDateInput(now)
  } else if (preset === 'ALL') {
    filters.from = ''
    filters.to = ''
  }
}

function sharePercent(row) {
  const total = Number(report.value?.totalAmount) || 0
  if (!total) return '0%'
  const percent = ((Number(row.totalAmount) || 0) / total) * 100
  return `${percent.toFixed(1)}%`
}

function avgPricePerBottle(row) {
  const fullQty = Number(row.fullQuantity) || 0
  const totalAmount = Number(row.totalAmount) || 0
  if (!fullQty || !totalAmount) return '—'
  return formatCurrency(totalAmount / fullQty)
}

function totalBottles(po) {
  return (po.items || []).reduce((sum, item) => sum + (Number(item.quantity) || 0), 0)
}

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  setTimeout(() => { toast.message = '' }, 4000)
}

async function fetchReport() {
  loading.value = true
  try {
    report.value = await reportService.getPurchaseReport({
      from: filters.from,
      to: filters.to,
      supplierId: filters.supplierId,
      includeUnreceived: filters.includeUnreceived
    })
  } catch (err) {
    report.value = null
    showToast(err.message || 'Không tải được báo cáo nhập hàng', 'error')
  } finally {
    loading.value = false
  }
}

async function fetchPrices() {
  try {
    prices.value = await reportService.getLatestImportPrices()
  } catch (err) {
    console.warn('Không tải được giá nhập gần nhất:', err)
  }
}

async function fetchSuppliers() {
  try {
    suppliers.value = await supplierService.getSuppliers()
  } catch (err) {
    console.warn('Không tải được danh sách nhà cung cấp:', err)
  }
}

async function openSupplierOrders(row) {
  ordersModal.isOpen = true
  ordersModal.loading = true
  ordersModal.supplierName = row.supplierName
  ordersModal.orders = []

  try {
    const list = await purchaseOrderService.getPurchaseOrders({
      supplierId: row.supplierId || '',
      fromDate: filters.from,
      toDate: filters.to
    })
    // Lọc theo điều kiện
    const filtered = list.filter(po =>
      filters.includeUnreceived ? po.status !== 'CANCELLED' : po.status === 'RECEIVED'
    )
    // Fetch chi tiết từng đơn để có items
    ordersModal.orders = await Promise.all(
      filtered.map(async po => {
        try {
          return await purchaseOrderService.getPurchaseOrderById(po.id)
        } catch {
          return po
        }
      })
    )
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách đơn của nhà cung cấp', 'error')
    ordersModal.isOpen = false
  } finally {
    ordersModal.loading = false
  }
}

function closeSupplierOrders() {
  ordersModal.isOpen = false
  ordersModal.orders = []
}

async function loadAll() {
  await Promise.all([fetchReport(), fetchPrices()])
}

watch(
  () => [filters.from, filters.to, filters.supplierId, filters.includeUnreceived],
  fetchReport
)

onMounted(async () => {
  await Promise.all([fetchSuppliers(), loadAll()])
})
</script>
