<template>
  <EmployeeLayout :wide="true" @refresh="loadSummary">
    <div class="space-y-5">
      <!-- ===== Header ===== -->
      <div class="flex flex-wrap items-end justify-between gap-3">
        <div>
          <div class="flex items-center gap-2">
            <h1 class="text-xl font-bold tracking-tight text-slate-900">Sổ Công Nợ Vỏ Nhà Cung Cấp</h1>
            <span class="px-1.5 py-0.5 rounded text-[10px] font-semibold uppercase tracking-wider bg-slate-900 text-white">Đối chiếu</span>
          </div>
          <p class="text-xs text-slate-500 mt-1">
            Theo dõi số vỏ bình đang nợ từng NCC: nhập hàng tự ghi nợ, trả vỏ giảm nợ, mọi thay đổi đều lưu lịch sử.
          </p>
        </div>
        <div class="flex items-center gap-2">
          <div class="relative">
            <input
              v-model="keyword"
              type="text"
              placeholder="Tìm NCC, SĐT, người liên hệ..."
              class="w-64 pl-8 pr-3 py-2 text-xs rounded-lg border border-slate-200 bg-white text-slate-700 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-slate-300"
            />
            <svg class="w-4 h-4 text-slate-400 absolute left-2.5 top-2" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M21 21l-4.35-4.35M17 11a6 6 0 11-12 0 6 6 0 0112 0z" />
            </svg>
          </div>
          <button
            @click="loadSummary"
            :disabled="loading"
            class="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-semibold rounded-lg border border-slate-200 bg-white text-slate-700 hover:bg-slate-50 disabled:opacity-60 transition-colors"
          >
            <svg class="w-4 h-4" :class="{ 'animate-spin': loading }" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
            </svg>
            Làm mới
          </button>
        </div>
      </div>

      <!-- ===== KPI ===== -->
      <div class="grid grid-cols-2 lg:grid-cols-4 gap-3">
        <div class="rounded-xl border border-slate-200 bg-white p-4">
          <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Tổng vỏ đang nợ</p>
          <p class="mt-1 text-2xl font-bold text-slate-900">{{ formatNumber(kpi.totalOwed) }} <span class="text-xs font-medium text-slate-500">vỏ</span></p>
        </div>
        <div class="rounded-xl border border-slate-200 bg-white p-4">
          <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">NCC đang nợ vỏ</p>
          <p class="mt-1 text-2xl font-bold text-slate-900">{{ kpi.owingSuppliers }} <span class="text-xs font-medium text-slate-500">/ {{ rows.length }} NCC</span></p>
        </div>
        <div class="rounded-xl border border-slate-200 bg-white p-4">
          <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Nợ nhiều nhất</p>
          <p class="mt-1 text-sm font-bold text-slate-900 truncate">{{ kpi.topSupplierName || '—' }}</p>
          <p class="text-[11px] text-slate-500">{{ kpi.topSupplierQty > 0 ? formatNumber(kpi.topSupplierQty) + ' vỏ' : 'Chưa có công nợ' }}</p>
        </div>
        <div class="rounded-xl border border-slate-200 bg-white p-4">
          <p class="text-[11px] font-semibold uppercase tracking-wider text-slate-500">Giao dịch đã ghi</p>
          <p class="mt-1 text-2xl font-bold text-slate-900">{{ formatNumber(kpi.totalTransactions) }} <span class="text-xs font-medium text-slate-500">dòng sổ</span></p>
        </div>
      </div>

      <!-- ===== Ghi chú nghiệp vụ ===== -->
      <div class="flex items-start gap-2.5 rounded-xl border border-slate-200 bg-slate-50 px-4 py-3">
        <svg class="w-4 h-4 text-slate-500 mt-0.5 shrink-0" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
          <path stroke-linecap="round" stroke-linejoin="round" d="M13 16h-1v-4h-1m1-4h.01M21 12a9 9 0 11-18 0 9 9 0 0118 0z" />
        </svg>
        <p class="text-[11px] leading-relaxed text-slate-600">
          Khi đơn đặt hàng NCC được chuyển sang <span class="font-semibold text-slate-800">Đã nhập kho</span>, hệ thống tự ghi
          <span class="font-semibold text-slate-800"> nợ vỏ</span> theo số vỏ nợ của từng loại bình.
          Khi mang vỏ trả lại NCC, bấm <span class="font-semibold text-slate-800">Trả vỏ</span> để giảm công nợ.
          Chỉ dùng <span class="font-semibold text-slate-800">Điều chỉnh</span> khi đối chiếu thực tế lệch sổ (luôn ghi rõ lý do).
        </p>
      </div>

      <!-- ===== Bảng đối chiếu ===== -->
      <div class="rounded-xl border border-slate-200 bg-white overflow-hidden">
        <div v-if="error" class="px-4 py-3 text-xs text-rose-700 bg-rose-50 border-b border-rose-200">{{ error }}</div>

        <div v-if="loading && rows.length === 0" class="p-10 text-center text-xs text-slate-500">Đang tải sổ công nợ vỏ...</div>

        <div v-else-if="filteredRows.length === 0" class="p-10 text-center">
          <p class="text-sm font-semibold text-slate-700">Chưa có nhà cung cấp phù hợp</p>
          <p class="text-xs text-slate-500 mt-1">Thêm NCC ở màn Nhà Cung Cấp, sau đó nhập hàng để phát sinh nợ vỏ.</p>
        </div>

        <div v-else class="overflow-x-auto">
          <table class="w-full text-left text-xs">
            <thead class="bg-slate-50 text-slate-500 uppercase text-[10px] tracking-wider">
              <tr>
                <th class="px-4 py-2.5 font-semibold">Nhà cung cấp</th>
                <th class="px-4 py-2.5 font-semibold">Liên hệ</th>
                <th class="px-4 py-2.5 font-semibold text-right">Vỏ đang nợ</th>
                <th class="px-4 py-2.5 font-semibold">Giao dịch gần nhất</th>
                <th class="px-4 py-2.5 font-semibold text-center">Sổ</th>
                <th class="px-4 py-2.5 font-semibold text-right">Thao tác</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="row in filteredRows" :key="row.supplierId" class="hover:bg-slate-50/70 transition-colors">
                <td class="px-4 py-3">
                  <div class="flex items-center gap-2">
                    <div class="w-7 h-7 rounded-lg bg-slate-100 text-slate-600 flex items-center justify-center text-[10px] font-bold">
                      {{ initials(row.supplierName) }}
                    </div>
                    <div class="min-w-0">
                      <p class="font-semibold text-slate-800 truncate">{{ row.supplierName }}</p>
                      <p class="text-[10px]" :class="row.isActive ? 'text-emerald-600' : 'text-slate-400'">
                        {{ row.isActive ? 'Đang hợp tác' : 'Ngừng hợp tác' }}
                      </p>
                    </div>
                  </div>
                </td>
                <td class="px-4 py-3 text-slate-600">
                  <p>{{ row.contactPerson || '—' }}</p>
                  <p class="text-[10px] text-slate-400">{{ row.phone || 'Chưa có SĐT' }}</p>
                </td>
                <td class="px-4 py-3 text-right">
                  <span
                    class="inline-flex items-center px-2 py-0.5 rounded-md border font-bold"
                    :class="row.owedEmptyQty > 0 ? 'bg-amber-50 text-amber-700 border-amber-200' : 'bg-slate-50 text-slate-500 border-slate-200'"
                  >
                    {{ formatNumber(row.owedEmptyQty) }} vỏ
                  </span>
                </td>
                <td class="px-4 py-3 text-slate-600">
                  <template v-if="row.lastTransactionAt">
                    <p class="font-medium text-slate-700">{{ row.lastTransactionLabel }}</p>
                    <p class="text-[10px] text-slate-400">{{ formatDateTime(row.lastTransactionAt) }}</p>
                  </template>
                  <span v-else class="text-slate-400">Chưa có giao dịch</span>
                </td>
                <td class="px-4 py-3 text-center text-slate-500">{{ row.transactionCount }} dòng</td>
                <td class="px-4 py-3">
                  <div class="flex items-center justify-end gap-1.5">
                    <button
                      v-if="canManageSupplierCylinders"
                      @click="openForm('RETURN', row)"
                      :disabled="row.owedEmptyQty <= 0"
                      class="px-2.5 py-1 rounded-md text-[11px] font-semibold border border-emerald-200 text-emerald-700 bg-emerald-50 hover:bg-emerald-100 disabled:opacity-40 disabled:cursor-not-allowed transition-colors"
                    >
                      Trả vỏ
                    </button>
                    <button
                      v-if="canManageSupplierCylinders"
                      @click="openForm('ADJUST', row)"
                      class="px-2.5 py-1 rounded-md text-[11px] font-semibold border border-slate-200 text-slate-600 bg-white hover:bg-slate-50 transition-colors"
                    >
                      Điều chỉnh
                    </button>
                    <button
                      @click="openHistory(row)"
                      class="px-2.5 py-1 rounded-md text-[11px] font-semibold border border-slate-200 text-slate-600 bg-white hover:bg-slate-50 transition-colors"
                    >
                      Lịch sử
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- ===== Modal ghi nhận giao dịch ===== -->
    <Teleport to="body">
      <div v-if="form.open" class="fixed inset-0 z-50 flex items-center justify-center p-4">
        <div class="absolute inset-0 bg-slate-900/40" @click="closeForm"></div>
        <div class="relative w-full max-w-md rounded-xl bg-white border border-slate-200 shadow-xl">
          <div class="px-5 py-4 border-b border-slate-100">
            <h3 class="text-sm font-bold text-slate-900">
              {{ form.mode === 'RETURN' ? 'Ghi nhận trả vỏ cho NCC' : 'Điều chỉnh số dư vỏ' }}
            </h3>
            <p class="text-[11px] text-slate-500 mt-0.5">{{ form.supplier?.supplierName }}</p>
          </div>

          <div class="px-5 py-4 space-y-3">
            <div class="flex items-center justify-between rounded-lg bg-slate-50 border border-slate-200 px-3 py-2">
              <span class="text-[11px] font-medium text-slate-500">Tổng đang nợ</span>
              <span class="text-sm font-bold text-slate-900">{{ formatNumber(form.supplier?.owedEmptyQty || 0) }} vỏ</span>
            </div>

            <div v-if="form.balances.length > 0">
              <label class="block text-[11px] font-semibold text-slate-600 mb-1">
                Loại vỏ áp dụng <span v-if="requiresContainerTypeSelection" class="text-rose-500">*</span>
              </label>
              <select
                v-model="form.containerType"
                class="w-full rounded-lg border border-slate-200 px-3 py-2 text-xs text-slate-800 bg-white focus:outline-none focus:ring-2 focus:ring-slate-300"
              >
                <option value="" :disabled="requiresContainerTypeSelection">
                  {{ requiresContainerTypeSelection ? '— Chọn loại vỏ đang nợ —' : '— Không chọn riêng (cập nhật tổng NCC) —' }}
                </option>
                <option
                  v-for="b in form.balances"
                  :key="b.id || b.containerType"
                  :value="b.containerType"
                  :disabled="form.mode === 'RETURN' && (b.owedQty || 0) <= 0"
                >
                  {{ b.containerType }} (đang nợ {{ formatNumber(b.owedQty) }} vỏ)
                </option>
              </select>
            </div>

            <div>
              <label class="block text-[11px] font-semibold text-slate-600 mb-1">
                {{ form.mode === 'RETURN' ? 'Số vỏ trả lại NCC' : 'Chênh lệch (+ tăng nợ / − giảm nợ)' }}
              </label>
              <input
                v-model="form.quantity"
                type="number"
                step="1"
                :min="form.mode === 'RETURN' ? 1 : -9999"
                :max="form.mode === 'RETURN' ? effectiveMaxBalance : undefined"
                class="w-full rounded-lg border border-slate-200 px-3 py-2 text-sm text-slate-800 focus:outline-none focus:ring-2 focus:ring-slate-300"
                :placeholder="form.mode === 'RETURN' ? 'Ví dụ: 10' : 'Ví dụ: -3 hoặc 5'"
              />
              <p v-if="form.mode === 'RETURN'" class="text-[10px] text-slate-400 mt-1">
                Tối đa {{ formatNumber(effectiveMaxBalance) }} vỏ{{ form.containerType ? ' (' + form.containerType + ')' : '' }}. Nếu chọn loại bình cụ thể, hệ thống sẽ đồng thời trừ tồn kho vỏ rỗng loại đó.
              </p>
              <p v-else class="text-[10px] text-slate-400 mt-1">
                Nhập số âm để giảm nợ, số dương để tăng nợ. Số dư sau điều chỉnh không được âm (bắt buộc ghi rõ lý do tối thiểu 3 ký tự).
              </p>
            </div>

            <div>
              <label class="block text-[11px] font-semibold text-slate-600 mb-1">
                {{ form.mode === 'RETURN' ? 'Ghi chú (tuỳ chọn)' : 'Lý do điều chỉnh' }}
                <span v-if="form.mode === 'ADJUST'" class="text-rose-500">*</span>
              </label>
              <textarea
                v-model="form.notes"
                rows="2"
                maxlength="500"
                class="w-full rounded-lg border border-slate-200 px-3 py-2 text-xs text-slate-800 focus:outline-none focus:ring-2 focus:ring-slate-300"
                :placeholder="form.mode === 'RETURN' ? 'Ví dụ: Trả 10 vỏ 12kg cho NCC khi nhập hàng sáng nay' : 'Ví dụ: Kiểm kê thực tế thiếu 3 vỏ so với sổ'"
              ></textarea>
            </div>

            <div v-if="form.mode === 'RETURN' && Number(form.quantity) > 0 && Number(form.quantity) <= effectiveMaxBalance" class="rounded-lg bg-emerald-50 border border-emerald-200 px-3 py-2 text-[11px] text-emerald-700">
              Số dư {{ form.containerType ? form.containerType : 'tổng' }} sau khi trả: <span class="font-bold">{{ formatNumber(effectiveMaxBalance - Number(form.quantity)) }} vỏ</span>
            </div>
            <div v-else-if="form.mode === 'ADJUST' && Number(form.quantity) !== 0" class="rounded-lg bg-slate-50 border border-slate-200 px-3 py-2 text-[11px] text-slate-600">
              Số dư {{ form.containerType ? form.containerType : 'tổng' }} sau điều chỉnh: <span class="font-bold">{{ formatNumber(effectiveMaxBalance + Number(form.quantity)) }} vỏ</span>
            </div>

            <p v-if="form.error" class="text-[11px] text-rose-600">{{ form.error }}</p>
          </div>

          <div class="px-5 py-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button
              @click="closeForm"
              class="px-3 py-1.5 text-xs font-semibold rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-50"
            >
              Huỷ
            </button>
            <button
              @click="submitForm"
              :disabled="!formValid || form.saving"
              class="px-3 py-1.5 text-xs font-semibold rounded-lg text-white disabled:opacity-50"
              :class="form.mode === 'RETURN' ? 'bg-emerald-600 hover:bg-emerald-700' : 'bg-slate-900 hover:bg-slate-800'"
            >
              {{ form.saving ? 'Đang lưu...' : 'Xác nhận' }}
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <!-- ===== Modal lịch sử ===== -->
    <Teleport to="body">
      <div v-if="history.open" class="fixed inset-0 z-50 flex items-center justify-center p-4">
        <div class="absolute inset-0 bg-slate-900/40" @click="closeHistory"></div>
        <div class="relative w-full max-w-2xl max-h-[80vh] flex flex-col rounded-xl bg-white border border-slate-200 shadow-xl">
          <div class="px-5 py-4 border-b border-slate-100 flex items-start justify-between gap-3">
            <div>
              <h3 class="text-sm font-bold text-slate-900">Lịch sử vỏ · {{ history.supplier?.supplierName }}</h3>
              <p class="text-[11px] text-slate-500 mt-0.5">
                Đang nợ <span class="font-semibold text-slate-800">{{ formatNumber(history.supplier?.owedEmptyQty || 0) }} vỏ</span>
                · {{ history.items.length }} dòng sổ
              </p>
            </div>
            <button @click="closeHistory" class="p-1.5 rounded-lg text-slate-400 hover:text-slate-700 hover:bg-slate-100">
              <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
              </svg>
            </button>
          </div>

          <div class="flex-1 overflow-y-auto px-5 py-4 space-y-4">
            <div v-if="!history.loading && history.balances.length > 0" class="rounded-lg border border-slate-200 bg-slate-50 p-3">
              <div class="text-[10px] font-bold uppercase tracking-wider text-slate-500 mb-1.5">Số dư nợ vỏ theo từng loại bình</div>
              <div class="flex flex-wrap gap-2">
                <span
                  v-for="bal in history.balances"
                  :key="bal.id || bal.containerType"
                  class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md border text-[11px] font-semibold"
                  :class="bal.owedQty > 0 ? 'bg-amber-50 border-amber-200 text-amber-800' : 'bg-white border-slate-200 text-slate-500'"
                >
                  <span>{{ bal.containerType }}</span>
                  <span class="font-mono font-bold">{{ formatNumber(bal.owedQty) }}</span>
                </span>
              </div>
            </div>

            <p v-if="history.loading" class="text-xs text-slate-500 py-6 text-center">Đang tải lịch sử...</p>
            <p v-else-if="history.error" class="text-xs text-rose-600 py-6 text-center">{{ history.error }}</p>
            <div v-else-if="history.items.length === 0" class="text-center py-8">
              <p class="text-sm font-semibold text-slate-700">Chưa có giao dịch vỏ</p>
              <p class="text-xs text-slate-500 mt-1">Sổ sẽ có dòng đầu tiên khi nhập hàng còn nợ vỏ hoặc bạn trả vỏ cho NCC.</p>
            </div>
            <ol v-else class="relative border-l border-slate-200 ml-2 space-y-4">
              <li v-for="tx in history.items" :key="tx.id" class="pl-4 relative">
                <span
                  class="absolute -left-[5px] top-1.5 w-2.5 h-2.5 rounded-full ring-2 ring-white"
                  :class="cylinderTxMeta(tx.transactionType).dot"
                ></span>
                <div class="flex flex-wrap items-center gap-2">
                  <span class="px-1.5 py-0.5 rounded border text-[10px] font-semibold" :class="cylinderTxMeta(tx.transactionType).chip">
                    {{ tx.transactionTypeLabel }}
                  </span>
                  <span v-if="tx.containerType" class="px-1.5 py-0.5 rounded border border-sky-200 bg-sky-50 text-sky-700 text-[10px] font-semibold">
                    {{ tx.containerType }}
                  </span>
                  <span
                    class="text-xs font-bold"
                    :class="tx.quantityChange > 0 ? 'text-amber-700' : 'text-emerald-700'"
                  >
                    {{ tx.quantityChange > 0 ? '+' : '' }}{{ formatNumber(tx.quantityChange) }} vỏ
                  </span>
                  <span class="text-[10px] text-slate-400">→ còn nợ {{ formatNumber(tx.balanceAfter) }}</span>
                  <span v-if="tx.purchaseOrderCode" class="px-1.5 py-0.5 rounded bg-slate-100 text-slate-600 text-[10px] font-medium">
                    {{ tx.purchaseOrderCode }}
                  </span>
                </div>
                <p class="text-[11px] text-slate-500 mt-1">{{ tx.notes || 'Không có ghi chú' }}</p>
                <p class="text-[10px] text-slate-400 mt-0.5">
                  {{ formatDateTime(tx.createdAt) }} · {{ tx.performedByName || tx.performedByUsername || 'Hệ thống' }}
                </p>
              </li>
            </ol>
          </div>

          <div class="px-5 py-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button
              v-if="canManageSupplierCylinders && history.supplier && history.supplier.owedEmptyQty > 0"
              @click="openFormFromHistory('RETURN')"
              class="px-3 py-1.5 text-xs font-semibold rounded-lg bg-emerald-600 text-white hover:bg-emerald-700"
            >
              Trả vỏ
            </button>
            <button
              v-if="canManageSupplierCylinders && history.supplier"
              @click="openFormFromHistory('ADJUST')"
              class="px-3 py-1.5 text-xs font-semibold rounded-lg border border-slate-200 text-slate-600 hover:bg-slate-50"
            >
              Điều chỉnh
            </button>
            <button @click="closeHistory" class="px-3 py-1.5 text-xs font-semibold rounded-lg bg-slate-900 text-white hover:bg-slate-800">
              Đóng
            </button>
          </div>
        </div>
      </div>
    </Teleport>

    <!-- ===== Toast ===== -->
    <Teleport to="body">
      <div
        v-if="toast.text"
        class="fixed bottom-5 right-5 z-[60] max-w-sm rounded-lg border px-4 py-2.5 text-xs font-medium shadow-lg"
        :class="toast.type === 'error' ? 'bg-rose-50 border-rose-200 text-rose-700' : 'bg-emerald-50 border-emerald-200 text-emerald-700'"
      >
        {{ toast.text }}
      </div>
    </Teleport>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import { cylinderTxMeta, supplierCylinderService } from '../services/supplierCylinderService'
