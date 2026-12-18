<template>
  <EmployeeLayout :wide="true" @refresh="loadAll">
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-amber-500"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Mua Vỏ Bình Rỗng</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-900 text-white">Kho &amp; Công nợ</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          Ghi nhận mua vỏ rỗng: tự cộng tồn vỏ trong kho, ghi nhận chi phí mua và tạo hóa đơn công nợ NCC nếu còn nợ.
        </p>
      </div>
      <button
        type="button"
        @click="loadAll"
        class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-white hover:bg-slate-50 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors self-start sm:self-auto"
      >
        Tải lại dữ liệu
      </button>
    </div>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
      <!-- Form tạo phiếu mua vỏ -->
      <div v-if="canCreate" class="lg:col-span-1 bg-white border border-slate-200 rounded-xl shadow-2xs overflow-hidden">
        <div class="px-4 py-3 border-b border-slate-100 bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900">Tạo Phiếu Mua Vỏ Mới</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Số lượng &gt; 0, đơn giá &ge; 0. Còn nợ phải chọn NCC.</p>
        </div>

        <form @submit.prevent="submitPurchase" class="p-4 space-y-3.5">
          <div v-if="errors.general" class="p-2.5 bg-rose-50 border border-rose-200 rounded-lg text-xs text-rose-700">
            {{ errors.general }}
          </div>
          <div v-if="successMessage" class="p-2.5 bg-emerald-50 border border-emerald-200 rounded-lg text-xs text-emerald-700">
            {{ successMessage }}
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">
              Loại Bình / Vỏ Rỗng <span class="text-rose-500">*</span>
            </label>
            <select
              v-if="inventories.length"
              v-model="form.inventoryId"
              class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            >
              <option value="">-- Chọn loại bình --</option>
              <option v-for="inv in inventories" :key="inv.id" :value="inv.id">
                {{ inv.containerType }} (tồn {{ inv.emptyQuantity ?? 0 }} vỏ)
              </option>
            </select>
            <input
              v-else
              v-model="form.containerType"
              type="text"
              placeholder="VD: Bình 12kg Đỏ"
              class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            />
            <p v-if="inventoryLoadError" class="text-[11px] text-amber-600 mt-1">{{ inventoryLoadError }}</p>
            <p v-if="errors.inventory" class="text-[11px] text-rose-600 mt-1 font-medium">{{ errors.inventory }}</p>
          </div>

          <div v-if="hasPermission('SUPPLIER_VIEW')">
            <label class="block text-xs font-semibold text-slate-700 mb-1">Nhà Cung Cấp (tùy chọn nếu trả đủ)</label>
            <select
              v-model="form.supplierId"
              class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            >
              <option value="">-- Mua lẻ / Không ghi công nợ --</option>
              <option v-for="s in suppliers" :key="s.id" :value="s.id">{{ s.name }}</option>
            </select>
            <p v-if="supplierLoadError" class="text-[11px] text-amber-600 mt-1">{{ supplierLoadError }}</p>
          </div>
          <p v-else class="text-[11px] text-amber-600">
            Bạn không có quyền xem danh sách nhà cung cấp — chỉ có thể ghi nhận phiếu đã trả đủ.
          </p>

          <div class="grid grid-cols-2 gap-2.5">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">
                Số Lượng (vỏ) <span class="text-rose-500">*</span>
              </label>
              <input
                v-model.number="form.quantity"
                type="number"
                min="1"
                step="1"
                placeholder="VD: 10"
                class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
              />
              <p v-if="errors.quantity" class="text-[11px] text-rose-600 mt-1 font-medium">{{ errors.quantity }}</p>
            </div>
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">
                Đơn Giá (VNĐ/vỏ) <span class="text-rose-500">*</span>
              </label>
              <input
                v-model.number="form.unitPrice"
                type="number"
                min="0"
                step="1000"
                placeholder="VD: 50000"
                class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
              />
              <p v-if="errors.unitPrice" class="text-[11px] text-rose-600 mt-1 font-medium">{{ errors.unitPrice }}</p>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-2.5">
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Ngày Mua</label>
              <input
                v-model="form.purchaseDate"
                type="date"
                class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
              />
            </div>
            <div>
              <label class="block text-xs font-semibold text-slate-700 mb-1">Đã Trả Trước (VNĐ)</label>
              <input
                v-model.number="form.paidAmount"
                type="number"
                min="0"
                step="1000"
                class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
              />
              <p v-if="errors.paidAmount" class="text-[11px] text-rose-600 mt-1 font-medium">{{ errors.paidAmount }}</p>
            </div>
          </div>

          <div>
            <label class="block text-xs font-semibold text-slate-700 mb-1">Ghi Chú</label>
            <input
              v-model="form.note"
              type="text"
              placeholder="VD: Mua vỏ của NCC đợt 1..."
              class="w-full px-3 py-2 text-xs text-slate-900 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            />
          </div>

          <div class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs space-y-1">
            <div class="flex justify-between">
              <span class="text-slate-500">Thành tiền:</span>
              <span class="font-mono font-bold text-slate-900">{{ formatCurrency(totalAmount) }}</span>
            </div>
            <div class="flex justify-between">
              <span class="text-slate-500">Còn nợ NCC:</span>
              <span class="font-mono font-bold" :class="debtAmount > 0 ? 'text-rose-600' : 'text-emerald-600'">
                {{ formatCurrency(debtAmount) }}
              </span>
            </div>
          </div>

          <button
            type="submit"
            :disabled="submitting"
            class="w-full px-4 py-2 bg-slate-900 hover:bg-slate-800 disabled:bg-slate-400 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
          >
            {{ submitting ? 'Đang lưu...' : 'Ghi Nhận Phiếu Mua Vỏ' }}
          </button>
        </form>
      </div>

      <!-- Lịch sử phiếu mua vỏ -->
      <div class="space-y-4" :class="canCreate ? 'lg:col-span-2' : 'lg:col-span-3'">
        <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
          <div class="bg-white border border-slate-200 rounded-xl p-3.5 shadow-2xs">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Tổng chi phí mua vỏ</div>
            <div class="text-lg font-bold font-mono text-slate-900 mt-1">{{ formatCurrency(summary.totalAmount) }}</div>
          </div>
          <div class="bg-white border border-slate-200 rounded-xl p-3.5 shadow-2xs">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700">Đã trả NCC</div>
            <div class="text-lg font-bold font-mono text-emerald-700 mt-1">{{ formatCurrency(summary.totalPaid) }}</div>
          </div>
          <div class="bg-white border border-slate-200 rounded-xl p-3.5 shadow-2xs">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-rose-700">Còn nợ NCC</div>
            <div class="text-lg font-bold font-mono text-rose-700 mt-1">{{ formatCurrency(summary.totalDebt) }}</div>
          </div>
        </div>

        <div class="bg-white border border-slate-200 rounded-xl shadow-2xs overflow-hidden">
          <div class="p-3 border-b border-slate-100 flex flex-col md:flex-row md:items-end gap-2">
            <label class="flex flex-col gap-1 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
              Từ ngày
              <input v-model="filters.fromDate" @change="loadPurchases" type="date" class="px-2 py-1.5 text-xs font-medium bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800" />
            </label>
            <label class="flex flex-col gap-1 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
              Đến ngày
              <input v-model="filters.toDate" @change="loadPurchases" type="date" class="px-2 py-1.5 text-xs font-medium bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800" />
            </label>
            <label v-if="hasPermission('SUPPLIER_VIEW')" class="flex flex-col gap-1 text-[10px] font-semibold uppercase tracking-wider text-slate-500 flex-1">
              Nhà cung cấp
              <select v-model="filters.supplierId" @change="loadPurchases" class="px-2 py-1.5 text-xs font-medium bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800">
                <option value="">Tất cả NCC</option>
                <option v-for="s in suppliers" :key="s.id" :value="s.id">{{ s.name }}</option>
              </select>
            </label>
            <button type="button" @click="resetFilters" class="px-3 py-1.5 text-[11px] font-semibold text-slate-600 border border-slate-200 hover:bg-slate-50 rounded-lg transition-colors">
              Xoá lọc
            </button>
          </div>

          <div v-if="loading" class="py-10 text-center text-xs text-slate-500">Đang tải danh sách phiếu mua vỏ...</div>
          <div v-else-if="purchases.length === 0" class="py-10 text-center">
            <p class="text-sm font-semibold text-slate-700">Chưa có phiếu mua vỏ nào</p>
            <p class="text-xs text-slate-500 mt-1">Dùng form bên cạnh để ghi nhận phiếu mua vỏ đầu tiên.</p>
          </div>
          <div v-else class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-slate-50 border-b border-slate-200 text-[10px] font-semibold text-slate-600 uppercase tracking-wider">
                  <th class="py-2.5 px-3">Mã phiếu / Ngày</th>
                  <th class="py-2.5 px-3">NCC</th>
                  <th class="py-2.5 px-3">Loại bình</th>
                  <th class="py-2.5 px-3 text-center">SL</th>
                  <th class="py-2.5 px-3 text-right">Thành tiền</th>
                  <th class="py-2.5 px-3 text-right">Đã trả</th>
                  <th class="py-2.5 px-3 text-right">Còn nợ</th>
                  <th class="py-2.5 px-3">Hóa đơn NCC</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="p in purchases" :key="p.id" class="hover:bg-slate-50/70 transition-colors">
                  <td class="py-2.5 px-3">
                    <div class="font-mono font-bold text-slate-900">{{ p.code }}</div>
                    <div class="text-[10px] text-slate-500">{{ p.purchaseDate }}</div>
                  </td>
                  <td class="py-2.5 px-3 text-slate-700">{{ p.supplierName || 'Mua lẻ' }}</td>
                  <td class="py-2.5 px-3 font-semibold text-slate-800">{{ p.containerType || '—' }}</td>
                  <td class="py-2.5 px-3 text-center font-mono font-bold text-slate-900">{{ p.quantity }}</td>
                  <td class="py-2.5 px-3 text-right font-mono font-semibold text-slate-900">{{ formatCurrency(p.totalAmount) }}</td>
                  <td class="py-2.5 px-3 text-right font-mono text-emerald-700">{{ formatCurrency(p.paidAmount) }}</td>
                  <td class="py-2.5 px-3 text-right font-mono font-bold" :class="(p.debtAmount || 0) > 0 ? 'text-rose-600' : 'text-slate-400'">
                    {{ formatCurrency(p.debtAmount) }}
                  </td>
                  <td class="py-2.5 px-3">
                    <template v-if="p.payableInvoiceId">
                      <span class="font-mono text-[11px] text-slate-700">{{ p.payableInvoiceNumber }}</span>
                      <span class="ml-1 inline-flex rounded border px-1.5 py-0.5 text-[10px] font-bold"
                        :class="invoiceStatusClass(p.payableInvoiceStatus)">
                        {{ invoiceStatusLabel(p.payableInvoiceStatus) }}
                      </span>
                    </template>
                    <span v-else class="text-slate-400">—</span>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import { inventoryService } from '../services/inventoryService.js'
