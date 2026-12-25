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
          <div class="flex flex-wrap items-center gap-2 mb-1">
            <h4 class="text-sm font-bold text-slate-900">{{ c.name }}</h4>
            <span v-if="c.phone" class="text-[11px] font-mono text-slate-600 bg-slate-100 px-2 py-0.5 rounded border border-slate-200">
              {{ c.phone }}
            </span>
            <span
              v-if="c.username"
              class="text-[10px] font-bold px-2 py-0.5 rounded border"
              :class="c.accountStatus === 'INACTIVE' ? 'bg-rose-50 text-rose-700 border-rose-200' : 'bg-indigo-50 text-indigo-700 border-indigo-200'"
            >
              TK Web: @{{ c.username }} · {{ c.accountStatus === 'INACTIVE' ? 'Đã khóa' : 'Hoạt động' }}
            </span>
            <span
              v-else
              class="text-[10px] font-semibold text-slate-500 bg-slate-100 px-2 py-0.5 rounded border border-slate-200"
            >
              Chưa có TK
            </span>
          </div>
          <div
            v-if="c.username && c.accountStatus === 'INACTIVE' && c.lockReason"
            class="mb-1 inline-flex items-start gap-1.5 text-[11px] text-rose-700 bg-rose-50 border border-rose-200 rounded px-2 py-0.5 max-w-full"
            :title="c.lockReason"
          >
            <span class="font-semibold shrink-0">Lý do khóa:</span>
            <span class="truncate">{{ c.lockReason }}</span>
          </div>
          <p class="text-xs text-slate-600 truncate mb-1">
            Địa chỉ: {{ c.address || 'Chưa cập nhật địa chỉ' }}
          </p>
          <div v-if="c.notes" class="text-[11px] text-slate-500 italic truncate">
            "{{ c.notes }}"
          </div>
        </div>

        <div class="flex items-center justify-between sm:justify-end gap-2 pt-2.5 sm:pt-0 border-t border-slate-100 sm:border-0">
          <a
            v-if="c.latitude && c.longitude"
            :href="`https://www.google.com/maps/search/?api=1&query=${c.latitude},${c.longitude}`"
            target="_blank"
            class="px-3 py-1 bg-slate-100 hover:bg-slate-200 text-slate-800 border border-slate-300 rounded text-xs font-semibold transition-colors"
          >
            Dẫn đường GPS
          </a>

          <button
            v-if="isAdmin && c.username"
            @click="openAccountStatusModal(c)"
            class="px-2.5 py-1 rounded text-[11px] font-semibold border transition-colors"
            :class="c.accountStatus === 'INACTIVE'
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200 hover:bg-emerald-100'
              : 'bg-rose-50 text-rose-700 border-rose-200 hover:bg-rose-100'"
            :title="c.accountStatus === 'INACTIVE' ? 'Mở khóa tài khoản khách hàng' : 'Khóa tài khoản khách hàng'"
          >
            {{ c.accountStatus === 'INACTIVE' ? 'Mở TK' : 'Khóa TK' }}
          </button>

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
          <div
            v-if="!modal.isEdit"
            class="px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg text-[11px] text-slate-600 leading-relaxed"
          >
            Khách thêm tại đây chưa có tài khoản web (khách tự đăng ký tại <span class="font-mono text-slate-800">/shop/register</span> sẽ tự gắn tài khoản).
          </div>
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

    <!-- Modal Khóa / Mở Khóa Tài Khoản Khách Hàng -->
    <div
      v-if="accountModal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs transition-opacity"
      @click.self="closeAccountStatusModal"
    >
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 overflow-hidden">
        <div
          class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between"
          :class="accountModal.isUnlock ? 'bg-emerald-50/70' : 'bg-rose-50/70'"
        >
          <div>
            <h3 class="text-sm font-bold text-slate-900">
              {{ accountModal.isUnlock ? 'Mở Khóa Tài Khoản Khách Hàng' : 'Khóa Tài Khoản Khách Hàng' }}
            </h3>
            <p class="text-[11px] text-slate-600 mt-0.5">
              {{ accountModal.customer?.name }} ·
              <span class="font-mono font-semibold text-slate-800">@{{ accountModal.customer?.username }}</span>
            </p>
          </div>
          <button
            type="button"
            @click="closeAccountStatusModal"
            :disabled="accountModal.submitting"
            class="p-1 text-slate-400 hover:text-slate-600 disabled:opacity-50"
          >
            ✕
          </button>
        </div>

        <form @submit.prevent="submitAccountStatusToggle" novalidate class="p-5 space-y-4">
          <div
            v-if="accountModal.generalError"
            class="p-3 bg-rose-50 border border-rose-200 rounded-lg text-xs text-rose-700 font-medium"
          >
            {{ accountModal.generalError }}
          </div>

          <template v-if="accountModal.isUnlock">
            <div class="p-3 bg-emerald-50 border border-emerald-200 rounded-lg text-xs text-emerald-800 leading-relaxed">
              Tài khoản <span class="font-mono font-bold">@{{ accountModal.customer?.username }}</span> sẽ được kích hoạt lại để khách hàng tiếp tục đăng nhập và đặt gas online.
            </div>

            <div class="p-3 bg-slate-50 border border-slate-200 rounded-lg">
              <div class="text-[11px] font-semibold text-slate-600 mb-1">Lý do đã khóa trước đó</div>
              <p v-if="accountModal.customer?.lockReason" class="text-xs text-rose-700 font-medium whitespace-pre-wrap break-words">
                {{ accountModal.customer.lockReason }}
              </p>
              <p v-else class="text-xs text-slate-400 italic">
                Không ghi nhận lý do khóa trước đó.
              </p>
            </div>
          </template>

          <template v-else>
            <div class="p-3 bg-amber-50 border border-amber-200 rounded-lg text-[11px] text-amber-800 leading-relaxed">
              Phiên đăng nhập hiện tại của khách hàng sẽ bị thu hồi ngay lập tức; toàn bộ lịch sử đơn hàng, công nợ tiền và công nợ vỏ vẫn được giữ nguyên.
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1.5">
                Chọn nhanh lý do
              </label>
              <div class="flex flex-wrap gap-1.5">
                <button
                  v-for="preset in LOCK_REASON_PRESETS"
                  :key="preset"
                  type="button"
                  @click="selectLockReasonPreset(preset)"
                  class="px-2.5 py-1 rounded-full text-[11px] font-medium border transition-colors"
                  :class="accountModal.lockReason.trim() === preset
                    ? 'bg-rose-600 text-white border-rose-600'
                    : 'bg-slate-50 text-slate-700 border-slate-200 hover:bg-rose-50 hover:text-rose-700 hover:border-rose-200'"
                >
                  {{ preset }}
                </button>
              </div>
            </div>

            <div>
              <div class="flex items-center justify-between mb-1">
                <label class="block text-xs font-semibold text-slate-700">
                  Lý do khóa tài khoản <span class="text-rose-500">*</span>
                </label>
                <span class="text-[10px] font-mono text-slate-400">
                  {{ accountModal.lockReason.trim().length }}/500
                </span>
              </div>
              <textarea
                v-model="accountModal.lockReason"
                @input="accountModal.error = ''; accountModal.generalError = ''"
                rows="3"
                maxlength="500"
                placeholder="Nhập rõ lý do khóa (khách hàng sẽ nhìn thấy thông báo này khi đăng nhập lại)..."
                :class="[
                  'w-full px-3 py-2 text-xs text-slate-900 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                  accountModal.error ? 'border-rose-500 bg-rose-50/30' : 'border-slate-300 focus:border-slate-800'
                ]"
              ></textarea>
              <p v-if="accountModal.error" class="text-[11px] text-rose-600 mt-1 font-medium">
                {{ accountModal.error }}
              </p>
            </div>
          </template>

          <div class="pt-3 border-t border-slate-200 flex items-center justify-end gap-2">
            <button
              type="button"
              @click="closeAccountStatusModal"
              :disabled="accountModal.submitting"
              class="px-3.5 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-100 rounded-lg transition-colors disabled:opacity-50"
            >
              Hủy
            </button>
            <button
              type="submit"
              :disabled="accountModal.submitting"
              class="px-4 py-1.5 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors disabled:opacity-60"
              :class="accountModal.isUnlock
                ? 'bg-emerald-600 hover:bg-emerald-700'
                : 'bg-rose-600 hover:bg-rose-700'"
            >
              {{
                accountModal.submitting
                  ? 'Đang xử lý...'
                  : (accountModal.isUnlock ? 'Xác nhận mở khóa' : 'Xác nhận khóa tài khoản')
              }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import customerService from '../services/customerService.js'
import { hasPermission } from '../composables/usePermissions.js'

const isAdmin = computed(() => hasPermission('USER_DISABLE'))

const customers = ref([])
const loading = ref(false)
const submitting = ref(false)
const searchKeyword = ref('')
const errors = ref({})

const LOCK_REASON_PRESETS = [
  'Bom hàng nhiều lần',
  'Nợ tiền / nợ vỏ quá hạn',
  'Đặt đơn ảo / spam',
  'Nghi ngờ lộ tài khoản'
]

const modal = reactive({
  isOpen: false,
  isEdit: false,
  editingId: null
})

const accountModal = reactive({
  isOpen: false,
  customer: null,
  isUnlock: false,
  lockReason: '',
  error: '',
  generalError: '',
  submitting: false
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

function openAccountStatusModal(c) {
  accountModal.isOpen = true
  accountModal.customer = c
  accountModal.isUnlock = c.accountStatus === 'INACTIVE'
  accountModal.lockReason = ''
  accountModal.error = ''
  accountModal.generalError = ''
  accountModal.submitting = false
}

function closeAccountStatusModal() {
  if (accountModal.submitting) return
  accountModal.isOpen = false
  accountModal.customer = null
  accountModal.lockReason = ''
  accountModal.error = ''
  accountModal.generalError = ''
}

function selectLockReasonPreset(preset) {
  accountModal.lockReason = preset
  accountModal.error = ''
  accountModal.generalError = ''
}

async function submitAccountStatusToggle() {
  if (!accountModal.customer) return
  accountModal.error = ''
  accountModal.generalError = ''

  if (!accountModal.isUnlock) {
    const trimmed = accountModal.lockReason.trim()
    if (!trimmed) {
      accountModal.error = 'Vui lòng nhập lý do khóa tài khoản'
      return
    }
    if (trimmed.length > 500) {
      accountModal.error = 'Lý do khóa tài khoản không được vượt quá 500 ký tự'
      return
    }
  }

  accountModal.submitting = true
  try {
    await customerService.toggleAccountStatus(
      accountModal.customer.id,
      accountModal.isUnlock ? null : accountModal.lockReason.trim()
    )
    accountModal.submitting = false
    closeAccountStatusModal()
    await fetchCustomers()
  } catch (err) {
    accountModal.generalError = err?.message || 'Không thể đổi trạng thái tài khoản khách hàng'
  } finally {
    accountModal.submitting = false
  }
}

onMounted(() => {
  fetchCustomers()
})
</script>