import { hasAnyPermission } from '../composables/usePermissions.js'

const canManageSupplierCylinders = computed(() =>
  hasAnyPermission(['CYLINDER_MOVEMENT_RECORD', 'SUPPLIER_PAYMENT_RECORD'])
)

const rows = ref([])
const loading = ref(false)
const error = ref('')
const keyword = ref('')

const toast = reactive({ text: '', type: 'success' })
let toastTimer = null

const form = reactive({
  open: false,
  mode: 'RETURN',
  supplier: null,
  containerType: '',
  balances: [],
  quantity: '',
  notes: '',
  reopenHistory: false,
  saving: false,
  error: ''
})

const history = reactive({
  open: false,
  supplier: null,
  items: [],
  balances: [],
  loading: false,
  error: ''
})

const filteredRows = computed(() => {
  const kw = keyword.value.trim().toLowerCase()
  if (!kw) return rows.value
  return rows.value.filter((r) =>
    [r.supplierName, r.phone, r.contactPerson]
      .filter(Boolean)
      .some((v) => String(v).toLowerCase().includes(kw))
  )
})

const kpi = computed(() => {
  const totalOwed = rows.value.reduce((sum, r) => sum + (r.owedEmptyQty || 0), 0)
  const owingSuppliers = rows.value.filter((r) => (r.owedEmptyQty || 0) > 0).length
  const top = rows.value.reduce((max, r) => ((r.owedEmptyQty || 0) > (max?.owedEmptyQty || 0) ? r : max), null)
  const totalTransactions = rows.value.reduce((sum, r) => sum + (r.transactionCount || 0), 0)
  return {
    totalOwed,
    owingSuppliers,
    topSupplierName: top?.supplierName || '',
    topSupplierQty: top?.owedEmptyQty || 0,
    totalTransactions
  }
})

