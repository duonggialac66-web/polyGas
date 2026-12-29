<template>
  <EmployeeLayout :wide="true" @refresh="refreshAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-amber-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Công Nợ Vỏ Bình Khách Hàng</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-amber-100 text-amber-700 border border-amber-200">Vỏ bình</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Theo dõi số vỏ khách đang nợ theo từng loại bình, ghi nhận giao / thu vỏ và đối chiếu thực tế.</p>
      </div>
      <div v-if="canRecord || canReconcile" class="flex items-center gap-2 self-start sm:self-auto">
        <button v-if="canRecord" @click="openRecordModal" class="px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg">+ Ghi nhận giao dịch vỏ</button>
        <button v-if="canReconcile" @click="openReconcileModal" class="px-3.5 py-1.5 bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold rounded-lg">Đối chiếu thực tế</button>
      </div>
    </div>

    <!-- Toast -->
    <div v-if="toast.message" class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-3.5 py-2 text-xs" :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'">
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Dòng Công Nợ</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ debts.length }}</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Khách Đang Nợ Vỏ</div>
        <div class="text-2xl font-bold font-mono text-amber-700">{{ owingCustomers }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Có số vỏ nợ &gt; 0</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-rose-700 uppercase mb-1">Tổng Vỏ Đang Nợ</div>
        <div class="text-2xl font-bold font-mono text-rose-700">{{ totalOwed }} <span class="text-xs font-normal text-slate-500">vỏ</span></div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Khách Trả Thừa</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">{{ overReturnedCount }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Số vỏ âm (trả thừa)</div>
      </div>
    </div>

    <!-- Filter -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col sm:flex-row sm:items-end gap-2">
      <label class="flex flex-col gap-1 flex-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Lọc theo khách hàng</span>
        <select v-model="filterCustomerId" @change="fetchDebts" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg">
          <option value="">Tất cả khách hàng</option>
          <option v-for="c in customers" :key="c.id" :value="c.id">{{ c.name }}{{ c.phone ? ' · ' + c.phone : '' }}</option>
        </select>
      </label>
      <button @click="resetFilter" class="px-3 py-1.5 text-[11px] font-semibold text-slate-600 border border-slate-200 rounded-lg hover:bg-slate-50">Xoá lọc</button>
    </div>

    <div v-if="loading" class="text-center py-14 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải công nợ vỏ...</p>
    </div>
    <div v-else-if="debts.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa có công nợ vỏ nào</p>
      <p class="text-xs text-slate-500 mt-1">Công nợ vỏ được ghi nhận khi giao / thu vỏ hoặc đối chiếu thực tế.</p>
    </div>

    <div v-else class="grid grid-cols-1 xl:grid-cols-5 gap-5">
      <!-- Debts table -->
      <div class="xl:col-span-3 bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
                <th class="py-2.5 px-4">Khách Hàng</th>
                <th class="py-2.5 px-4">Loại Bình</th>
                <th class="py-2.5 px-4 text-center">Số Vỏ Nợ</th>
                <th class="py-2.5 px-4">Cập Nhật</th>
                <th class="py-2.5 px-4 text-right">Thao Tác</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr
                v-for="d in debts"
                :key="d.id"
                class="hover:bg-slate-50/70 cursor-pointer"
                :class="selectedCustomerId === d.customerId ? 'bg-sky-50/60' : ''"
                @click="loadTransactions(d.customerId)"
              >
                <td class="py-3 px-4 font-semibold text-slate-800">{{ d.customerName || '—' }}</td>
                <td class="py-3 px-4 text-slate-700">{{ d.cylinderType || '—' }}</td>
                <td class="py-3 px-4 text-center">
                  <span class="inline-flex items-center rounded border px-2 py-0.5 text-[11px] font-bold font-mono" :class="debtClasses(d.debtQuantity)">
                    {{ d.debtLabel || d.debtQuantity }}
                  </span>
                </td>
                <td class="py-3 px-4 font-mono text-[11px] text-slate-500">{{ formatDateTime(d.lastUpdated) }}</td>
                <td class="py-3 px-4">
                  <div class="flex items-center justify-end gap-1.5">
                    <button
                      v-if="canRecord"
                      @click.stop="openCollectModal(d)"
                      class="px-2 py-1 text-[11px] font-semibold text-white bg-emerald-600 hover:bg-emerald-700 rounded"
                    >Thu vỏ</button>
                    <button @click.stop="loadTransactions(d.customerId)" class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-300 rounded">Xem sổ</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>

      <!-- Transaction ledger -->
      <div class="xl:col-span-2 bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
        <div class="p-3 border-b border-slate-100 flex items-center justify-between gap-2">
          <div>
            <h3 class="text-xs font-bold text-slate-900 uppercase tracking-tight">Sổ Giao Dịch Vỏ</h3>
            <p class="text-[11px] text-slate-500">{{ selectedCustomerName || 'Chọn một khách hàng để xem lịch sử' }}</p>
          </div>
          <select v-model="txTypeFilter" @change="loadTransactions(selectedCustomerId)" :disabled="!selectedCustomerId" class="px-2 py-1 text-[11px] border border-slate-200 rounded-md bg-slate-50 disabled:opacity-50">
            <option value="">Tất cả</option>
            <option v-for="(meta, key) in CUSTOMER_CYLINDER_TX_META" :key="key" :value="key">{{ meta.label }}</option>
          </select>
        </div>
        <div v-if="!selectedCustomerId" class="p-8 text-center text-xs text-slate-400">Chưa chọn khách hàng.</div>
        <div v-else-if="loadingTransactions" class="p-8 text-center text-xs text-slate-500">Đang tải sổ giao dịch...</div>
        <div v-else-if="transactions.length === 0" class="p-8 text-center text-xs text-slate-400">Chưa có giao dịch vỏ nào.</div>
        <div v-else class="max-h-[480px] overflow-y-auto divide-y divide-slate-100">
          <div v-for="tx in transactions" :key="tx.id" class="p-3 text-xs hover:bg-slate-50/70">
            <div class="flex items-start justify-between gap-2">
              <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="customerCylinderTxMeta(tx.type).classes">{{ tx.typeLabel || customerCylinderTxMeta(tx.type).label }}</span>
              <span class="font-mono font-bold" :class="txQuantityClass(tx)">{{ txQuantityText(tx) }}</span>
            </div>
            <div class="mt-1 flex flex-wrap gap-x-3 gap-y-0.5 text-[11px] text-slate-600">
              <span class="font-semibold text-slate-800">{{ tx.cylinderType || '—' }}</span>
              <span v-if="tx.condition">{{ tx.conditionLabel || CYLINDER_CONDITION_META[tx.condition] || tx.condition }}</span>
              <span v-if="tx.amount">{{ formatCurrency(tx.amount) }}</span>
              <span class="font-mono text-slate-400">{{ formatDateTime(tx.transactionTime) }}</span>
            </div>
            <p v-if="tx.note" class="mt-1 text-[11px] text-slate-500 italic">{{ tx.note }}</p>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== Record Modal ===== -->
    <div v-if="recordModal.isOpen" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="recordModal.isOpen = false">
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Ghi Nhận Giao Dịch Vỏ</h3>
          <button @click="recordModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitRecord" class="p-5 space-y-3.5 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Khách hàng <span class="text-rose-500">*</span></label>
            <select v-model="recordModal.form.customerId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
              <option value="">— Chọn khách hàng —</option>
              <option v-for="c in customers" :key="c.id" :value="c.id">{{ c.name }}{{ c.phone ? ' · ' + c.phone : '' }}</option>
            </select>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Loại giao dịch <span class="text-rose-500">*</span></label>
              <select v-model="recordModal.form.type" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="GIVE_OUT">Giao vỏ cho khách (GIVE_OUT)</option>
                <option value="RETURN_IN">Thu vỏ về (RETURN_IN)</option>
              </select>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số lượng <span class="text-rose-500">*</span></label>
              <input v-model.number="recordModal.form.quantity" type="number" min="1" step="1" required class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
            </div>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div v-if="!(recordModal.form.type === 'RETURN_IN' && recordModal.form.condition === 'FOREIGN')">
              <label class="block font-semibold text-slate-700 mb-1">Loại bình / vỏ <span class="text-rose-500">*</span></label>
              <select v-model="recordModal.form.cylinderType" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Chọn loại bình —</option>
                <option v-for="inv in inventories" :key="inv.id" :value="inv.containerType">{{ inv.containerType }}</option>
              </select>
            </div>
            <div v-else>
              <label class="block font-semibold text-slate-700 mb-1">Loại bình / vỏ</label>
              <div class="px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg text-slate-600">Vỏ lạ (VO_TAP) — không trừ nợ chuẩn</div>
            </div>
            <div v-if="recordModal.form.type === 'RETURN_IN'">
              <label class="block font-semibold text-slate-700 mb-1">Tình trạng vỏ</label>
              <select v-model="recordModal.form.condition" class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option v-for="(label, key) in CYLINDER_CONDITION_META" :key="key" :value="key">{{ label }} ({{ key }})</option>
              </select>
            </div>
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Số tiền (nếu có)</label>
            <input v-model.number="recordModal.form.amount" type="number" min="0" class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" placeholder="0" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ghi chú</label>
            <input v-model="recordModal.form.note" type="text" class="w-full px-3 py-2 border border-slate-300 rounded-lg" />
          </div>
          <div v-if="recordModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ recordModal.error }}</div>
          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="recordModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Hủy</button>
            <button type="submit" :disabled="recordModal.submitting" class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold">{{ recordModal.submitting ? 'Đang lưu...' : 'Ghi Nhận' }}</button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Reconcile Modal ===== -->
    <div v-if="reconcileModal.isOpen" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="reconcileModal.isOpen = false">
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Đối Chiếu Công Nợ Vỏ Thực Tế</h3>
          <button @click="reconcileModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitReconcile" class="p-5 space-y-3.5 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Khách hàng <span class="text-rose-500">*</span></label>
            <select v-model="reconcileModal.form.customerId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
              <option value="">— Chọn khách hàng —</option>
              <option v-for="c in customers" :key="c.id" :value="c.id">{{ c.name }}</option>
            </select>
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Loại bình <span class="text-rose-500">*</span></label>
              <select v-model="reconcileModal.form.cylinderType" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Chọn loại bình —</option>
                <option v-for="inv in inventories" :key="inv.id" :value="inv.containerType">{{ inv.containerType }}</option>
              </select>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số vỏ thực tế <span class="text-rose-500">*</span></label>
              <input v-model.number="reconcileModal.form.actualQuantity" type="number" min="0" step="1" required class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
            </div>
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Lý do đối chiếu <span class="text-rose-500">*</span></label>
            <textarea v-model="reconcileModal.form.reason" rows="2" required class="w-full px-3 py-2 border border-slate-300 rounded-lg" placeholder="VD: Kiểm kê vỏ tại kho khách..."></textarea>
          </div>
          <div v-if="reconcileModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ reconcileModal.error }}</div>
          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="reconcileModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Hủy</button>
            <button type="submit" :disabled="reconcileModal.submitting" class="px-4 py-1.5 bg-amber-600 hover:bg-amber-700 disabled:opacity-50 text-white rounded-lg font-semibold">{{ reconcileModal.submitting ? 'Đang lưu...' : 'Xác Nhận Đối Chiếu' }}</button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Collect Modal (Thu vỏ) ===== -->
    <div v-if="collectModal.isOpen" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="collectModal.isOpen = false">
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-emerald-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Thu Vỏ Về Kho</h3>
          <button @click="collectModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitCollect" class="p-5 space-y-3.5 text-xs">
          <div class="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-emerald-800">
            Khách: <b>{{ collectModal.customerName || '—' }}</b> · Loại bình: <b>{{ collectModal.cylinderType || '—' }}</b>
          </div>
          <div v-if="collectModal.debtQuantity > 0" class="text-[11px] text-slate-500">
            Khách đang nợ <b class="font-mono text-amber-700">{{ collectModal.debtQuantity }}</b> vỏ loại này.
          </div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số lượng thu <span class="text-rose-500">*</span></label>
              <input v-model.number="collectModal.form.quantity" type="number" min="1" step="1" required class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Tình trạng vỏ</label>
              <select v-model="collectModal.form.condition" class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option v-for="(label, key) in CYLINDER_CONDITION_META" :key="key" :value="key">{{ label }} ({{ key }})</option>
              </select>
            </div>
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ghi chú</label>
            <input v-model="collectModal.form.note" type="text" class="w-full px-3 py-2 border border-slate-300 rounded-lg" placeholder="VD: Thu vỏ tại quán..." />
          </div>
          <p v-if="collectModal.form.condition === 'GOOD'" class="text-[11px] text-emerald-700">Vỏ tốt sẽ được cộng vào tồn kho vỏ rỗng.</p>
          <p v-else-if="collectModal.form.condition === 'DAMAGED'" class="text-[11px] text-slate-500">Vỏ hỏng được ghi nhận riêng, không cộng vào tồn vỏ rỗng.</p>
          <p v-else class="text-[11px] text-slate-500">Vỏ lạ không cộng vào tồn vỏ rỗng và không trừ công nợ loại chuẩn.</p>
          <div v-if="collectModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ collectModal.error }}</div>
          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="collectModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Hủy</button>
            <button type="submit" :disabled="collectModal.submitting" class="px-4 py-1.5 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white rounded-lg font-semibold">{{ collectModal.submitting ? 'Đang lưu...' : 'Thu Vỏ' }}</button>
          </div>
        </form>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import cylinderService, {
  CUSTOMER_CYLINDER_TX_META,
  CYLINDER_CONDITION_META,
  customerCylinderTxMeta
} from '../services/cylinderService.js'
import customerService from '../services/customerService.js'
import { inventoryService } from '../services/inventoryService.js'
import { hasPermission } from '../composables/usePermissions.js'
import { formatCurrency, formatDateTime } from '../utils/shop.js'

const canRecord = computed(() => hasPermission('CYLINDER_MOVEMENT_RECORD'))
const canReconcile = computed(() => hasPermission('CYLINDER_RECONCILE'))
const canViewInventory = computed(() => hasPermission('INVENTORY_VIEW'))
const canViewCustomers = computed(() => hasPermission('CUSTOMER_VIEW'))

const loading = ref(false)
const loadingTransactions = ref(false)
const debts = ref([])
const transactions = ref([])
const customers = ref([])
const inventories = ref([])
const filterCustomerId = ref('')
const selectedCustomerId = ref('')
const txTypeFilter = ref('')
const toast = reactive({ message: '', type: 'success' })
let toastTimer = null

const recordModal = reactive({
  isOpen: false, submitting: false, error: '',
  form: { customerId: '', type: 'GIVE_OUT', cylinderType: '', condition: 'GOOD', quantity: 1, amount: 0, note: '' }
})
const reconcileModal = reactive({
  isOpen: false, submitting: false, error: '',
  form: { customerId: '', cylinderType: '', actualQuantity: 0, reason: '' }
})
const collectModal = reactive({
  isOpen: false, submitting: false, error: '',
  customerId: '', customerName: '', cylinderType: '', debtQuantity: 0,
  form: { quantity: 1, condition: 'GOOD', note: '' }
})

const owingCustomers = computed(() => new Set(debts.value.filter(d => Number(d.debtQuantity) > 0).map(d => d.customerId)).size)
const totalOwed = computed(() => debts.value.reduce((sum, d) => sum + Math.max(Number(d.debtQuantity) || 0, 0), 0))
const overReturnedCount = computed(() => debts.value.filter(d => Number(d.debtQuantity) < 0).length)
const selectedCustomerName = computed(() => {
  const debt = debts.value.find(d => d.customerId === selectedCustomerId.value)
  if (debt?.customerName) return debt.customerName
  return customers.value.find(c => c.id === selectedCustomerId.value)?.name || ''
})

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  if (toastTimer) clearTimeout(toastTimer)
  if (message) {
    toastTimer = setTimeout(() => {
      toast.message = ''
    }, 3500)
  }
}

