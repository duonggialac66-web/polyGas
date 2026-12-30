<template>
  <EmployeeLayout>
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <h2 class="text-lg font-bold text-slate-900 tracking-tight">Chi Phí Vận Hành</h2>
        <p class="text-xs text-slate-500 mt-0.5">Quản lý các khoản chi phí phát sinh (xăng xe, cầu đường, sửa xe...) để quyết toán</p>
      </div>

      <button
        type="button"
        @click="openCreateModal"
        class="inline-flex items-center gap-1.5 px-3.5 py-2 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors self-start sm:self-auto"
      >
        <span>➕ Thêm chi phí</span>
      </button>
    </div>

    <!-- Thông báo -->
    <div
      v-if="notice.message"
      :class="[
        'mb-4 p-3 rounded-lg border text-xs font-semibold flex items-start justify-between gap-3',
        notice.type === 'error'
          ? 'bg-rose-50 border-rose-200 text-rose-700'
          : 'bg-emerald-50 border-emerald-200 text-emerald-700'
      ]"
    >
      <span>{{ notice.message }}</span>
      <button type="button" @click="clearNotice" class="shrink-0 opacity-70 hover:opacity-100">✕</button>
    </div>

    <!-- Filter & Summary -->
    <div class="grid grid-cols-1 sm:grid-cols-3 gap-3.5 mb-6">
      <div class="bg-white p-3.5 rounded-xl border border-slate-200 flex items-center justify-between shadow-2xs">
        <span class="text-xs font-semibold text-slate-700">Ngày ghi nhận:</span>
        <input
          v-model="selectedDate"
          @change="loadExpenses"
          type="date"
          class="text-xs font-semibold text-slate-800 bg-slate-50 border border-slate-300 rounded-lg px-2.5 py-1 focus:outline-none focus:border-slate-800"
        />
      </div>

      <div class="bg-white border border-slate-200 p-3.5 rounded-xl sm:col-span-2 flex items-center justify-between shadow-2xs">
        <div>
          <div class="text-[11px] font-semibold text-slate-500 uppercase tracking-wider">Tổng Chi Phí Hợp Lệ Trong Ngày</div>
          <div class="text-xl font-bold text-slate-900 mt-0.5">{{ formatCurrency(totalAmount) }}</div>
        </div>
        <div class="text-right">
          <div class="text-xs bg-slate-100 text-slate-700 px-3 py-1 rounded-md font-semibold border border-slate-200">
            {{ activeExpenses.length }} khoản chi
          </div>
          <div v-if="cancelledCount > 0" class="text-[10px] text-slate-400 mt-1">
            {{ cancelledCount }} khoản đã hủy (không tính)
          </div>
        </div>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải chi phí...</p>
    </div>

    <!-- Empty State -->
    <div v-else-if="expenses.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa phát sinh khoản chi phí nào trong ngày</p>
      <p class="text-xs text-slate-500 mt-1">Bấm nút “Thêm chi phí” để khai báo khoản chi mới.</p>
    </div>

    <!-- Expense List -->
    <div v-else class="bg-white rounded-xl border border-slate-200 overflow-hidden shadow-2xs divide-y divide-slate-100">
      <div
        v-for="e in expenses"
        :key="e.id"
        :class="[
          'p-4 flex flex-col sm:flex-row sm:items-center justify-between gap-3 transition-colors',
          e.status === 'CANCELLED' ? 'bg-slate-50/70' : 'hover:bg-slate-50'
        ]"
      >
        <div class="flex-1 min-w-0">
          <div class="flex flex-wrap items-center gap-1.5 mb-1">
            <span
              v-if="e.categoryName"
              class="inline-flex items-center px-2 py-0.5 rounded-md text-[10px] font-semibold bg-slate-100 text-slate-700 border border-slate-200"
            >
              {{ e.categoryName }}
            </span>
            <span
              v-if="e.status === 'CANCELLED'"
              class="inline-flex items-center px-2 py-0.5 rounded-md text-[10px] font-semibold bg-rose-50 text-rose-700 border border-rose-200"
            >
              Đã hủy
            </span>
            <span v-if="e.employeeName" class="text-[10px] text-slate-400">
              • {{ e.employeeName }}
            </span>
          </div>

          <h4
            :class="[
              'text-sm font-bold mb-1 break-words',
              e.status === 'CANCELLED' ? 'text-slate-400 line-through' : 'text-slate-900'
            ]"
          >
            {{ e.description }}
          </h4>

          <div class="text-xs text-slate-500 flex flex-wrap items-center gap-2">
            <span>{{ e.expenseDate }}</span>
            <template v-if="e.notes">
              <span class="text-slate-300">•</span>
              <span class="text-slate-600 italic break-words">{{ e.notes }}</span>
            </template>
          </div>

          <div v-if="e.receiptImageUrl" class="mt-2">
            <a
              :href="resolveImageUrl(e.receiptImageUrl)"
              target="_blank"
              rel="noopener"
              class="inline-flex items-center gap-2 text-[11px] font-semibold text-blue-600 hover:underline"
            >
              <img
                :src="resolveImageUrl(e.receiptImageUrl)"
                alt="Hóa đơn/chứng từ"
                class="w-10 h-10 object-cover rounded border border-slate-200"
              />
              <span>Xem hóa đơn/chứng từ</span>
            </a>
          </div>

          <div v-if="e.status === 'CANCELLED'" class="mt-2 text-[11px] text-rose-700 bg-rose-50/70 border border-rose-100 rounded-lg px-2.5 py-1.5">
            <div>
              Lý do hủy: <span class="font-semibold">{{ e.cancelReason || '—' }}</span>
            </div>
            <div class="text-[10px] text-rose-500 mt-0.5">
              {{ e.cancelledByName ? `Hủy bởi ${e.cancelledByName}` : 'Đã hủy' }}
              <span v-if="e.cancelledAt"> • {{ formatDateTime(e.cancelledAt) }}</span>
            </div>
          </div>
        </div>

        <div class="flex items-center sm:flex-col sm:items-end justify-between gap-2 shrink-0">
          <div class="text-right">
            <div
              :class="[
                'text-base font-bold',
                e.status === 'CANCELLED' ? 'text-slate-400 line-through' : 'text-slate-900'
              ]"
            >
              {{ formatCurrency(e.amount) }}
            </div>
            <div class="text-[10px] text-slate-400">{{ e.status === 'CANCELLED' ? 'Đã hủy' : 'Đã chi' }}</div>
          </div>

          <div v-if="e.canEdit || e.canCancel" class="flex items-center gap-1.5">
            <button
              v-if="e.canEdit"
              type="button"
              @click="openEditModal(e)"
              class="px-2.5 py-1 text-[11px] font-semibold text-slate-700 bg-white hover:bg-slate-100 border border-slate-300 rounded-lg transition-colors"
            >
              Sửa
            </button>
            <button
              v-if="e.canCancel"
              type="button"
              @click="openCancelModal(e)"
              class="px-2.5 py-1 text-[11px] font-semibold text-rose-700 bg-white hover:bg-rose-50 border border-rose-200 rounded-lg transition-colors"
            >
              Hủy
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Create / Edit Expense Modal -->
    <div
      v-if="modal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-3 sm:p-4 bg-slate-900/40 backdrop-blur-xs transition-opacity"
      @click.self="closeModal"
    >
      <div class="bg-white w-full max-w-lg max-h-[92vh] rounded-xl shadow-lg border border-slate-200 overflow-hidden flex flex-col">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50 shrink-0">
          <h3 class="text-sm font-bold text-slate-900">{{ modal.mode === 'edit' ? 'Sửa Khoản Chi Phí' : 'Thêm Chi Phí Mới' }}</h3>
          <button type="button" @click="closeModal" :disabled="submitting" class="p-1 text-slate-400 hover:text-slate-600 disabled:opacity-40">✕</button>
        </div>

        <form @submit.prevent="submitExpense" novalidate class="p-4 sm:p-5 space-y-4 overflow-y-auto">
          <div v-if="errors.general" class="p-3 bg-rose-50 border border-rose-200 rounded-lg text-xs text-rose-700">
            {{ errors.general }}
          </div>

          <!-- Loại chi phí + thêm nhanh -->
          <div>
            <div class="flex items-center justify-between gap-2 mb-1">
              <label class="block text-xs font-semibold text-slate-700">
                Loại chi phí <span class="text-rose-500">*</span>
              </label>
              <button
                type="button"
                @click="toggleCategoryForm"
                :disabled="categoryForm.submitting"
                class="text-[11px] font-semibold text-slate-700 hover:text-slate-900 underline underline-offset-2 disabled:opacity-50"
              >
                + Thêm loại chi phí mới
              </button>
            </div>

            <select
              v-model="expenseForm.categoryId"
              @change="delete errors.categoryId"
              :class="[
                'w-full px-3 py-2 text-xs text-slate-900 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                errors.categoryId ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            >
              <option value="" disabled>-- Chọn loại chi phí --</option>
              <option v-for="c in categories" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
            <p v-if="errors.categoryId" class="text-xs text-rose-600 mt-1 font-medium">
              {{ errors.categoryId }}
            </p>

            <!-- Mini form thêm loại chi phí nhanh -->
            <div v-if="categoryForm.isOpen" class="mt-2 p-3 bg-slate-50 border border-slate-200 rounded-lg space-y-2">
              <label class="block text-[11px] font-semibold text-slate-700">Tên loại chi phí mới</label>
              <div class="flex flex-col sm:flex-row gap-2">
                <input
                  type="text"
                  v-model="categoryForm.name"
                  maxlength="100"
                  @keyup.enter.prevent="submitCategory"
                  @input="categoryForm.error = ''"
                  placeholder="VD: Cầu đường, Gửi xe, Bốc xếp..."
                  class="flex-1 px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
                />
                <div class="flex gap-2">
                  <button
                    type="button"
                    @click="submitCategory"
                    :disabled="categoryForm.submitting || !categoryForm.name.trim()"
                    class="px-3 py-2 bg-slate-900 hover:bg-slate-800 disabled:bg-slate-400 text-white text-xs font-semibold rounded-lg transition-colors whitespace-nowrap"
                  >
                    {{ categoryForm.submitting ? 'Đang lưu...' : 'Lưu loại' }}
                  </button>
                  <button
                    type="button"
                    @click="closeCategoryForm"
                    :disabled="categoryForm.submitting"
                    class="px-3 py-2 text-xs font-medium text-slate-600 hover:bg-slate-100 border border-slate-300 rounded-lg transition-colors disabled:opacity-50"
                  >
                    Đóng
                  </button>
                </div>
              </div>
              <p v-if="categoryForm.error" class="text-xs text-rose-600 font-medium">{{ categoryForm.error }}</p>
            </div>
          </div>

          <!-- Mẫu nhanh -->
          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Mẫu Khoản Chi Nhanh</label>
            <div class="grid grid-cols-3 gap-2">
              <button
                type="button"
                v-for="p in PRESETS"
                :key="p.desc"
                @click="applyPreset(p)"
                class="p-2 bg-slate-100 hover:bg-slate-200 text-slate-700 border border-slate-200 rounded-lg text-xs font-medium transition-colors"
              >
                {{ p.desc }}
              </button>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Nội Dung Chi <span class="text-rose-500">*</span>
            </label>
            <input
              type="text"
              v-model="expenseForm.description"
              maxlength="500"
              @input="delete errors.description"
              placeholder="VD: Đổ xăng xe máy Wave..."
              :class="[
                'w-full px-3 py-2 text-xs text-slate-900 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                errors.description ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            />
            <p v-if="errors.description" class="text-xs text-rose-600 mt-1 font-medium">
              {{ errors.description }}
            </p>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">
                Số Tiền (VNĐ) <span class="text-rose-500">*</span>
              </label>
              <input
                type="number"
                min="1"
                step="1"
                inputmode="numeric"
                v-model.number="expenseForm.amount"
                @input="delete errors.amount"
                placeholder="VD: 50000"
                :class="[
                  'w-full px-3 py-2 text-xs text-slate-900 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                  errors.amount ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
                ]"
              />
              <p v-if="errors.amount" class="text-xs text-rose-600 mt-1 font-medium">
                {{ errors.amount }}
              </p>
            </div>

            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">
                Ngày Phát Sinh <span class="text-rose-500">*</span>
              </label>
              <input
                type="date"
                v-model="expenseForm.expenseDate"
                @input="delete errors.expenseDate"
                :class="[
                  'w-full px-3 py-2 text-xs text-slate-900 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                  errors.expenseDate ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
                ]"
              />
              <p v-if="errors.expenseDate" class="text-xs text-rose-600 mt-1 font-medium">
                {{ errors.expenseDate }}
              </p>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Ghi Chú Kèm Theo</label>
            <textarea
              v-model="expenseForm.notes"
              rows="2"
              maxlength="2000"
              placeholder="VD: Có biên nhận cây xăng..."
              class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium resize-y"
            ></textarea>
            <p v-if="errors.notes" class="text-xs text-rose-600 mt-1 font-medium">{{ errors.notes }}</p>
          </div>

          <ReceiptUpload
            v-model="expenseForm.receiptImageUrl"
            label="Ảnh hóa đơn/chứng từ"
            folder="receipts"
            :required="false"
          />

          <div class="pt-3 border-t border-slate-200 flex items-center justify-end gap-2">
            <button
              type="button"
              @click="closeModal"
              :disabled="submitting"
              class="px-3.5 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-100 rounded-lg transition-colors disabled:opacity-50"
            >
              Hủy
            </button>
            <button
              type="submit"
              :disabled="submitting"
              class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:bg-slate-400 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
            >
              {{ submitting ? 'Đang lưu...' : (modal.mode === 'edit' ? 'Lưu Thay Đổi' : 'Lưu Chi Phí') }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Cancel Expense Modal -->
    <div
      v-if="cancelModal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs transition-opacity"
      @click.self="closeCancelModal"
    >
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 overflow-hidden">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900">Hủy Khoản Chi Phí</h3>
          <button type="button" @click="closeCancelModal" :disabled="cancelModal.submitting" class="p-1 text-slate-400 hover:text-slate-600 disabled:opacity-40">✕</button>
        </div>

        <div class="p-5 space-y-3">
          <div v-if="cancelModal.expense" class="p-3 bg-slate-50 border border-slate-200 rounded-lg">
            <div class="text-xs font-bold text-slate-900 break-words">{{ cancelModal.expense.description }}</div>
            <div class="text-[11px] text-slate-500 mt-1 flex flex-wrap gap-2">
              <span v-if="cancelModal.expense.categoryName">{{ cancelModal.expense.categoryName }}</span>
              <span>{{ cancelModal.expense.expenseDate }}</span>
              <span class="font-semibold text-slate-700">{{ formatCurrency(cancelModal.expense.amount) }}</span>
            </div>
          </div>

          <p class="text-xs text-slate-600">
            Khoản chi phí sẽ được chuyển sang trạng thái <span class="font-semibold">Đã hủy</span> và không được tính vào tổng chi phí hợp lệ.
            Dữ liệu vẫn được lưu lại để đối soát kế toán.
          </p>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Lý do hủy <span class="text-rose-500">*</span>
            </label>
            <textarea
              v-model="cancelModal.reason"
              @input="cancelModal.error = ''"
              rows="3"
              maxlength="500"
              placeholder="Nhập lý do hủy khoản chi phí..."
              :class="[
                'w-full px-3 py-2 text-xs text-slate-900 bg-white border rounded-lg focus:outline-none transition-colors font-medium resize-y',
                cancelModal.error ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            ></textarea>
            <p v-if="cancelModal.error" class="text-xs text-rose-600 mt-1 font-medium">{{ cancelModal.error }}</p>
          </div>

          <div class="pt-3 border-t border-slate-200 flex items-center justify-end gap-2">
            <button
              type="button"
              @click="closeCancelModal"
              :disabled="cancelModal.submitting"
              class="px-3.5 py-1.5 text-xs font-medium text-slate-600 hover:bg-slate-100 rounded-lg transition-colors disabled:opacity-50"
            >
              Không hủy
            </button>
            <button
              type="button"
              @click="submitCancel"
              :disabled="cancelModal.submitting || !cancelModal.reason.trim()"
              class="px-4 py-1.5 bg-rose-600 hover:bg-rose-700 disabled:bg-rose-300 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
            >
              {{ cancelModal.submitting ? 'Đang hủy...' : 'Xác nhận hủy' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ReceiptUpload from '../components/ReceiptUpload.vue'
import expenseService from '../services/expenseService.js'
import { resolveImageUrl, formatDateTime } from '../utils/shop.js'

const PRESETS = [
  { desc: 'Tiền xăng xe', amount: 50000 },
  { desc: 'Ăn trưa', amount: 40000 },
  { desc: 'Sửa xe / Vá lốp', amount: 30000 }
]

function getLocalDateString(date = new Date()) {
  const y = date.getFullYear()
  const m = String(date.getMonth() + 1).padStart(2, '0')
  const d = String(date.getDate()).padStart(2, '0')
  return `${y}-${m}-${d}`
}

const selectedDate = ref(getLocalDateString())
const expenses = ref([])
const categories = ref([])
const loading = ref(false)
const submitting = ref(false)
const errors = ref({})

const notice = reactive({
  type: 'success',
  message: ''
})
let noticeTimer = null

const modal = reactive({
  isOpen: false,
  mode: 'create',
  editingId: null
})

const expenseForm = reactive({
  categoryId: '',
  description: '',
  amount: null,
  expenseDate: getLocalDateString(),
  notes: '',
  receiptImageUrl: ''
})

const categoryForm = reactive({
  isOpen: false,
  name: '',
  submitting: false,
  error: ''
})

const cancelModal = reactive({
  isOpen: false,
  expense: null,
  reason: '',
  submitting: false,
  error: ''
})

const activeExpenses = computed(() =>
  expenses.value.filter(e => e.status !== 'CANCELLED')
)

const cancelledCount = computed(() =>
  expenses.value.filter(e => e.status === 'CANCELLED').length
)

const totalAmount = computed(() =>
  activeExpenses.value.reduce((sum, e) => sum + (Number(e.amount) || 0), 0)
)

function formatCurrency(val) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(val || 0)
}

function showNotice(type, message) {
  notice.type = type
  notice.message = message
  if (noticeTimer) clearTimeout(noticeTimer)
  noticeTimer = setTimeout(() => {
    notice.message = ''
  }, 4500)
}

function clearNotice() {
  notice.message = ''
  if (noticeTimer) {
    clearTimeout(noticeTimer)
    noticeTimer = null
  }
}

function resetCategoryForm() {
  categoryForm.isOpen = false
  categoryForm.name = ''
  categoryForm.submitting = false
  categoryForm.error = ''
}

function toggleCategoryForm() {
  if (categoryForm.submitting) return
  categoryForm.isOpen = !categoryForm.isOpen
  categoryForm.error = ''
  if (!categoryForm.isOpen) {
    categoryForm.name = ''
  }
}

function closeCategoryForm() {
  if (categoryForm.submitting) return
  resetCategoryForm()
}

function openCreateModal() {
  modal.isOpen = true
  modal.mode = 'create'
  modal.editingId = null
  errors.value = {}
  resetCategoryForm()
  expenseForm.categoryId = ''
  expenseForm.description = ''
  expenseForm.amount = null
  expenseForm.expenseDate = selectedDate.value || getLocalDateString()
  expenseForm.notes = ''
  expenseForm.receiptImageUrl = ''
}

function openEditModal(expense) {
  modal.isOpen = true
  modal.mode = 'edit'
  modal.editingId = expense.id
  errors.value = {}
  resetCategoryForm()
  expenseForm.categoryId = expense.categoryId || ''
  expenseForm.description = expense.description || ''
  expenseForm.amount = expense.amount != null ? Number(expense.amount) : null
  expenseForm.expenseDate = expense.expenseDate || selectedDate.value || getLocalDateString()
  expenseForm.notes = expense.notes || ''
  expenseForm.receiptImageUrl = expense.receiptImageUrl || ''
}

function closeModal() {
  if (submitting.value) return
  modal.isOpen = false
  errors.value = {}
  resetCategoryForm()
}

function applyPreset(preset) {
  expenseForm.description = preset.desc
  expenseForm.amount = preset.amount
  delete errors.value.description
  delete errors.value.amount
}

function validateExpenseForm() {
  const errs = {}
  if (!expenseForm.categoryId) {
    errs.categoryId = 'Vui lòng chọn loại chi phí'
  }
  const description = (expenseForm.description || '').trim()
  if (!description) {
    errs.description = 'Nội dung chi phí không được để trống'
  } else if (description.length > 500) {
    errs.description = 'Nội dung chi phí không được vượt quá 500 ký tự'
  }
  const amount = Number(expenseForm.amount)
  if (
    expenseForm.amount === null ||
    expenseForm.amount === '' ||
    !Number.isFinite(amount) ||
    amount <= 0
  ) {
    errs.amount = 'Số tiền chi phí phải lớn hơn 0 VNĐ'
  }
  if (!expenseForm.expenseDate) {
    errs.expenseDate = 'Vui lòng chọn ngày phát sinh'
  }
  if (expenseForm.notes && expenseForm.notes.length > 2000) {
    errs.notes = 'Ghi chú không được vượt quá 2000 ký tự'
  }
  errors.value = errs
  return Object.keys(errs).length === 0
}

async function loadCategories() {
  try {
    const res = await expenseService.getCategories()
    categories.value = res?.data || []
  } catch (err) {
    console.error('Lỗi tải danh mục loại chi phí:', err)
    showNotice('error', err.message || 'Không thể tải danh mục loại chi phí')
  }
}

async function loadExpenses() {
  loading.value = true
  try {
    const res = await expenseService.getExpensesByDate(selectedDate.value, true)
    expenses.value = res?.data || []
  } catch (err) {
    console.error('Lỗi tải danh sách chi phí:', err)
    showNotice('error', err.message || 'Không thể tải danh sách chi phí')
  } finally {
    loading.value = false
  }
}

async function submitCategory() {
  if (categoryForm.submitting) return
  const cleanedName = (categoryForm.name || '').trim().replace(/\s+/g, ' ')
  if (!cleanedName) {
    categoryForm.error = 'Tên loại chi phí không được để trống'
    return
  }
  if (cleanedName.length > 100) {
    categoryForm.error = 'Tên loại chi phí không được vượt quá 100 ký tự'
    return
  }

  categoryForm.submitting = true
  categoryForm.error = ''
  try {
    const res = await expenseService.createCategory(cleanedName)
    const created = res?.data
    if (created) {
      categories.value = [...categories.value.filter(c => c.id !== created.id), created]
        .sort((a, b) => (a.name || '').localeCompare(b.name || '', 'vi'))
      // Tự động chọn loại chi phí vừa tạo để người dùng tiếp tục nhập khoản chi
      expenseForm.categoryId = created.id
      delete errors.value.categoryId
      categoryForm.name = ''
      categoryForm.isOpen = false
      showNotice('success', `Đã thêm loại chi phí "${created.name}"`)
    }
  } catch (err) {
    categoryForm.error = err.message || 'Không thể thêm loại chi phí'
  } finally {
    categoryForm.submitting = false
  }
}

async function submitExpense() {
  if (submitting.value) return
  if (!validateExpenseForm()) return

  submitting.value = true
  errors.value = {}
  const payload = {
    categoryId: expenseForm.categoryId,
    description: expenseForm.description.trim(),
    amount: Number(expenseForm.amount),
    expenseDate: expenseForm.expenseDate,
    notes: expenseForm.notes && expenseForm.notes.trim() ? expenseForm.notes.trim() : null,
    receiptImageUrl: expenseForm.receiptImageUrl || null
  }

  try {
    let saved
    if (modal.mode === 'edit') {
      const res = await expenseService.updateExpense(modal.editingId, payload)
      saved = res?.data
      showNotice('success', 'Cập nhật chi phí thành công')
    } else {
      const res = await expenseService.createExpense(payload)
      saved = res?.data
      showNotice('success', 'Thêm chi phí thành công')
    }

    if (saved?.expenseDate && saved.expenseDate !== selectedDate.value) {
      selectedDate.value = saved.expenseDate
    }
    modal.isOpen = false
    errors.value = {}
    resetCategoryForm()
    await loadExpenses()
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      errors.value = err.fieldErrors
    } else {
      errors.value = { general: err.message || 'Lưu chi phí thất bại' }
    }
  } finally {
    submitting.value = false
  }
}

function openCancelModal(expense) {
  cancelModal.isOpen = true
  cancelModal.expense = expense
  cancelModal.reason = ''
  cancelModal.error = ''
  cancelModal.submitting = false
}

function closeCancelModal(force = false) {
  if (cancelModal.submitting && !force) return
  cancelModal.isOpen = false
  cancelModal.expense = null
  cancelModal.reason = ''
  cancelModal.error = ''
}

async function submitCancel() {
  if (cancelModal.submitting || !cancelModal.expense) return
  const reason = (cancelModal.reason || '').trim()
  if (!reason) {
    cancelModal.error = 'Vui lòng nhập lý do hủy khoản chi phí'
    return
  }
  if (reason.length > 500) {
    cancelModal.error = 'Lý do hủy không được vượt quá 500 ký tự'
    return
  }

  cancelModal.submitting = true
  cancelModal.error = ''
  try {
    await expenseService.cancelExpense(cancelModal.expense.id, reason)
    closeCancelModal(true)
    showNotice('success', 'Đã hủy khoản chi phí')
    await loadExpenses()
  } catch (err) {
    cancelModal.error = err.message || 'Hủy khoản chi phí thất bại'
  } finally {
    cancelModal.submitting = false
  }
}

onMounted(() => {
  loadCategories()
  loadExpenses()
})

onBeforeUnmount(() => {
  if (noticeTimer) clearTimeout(noticeTimer)
})
</script>
