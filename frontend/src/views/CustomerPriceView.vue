<template>
  <EmployeeLayout :wide="true" @refresh="fetchPrices">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Bảng Giá Riêng Khách Hàng</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Giá Ưu Đãi</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Thiết lập giá bán riêng theo từng khách × loại bình, so sánh trực tiếp với giá chuẩn</p>
      </div>

      <button
        @click="openCreateModal"
        class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors self-start sm:self-auto"
      >
        <ShopIcon name="plus" size="sm" />
        <span>Thiết Lập Giá Riêng</span>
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

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Cấu Hình Giá Riêng</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ prices.length }} <span class="text-xs font-normal text-slate-500">dòng giá</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Theo bộ lọc hiện tại</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-sky-700 uppercase mb-1">Khách Có Giá Riêng</div>
        <div class="text-2xl font-bold font-mono text-sky-700">
          {{ stats.customerCount }} <span class="text-xs font-normal text-slate-500">khách</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đang được hưởng giá ưu đãi</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Loại Bình Áp Dụng</div>
        <div class="text-2xl font-bold font-mono text-slate-700">
          {{ stats.containerCount }} <span class="text-xs font-normal text-slate-500">loại</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Số loại bình có giá riêng</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider uppercase mb-1" :class="stats.avgDiffPercent >= 0 ? 'text-rose-700' : 'text-emerald-700'">
          Chênh Lệch Bình Quân
        </div>
        <div class="text-2xl font-bold font-mono" :class="stats.avgDiffPercent >= 0 ? 'text-rose-700' : 'text-emerald-700'">
          {{ stats.avgDiffPercent > 0 ? '+' : '' }}{{ stats.avgDiffPercent }}%
        </div>
        <div class="text-[10px] text-slate-400 mt-1">So với giá chuẩn của kho</div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col lg:flex-row lg:items-center gap-2">
      <input
        v-model="keyword"
        type="text"
        placeholder="Tìm theo tên khách hoặc loại bình..."
        class="flex-1 px-3 py-1.5 text-xs text-slate-900 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white transition-colors placeholder:text-slate-400 font-medium"
      />

      <div class="flex flex-col sm:flex-row gap-2">
        <select
          v-model="filters.customerId"
          @change="fetchPrices"
          class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white font-medium text-slate-700 max-w-xs"
        >
          <option value="">Tất cả khách hàng</option>
          <option v-for="c in customers" :key="c.id" :value="c.id">{{ c.name }}</option>
        </select>

        <select
          v-model="filters.inventoryId"
          @change="fetchPrices"
          class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white font-medium text-slate-700"
        >
          <option value="">Tất cả loại bình</option>
          <option v-for="inv in inventories" :key="inv.id" :value="inv.id">{{ inv.containerType }}</option>
        </select>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải bảng giá riêng...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="filteredPrices.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa có cấu hình giá riêng nào</p>
      <p class="text-xs text-slate-500 mt-1">
        Khách hàng đang dùng giá chuẩn. Bấm "Thiết Lập Giá Riêng" để tạo giá ưu đãi.
      </p>
    </div>

    <!-- Table -->
    <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Khách Hàng</th>
              <th class="py-2.5 px-4">Loại Bình Gas</th>
              <th class="py-2.5 px-4 text-right">Giá Chuẩn</th>
              <th class="py-2.5 px-4 text-right">Giá Riêng</th>
              <th class="py-2.5 px-4 text-right">Chênh Lệch</th>
              <th class="py-2.5 px-4 text-center">Cập Nhật</th>
              <th class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="row in filteredPrices" :key="row.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-4">
                <div class="font-semibold text-slate-800">{{ row.customerName || '—' }}</div>
                <div class="text-[11px] text-slate-500">
                  Hạng:
                  <span class="font-semibold text-slate-600">{{ row.customerTier || 'Thường' }}</span>
                </div>
              </td>

              <td class="py-3 px-4 font-semibold text-slate-700">{{ row.containerType || '—' }}</td>

              <td class="py-3 px-4 text-right font-mono text-slate-500">
                {{ formatCurrency(row.defaultMinPrice) }}
              </td>

              <td class="py-3 px-4 text-right font-mono font-bold text-slate-900">
                {{ formatCurrency(row.currentPrice) }}
              </td>

              <td class="py-3 px-4 text-right">
                <span
                  class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-bold font-mono"
                  :class="diffClasses(row)"
                >
                  {{ diffLabel(row) }}
                </span>
                <div v-if="row.previousPrice" class="text-[10px] text-slate-400 mt-0.5 font-mono">
                  Giá cũ: {{ formatCurrency(row.previousPrice) }}
                </div>
              </td>

              <td class="py-3 px-4 text-center text-[11px] text-slate-500 font-mono">
                {{ formatDate(row.updatedAt) }}
              </td>

              <td class="py-3 px-4 text-right">
                <div class="flex items-center justify-end gap-1">
                  <button
                    @click="openEditModal(row)"
                    class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
                  >
                    Sửa
                  </button>
                  <button
                    @click="deletePrice(row)"
                    class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors"
                  >
                    Xoá
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ===== Form Modal ===== -->
    <div
      v-if="modal.isOpen"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeModal"
    >
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ modal.isEdit ? 'Cập Nhật Giá Riêng' : 'Thiết Lập Giá Riêng Cho Khách' }}
          </h3>
          <button @click="closeModal" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitForm" class="p-5 space-y-4 text-xs">
          <div v-if="errors.general" class="p-2.5 bg-rose-50 border border-rose-200 text-rose-700 rounded-lg">
            {{ errors.general }}
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Khách Hàng <span class="text-rose-500">*</span></label>
            <select
              v-model="form.customerId"
              :class="[
                'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                errors.customerId ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            >
              <option value="">— Chọn khách hàng —</option>
              <option v-for="c in customers" :key="c.id" :value="c.id">
                {{ c.name }}{{ c.phone ? ' · ' + c.phone : '' }}
              </option>
            </select>
            <p v-if="errors.customerId" class="text-rose-600 mt-1 font-medium">{{ errors.customerId }}</p>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Loại Bình Gas <span class="text-rose-500">*</span></label>
            <select
              v-model="form.inventoryId"
              @change="onInventoryChange"
              :class="[
                'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                errors.inventoryId ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            >
              <option value="">— Chọn loại bình —</option>
              <option v-for="inv in inventories" :key="inv.id" :value="inv.id">
                {{ inv.containerType }} (giá chuẩn {{ formatCurrency(inv.defaultMinPrice) }})
              </option>
            </select>
            <p v-if="errors.inventoryId" class="text-rose-600 mt-1 font-medium">{{ errors.inventoryId }}</p>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Giá Bán Riêng (VNĐ) <span class="text-rose-500">*</span></label>
            <input
              v-model.number="form.currentPrice"
              type="number"
              min="0"
              step="1000"
              :class="[
                'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-mono font-semibold text-right',
                errors.currentPrice ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            />
            <p v-if="errors.currentPrice" class="text-rose-600 mt-1 font-medium">{{ errors.currentPrice }}</p>

            <div v-if="selectedInventory" class="mt-2 rounded-lg border border-slate-200 bg-slate-50 p-2.5 space-y-1">
              <div class="flex items-center justify-between">
                <span class="text-[11px] text-slate-500">Giá chuẩn của kho</span>
                <span class="font-mono font-semibold text-slate-700">{{ formatCurrency(selectedInventory.defaultMinPrice) }}</span>
              </div>
              <div class="flex items-center justify-between">
                <span class="text-[11px] text-slate-500">Chênh lệch so với giá chuẩn</span>
                <span class="font-mono font-bold" :class="formDiff >= 0 ? 'text-rose-600' : 'text-emerald-700'">
                  {{ diffLabel({ currentPrice: form.currentPrice, defaultMinPrice: selectedInventory.defaultMinPrice }) }}
                </span>
              </div>
            </div>
          </div>

          <p class="text-[11px] text-slate-500 leading-relaxed">
            Giá riêng chỉ áp dụng cho khách hàng này khi đặt gas qua cổng khách hàng.
            Xoá cấu hình sẽ đưa khách về dùng giá chuẩn.
          </p>

          <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <button
              type="button"
              @click="closeModal"
              class="px-3.5 py-1.5 text-slate-600 hover:text-slate-800 hover:bg-slate-100 rounded-lg font-semibold transition-colors"
            >
              Hủy
            </button>
            <button
              type="submit"
              :disabled="submitting"
              class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold shadow-2xs transition-colors"
            >
              {{ submitting ? 'Đang lưu...' : (modal.isEdit ? 'Lưu Thay Đổi' : 'Thiết Lập Giá') }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import customerPriceService from '../services/customerPriceService.js'
import customerService from '../services/customerService.js'
import { inventoryService } from '../services/inventoryService.js'
import { formatCurrency } from '../utils/shop.js'

const prices = ref([])
const customers = ref([])
const inventories = ref([])
const loading = ref(false)
const submitting = ref(false)
const keyword = ref('')
const errors = ref({})
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({ customerId: '', inventoryId: '' })
const modal = reactive({ isOpen: false, isEdit: false, editingId: null })

const form = reactive({ customerId: '', inventoryId: '', currentPrice: 0 })

const filteredPrices = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return prices.value
  return prices.value.filter(row =>
    (row.customerName || '').toLowerCase().includes(kw) ||
    (row.containerType || '').toLowerCase().includes(kw)
  )
})