function txQuantityText(tx) {
  const qty = Number(tx?.quantity) || 0
  if (tx?.type === 'RETURN_IN') return `-${Math.abs(qty)} vỏ`
  if (tx?.type === 'GIVE_OUT') return `+${Math.abs(qty)} vỏ`
  if (tx?.type === 'ADJUST') {
    if (qty > 0) return `+${qty} vỏ`
    return `${qty} vỏ`
  }
  return `${qty} vỏ`
}

function txQuantityClass(tx) {
  const qty = Number(tx?.quantity) || 0
  if (tx?.type === 'RETURN_IN') return 'text-emerald-700'
  if (tx?.type === 'ADJUST') {
    if (qty < 0) return 'text-emerald-700'
    if (qty > 0) return 'text-amber-700'
    return 'text-slate-600'
  }
  if (tx?.type === 'EXCHANGE') return 'text-sky-700'
  return 'text-amber-700'
}

function debtClasses(qty) {
  const n = Number(qty) || 0
  if (n > 0) return 'bg-amber-50 text-amber-700 border-amber-200'
  if (n < 0) return 'bg-emerald-50 text-emerald-700 border-emerald-200'
  return 'bg-slate-100 text-slate-600 border-slate-200'
}

async function fetchDebts() {
  loading.value = true
  try {
    debts.value = await cylinderService.getDebts(filterCustomerId.value)
  } catch (err) {
    showToast(err.message || 'Không tải được công nợ vỏ', 'error')
    debts.value = []
  } finally {
    loading.value = false
  }
}