const trackedTotalBalance = computed(() =>
  form.balances.reduce((sum, b) => sum + (Number(b.owedQty) || 0), 0)
)
const requiresContainerTypeSelection = computed(() => {
  if (form.balances.length === 0 || trackedTotalBalance.value <= 0) return false
  if (form.mode === 'RETURN') return true
  return Number(form.quantity) < 0
})
const effectiveMaxBalance = computed(() => {
  if (form.containerType && form.balances.length > 0) {
    const matched = form.balances.find((b) => b.containerType === form.containerType)
    return matched ? (Number(matched.owedQty) || 0) : 0
  }
  return Number(form.supplier?.owedEmptyQty) || 0
})

const formQty = computed(() => Number(form.quantity))
const formValid = computed(() => {
  const qty = formQty.value
  if (!form.mode || !Number.isInteger(qty) || qty === 0) return false
  if (requiresContainerTypeSelection.value && !form.containerType) return false
  const totalBalance = Number(form.supplier?.owedEmptyQty) || 0
  const targetBalance = effectiveMaxBalance.value
  if (form.mode === 'RETURN') {
    return qty > 0 && qty <= targetBalance && qty <= totalBalance
  }
  if (form.notes.trim().length < 3) return false
  if (totalBalance + qty < 0) return false
  if (form.containerType && form.balances.length > 0 && targetBalance + qty < 0) return false
  return true
})