const stats = computed(() => {
  const list = prices.value
  const customerCount = new Set(list.map(row => row.customerId).filter(Boolean)).size
  const containerCount = new Set(list.map(row => row.inventoryId).filter(Boolean)).size
  const diffs = list
    .filter(row => Number(row.defaultMinPrice) > 0 && row.currentPrice !== null && row.currentPrice !== undefined)
    .map(row => (Number(row.currentPrice) - Number(row.defaultMinPrice)) / Number(row.defaultMinPrice) * 100)
  const avgDiffPercent = diffs.length
    ? Math.round((diffs.reduce((sum, value) => sum + value, 0) / diffs.length) * 10) / 10
    : 0
  return { customerCount, containerCount, avgDiffPercent }
})

const selectedInventory = computed(() =>
  inventories.value.find(inv => inv.id === form.inventoryId) || null
)

const formDiff = computed(() => {
  if (!selectedInventory.value) return 0
  return (Number(form.currentPrice) || 0) - (Number(selectedInventory.value.defaultMinPrice) || 0)
})

function diffAmount(row) {
  const current = Number(row.currentPrice) || 0
  const standard = Number(row.defaultMinPrice) || 0
  return current - standard
}

function diffLabel(row) {
  const amount = diffAmount(row)
  const standard = Number(row.defaultMinPrice) || 0
  if (!amount) return 'Ngang giá chuẩn'
  const percent = standard > 0 ? ` (${amount > 0 ? '+' : ''}${Math.round((amount / standard) * 1000) / 10}%)` : ''
  return `${amount > 0 ? '+' : '-'}${formatCurrency(Math.abs(amount))}${percent}`
}