function resetFilter() {
  filterCustomerId.value = ''
  fetchDebts()
}

async function loadTransactions(customerId) {
  if (!customerId) return
  selectedCustomerId.value = customerId
  loadingTransactions.value = true
  try {
    transactions.value = await cylinderService.getTransactions(customerId, txTypeFilter.value)
  } catch (err) {
    showToast(err.message || 'Không tải được sổ giao dịch vỏ', 'error')
    transactions.value = []
  } finally {
    loadingTransactions.value = false
  }
}

async function fetchCustomers() {
  if (!canViewCustomers.value) {
    customers.value = []
    return
  }
  try {
    const res = await customerService.getAll()
    customers.value = Array.isArray(res?.data) ? res.data : []
  } catch (err) {
    customers.value = []
  }
}

async function fetchInventories() {
  if (!canViewInventory.value) {
    inventories.value = []
    return
  }
  try {
    const res = await inventoryService.getInventories()
    inventories.value = res?.data || []
  } catch (err) {
    inventories.value = []
  }
}

function openRecordModal() {
  recordModal.error = ''
  recordModal.form = {
    customerId: filterCustomerId.value || selectedCustomerId.value || '',
    type: 'GIVE_OUT',
    cylinderType: '',
    condition: 'GOOD',
    quantity: 1,
    amount: 0,
    note: ''
  }
  recordModal.isOpen = true
}