import supplierService from '../services/supplierService.js'
import emptyShellPurchaseService from '../services/emptyShellPurchaseService.js'
import { usePermissions } from '../composables/usePermissions.js'

const { hasPermission, hasAnyPermission } = usePermissions()
const canCreate = computed(() => hasAnyPermission(['GOODS_RECEIPT_CREATE', 'INVENTORY_ADJUST_APPROVE']))

const inventories = ref([])
const suppliers = ref([])
const purchases = ref([])
const loading = ref(false)
const submitting = ref(false)
const inventoryLoadError = ref('')
const supplierLoadError = ref('')
const successMessage = ref('')
const errors = ref({})

const filters = reactive({ fromDate: '', toDate: '', supplierId: '' })

const form = reactive({
  inventoryId: '',
  containerType: '',
  supplierId: '',
  quantity: null,
  unitPrice: null,
  purchaseDate: new Date().toISOString().split('T')[0],
  paidAmount: 0,
  note: ''
})

const totalAmount = computed(() => {
  const qty = Number(form.quantity) || 0
  const price = Number(form.unitPrice) || 0
  return qty > 0 && price >= 0 ? Math.round(qty * price * 100) / 100 : 0
})

const debtAmount = computed(() => {
  const paid = Number(form.paidAmount) || 0
  return Math.max(0, Math.round((totalAmount.value - paid) * 100) / 100)
})

