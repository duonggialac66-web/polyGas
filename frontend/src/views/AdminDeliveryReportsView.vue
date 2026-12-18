<template>
  <EmployeeLayout :wide="true" @refresh="loadReports">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-purple-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Báo Cáo Giao Gas - Quản Lý</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-purple-100 text-purple-700 border border-purple-200">
            Admin
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Xem và quản lý báo cáo giao hàng của tất cả nhân viên</p>
      </div>
      <button
        @click="loadReports"
        class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
      >
        <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
        </svg>
        <span>Làm mới</span>
      </button>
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

    <!-- Filters -->
    <div class="bg-white p-4 rounded-xl border border-slate-200 mb-4 shadow-2xs">
      <div class="text-[11px] font-semibold uppercase tracking-wider text-slate-600 mb-3">Bộ lọc</div>
      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <div v-if="hasPermission('USER_VIEW')">
          <label class="block text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Nhân viên</label>
          <select
            v-model="filters.employeeId"
            @change="loadReports"
            class="w-full px-2.5 py-2 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800"
          >
            <option value="">Tất cả nhân viên</option>
            <option v-for="emp in employees" :key="emp.id" :value="emp.id">
              {{ emp.name }} ({{ emp.username }})
            </option>
          </select>
        </div>
        <div>
          <label class="block text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Ngày cụ thể</label>
          <input
            v-model="filters.reportDate"
            @change="onReportDateChange"
            type="date"
            class="w-full px-2.5 py-2 text-xs bg-slate-50 border border-slate-200 rounded-lg font-mono focus:outline-none focus:border-slate-800"
          />
        </div>
        <div>
          <label class="block text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Từ ngày</label>
          <input
            v-model="filters.fromDate"
            @change="loadReports"
            type="date"
            :disabled="!!filters.reportDate"
            class="w-full px-2.5 py-2 text-xs bg-slate-50 border border-slate-200 rounded-lg font-mono focus:outline-none focus:border-slate-800 disabled:opacity-50"
          />
        </div>
        <div>
          <label class="block text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Đến ngày</label>
          <input
            v-model="filters.toDate"
            @change="loadReports"
            type="date"
            :disabled="!!filters.reportDate"
            class="w-full px-2.5 py-2 text-xs bg-slate-50 border border-slate-200 rounded-lg font-mono focus:outline-none focus:border-slate-800 disabled:opacity-50"
          />
        </div>
      </div>
      <div class="flex items-center gap-2 mt-3 pt-3 border-t border-slate-100">
        <button
          @click="setToday"
          class="px-3 py-1.5 text-[11px] font-semibold text-sky-700 hover:bg-sky-50 border border-sky-200 rounded-lg"
        >
          Hôm nay
        </button>
        <button
          @click="setThisWeek"
          class="px-3 py-1.5 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded-lg"
        >
          Tuần này
        </button>
        <button
          @click="setThisMonth"
          class="px-3 py-1.5 text-[11px] font-semibold text-amber-700 hover:bg-amber-50 border border-amber-200 rounded-lg"
        >
          Tháng này
        </button>
        <button
          @click="resetFilters"
          class="px-3 py-1.5 text-[11px] font-semibold text-slate-600 hover:bg-slate-100 border border-slate-300 rounded-lg ml-auto"
        >
          Xóa bộ lọc
        </button>
      </div>
    </div>

    <!-- KPI Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng phiếu</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ reports.length }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Theo bộ lọc hiện tại</div>
      </div>
      <div class="bg-white border border-emerald-200 p-4 rounded-xl shadow-2xs bg-emerald-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Đã thu tiền</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">{{ countByPayment('PAID') }}</div>
      </div>
      <div class="bg-white border border-rose-200 p-4 rounded-xl shadow-2xs bg-rose-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-rose-700 uppercase mb-1">Ghi nợ</div>
        <div class="text-2xl font-bold font-mono text-rose-700">{{ countByPayment('DEBT') }}</div>
      </div>
      <div class="bg-white border border-blue-200 p-4 rounded-xl shadow-2xs bg-blue-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-blue-700 uppercase mb-1">Tổng thu</div>
        <div class="text-lg font-bold font-mono text-blue-700">{{ formatCurrency(totalCollected) }}</div>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-12">
      <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
      <p class="text-xs text-slate-500 mt-2">Đang tải báo cáo...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="reports.length === 0" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="text-3xl mb-2">📋</div>
      <p class="text-sm text-slate-500">Không có báo cáo giao gas nào</p>
      <p class="text-xs text-slate-400 mt-1">Thử thay đổi bộ lọc để xem báo cáo khác</p>
    </div>

    <!-- Reports List -->
    <div v-else class="space-y-3">
      <div
        v-for="report in reports"
        :key="report.id"
        class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:shadow-sm transition-shadow"
      >
        <div class="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
          <div class="flex-1 min-w-0">
            <!-- Top row -->
            <div class="flex items-center gap-2 mb-2.5">
              <span class="font-mono font-bold text-slate-900 text-sm">{{ report.containerType }}</span>
              <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border bg-slate-100 text-slate-700 border-slate-200">
                {{ report.quantity }} bình
              </span>
              <span
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border"
                :class="paymentMeta(report.paymentStatus).badge"
              >
                {{ paymentMeta(report.paymentStatus).label }}
              </span>
            </div>

            <!-- Details grid -->
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-1.5 text-xs">
              <div>
                <span class="text-slate-500">Nhân viên:</span>
                <span class="ml-1 font-bold text-purple-700">{{ report.employeeName || '—' }}</span>
              </div>
              <div>
                <span class="text-slate-500">Khách hàng:</span>
                <span class="ml-1 font-semibold text-slate-900">{{ report.customerName }}</span>
              </div>
              <div>
                <span class="text-slate-500">Ngày giao:</span>
                <span class="ml-1 font-semibold text-slate-800">{{ formatDate(report.reportDate) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Thành tiền:</span>
                <span class="ml-1 font-mono font-bold text-slate-900">{{ formatCurrency(report.total) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Thực thu:</span>
                <span class="ml-1 font-mono font-bold" :class="report.actualReceived > 0 ? 'text-emerald-700' : 'text-slate-500'">
                  {{ formatCurrency(report.actualReceived) }}
                </span>
                <span
                  v-if="(report.cashReceived || 0) > 0 || (report.transferReceived || 0) > 0"
                  class="ml-1 text-[10px] text-slate-500"
                >
                  (TM {{ formatCurrency(report.cashReceived || 0) }} · CK {{ formatCurrency(report.transferReceived || 0) }})
                </span>
                <span v-if="(report.remainingDebt || 0) > 0" class="ml-1 text-[10px] text-rose-600 font-semibold">
                  · còn nợ {{ formatCurrency(report.remainingDebt) }}
                </span>
              </div>
              <div>
                <span class="text-slate-500">Vỏ thu về:</span>
                <span class="ml-1 font-semibold text-slate-800">
                  {{ report.emptyReturnedQty || 0 }} đạt
                  <span v-if="report.damagedEmptyQty" class="text-rose-600">/ {{ report.damagedEmptyQty }} hỏng</span>
                </span>
              </div>
            </div>

            <!-- Notes -->
            <p v-if="report.notes" class="text-xs text-slate-500 mt-2 italic border-t border-slate-100 pt-2">
              {{ report.notes }}
            </p>
          </div>

          <!-- Right: Created timestamp -->
          <div class="shrink-0 text-[10px] text-slate-400 font-mono">
            {{ formatDateTime(report.createdAt) }}
          </div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import deliveryReportService from '../services/deliveryReportService'
import userService from '../services/userService'
import { usePermissions } from '../composables/usePermissions.js'
import { formatCurrency, formatDate, formatDateTime } from '../utils/shop.js'

const { hasPermission } = usePermissions()

const loading = ref(false)
const reports = ref([])
const employees = ref([])
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({
  employeeId: '',
  reportDate: new Date().toISOString().slice(0, 10), // Mặc định hôm nay
  fromDate: '',
  toDate: ''
})

const PAYMENT_STATUS_META = {
  PAID: { label: 'Đã thu', badge: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  DEBT: { label: 'Ghi nợ', badge: 'bg-rose-50 text-rose-700 border-rose-200' },
  TRANSFER: { label: 'Chuyển khoản', badge: 'bg-blue-50 text-blue-700 border-blue-200' }
}

function paymentMeta(status) {
  return PAYMENT_STATUS_META[status] || {
    label: status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

function countByPayment(status) {
  return reports.value.filter(r => r.paymentStatus === status).length
}

const totalCollected = computed(() => {
  return reports.value.reduce((sum, r) => sum + (r.actualReceived || 0), 0)
})

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
}

async function loadReports() {
  loading.value = true
  try {
    const params = {}
    if (filters.employeeId) params.employeeId = filters.employeeId
    if (filters.reportDate) {
      params.reportDate = filters.reportDate
    } else {
      if (filters.fromDate) params.fromDate = filters.fromDate
      if (filters.toDate) params.toDate = filters.toDate
    }
    
    const res = await deliveryReportService.getAllReports(params)
    reports.value = res?.data || []
  } catch (err) {
    showToast(err.message || 'Không tải được báo cáo', 'error')
    reports.value = []
  } finally {
    loading.value = false
  }
}

async function loadEmployees() {
  if (!hasPermission('USER_VIEW')) {
    employees.value = []
    return
  }
  try {
    const res = await userService.getUsers({ role: 'SHIPPER', status: 'ACTIVE' })
    employees.value = res?.data || []
  } catch (err) {
    employees.value = []
  }
}

function onReportDateChange() {
  // Khi chọn ngày cụ thể, xóa khoảng thời gian
  if (filters.reportDate) {
    filters.fromDate = ''
    filters.toDate = ''
  }
  loadReports()
}

function setToday() {
  filters.reportDate = new Date().toISOString().slice(0, 10)
  filters.fromDate = ''
  filters.toDate = ''
  loadReports()
}

function setThisWeek() {
  const today = new Date()
  const firstDay = new Date(today.setDate(today.getDate() - today.getDay() + 1))
  const lastDay = new Date(today.setDate(today.getDate() - today.getDay() + 7))
  
  filters.reportDate = ''
  filters.fromDate = firstDay.toISOString().slice(0, 10)
  filters.toDate = lastDay.toISOString().slice(0, 10)
  loadReports()
}

function setThisMonth() {
  const today = new Date()
  const firstDay = new Date(today.getFullYear(), today.getMonth(), 1)
  const lastDay = new Date(today.getFullYear(), today.getMonth() + 1, 0)
  
  filters.reportDate = ''
  filters.fromDate = firstDay.toISOString().slice(0, 10)
  filters.toDate = lastDay.toISOString().slice(0, 10)
  loadReports()
}

function resetFilters() {
  filters.employeeId = ''
  filters.reportDate = new Date().toISOString().slice(0, 10)
  filters.fromDate = ''
  filters.toDate = ''
  loadReports()
}

onMounted(async () => {
  await loadEmployees()
  await loadReports()
})
</script>