function openReconcileModal() {
  reconcileModal.error = ''
  reconcileModal.form = {
    customerId: filterCustomerId.value || selectedCustomerId.value || '',
    cylinderType: '',
    actualQuantity: 0,
    reason: ''
  }
  reconcileModal.isOpen = true
}

/** Tra inventoryId từ loại bình để backend liên kết giao dịch với kho. */
function inventoryIdFor(cylinderType) {
  const inv = inventories.value.find(i => i.containerType === cylinderType)
  return inv?.id || null
}

function openCollectModal(debt) {
  collectModal.error = ''
  collectModal.customerId = debt.customerId
  collectModal.customerName = debt.customerName || ''
  collectModal.cylinderType = debt.cylinderType || ''
  collectModal.debtQuantity = Number(debt.debtQuantity) || 0
  collectModal.form = {
    quantity: Math.max(1, Number(debt.debtQuantity) || 1),
    condition: 'GOOD',
    note: ''
  }
  collectModal.isOpen = true
}

async function submitRecord() {
  recordModal.error = ''
  const f = recordModal.form
  const quantity = Number(f.quantity)
  if (!Number.isInteger(quantity) || quantity <= 0) {
    recordModal.error = 'Số lượng vỏ phải là số nguyên lớn hơn 0'
    return
  }
  const amount = f.amount !== '' && f.amount !== null && f.amount !== undefined ? Number(f.amount) : 0
  if (Number.isNaN(amount) || amount < 0) {
    recordModal.error = 'Số tiền không được âm'
    return
  }
  const isForeignReturn = f.type === 'RETURN_IN' && f.condition === 'FOREIGN'

  recordModal.submitting = true
  try {
    await cylinderService.record({
      customerId: f.customerId,
      inventoryId: isForeignReturn ? null : inventoryIdFor(f.cylinderType),
      cylinderType: isForeignReturn ? null : f.cylinderType,
      type: f.type,
      condition: f.type === 'RETURN_IN' ? f.condition : null,
      quantity,
      amount: amount > 0 ? amount : null,
      note: f.note?.trim() || null,
      idempotencyKey: `cyl-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
    })
    recordModal.isOpen = false
    showToast('Đã ghi nhận giao dịch vỏ')
    await fetchDebts()
    await fetchInventories()
    if (txTypeFilter.value && txTypeFilter.value !== f.type) {
      txTypeFilter.value = ''
    }
    await loadTransactions(f.customerId)
  } catch (err) {
    recordModal.error = err.message || 'Ghi nhận giao dịch vỏ thất bại'
  } finally {
    recordModal.submitting = false
  }
}

async function submitReconcile() {
  reconcileModal.error = ''
  const f = reconcileModal.form
  const actualQuantity = Number(f.actualQuantity)
  if (!Number.isInteger(actualQuantity) || actualQuantity < 0) {
    reconcileModal.error = 'Số vỏ thực tế phải là số nguyên >= 0'
    return
  }
  if (!f.reason || !f.reason.trim()) {
    reconcileModal.error = 'Vui lòng nhập lý do đối chiếu'
    return
  }

  reconcileModal.submitting = true
  try {
    await cylinderService.reconcile({
      customerId: f.customerId,
      cylinderType: f.cylinderType,
      actualQuantity,
      reason: f.reason.trim()
    })
    reconcileModal.isOpen = false
    showToast('Đã đối chiếu công nợ vỏ thực tế')
    await fetchDebts()
    if (txTypeFilter.value && txTypeFilter.value !== 'ADJUST') {
      txTypeFilter.value = ''
    }
    await loadTransactions(f.customerId)
  } catch (err) {
    reconcileModal.error = err.message || 'Đối chiếu công nợ vỏ thất bại'
  } finally {
    reconcileModal.submitting = false
  }
}

async function submitCollect() {
  collectModal.error = ''
  const f = collectModal.form
  const quantity = Number(f.quantity)
  if (!Number.isInteger(quantity) || quantity <= 0) {
    collectModal.error = 'Số lượng vỏ thu phải là số nguyên lớn hơn 0'
    return
  }
  const isForeign = f.condition === 'FOREIGN'

  collectModal.submitting = true
  try {
    await cylinderService.record({
      customerId: collectModal.customerId,
      inventoryId: isForeign ? null : inventoryIdFor(collectModal.cylinderType),
      cylinderType: isForeign ? null : collectModal.cylinderType,
      type: 'RETURN_IN',
      condition: f.condition,
      quantity,
      amount: null,
      note: f.note?.trim() || null,
      idempotencyKey: `cyl-return-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
    })
    collectModal.isOpen = false
    showToast(f.condition === 'GOOD'
      ? `Đã thu ${quantity} vỏ tốt và cộng vào tồn kho`
      : `Đã thu ${quantity} vỏ`)
    await fetchDebts()
    await fetchInventories()
    if (txTypeFilter.value && txTypeFilter.value !== 'RETURN_IN') {
      txTypeFilter.value = ''
    }
    if (selectedCustomerId.value) await loadTransactions(selectedCustomerId.value)
  } catch (err) {
    collectModal.error = err.message || 'Thu vỏ thất bại'
  } finally {
    collectModal.submitting = false
  }
}

async function refreshAll() {
  await Promise.all([fetchDebts(), fetchCustomers(), fetchInventories()])
  if (selectedCustomerId.value) await loadTransactions(selectedCustomerId.value)
}

onMounted(refreshAll)
</script>