const summary = computed(() => {
  let totalAmountSum = 0
  let totalPaid = 0
  let totalDebt = 0
  for (const p of purchases.value) {
    totalAmountSum += Number(p.totalAmount) || 0
    totalPaid += Number(p.paidAmount) || 0
    totalDebt += Number(p.debtAmount) || 0
  }
  return { totalAmount: totalAmountSum, totalPaid, totalDebt }
})

function formatCurrency(value) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(Number(value) || 0)
}

function invoiceStatusLabel(status) {
  const map = { RECORDED: 'Đã ghi nợ', PAID: 'Đã trả', CANCELLED: 'Đã hủy', DRAFT: 'Nháp' }
  return map[status] || status || ''
}

function invoiceStatusClass(status) {
  if (status === 'PAID') return 'border-emerald-200 bg-emerald-50 text-emerald-700'
  if (status === 'CANCELLED') return 'border-slate-200 bg-slate-100 text-slate-500'
  if (status === 'RECORDED') return 'border-amber-200 bg-amber-50 text-amber-700'
  return 'border-slate-200 bg-slate-50 text-slate-600'
}

async function loadInventories() {
  inventoryLoadError.value = ''
  // Chỉ gọi API kho khi có quyền INVENTORY_VIEW; thiếu quyền thì dùng ô nhập tay loại bình.
  if (!hasPermission('INVENTORY_VIEW')) {
    inventories.value = []
    return
  }
  try {
    const res = await inventoryService.getInventories()
    inventories.value = res?.data || []
  } catch (err) {
    inventories.value = []
    inventoryLoadError.value = 'Không tải được danh sách loại bình, nhập tay tên loại bình bên dưới.'
  }
}