function notify(text, type = 'success') {
  toast.text = text
  toast.type = type
  if (toastTimer) clearTimeout(toastTimer)
  toastTimer = setTimeout(() => {
    toast.text = ''
  }, 3200)
}

async function loadSummary() {
  loading.value = true
  error.value = ''
  try {
    rows.value = await supplierCylinderService.getSummary()
  } catch (e) {
    error.value = e?.response?.data?.message || e?.message || 'Không tải được sổ công nợ vỏ nhà cung cấp'
  } finally {
    loading.value = false
  }
}

async function openForm(mode, row, reopenHistory = false) {
  form.open = true
  form.mode = mode
  form.supplier = row
  form.containerType = ''
  form.balances = []
  form.quantity = ''
  form.notes = ''
  form.reopenHistory = reopenHistory
  form.saving = false
  form.error = ''
  try {
    const balances = await supplierCylinderService.getBalances(row.supplierId)
    form.balances = Array.isArray(balances) ? balances : []
    const positive = form.balances.filter((b) => (Number(b.owedQty) || 0) > 0)
    if (positive.length === 1) {
      form.containerType = positive[0].containerType
    }
  } catch (e) {
    form.balances = []
    form.error = e?.response?.data?.message || e?.message || 'Không tải được số dư chi tiết theo loại bình'
  }
}

