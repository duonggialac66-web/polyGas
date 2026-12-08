<template>
  <EmployeeLayout>
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <h2 class="text-lg font-bold text-slate-900 tracking-tight">Danh Bạ Khách Hàng & Vị Trí GPS</h2>
        <p class="text-xs text-slate-500 mt-0.5">Tìm kiếm khách hàng, lưu tọa độ GPS để hỗ trợ nhân viên giao vận</p>
      </div>

      <button 
        @click="openCreateModal"
        class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors self-start sm:self-auto"
      >
        <span>➕ Thêm Khách Hàng Mới</span>
      </button>
    </div>

    <!-- Search Input Bar -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs">
      <input
        v-model="searchKeyword"
        @input="onSearchInput"
        type="text"
        placeholder="Tìm kiếm theo tên khách hàng, số điện thoại hoặc địa chỉ..."
        class="w-full px-3 py-1.5 text-xs text-slate-900 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 transition-colors placeholder:text-slate-400 font-medium"
      />
    </div>

    <!-- Loading State -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tìm danh bạ...</p>
    </div>

    <!-- Empty State -->
    <div v-else-if="customers.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Không tìm thấy khách hàng nào</p>
      <p class="text-xs text-slate-500 mt-1">Vui lòng thử tìm từ khóa khác hoặc bấm nút thêm khách hàng mới.</p>
    </div>

    <!-- Customers Table / List -->
    <div v-else class="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-2xs divide-y divide-slate-100">
      <div
        v-for="c in customers"
        :key="c.id"
        class="p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 hover:bg-slate-50 transition-colors"
      >
        <div class="flex-1 min-w-0">
          <div class="flex items-center gap-2 mb-1 flex-wrap">
            <h4 class="text-sm font-bold text-slate-900">{{ c.name }}</h4>
            <span v-if="c.phone" class="text-[11px] font-mono text-slate-600 bg-slate-100 px-2 py-0.5 rounded border border-slate-200">
              {{ c.phone }}
            </span>
            <span
              v-if="c.owedEmptyQty > 0"
              class="text-[11px] font-mono font-bold text-amber-800 bg-amber-50 px-2 py-0.5 rounded border border-amber-200"
            >
              Nợ {{ c.owedEmptyQty }} vỏ
            </span>
          </div>
          <p class="text-xs text-slate-600 truncate mb-1">
            Địa chỉ: {{ c.address || 'Chưa cập nhật địa chỉ' }}
          </p>
          <div v-if="c.notes" class="text-[11px] text-slate-500 italic truncate">
            "{{ c.notes }}"
          </div>
        </div>

        <div class="flex items-center justify-between sm:justify-end gap-2 pt-2.5 sm:pt-0 border-t border-slate-100 sm:border-0">
          <button
            type="button"
            @click="openHistoryDrawer(c)"
            class="px-3 py-1 bg-slate-900 hover:bg-slate-800 text-white rounded text-xs font-semibold transition-colors"
          >
            Lịch sử mua
          </button>

          <a
            v-if="c.latitude && c.longitude"
            :href="`https://www.google.com/maps/search/?api=1&query=${c.latitude},${c.longitude}`"
            target="_blank"
            class="px-3 py-1 bg-slate-100 hover:bg-slate-200 text-slate-800 border border-slate-300 rounded text-xs font-semibold transition-colors"
          >
            Dẫn đường GPS
          </a>

          <button
            @click="openEditModal(c)"
            class="p-1.5 text-slate-500 hover:text-slate-800 hover:bg-slate-200 rounded transition-colors"
            title="Sửa thông tin"
          >
            <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M15.232 5.232l3.536 3.536m-2.036-5.036a2.5 2.5 0 113.536 3.536L6.5 21.036H3v-3.572L16.732 3.732z" />
            </svg>
          </button>
        </div>
      </div>
    </div>

    <!-- Modal Form -->
    <div
      v-if="modal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs transition-opacity"
      @click.self="closeModal"
    >
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 overflow-hidden">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900">
            {{ modal.isEdit ? 'Cập Nhật Hồ Sơ Khách Hàng' : 'Thêm Mới Khách Hàng' }}
          </h3>
          <button @click="closeModal" class="p-1 text-slate-400 hover:text-slate-600">✕</button>
        </div>

        <form @submit.prevent="submitSaveCustomer" class="p-5 space-y-4">
          <div v-if="errors.general" class="p-3 bg-rose-50 border border-rose-200 rounded-lg text-xs text-rose-700">
            {{ errors.general }}
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Tên Khách Hàng <span class="text-rose-500">*</span>
            </label>
            <input
              type="text"
              v-model="customerForm.name"
              @input="delete errors.name"
              placeholder="VD: Quán Ăn Cô Ba, Bún Bò Huế..."
              :class="[
                'w-full px-3 py-2 text-xs text-slate-900 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                errors.name ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            />
            <p v-if="errors.name" class="text-xs text-rose-600 mt-1 font-medium">
              {{ errors.name }}
            </p>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Số Điện Thoại</label>
            <input
              type="tel"
              v-model="customerForm.phone"
              @input="delete errors.phone"
              placeholder="VD: 0901234567"
              :class="[
                'w-full px-3 py-2 text-xs text-slate-900 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                errors.phone ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            />
            <p v-if="errors.phone" class="text-xs text-rose-600 mt-1 font-medium">
              {{ errors.phone }}
            </p>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Địa Chỉ</label>
            <input
              type="text"
              v-model="customerForm.address"
              placeholder="VD: 123 Nguyễn Văn Cừ, Quận 5..."
              class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Vĩ Độ (Latitude)</label>
              <input
                type="number"
                step="any"
                v-model.number="customerForm.latitude"
                class="w-full px-3 py-1.5 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Kinh Độ (Longitude)</label>
              <input
                type="number"
                step="any"
                v-model.number="customerForm.longitude"
                class="w-full px-3 py-1.5 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
              />
            </div>
          </div>

          <button
            type="button"
            @click="getCurrentLocation"
            class="w-full py-1.5 px-3 bg-slate-100 hover:bg-slate-200 text-slate-800 border border-slate-300 text-xs font-semibold rounded-lg transition-colors"
          >
            📍 Lấy tọa độ GPS thiết bị hiện tại
          </button>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Ghi Chú</label>
            <textarea
              v-model="customerForm.notes"
              rows="2"
              class="w-full px-3 py-1.5 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            ></textarea>
          </div>

          <div class="pt-3 border-t border-slate-200 flex items-center justify-end gap-2">
            <button
              type="button"
              @click="closeModal"
              class="px-3.5 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-100 rounded-lg transition-colors"
            >
              Hủy
            </button>
            <button
              type="submit"
              :disabled="submitting"
              class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:bg-slate-400 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
            >
              {{ modal.isEdit ? 'Lưu Thay Đổi' : 'Thêm Khách Hàng' }}
            </button>
          </div>
        </form>
      </div>
    </div>
    <!-- Slide-over Drawer: Lịch Sử Mua Hàng Khách Hàng (T3.6) -->
    <div
      v-if="historyDrawer.isOpen"
      class="fixed inset-0 z-50 flex justify-end bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeHistoryDrawer"
    >
      <div class="bg-white w-full max-w-xl h-full shadow-2xl border-l border-slate-200 flex flex-col">
        <!-- Drawer Header -->
        <div class="px-5 py-4 border-b border-slate-200 bg-slate-50 flex items-start justify-between gap-3">
          <div class="min-w-0">
            <div class="flex items-center gap-2">
              <h3 class="text-base font-bold text-slate-900 truncate">
                {{ historyDrawer.customer?.name || 'Khách hàng' }}
              </h3>
              <span
                v-if="historyDrawer.customer?.customerTier"
                class="px-1.5 py-0.5 rounded text-[10px] font-bold bg-slate-200 text-slate-800"
              >
                {{ historyDrawer.customer.customerTier }}
              </span>
            </div>
            <p class="text-xs text-slate-500 mt-0.5 truncate">
              {{ historyDrawer.customer?.phone || 'Chưa có SĐT' }} · {{ historyDrawer.customer?.address || 'Chưa có địa chỉ' }}
            </p>
          </div>
          <button
            type="button"
            @click="closeHistoryDrawer"
            class="px-2 py-1 text-slate-500 hover:text-slate-900 hover:bg-slate-200 rounded text-xs font-bold"
          >
            Đóng
          </button>
        </div>

        <!-- Drawer Summary KPIs -->
        <div class="p-4 border-b border-slate-200 grid grid-cols-2 sm:grid-cols-4 gap-2.5 bg-white">
          <div class="p-2.5 rounded-lg bg-slate-50 border border-slate-200">
            <div class="text-[10px] font-semibold uppercase text-slate-500">Tổng Giao Dịch</div>
            <div class="text-sm font-bold font-mono text-slate-900">{{ historySummary.totalTransactions }} lượt</div>
          </div>
          <div class="p-2.5 rounded-lg bg-slate-50 border border-slate-200">
            <div class="text-[10px] font-semibold uppercase text-slate-500">Tổng Mua Hàng</div>
            <div class="text-sm font-bold font-mono text-slate-900">{{ formatCurrency(historySummary.totalSpent) }}</div>
          </div>
          <div class="p-2.5 rounded-lg border" :class="historySummary.totalMoneyDebt > 0 ? 'bg-rose-50 border-rose-200' : 'bg-slate-50 border-slate-200'">
            <div class="text-[10px] font-semibold uppercase" :class="historySummary.totalMoneyDebt > 0 ? 'text-rose-700' : 'text-slate-500'">Tổng Nợ Tiền</div>
            <div class="text-sm font-bold font-mono" :class="historySummary.totalMoneyDebt > 0 ? 'text-rose-700' : 'text-slate-900'">
              {{ formatCurrency(historySummary.totalMoneyDebt) }}
            </div>
          </div>
          <div class="p-2.5 rounded-lg border" :class="(historyDrawer.customer?.owedEmptyQty || 0) > 0 ? 'bg-amber-50 border-amber-200' : 'bg-slate-50 border-slate-200'">
            <div class="text-[10px] font-semibold uppercase" :class="(historyDrawer.customer?.owedEmptyQty || 0) > 0 ? 'text-amber-800' : 'text-slate-500'">Vỏ Đang Nợ</div>
            <div class="text-sm font-bold font-mono" :class="(historyDrawer.customer?.owedEmptyQty || 0) > 0 ? 'text-amber-800' : 'text-slate-900'">
              {{ historyDrawer.customer?.owedEmptyQty || 0 }} vỏ
            </div>
          </div>
        </div>

        <!-- Drawer Source Filter Tabs -->
        <div class="px-4 py-2.5 border-b border-slate-200 bg-slate-50 flex items-center gap-1.5 text-xs">
          <button
            type="button"
            @click="historyDrawer.tab = 'ALL'"
            class="px-2.5 py-1 rounded-md font-semibold transition-colors"
            :class="historyDrawer.tab === 'ALL' ? 'bg-slate-900 text-white' : 'text-slate-600 hover:bg-slate-200'"
          >
            Tất cả ({{ mergedCustomerHistory.length }})
          </button>
          <button
            type="button"
            @click="historyDrawer.tab = 'DELIVERY'"
            class="px-2.5 py-1 rounded-md font-semibold transition-colors"
            :class="historyDrawer.tab === 'DELIVERY' ? 'bg-slate-900 text-white' : 'text-slate-600 hover:bg-slate-200'"
          >
            Phiếu Giao ({{ historyDrawer.deliveries.length }})
          </button>
          <button
            type="button"
            @click="historyDrawer.tab = 'ORDER'"
            class="px-2.5 py-1 rounded-md font-semibold transition-colors"
            :class="historyDrawer.tab === 'ORDER' ? 'bg-slate-900 text-white' : 'text-slate-600 hover:bg-slate-200'"
          >
            Đơn Đặt Online ({{ historyDrawer.orders.length }})
          </button>
        </div>

        <!-- Drawer Body List (Mới nhất trước) -->
        <div class="flex-1 overflow-y-auto p-4 space-y-2.5">
          <div v-if="historyDrawer.loading" class="py-12 text-center text-xs text-slate-500">
            Đang tải lịch sử mua hàng...
          </div>
          <div v-else-if="filteredHistoryEntries.length === 0" class="py-12 text-center text-xs text-slate-400 border border-dashed border-slate-200 rounded-xl">
            Khách hàng này chưa có giao dịch mua gas nào.
          </div>
          <div
            v-for="entry in filteredHistoryEntries"
            :key="entry.key"
            class="p-3 rounded-xl border border-slate-200 bg-white hover:bg-slate-50/70 transition-colors"
          >
            <div class="flex items-center justify-between gap-2 mb-1">
              <div class="flex items-center gap-2 min-w-0">
                <span
                  class="px-1.5 py-0.5 rounded text-[10px] font-bold border"
                  :class="entry.source === 'DELIVERY' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-sky-50 text-sky-700 border-sky-200'"
                >
                  {{ entry.source === 'DELIVERY' ? 'Phiếu giao' : 'Đơn online' }}
                </span>
                <span class="text-xs font-bold text-slate-900 truncate">{{ entry.title }}</span>
              </div>
              <span class="text-[11px] font-mono text-slate-500 shrink-0">{{ entry.dateLabel }}</span>
            </div>

            <div class="text-xs text-slate-600 mb-1.5">{{ entry.detail }}</div>

            <div class="flex items-center justify-between text-xs pt-1.5 border-t border-slate-100">
              <div class="flex items-center gap-2">
                <span class="px-2 py-0.5 rounded text-[10px] font-semibold border" :class="entry.statusBadgeClass">
                  {{ entry.statusLabel }}
                </span>
                <span v-if="entry.debtShells > 0" class="text-[10px] font-bold text-amber-700">
                  Nợ {{ entry.debtShells }} vỏ
                </span>
              </div>
              <span class="font-mono font-bold text-slate-900">{{ formatCurrency(entry.amount) }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import customerService from '../services/customerService.js'
import { deliveryReportService } from '../services/deliveryReportService.js'
import { customerOrderService, orderStatusMeta } from '../services/customerOrderService.js'

const route = useRoute()
const router = useRouter()

const customers = ref([])
const loading = ref(false)
const submitting = ref(false)
const searchKeyword = ref('')
const errors = ref({})

const modal = reactive({
  isOpen: false,
  isEdit: false,
  editingId: null
})

const historyDrawer = reactive({
  isOpen: false,
  loading: false,
  tab: 'ALL',
  customer: null,
  deliveries: [],
  orders: []
})

const customerForm = reactive({
  name: '',
  phone: '',
  address: '',
  latitude: null,
  longitude: null,
  notes: ''
})

let debounceTimer = null
function onSearchInput() {
  clearTimeout(debounceTimer)
  debounceTimer = setTimeout(() => {
    fetchCustomers()
  }, 300)
}

async function fetchCustomers() {
  loading.value = true
  try {
    const data = await customerService.getCustomers(searchKeyword.value)
    customers.value = data || []
  } catch (err) {
    console.warn('Lỗi danh bạ khách:', err)
  } finally {
    loading.value = false
  }
}

function validateCustomerForm() {
  const errs = {}
  if (!customerForm.name || customerForm.name.trim().length < 2) {
    errs.name = 'Tên khách hàng phải có ít nhất 2 ký tự'
  }
  const phoneRegex = /^(0[35789][0-9]{8})$/
  if (customerForm.phone && !phoneRegex.test(customerForm.phone.trim())) {
    errs.phone = 'Số điện thoại không hợp lệ (VD: 0901234567)'
  }
  errors.value = errs
  return Object.keys(errs).length === 0
}

function openCreateModal() {
  modal.isOpen = true
  modal.isEdit = false
  modal.editingId = null
  errors.value = {}
  customerForm.name = ''
  customerForm.phone = ''
  customerForm.address = ''
  customerForm.latitude = null
  customerForm.longitude = null
  customerForm.notes = ''
}

function openEditModal(c) {
  modal.isOpen = true
  modal.isEdit = true
  modal.editingId = c.id
  errors.value = {}
  customerForm.name = c.name
  customerForm.phone = c.phone || ''
  customerForm.address = c.address || ''
  customerForm.latitude = c.latitude
  customerForm.longitude = c.longitude
  customerForm.notes = c.notes || ''
}

function closeModal() {
  modal.isOpen = false
  errors.value = {}
}

function getCurrentLocation() {
  if (navigator.geolocation) {
    navigator.geolocation.getCurrentPosition(
      pos => {
        customerForm.latitude = Number(pos.coords.latitude.toFixed(6))
        customerForm.longitude = Number(pos.coords.longitude.toFixed(6))
      },
      err => {
        alert('Không lấy được GPS: ' + err.message)
      }
    )
  } else {
    alert('Trình duyệt không hỗ trợ GPS')
  }
}

async function submitSaveCustomer() {
  if (!validateCustomerForm()) return

  submitting.value = true
  errors.value = {}
  try {
    const payload = {
      name: customerForm.name.trim(),
      phone: customerForm.phone ? customerForm.phone.trim() : null,
      address: customerForm.address ? customerForm.address.trim() : null,
      latitude: customerForm.latitude,
      longitude: customerForm.longitude,
      notes: customerForm.notes ? customerForm.notes.trim() : null
    }

    if (modal.isEdit) {
      await customerService.updateCustomer(modal.editingId, payload)
    } else {
      await customerService.createCustomer(payload)
    }

    closeModal()
    await fetchCustomers()
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      errors.value = err.fieldErrors
    } else {
      errors.value = { general: err.message || 'Lưu thông tin thất bại' }
    }
  } finally {
    submitting.value = false
  }
}

