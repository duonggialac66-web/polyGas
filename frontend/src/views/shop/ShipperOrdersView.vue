<template>
  <EmployeeLayout :wide="true" @refresh="loadOrders">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-blue-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Đơn Hàng Của Tôi</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-blue-100 text-blue-700 border border-blue-200">
            Shipper
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Quản lý đơn hàng được phân công, nhận đơn và hoàn thành giao gas</p>
      </div>
      <button
        @click="loadOrders"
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

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng đơn</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ orders.length }}</div>
      </div>
      <div class="bg-white border border-indigo-200 p-4 rounded-xl shadow-2xs bg-indigo-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-indigo-700 uppercase mb-1">Chờ nhận</div>
        <div class="text-2xl font-bold font-mono text-indigo-700">{{ countByStatus('ASSIGNED') }}</div>
      </div>
      <div class="bg-white border border-blue-200 p-4 rounded-xl shadow-2xs bg-blue-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-blue-700 uppercase mb-1">Đang giao</div>
        <div class="text-2xl font-bold font-mono text-blue-700">{{ countByStatus('DELIVERING') }}</div>
      </div>
      <div class="bg-white border border-emerald-200 p-4 rounded-xl shadow-2xs bg-emerald-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Hoàn thành</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">{{ countByStatus('COMPLETED') }}</div>
      </div>
    </div>

    <!-- Tabs -->
    <div class="bg-white rounded-xl border border-slate-200 mb-4 shadow-2xs overflow-hidden">
      <div class="flex items-center gap-1 px-2.5 pt-2.5 pb-2 overflow-x-auto whitespace-nowrap">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          @click="activeTab = tab.value"
          class="px-3 py-1 rounded-md text-[11px] font-semibold border transition-colors"
          :class="activeTab === tab.value
            ? 'bg-slate-900 text-white border-slate-900'
            : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
        >
          {{ tab.label }}
          <span class="ml-1 font-mono text-[10px]" :class="activeTab === tab.value ? 'text-slate-300' : 'text-slate-400'">
            {{ tab.value === 'ALL' ? orders.length : countByStatus(tab.value) }}
          </span>
        </button>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-12">
      <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
      <p class="text-xs text-slate-500 mt-2">Đang tải đơn hàng...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="filteredOrders.length === 0" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="text-3xl mb-2">📦</div>
      <p class="text-sm text-slate-500">Chưa có đơn hàng nào</p>
    </div>

    <!-- Order List -->
    <div v-else class="space-y-3">
      <div
        v-for="order in filteredOrders"
        :key="order.id"
        class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:shadow-sm transition-shadow"
        :data-order-id="order.id"
      >
        <div class="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
          <!-- Left: Order Info -->
          <div class="flex-1 min-w-0">
            <div class="flex items-center gap-2 mb-2">
              <span class="font-mono font-bold text-slate-900 text-sm">{{ order.orderCode }}</span>
              <span
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border"
                :class="statusMeta(order.status).badge"
              >
                {{ statusMeta(order.status).label }}
              </span>
            </div>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-1 text-xs">
              <div>
                <span class="text-slate-500">Khách hàng:</span>
                <span class="ml-1 font-semibold text-slate-800">{{ order.customerName }}</span>
              </div>
              <div>
                <span class="text-slate-500">Địa chỉ:</span>
                <span class="ml-1 text-slate-700">{{ order.deliveryAddress }}</span>
              </div>
              <div>
                <span class="text-slate-500">Tổng tiền:</span>
                <span class="ml-1 font-mono font-bold text-slate-900">{{ formatCurrency(order.totalAmount) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Ngày đặt:</span>
                <span class="ml-1 text-slate-700">{{ formatDate(order.createdAt) }}</span>
              </div>
            </div>

            <!-- Items -->
            <div class="mt-2 flex flex-wrap gap-1.5">
              <span
                v-for="item in (order.items || [])"
                :key="item.id"
                class="inline-flex items-center gap-1 px-2 py-0.5 rounded bg-slate-100 text-[10px] text-slate-700 border border-slate-200"
              >
                <span class="font-semibold">{{ item.containerType }}</span>
                <span class="text-slate-500">x{{ item.quantity }}</span>
                <span class="font-mono text-slate-900">{{ formatCurrency(item.unitPrice) }}/bình</span>
              </span>
            </div>
          </div>

          <!-- Right: Actions -->
          <div class="flex flex-col gap-1.5 shrink-0">
            <!-- ASSIGNED: Nhận đơn -->
            <button
              v-if="order.status === 'ASSIGNED'"
              @click="acceptOrder(order)"
              :disabled="processingId === order.id"
              class="px-3 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
            >
              {{ processingId === order.id ? 'Đang xử lý...' : 'Nhận đơn' }}
            </button>

            <!-- DELIVERING / PARTIALLY_DELIVERED: Hoàn thành hoặc giao bù -->
            <button
              v-if="order.status === 'DELIVERING' || order.status === 'PARTIALLY_DELIVERED'"
              @click="openCompleteModal(order)"
              class="px-3 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors"
            >
              {{ order.status === 'PARTIALLY_DELIVERED' ? 'Giao bù / Hoàn thành' : 'Hoàn thành đơn' }}
            </button>

            <!-- COMPLETED badge -->
            <span
              v-if="order.status === 'COMPLETED'"
              class="px-3 py-1.5 bg-emerald-50 text-emerald-700 text-xs font-semibold rounded-lg border border-emerald-200 text-center"
            >
              Đã giao xong
            </span>
          </div>
        </div>
      </div>
    </div>

    <!-- Complete Order Modal -->
    <div
      v-if="completeModal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      @click.self="completeModal.isOpen = false"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-lg max-h-[90vh] overflow-y-auto">
        <div class="flex items-center justify-between p-4 border-b border-slate-200">
          <h3 class="text-sm font-bold text-slate-900">Hoàn Thành Đơn Hàng</h3>
          <button @click="completeModal.isOpen = false" class="text-slate-400 hover:text-slate-600">
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <div class="p-4 space-y-4" v-if="completeModal.order">
          <!-- Order Summary -->
          <div class="bg-slate-50 rounded-lg p-3 border border-slate-200">
            <div class="font-mono font-bold text-slate-900 text-sm mb-1">{{ completeModal.order.orderCode }}</div>
            <div class="text-xs text-slate-600">{{ completeModal.order.customerName }} - {{ completeModal.order.deliveryAddress }}</div>
            <div class="mt-2 flex flex-wrap gap-1">
              <span
                v-for="item in (completeModal.order.items || [])"
                :key="item.id"
                class="text-[10px] px-1.5 py-0.5 bg-white rounded border border-slate-200"
              >
                {{ item.containerType }} x{{ item.quantity }} = {{ formatCurrency(item.subtotal) }}
              </span>
            </div>
            <div class="mt-2 text-xs font-bold text-slate-900">
              Tổng: {{ formatCurrency(completeModal.order.totalAmount) }}
            </div>
            <div v-if="completeModal.form.redelivery" class="mt-1.5 text-[10px] text-amber-700 font-semibold">
              Đơn đang ở trạng thái giao một phần — nhập số lượng giao bù lần này.
            </div>
          </div>

          <!-- Delivery Result -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Kết quả giao hàng</label>
            <div class="grid grid-cols-2 sm:grid-cols-4 gap-2">
              <button
                v-for="dr in deliveryResultOptions"
                :key="dr.value"
                type="button"
                @click="selectDeliveryResult(dr.value)"
                class="px-2 py-2 rounded-lg border text-xs font-semibold transition-colors text-center"
                :class="completeModal.form.deliveryResult === dr.value
                  ? dr.activeClass
                  : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'"
              >
                {{ dr.label }}
              </button>
            </div>
          </div>

          <!-- Delivered quantities -->
          <div v-if="!isFailureResult">
            <div class="flex items-center justify-between mb-1.5">
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500">Số lượng thực giao</label>
              <span v-if="completeModal.loadingRemaining" class="text-[10px] text-slate-400">Đang tải phần còn lại...</span>
            </div>
            <div class="rounded-lg border border-slate-200 divide-y divide-slate-100">
              <div
                v-for="line in completeModal.form.deliveredItems"
                :key="line.orderItemId"
                class="flex items-center justify-between gap-3 px-3 py-2 text-xs"
              >
                <div class="min-w-0">
                  <div class="font-semibold text-slate-800">{{ line.containerType }}</div>
                  <div class="text-[10px] text-slate-500">
                    Đặt {{ line.orderedQuantity }} bình · {{ formatCurrency(line.unitPrice) }}/bình
                  </div>
                </div>
                <input
                  v-model.number="line.deliveredQuantity"
                  type="number"
                  min="0"
                  :max="line.orderedQuantity"
                  class="w-20 px-2 py-1.5 border border-slate-300 rounded-lg text-xs text-center font-mono focus:outline-none focus:border-slate-800"
                />
              </div>
            </div>
            <p class="text-[10px] text-slate-500 mt-1">
              Tổng hàng giao lần này: <span class="font-mono font-semibold text-slate-700">{{ formatCurrency(tripDeliveredTotal) }}</span>
              · Nếu giao thiếu, hệ thống tự ghi nhận đơn ở trạng thái "Giao một phần".
            </p>
          </div>

          <!-- Failure / Return Reason -->
          <div v-if="isFailureResult">
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">
              Lý do giao thất bại / hoàn hàng <span class="text-rose-500">*</span>
            </label>
            <textarea
              v-model="completeModal.form.failureReason"
              rows="2"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800 resize-none"
              placeholder="VD: Khách vắng nhà, không liên hệ được..."
            ></textarea>
          </div>

          <!-- Payment Status -->
          <div v-if="!isFailureResult">
            <div class="grid grid-cols-3 gap-2">
              <button
                v-for="ps in paymentOptions"
                :key="ps.value"
                @click="selectPaymentStatus(ps.value)"
                class="px-2 py-2 rounded-lg border text-xs font-semibold transition-colors text-center"
                :class="completeModal.form.paymentStatus === ps.value
                  ? ps.activeClass
                  : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'"
              >
                {{ ps.label }}
              </button>
            </div>
          </div>

          <!-- Actual Received (only for PAID) -->
          <div v-if="completeModal.form.paymentStatus === 'PAID' && !isFailureResult">
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Số tiền thực nhận</label>
            <input
              v-model.number="completeModal.form.actualReceived"
              type="number"
              min="0"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800"
              placeholder="Nhập số tiền thu được"
            />
            <p class="text-[10px] text-slate-500 mt-1">
              Tổng đơn: {{ formatCurrency(completeModal.order.totalAmount) }}
            </p>
          </div>

          <!-- Info for DEBT/TRANSFER -->
          <div v-if="completeModal.form.paymentStatus === 'DEBT' && !isFailureResult" class="bg-rose-50 border border-rose-200 rounded-lg p-3">
            <p class="text-xs text-rose-700 font-semibold">Ghi nợ: Khách chưa thanh toán. Thực nhận = 0.</p>
            <p class="text-[10px] text-rose-600 mt-1">Khoản nợ sẽ được ghi vào sổ công nợ để thu hồi sau.</p>
          </div>
          <div v-if="completeModal.form.paymentStatus === 'TRANSFER' && !isFailureResult" class="bg-blue-50 border border-blue-200 rounded-lg p-3">
            <p class="text-xs text-blue-700 font-semibold">Chuyển khoản: Yêu cầu upload biên lai để admin đối soát.</p>
            <p class="text-[10px] text-blue-600 mt-1">Thực nhận = 0 cho đến khi admin xác nhận chuyển khoản.</p>
          </div>

          <!-- Receipt URL (for TRANSFER) -->
          <div v-if="completeModal.form.paymentStatus === 'TRANSFER' && !isFailureResult">
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Biên lai chuyển khoản *</label>
            <input
              v-model="completeModal.form.receiptUrl"
              type="text"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800"
              placeholder="Dán link ảnh biên lai hoặc URL..."
            />
          </div>

          <!-- Shell Collection - Theo từng loại vỏ -->
          <div v-if="!isFailureResult">
            <div class="flex items-center justify-between mb-1.5">
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500">Thu vỏ (theo loại)</label>
              <button
                @click="addShellReturn"
                class="text-[10px] font-semibold text-blue-600 hover:text-blue-800"
              >
                + Thêm loại vỏ
              </button>
            </div>
            <div v-if="completeModal.form.shellReturns.length === 0" class="text-[10px] text-slate-400 italic py-2">
              Không thu vỏ nào
            </div>
            <div
              v-for="(shell, idx) in completeModal.form.shellReturns"
              :key="idx"
              class="bg-slate-50 p-2 rounded-lg border border-slate-200 mb-2"
            >
              <div class="flex items-center gap-2">
                <select
                  v-model="shell.inventoryId"
                  @change="onShellTypeChange(shell)"
                  class="flex-1 px-2 py-1.5 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
                >
                  <option value="" disabled>Chọn loại vỏ</option>
                  <option
                    v-for="inv in availableShellTypes"
                    :key="inv.id"
                    :value="inv.id"
                  >
                    {{ inv.containerType }}
                  </option>
                  <option value="FOREIGN">
                    🔄 Vỏ lạ (không có trong hệ thống)
                  </option>
                </select>
                <button
                  @click="removeShellReturn(idx)"
                  class="p-1 text-slate-400 hover:text-rose-500 transition-colors"
                  title="Xóa"
                >
                  <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
                  </svg>
                </button>
              </div>
              <div class="flex items-center gap-2 mt-2">
                <input
                  v-model.number="shell.quantity"
                  type="number"
                  min="0"
                  class="w-16 px-2 py-1.5 border border-slate-300 rounded-lg text-xs text-center focus:outline-none focus:border-slate-800"
                  placeholder="Đạt"
                  title="Vỏ đạt chuẩn"
                />
                <input
                  v-model.number="shell.damagedQty"
                  type="number"
                  min="0"
                  class="w-16 px-2 py-1.5 border border-slate-300 rounded-lg text-xs text-center focus:outline-none focus:border-slate-800"
                  placeholder="Hỏng"
                  title="Vỏ hỏng"
                />
                <!-- Tiền bù cho vỏ lạ -->
                <div v-if="shell.isForeign" class="flex items-center gap-1">
                  <input
                    v-model.number="shell.extraAmount"
                    type="number"
                    min="0"
                    class="w-24 px-2 py-1.5 border border-amber-300 bg-amber-50 rounded-lg text-xs text-center focus:outline-none focus:border-amber-600"
                    placeholder="Tiền bù"
                    title="Tiền bù vỏ lạ (admin báo)"
                  />
                  <span class="text-[10px] text-amber-600">₫ bù</span>
                </div>
              </div>
              <div v-if="shell.isForeign" class="text-[10px] text-amber-600 mt-1 italic">
                ⚠️ Vỏ lạ cần gọi admin báo bù tiền trước khi thu
              </div>
            </div>
            <div class="flex gap-4 text-[10px] text-slate-500 mt-1">
              <span>Cột 1: Vỏ đạt / Cột 2: Vỏ hỏng</span>
              <span v-if="hasForeignShell" class="text-amber-600">Cột 3: Tiền bù vỏ lạ</span>
            </div>
          </div>

          <!-- Notes -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Ghi chú</label>
            <textarea
              v-model="completeModal.form.notes"
              rows="2"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800 resize-none"
              placeholder="Ghi chú giao hàng (tình trạng vỏ, khách vắng...)"
            ></textarea>
          </div>
        </div>

        <div class="flex items-center justify-end gap-2 p-4 border-t border-slate-200">
          <button
            @click="completeModal.isOpen = false"
            class="px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Hủy
          </button>
          <button
            @click="submitComplete"
            :disabled="completing"
            class="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            {{ completing ? 'Đang xử lý...' : 'Xác nhận hoàn thành' }}
          </button>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import EmployeeLayout from '../../components/layout/EmployeeLayout.vue'
import { customerOrderService, CUSTOMER_ORDER_STATUS_META, PAYMENT_STATUS_META } from '../../services/customerOrderService'
import inventoryService from '../../services/inventoryService'
import deliveryReportService from '../../services/deliveryReportService'

const loading = ref(false)
const completing = ref(false)
const processingId = ref(null)
const orders = ref([])
const activeTab = ref('ALL')
const inventoryList = ref([])

const toast = reactive({ message: '', type: 'success' })

const tabs = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'ASSIGNED', label: 'Chờ nhận' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'PARTIALLY_DELIVERED', label: 'Giao một phần' },
  { value: 'COMPLETED', label: 'Hoàn thành' },
  { value: 'FAILED', label: 'Thất bại' }
]

