<template>
  <EmployeeLayout :wide="true" @refresh="loadReports">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-emerald-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Báo Cáo Giao Gas</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-emerald-100 text-emerald-700 border border-emerald-200">
            Shipper
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Lịch sử phiếu giao hàng và đối soát thanh toán</p>
      </div>
      <button
        @click="loadReports"
        class="inline-flex min-h-[44px] items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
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
      class="app-toast flex items-start justify-between gap-3 rounded-lg border px-4 py-2.5 text-xs"
      :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'"
    >
      <span>{{ toast.message }}</span>
      <button class="-my-2 inline-flex min-h-[44px] shrink-0 items-center px-2 font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPI Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng phiếu</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ reports.length }}</div>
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
        <div class="text-[11px] font-semibold tracking-wider text-blue-700 uppercase mb-1">Chuyển khoản</div>
        <div class="text-2xl font-bold font-mono text-blue-700">{{ countByPayment('TRANSFER') }}</div>
      </div>
    </div>

    <!-- Filter Tabs -->
    <div class="bg-white rounded-xl border border-slate-200 mb-4 shadow-2xs overflow-hidden">
      <div class="flex items-center gap-1 px-2.5 pt-2.5 pb-2 overflow-x-auto whitespace-nowrap">
        <button
          v-for="tab in filterTabs"
          :key="tab.value"
          @click="activeFilter = tab.value"
          class="inline-flex min-h-[44px] items-center justify-center px-3 py-1 rounded-md text-[11px] font-semibold border transition-colors"
          :class="activeFilter === tab.value
            ? 'bg-slate-900 text-white border-slate-900'
            : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
        >
          {{ tab.label }}
          <span class="ml-1 font-mono text-[10px]" :class="activeFilter === tab.value ? 'text-slate-300' : 'text-slate-400'">
            {{ tab.value === 'ALL' ? reports.length : countByPayment(tab.value) }}
          </span>
        </button>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-12">
      <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
      <p class="text-xs text-slate-500 mt-2">Đang tải báo cáo...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="filteredReports.length === 0" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="text-3xl mb-2">📋</div>
      <p class="text-sm text-slate-500">Chưa có báo cáo giao gas nào</p>
      <p class="text-xs text-slate-400 mt-1">Hoàn thành đơn hàng để tạo báo cáo tự động</p>
    </div>

    <!-- Reports List -->
    <div v-else class="space-y-3">
      <div
        v-for="report in filteredReports"
        :key="report.id"
        class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:shadow-sm transition-shadow"
      >
        <div class="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
          <div class="flex-1 min-w-0">
            <!-- Top row: container type + quantity + payment badge -->
            <div class="flex items-center gap-2 mb-2.5">
              <span class="font-mono font-bold text-slate-900 text-sm">{{ report.containerType }}</span>
              <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border bg-slate-100 text-slate-700 border-slate-200">
                {{ report.quantity }} bình
              </span>
              <span
                v-if="report.deliveryShiftCode"
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border bg-indigo-50 text-indigo-700 border-indigo-200 font-mono"
              >
                Ca {{ report.deliveryShiftCode }}
              </span>
              <span
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border"
                :class="paymentMeta(report.paymentStatus).badge"
              >
                {{ paymentMeta(report.paymentStatus).label }}
              </span>
              <span
                v-if="report.paymentStatus === 'TRANSFER'"
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border bg-blue-50 text-blue-700 border-blue-200"
              >
                Cần đối soát
              </span>
            </div>

            <!-- Details grid -->
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-1.5 text-xs">
              <div>
                <span class="text-slate-500">Khách hàng:</span>
                <span class="ml-1 font-bold text-slate-900">{{ report.customerName }}</span>
              </div>
              <div>
                <span class="text-slate-500">Ngày giao:</span>
                <span class="ml-1 font-semibold text-slate-800">{{ formatDate(report.reportDate) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Đơn giá:</span>
                <span class="ml-1 font-mono text-slate-800">{{ formatCurrency(report.unitPrice) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Thành tiền:</span>
                <span class="ml-1 font-mono font-bold text-slate-900">{{ formatCurrency(report.total) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Vỏ thu về:</span>
                <span class="ml-1 font-semibold text-slate-800">
                  {{ report.emptyReturnedQty || 0 }} đạt
                  <span v-if="report.damagedEmptyQty" class="text-rose-600">/ {{ report.damagedEmptyQty }} hỏng</span>
                </span>
              </div>
              <div>
                <span class="text-slate-500">Thực thu:</span>
                <span class="ml-1 font-mono font-bold" :class="report.actualReceived > 0 ? 'text-emerald-700' : 'text-slate-500'">
                  {{ formatCurrency(report.actualReceived) }}
                </span>
              </div>
            </div>

            <!-- Notes -->
            <p v-if="report.notes" class="text-xs text-slate-500 mt-2 italic border-t border-slate-100 pt-2">
              {{ report.notes }}
            </p>

            <!-- Receipt link for TRANSFER -->
            <div v-if="report.receiptUrl" class="mt-2 flex items-center gap-1.5">
              <svg class="w-3.5 h-3.5 text-blue-500" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                <path stroke-linecap="round" stroke-linejoin="round" d="M13.828 10.172a4 4 0 00-5.656 0l-4 4a4 4 0 105.656 5.656l1.102-1.101m-.758-4.899a4 4 0 005.656 0l4-4a4 4 0 00-5.656-5.656l-1.1 1.1" />
              </svg>
              <a :href="report.receiptUrl" target="_blank" class="text-xs text-blue-600 hover:underline font-semibold">
                Xem biên lai chuyển khoản
              </a>
            </div>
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
import { PAYMENT_STATUS_META } from '../services/customerOrderService'

const loading = ref(false)
const reports = ref([])
const activeFilter = ref('ALL')

const toast = reactive({ message: '', type: 'success' })

const filterTabs = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'PAID', label: 'Đã thu' },
  { value: 'DEBT', label: 'Ghi nợ' },
  { value: 'TRANSFER', label: 'Chuyển khoản' }
]

const filteredReports = computed(() => {
  if (activeFilter.value === 'ALL') return reports.value
  return reports.value.filter(r => r.paymentStatus === activeFilter.value)
})

function countByPayment(status) {
  return reports.value.filter(r => r.paymentStatus === status).length
}

function paymentMeta(status) {
  return PAYMENT_STATUS_META[status] || {
    label: status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

function formatCurrency(value) {
  if (value == null) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(value)
}

function formatDate(dateStr) {
  if (!dateStr) return '—'
  const d = new Date(dateStr)
  return d.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' })
}

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return d.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })
}

async function loadReports() {
  loading.value = true
  try {
    const result = await deliveryReportService.getMyReports()
    reports.value = result?.data || result || []
  } catch (err) {
    toast.message = 'Lỗi tải báo cáo: ' + (err?.response?.data?.message || err.message)
    toast.type = 'error'
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadReports()
})
</script>