function formatCurrency(amount) {
  if (amount === undefined || amount === null) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount)
}

const mergedCustomerHistory = computed(() => {
  const entries = []

  for (const d of historyDrawer.deliveries) {
    const sortTs = d.createdAt ? new Date(d.createdAt).getTime() : (d.reportDate ? new Date(d.reportDate).getTime() : 0)
    const isPaid = d.paymentStatus === 'PAID'
    entries.push({
      key: 'del-' + d.id,
      source: 'DELIVERY',
      sortTs,
      dateLabel: d.reportDate || (d.createdAt ? String(d.createdAt).slice(0, 10) : '—'),
      title: `${d.containerType || 'Bình gas'} × ${d.quantity || 0}`,
      detail: `Shipper: ${d.employeeName || '—'} · Đã trả ${d.returnedShells ?? 0} vỏ`,
      amount: Number(d.total) || 0,
      debtShells: Number(d.debtShells) || 0,
      statusLabel: isPaid ? 'Đã thu tiền' : 'Còn nợ tiền',
      statusBadgeClass: isPaid ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-rose-50 text-rose-700 border-rose-200'
    })
  }

  for (const o of historyDrawer.orders) {
    const sortTs = o.createdAt ? new Date(o.createdAt).getTime() : 0
    const meta = orderStatusMeta(o.status)
    const itemSummary = Array.isArray(o.items) && o.items.length > 0
      ? o.items.map(i => `${i.containerType} × ${i.quantity}`).join(', ')
      : `${o.totalQuantity || 0} bình`
    entries.push({
      key: 'ord-' + o.id,
      source: 'ORDER',
      sortTs,
      dateLabel: o.createdAt ? String(o.createdAt).slice(0, 10) : '—',
      title: o.orderCode || 'Đơn đặt gas',
      detail: `${itemSummary}${o.assignedEmployeeName ? ' · Shipper: ' + o.assignedEmployeeName : ''}`,
      amount: Number(o.totalAmount) || 0,
      debtShells: 0,
      statusLabel: meta.label,
      statusBadgeClass: meta.badge
    })
  }

  entries.sort((a, b) => b.sortTs - a.sortTs)
  return entries
})