async function loadSuppliers() {
  supplierLoadError.value = ''
  // Chỉ gọi API NCC khi có quyền SUPPLIER_VIEW; thiếu quyền thì ẩn chọn NCC.
  if (!hasPermission('SUPPLIER_VIEW')) {
    suppliers.value = []
    return
  }
  try {
    suppliers.value = await supplierService.getSuppliers({ activeOnly: true })
  } catch (err) {
    suppliers.value = []
    supplierLoadError.value = 'Không tải được danh sách NCC. Có thể mua lẻ trả đủ không cần NCC.'
  }
}

async function loadPurchases() {
  loading.value = true
  try {
    purchases.value = await emptyShellPurchaseService.getAll({
      fromDate: filters.fromDate,
      toDate: filters.toDate,
      supplierId: filters.supplierId
    })
  } catch (err) {
    purchases.value = []
    errors.value = { ...errors.value, general: err.message || 'Không tải được danh sách phiếu mua vỏ' }
  } finally {
    loading.value = false
  }
}

async function loadAll() {
  await Promise.all([loadInventories(), loadSuppliers(), loadPurchases()])
}

function resetFilters() {
  filters.fromDate = ''
  filters.toDate = ''
  filters.supplierId = ''
  loadPurchases()
}

function validateForm() {
  const errs = {}
  if (inventories.value.length) {
    if (!form.inventoryId) errs.inventory = 'Vui lòng chọn loại bình'
  } else if (!form.containerType || !form.containerType.trim()) {
    errs.inventory = 'Vui lòng nhập loại bình'
  }
  if (!form.quantity || Number(form.quantity) <= 0) {
    errs.quantity = 'Số lượng phải lớn hơn 0'
  }
  if (form.unitPrice === null || form.unitPrice === '' || Number(form.unitPrice) < 0) {
    errs.unitPrice = 'Đơn giá không được âm'
  }
  const paid = Number(form.paidAmount) || 0
  if (paid < 0) {
    errs.paidAmount = 'Số tiền đã trả không được âm'
  } else if (paid > totalAmount.value + 0.01) {
    errs.paidAmount = 'Số tiền đã trả không được vượt quá thành tiền'
  }
  if (debtAmount.value > 0 && hasPermission('SUPPLIER_VIEW') && !form.supplierId) {
    errs.general = 'Còn nợ nhà cung cấp, vui lòng chọn nhà cung cấp'
  }
  if (debtAmount.value > 0 && !hasPermission('SUPPLIER_VIEW')) {
    errs.paidAmount = 'Bạn không có quyền chọn nhà cung cấp — vui lòng nhập đã trả đủ thành tiền'
  }
  errors.value = errs
  return Object.keys(errs).length === 0
}

async function submitPurchase() {
  successMessage.value = ''
  if (!canCreate.value) {
    errors.value = { general: 'Bạn không có quyền ghi nhận phiếu mua vỏ.' }
    return
  }
  if (!validateForm()) return

  let containerType = form.containerType.trim()
  if (form.inventoryId) {
    const selected = inventories.value.find((inv) => inv.id === form.inventoryId)
    containerType = selected?.containerType || ''
  }

  submitting.value = true
  try {
    const created = await emptyShellPurchaseService.create({
      inventoryId: form.inventoryId || null,
      containerType: containerType || null,
      supplierId: form.supplierId || null,
      quantity: Number(form.quantity),
      unitPrice: Number(form.unitPrice),
      purchaseDate: form.purchaseDate || null,
      paidAmount: Number(form.paidAmount) || 0,
      note: form.note?.trim() || null
    })
    successMessage.value = created?.payableInvoiceId
      ? `Đã ghi phiếu ${created.code}: cộng ${created.quantity} vỏ, còn nợ ${formatCurrency(created.debtAmount)} đã ghi vào hóa đơn NCC ${created.payableInvoiceNumber}.`
      : `Đã ghi phiếu ${created?.code}: cộng ${created?.quantity ?? ''} vỏ rỗng vào kho.`
    form.inventoryId = ''
    form.containerType = ''
    form.supplierId = ''
    form.quantity = null
    form.unitPrice = null
    form.paidAmount = 0
    form.note = ''
    await Promise.all([loadInventories(), loadPurchases()])
  } catch (err) {
    errors.value = { general: err.message || 'Không lưu được phiếu mua vỏ' }
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadAll()
})
</script>