function diffClasses(row) {
  const amount = diffAmount(row)
  if (amount > 0) return 'bg-rose-50 text-rose-700 border-rose-200'
  if (amount < 0) return 'bg-emerald-50 text-emerald-700 border-emerald-200'
  return 'bg-slate-50 text-slate-500 border-slate-200'
}

function formatDate(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value).slice(0, 10)
  return `${String(date.getDate()).padStart(2, '0')}/${String(date.getMonth() + 1).padStart(2, '0')}/${date.getFullYear()}`
}

let toastTimer = null

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.message = '' }, 4000)
}

async function fetchPrices() {
  loading.value = true
  try {
    prices.value = await customerPriceService.getCustomerPrices({
      customerId: filters.customerId,
      inventoryId: filters.inventoryId
    })
  } catch (err) {
    showToast(err.message || 'Không tải được bảng giá riêng', 'error')
  } finally {
    loading.value = false
  }
}

async function fetchLookups() {
  try {
    const [customerRes, inventoryRes] = await Promise.all([
      customerService.getAll(),
      inventoryService.getInventories()
    ])
    const customerList = customerRes?.data !== undefined ? customerRes.data : customerRes
    customers.value = Array.isArray(customerList) ? customerList : []
    inventories.value = inventoryRes.data || []
  } catch (err) {
    console.warn('Không tải được danh mục khách hàng / kho:', err)
  }
}