function closeForm() {
  if (form.saving) return
  form.open = false
  form.supplier = null
  form.balances = []
  form.containerType = ''
  form.reopenHistory = false
}

function openFormFromHistory(mode) {
  const row = history.supplier
  closeHistory()
  if (row) openForm(mode, row, true)
}

async function submitForm() {
  if (!formValid.value || form.saving || !form.supplier) return

  const supplierId = form.supplier.supplierId
  const supplierName = form.supplier.supplierName
  const qty = formQty.value
  const notes = form.notes.trim()
  const containerType = form.containerType || null
  const shouldReopenHistory = form.reopenHistory || (history.open && history.supplier?.supplierId === supplierId)

  form.saving = true
  form.error = ''
  try {
    if (form.mode === 'RETURN') {
      await supplierCylinderService.returnCylinders(supplierId, qty, notes, containerType)
      notify(`Đã ghi nhận trả ${formatNumber(qty)} vỏ${containerType ? ' (' + containerType + ')' : ''} cho ${supplierName}`)
    } else {
      await supplierCylinderService.adjustBalance(supplierId, qty, notes, containerType)
      notify(`Đã điều chỉnh số dư vỏ${containerType ? ' (' + containerType + ')' : ''} của ${supplierName} ${qty > 0 ? '+' : ''}${formatNumber(qty)}`)
    }

    form.open = false
    form.supplier = null
    form.balances = []
    form.containerType = ''
    form.reopenHistory = false
    form.saving = false

    const updatedRow = await loadRowAfterChange(supplierId)
    if (shouldReopenHistory && updatedRow) {
      await openHistory(updatedRow)
    }
  } catch (e) {
    form.error = e?.response?.data?.message || e?.message || 'Không ghi nhận được giao dịch vỏ'
  } finally {
    form.saving = false
  }
}