const paymentOptions = [
  { value: 'PAID', label: 'Đã thu tiền', activeClass: 'bg-emerald-600 border-emerald-600 text-white' },
  { value: 'DEBT', label: 'Ghi nợ', activeClass: 'bg-rose-600 border-rose-600 text-white' },
  { value: 'TRANSFER', label: 'Chuyển khoản', activeClass: 'bg-blue-600 border-blue-600 text-white' }
]

const deliveryResultOptions = [
  { value: 'DELIVERED', label: 'Giao đủ', activeClass: 'bg-emerald-600 border-emerald-600 text-white' },
  { value: 'PARTIALLY_DELIVERED', label: 'Giao một phần', activeClass: 'bg-amber-500 border-amber-500 text-white' },
  { value: 'FAILED', label: 'Thất bại', activeClass: 'bg-rose-600 border-rose-600 text-white' },
  { value: 'RETURNED', label: 'Hoàn hàng', activeClass: 'bg-slate-700 border-slate-700 text-white' }
]

const completeModal = reactive({
  isOpen: false,
  order: null,
  loadingRemaining: false,
  form: {
    paymentStatus: 'PAID',
    actualReceived: 0,
    receiptUrl: '',
    shellReturns: [],
    notes: '',
    deliveryResult: 'DELIVERED',
    failureReason: '',
    deliveredItems: [],
    redelivery: false
  }
})