const filteredHistoryEntries = computed(() => {
  if (historyDrawer.tab === 'DELIVERY') {
    return mergedCustomerHistory.value.filter(e => e.source === 'DELIVERY')
  }
  if (historyDrawer.tab === 'ORDER') {
    return mergedCustomerHistory.value.filter(e => e.source === 'ORDER')
  }
  return mergedCustomerHistory.value
})

const historySummary = computed(() => {
  const totalTransactions = historyDrawer.deliveries.length + historyDrawer.orders.length
  const totalDeliverySpent = historyDrawer.deliveries.reduce((s, d) => s + (Number(d.total) || 0), 0)
  const linkedOrderIds = new Set(historyDrawer.deliveries.map(d => d.customerOrderId).filter(Boolean))
  const unlinkedOrderSpent = historyDrawer.orders
    .filter(o => o.status === 'COMPLETED' && !linkedOrderIds.has(o.id))
    .reduce((s, o) => s + (Number(o.totalAmount) || 0), 0)
  const totalMoneyDebt = historyDrawer.deliveries
    .filter(d => d.paymentStatus === 'DEBT')
    .reduce((s, d) => s + Math.max(0, (Number(d.total) || 0) - (Number(d.actualReceived) || 0)), 0)

  return {
    totalTransactions,
    totalSpent: totalDeliverySpent + unlinkedOrderSpent,
    totalMoneyDebt
  }
})