function resetForm() {
  form.customerId = ''
  form.inventoryId = ''
  form.currentPrice = 0
  errors.value = {}
}

function openCreateModal() {
  resetForm()
  modal.isEdit = false
  modal.editingId = null
  modal.isOpen = true
}

function openEditModal(row) {
  resetForm()
  modal.isEdit = true
  modal.editingId = row.id
  modal.isOpen = true
  form.customerId = row.customerId || ''
  form.inventoryId = row.inventoryId || ''
  form.currentPrice = Number(row.currentPrice) || 0
}

function onInventoryChange() {
  const inventory = selectedInventory.value
  if (inventory && (!form.currentPrice || Number(form.currentPrice) <= 0)) {
    form.currentPrice = Number(inventory.defaultMinPrice) || 0
  }
}

function closeModal() {
  modal.isOpen = false
  errors.value = {}
}

function validateForm() {
  const errs = {}
  if (!form.customerId) errs.customerId = 'Vui lòng chọn khách hàng'
  if (!form.inventoryId) errs.inventoryId = 'Vui lòng chọn loại bình gas'
  if (form.currentPrice === null || form.currentPrice === '' || Number(form.currentPrice) < 0) {
    errs.currentPrice = 'Giá bán riêng không được để trống hoặc âm'
  }
  errors.value = errs
  return Object.keys(errs).length === 0
}

async function submitForm() {
  if (!validateForm()) return

  submitting.value = true
  errors.value = {}
  try {
    const payload = {
      customerId: form.customerId,
      inventoryId: form.inventoryId,
      currentPrice: Number(form.currentPrice) || 0
    }

    if (modal.isEdit) {
      await customerPriceService.updateCustomerPrice(modal.editingId, payload)
      showToast('Đã cập nhật giá riêng cho khách hàng')
    } else {
      await customerPriceService.createCustomerPrice(payload)
      showToast('Đã thiết lập giá riêng cho khách hàng')
    }

    closeModal()
    await fetchPrices()
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      errors.value = err.fieldErrors
    } else {
      errors.value = { general: err.message || 'Lưu bảng giá riêng thất bại' }
    }
  } finally {
    submitting.value = false
  }
}

async function deletePrice(row) {
  const accepted = window.confirm(
    `Xoá giá riêng của "${row.customerName}" cho "${row.containerType}"?\n\nKhách hàng sẽ quay về dùng giá chuẩn của kho.`
  )
  if (!accepted) return

  try {
    await customerPriceService.deleteCustomerPrice(row.id)
    showToast(`Đã xoá giá riêng của "${row.customerName}"`)
    await fetchPrices()
  } catch (err) {
    showToast(err.message || 'Xoá giá riêng thất bại', 'error')
  }
}

onMounted(async () => {
  await Promise.all([fetchLookups(), fetchPrices()])
})

onBeforeUnmount(() => {
  clearTimeout(toastTimer)
})
</script>