const filteredOrders = computed(() => {
  if (activeTab.value === 'ALL') return orders.value
  return orders.value.filter(o => o.status === activeTab.value)
})

// Hiện tất cả loại gas cửa hàng kinh doanh (do NCC cung cấp)
const availableShellTypes = computed(() => {
  return inventoryList.value
})

// Kiểm tra có vỏ lạ không
const hasForeignShell = computed(() => {
  return completeModal.form.shellReturns.some(s => s.isForeign)
})

const isFailureResult = computed(() => {
  const result = completeModal.form.deliveryResult
  return result === 'FAILED' || result === 'RETURNED'
})

const tripDeliveredTotal = computed(() => {
  return completeModal.form.deliveredItems.reduce(
    (total, line) => total + (Number(line.deliveredQuantity) || 0) * (Number(line.unitPrice) || 0),
    0
  )
})

function countByStatus(status) {
  return orders.value.filter(o => o.status === status).length
}

function statusMeta(status) {
  return CUSTOMER_ORDER_STATUS_META[status] || {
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
  return d.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' })
}

function selectPaymentStatus(status) {
  completeModal.form.paymentStatus = status
  if (status === 'DEBT' || status === 'TRANSFER') {
    completeModal.form.actualReceived = 0
  } else if (status === 'PAID') {
    completeModal.form.actualReceived = tripDeliveredTotal.value || completeModal.order?.totalAmount || 0
  }
}

function selectDeliveryResult(result) {
  completeModal.form.deliveryResult = result
  if (result === 'FAILED' || result === 'RETURNED') {
    completeModal.form.actualReceived = 0
  } else if (completeModal.form.paymentStatus === 'PAID') {
    completeModal.form.actualReceived = tripDeliveredTotal.value
  }
}

async function loadOrders() {
  loading.value = true
  try {
    orders.value = await customerOrderService.getShipperOrders()
  } catch (err) {
    toast.message = 'Lỗi tải đơn hàng: ' + (err?.response?.data?.message || err.message)
    toast.type = 'error'
  } finally {
    loading.value = false
  }
}

async function acceptOrder(order) {
  processingId.value = order.id
  try {
    await customerOrderService.acceptOrder(order.id)
    toast.message = `Đã nhận đơn ${order.orderCode}`
    toast.type = 'success'
    await loadOrders()
  } catch (err) {
    toast.message = 'Lỗi: ' + (err?.response?.data?.message || err.message)
    toast.type = 'error'
  } finally {
    processingId.value = null
  }
}

async function openCompleteModal(order) {
  const redelivery = order.status === 'PARTIALLY_DELIVERED'
  const lines = (order.items || []).map(item => ({
    orderItemId: item.id,
    inventoryId: item.inventoryId,
    containerType: item.containerType || '—',
    orderedQuantity: Number(item.quantity) || 0,
    deliveredQuantity: Number(item.quantity) || 0,
    unitPrice: Number(item.unitPrice) || 0
  }))
  completeModal.order = order
  completeModal.loadingRemaining = false
  completeModal.form = {
    paymentStatus: 'PAID',
    actualReceived: order.totalAmount || 0,
    receiptUrl: '',
    shellReturns: [],
    notes: '',
    deliveryResult: 'DELIVERED',
    failureReason: '',
    deliveredItems: lines,
    redelivery
  }
  completeModal.isOpen = true

  if (redelivery) {
    completeModal.loadingRemaining = true
    try {
      const res = await deliveryReportService.getMyReports()
      const reports = (Array.isArray(res) ? res : (res?.data || [])).filter(r =>
        r.customerOrderId === order.id && r.deliveryResult !== 'FAILED' && r.deliveryResult !== 'RETURNED'
      )
      const deliveredByInventory = {}
      reports.forEach(r => {
        const key = r.inventoryId || '__none__'
        deliveredByInventory[key] = (deliveredByInventory[key] || 0) + (Number(r.quantity) || 0)
      })
      completeModal.form.deliveredItems = lines.map(line => {
        const delivered = deliveredByInventory[line.inventoryId] || 0
        return {
          ...line,
          deliveredQuantity: Math.max(0, line.orderedQuantity - delivered)
        }
      })
      if (completeModal.form.paymentStatus === 'PAID') {
        completeModal.form.actualReceived = tripDeliveredTotal.value
      }
    } catch (err) {
      console.warn('Không tải được phiếu giao trước đó:', err)
    } finally {
      completeModal.loadingRemaining = false
    }
  }
}

function addShellReturn() {
  completeModal.form.shellReturns.push({
    inventoryId: '',
    isForeign: false,
    extraAmount: 0,
    quantity: 0,
    damagedQty: 0
  })
}

function removeShellReturn(idx) {
  completeModal.form.shellReturns.splice(idx, 1)
}

function onShellTypeChange(shell) {
  if (shell.inventoryId === 'FOREIGN') {
    shell.isForeign = true
    shell.inventoryId = null
  } else {
    shell.isForeign = false
    shell.extraAmount = 0
  }
}

async function submitComplete() {
  if (!completeModal.order) return

  const form = completeModal.form
  if (isFailureResult.value) {
    if (!form.failureReason || !form.failureReason.trim()) {
      toast.message = 'Vui lòng nhập lý do giao thất bại / hoàn hàng'
      toast.type = 'error'
      return
    }
  } else {
    const deliveredLines = form.deliveredItems || []
    if (deliveredLines.length === 0) {
      toast.message = 'Đơn hàng không có dòng sản phẩm để giao'
      toast.type = 'error'
      return
    }
    const invalidLine = deliveredLines.find(line => {
      const qty = Number(line.deliveredQuantity)
      return Number.isNaN(qty) || qty < 0 || qty > Number(line.orderedQuantity)
    })
    if (invalidLine) {
      toast.message = `Số lượng thực giao của ${invalidLine.containerType} phải từ 0 đến ${invalidLine.orderedQuantity}`
      toast.type = 'error'
      return
    }
    const totalDeliveredQty = deliveredLines.reduce((sum, line) => sum + (Number(line.deliveredQuantity) || 0), 0)
    if (totalDeliveredQty <= 0) {
      toast.message = 'Tổng số lượng giao phải lớn hơn 0. Nếu không giao được, chọn kết quả Thất bại.'
      toast.type = 'error'
      return
    }
    if (form.paymentStatus === 'TRANSFER' && (!form.receiptUrl || !form.receiptUrl.trim())) {
      toast.message = 'Chuyển khoản bắt buộc phải có biên lai'
      toast.type = 'error'
      return
    }
  }

  // Validate shell returns
  const validShellReturns = isFailureResult.value
    ? []
    : form.shellReturns
      .filter(s => (s.inventoryId || s.isForeign) && (s.quantity > 0 || s.damagedQty > 0))
      .map(s => ({
        inventoryId: s.isForeign ? null : s.inventoryId,
        isForeign: s.isForeign || false,
        extraAmount: s.isForeign ? (s.extraAmount || 0) : 0,
        quantity: s.quantity || 0,
        damagedQty: s.damagedQty || 0
      }))

  const deliveredItems = isFailureResult.value
    ? []
    : (form.deliveredItems || []).map(line => ({
      orderItemId: line.orderItemId,
      deliveredQuantity: Number(line.deliveredQuantity) || 0
    }))

  completing.value = true
  try {
    await customerOrderService.completeOrder(completeModal.order.id, {
      paymentStatus: form.paymentStatus,
      actualReceived: (!isFailureResult.value && form.paymentStatus === 'PAID') ? (Number(form.actualReceived) || 0) : 0,
      receiptUrl: (!isFailureResult.value && form.paymentStatus === 'TRANSFER') ? form.receiptUrl.trim() : null,
      shellReturns: validShellReturns,
      deliveredItems,
      deliveryResult: form.deliveryResult,
      failureReason: isFailureResult.value ? form.failureReason.trim() : null,
      notes: form.notes || null
    })
    const resultLabel = deliveryResultOptions.find(o => o.value === form.deliveryResult)?.label || form.deliveryResult
    toast.message = `Đã cập nhật đơn ${completeModal.order.orderCode}: ${resultLabel}`
    toast.type = 'success'
    completeModal.isOpen = false
    await loadOrders()
  } catch (err) {
    toast.message = 'Lỗi: ' + (err?.response?.data?.message || err.message)
    toast.type = 'error'
  } finally {
    completing.value = false
  }
}

async function loadInventories() {
  try {
    const result = await inventoryService.getInventories()
    inventoryList.value = result?.data || result || []
  } catch (err) {
    console.error('Lỗi tải tồn kho:', err)
  }
}

onMounted(() => {
  loadOrders()
  loadInventories()
})
</script>