async function loadRowAfterChange(supplierId) {
  await loadSummary()
  return rows.value.find((r) => r.supplierId === supplierId) || null
}

async function openHistory(row) {
  history.open = true
  history.supplier = row
  history.items = []
  history.balances = []
  history.loading = true
  history.error = ''
  try {
    const [items, balances] = await Promise.all([
      supplierCylinderService.getHistory(row.supplierId),
      supplierCylinderService.getBalances(row.supplierId).catch(() => [])
    ])
    history.items = items
    history.balances = balances
  } catch (e) {
    history.error = e?.response?.data?.message || e?.message || 'Không tải được lịch sử vỏ'
  } finally {
    history.loading = false
  }
}

function closeHistory() {
  history.open = false
  history.supplier = null
  history.items = []
  history.balances = []
  history.error = ''
}

function formatNumber(value) {
  const num = Number(value) || 0
  return num.toLocaleString('vi-VN')
}

function formatDateTime(value) {
  if (!value) return '—'
  const d = new Date(value)
  if (Number.isNaN(d.getTime())) return '—'
  return d.toLocaleString('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit'
  })
}

function initials(name) {
  if (!name) return 'NCC'
  return name
    .split(/\s+/)
    .filter(Boolean)
    .slice(0, 2)
    .map((w) => w[0])
    .join('')
    .toUpperCase()
}

onMounted(loadSummary)
</script>