async function openHistoryDrawer(customer) {
  if (!customer?.id) return
  historyDrawer.isOpen = true
  historyDrawer.loading = true
  historyDrawer.tab = 'ALL'
  historyDrawer.customer = customer
  historyDrawer.deliveries = []
  historyDrawer.orders = []

  try {
    const [detail, delivRes, orderRes] = await Promise.all([
      customerService.getCustomerById(customer.id).catch(() => customer),
      deliveryReportService.getReports({ customerId: customer.id }).catch(() => ({ data: [] })),
      customerOrderService.getOrders({ customerId: customer.id }).catch(() => [])
    ])
    historyDrawer.customer = detail || customer
    historyDrawer.deliveries = Array.isArray(delivRes?.data) ? delivRes.data : []
    historyDrawer.orders = Array.isArray(orderRes) ? orderRes : []
  } catch (err) {
    console.warn('Lỗi tải lịch sử mua hàng khách:', err)
  } finally {
    historyDrawer.loading = false
  }
}

function closeHistoryDrawer() {
  historyDrawer.isOpen = false
  if (route.query.customerId) {
    router.replace({ path: '/customers' })
  }
}

onMounted(async () => {
  await fetchCustomers()
  const qCustomerId = route.query.customerId
  if (qCustomerId) {
    const found = customers.value.find(c => String(c.id) === String(qCustomerId))
    await openHistoryDrawer(found || { id: qCustomerId })
  }
})
</script>
