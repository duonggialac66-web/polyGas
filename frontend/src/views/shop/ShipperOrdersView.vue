<template>
  <EmployeeLayout :wide="true" @refresh="loadOrders">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-blue-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Đơn Được Phân Công</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-blue-100 text-blue-700 border border-blue-200">
            Shipper
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Quản lý đơn hàng được phân công, nhận đơn và hoàn thành giao gas</p>
      </div>
      <button
        @click="loadOrders"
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
          class="inline-flex min-h-[44px] items-center justify-center px-3 py-1 rounded-md text-[11px] font-semibold border transition-colors"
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
              <span
                v-if="order.deliveryShiftCode"
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border bg-indigo-50 text-indigo-700 border-indigo-200 font-mono"
              >
                Ca {{ order.deliveryShiftCode }}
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

            <div v-if="order.status === 'FAILED'" class="mt-2 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              <span class="font-semibold">Giao thất bại.</span>
              <span v-if="order.failureReason"> Lý do: {{ order.failureReason }}</span>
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
            <!-- Đơn thuộc ca giao hàng: xử lý tại trang Công việc của tôi -->
            <template v-if="order.deliveryShiftId">
              <router-link
                v-if="order.status === 'ASSIGNED' || order.status === 'DELIVERING'"
                to="/shipper/work"
                class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold rounded-lg transition-colors text-center"
              >
                Mở ca giao hàng
              </router-link>
              <span
                v-if="order.status === 'COMPLETED'"
                class="px-3 py-1.5 bg-emerald-50 text-emerald-700 text-xs font-semibold rounded-lg border border-emerald-200 text-center"
              >
                Đã giao xong
              </span>
              <span
                v-if="order.status === 'FAILED'"
                class="px-3 py-1.5 bg-rose-50 text-rose-700 text-xs font-semibold rounded-lg border border-rose-200 text-center"
              >
                Giao thất bại
              </span>
            </template>

            <template v-else>
              <!-- ASSIGNED: Nhận đơn -->
              <button
                v-if="order.status === 'ASSIGNED'"
                @click="acceptOrder(order)"
                :disabled="processingId === order.id"
                class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
              >
                {{ processingId === order.id ? 'Đang xử lý...' : 'Nhận đơn' }}
              </button>

              <!-- DELIVERING: Hoàn thành / Thất bại -->
              <template v-if="order.status === 'DELIVERING'">
                <button
                  @click="openCompleteModal(order)"
                  class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors"
                >
                  Hoàn thành đơn
                </button>
                <button
                  @click="openFailModal(order)"
                  class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold rounded-lg transition-colors"
                >
                  Giao thất bại
                </button>
              </template>

              <!-- COMPLETED badge -->
              <span
                v-if="order.status === 'COMPLETED'"
                class="px-3 py-1.5 bg-emerald-50 text-emerald-700 text-xs font-semibold rounded-lg border border-emerald-200 text-center"
              >
                Đã giao xong
              </span>
              <!-- FAILED badge -->
              <span
                v-if="order.status === 'FAILED'"
                class="px-3 py-1.5 bg-rose-50 text-rose-700 text-xs font-semibold rounded-lg border border-rose-200 text-center"
              >
                Giao thất bại
              </span>
            </template>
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
          <button @click="completeModal.isOpen = false" class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg p-2 text-slate-400 hover:text-slate-600">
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
          </div>

          <!-- Payment Status -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Trạng thái thanh toán</label>
            <div class="grid grid-cols-3 gap-2">
              <button
                v-for="ps in paymentOptions"
                :key="ps.value"
                @click="selectPaymentStatus(ps.value)"
                class="flex min-h-[44px] items-center justify-center rounded-lg border px-2 py-2 text-center text-xs font-semibold transition-colors"
                :class="completeModal.form.paymentStatus === ps.value
                  ? ps.activeClass
                  : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'"
              >
                {{ ps.label }}
              </button>
            </div>
          </div>

          <!-- Actual Received (only for PAID) -->
          <div v-if="completeModal.form.paymentStatus === 'PAID'">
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
          <div v-if="completeModal.form.paymentStatus === 'DEBT'" class="bg-rose-50 border border-rose-200 rounded-lg p-3">
            <p class="text-xs text-rose-700 font-semibold">Ghi nợ: Khách chưa thanh toán. Thực nhận = 0.</p>
            <p class="text-[10px] text-rose-600 mt-1">Khoản nợ sẽ được ghi vào sổ công nợ để thu hồi sau.</p>
          </div>
          <div v-if="completeModal.form.paymentStatus === 'TRANSFER'" class="bg-blue-50 border border-blue-200 rounded-lg p-3">
            <p class="text-xs text-blue-700 font-semibold">Chuyển khoản: Yêu cầu upload biên lai để admin đối soát.</p>
            <p class="text-[10px] text-blue-600 mt-1">Thực nhận = 0 cho đến khi admin xác nhận chuyển khoản.</p>
          </div>

          <!-- Receipt URL (for TRANSFER) -->
          <div v-if="completeModal.form.paymentStatus === 'TRANSFER'">
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Biên lai chuyển khoản *</label>
            <input
              v-model="completeModal.form.receiptUrl"
              type="text"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800"
              placeholder="Dán link ảnh biên lai hoặc URL..."
            />
          </div>

          <!-- Shell Collection - Theo từng loại vỏ -->
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500">Thu vỏ (theo loại)</label>
              <button
                @click="addShellReturn"
                class="inline-flex min-h-[44px] items-center px-1 text-[10px] font-semibold text-blue-600 hover:text-blue-800"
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
                  class="min-h-[44px] flex-1 px-2 py-1.5 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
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
                  class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg p-2 text-slate-400 hover:text-rose-500 transition-colors"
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
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Hủy
          </button>
          <button
            @click="submitComplete"
            :disabled="completing"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            {{ completing ? 'Đang xử lý...' : 'Xác nhận hoàn thành' }}
          </button>
        </div>
      </div>
    </div>

    <!-- Fail Order Modal -->
    <div
      v-if="failModal.isOpen && failModal.order"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      @click.self="failModal.isOpen = false"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-md">
        <div class="flex items-center justify-between p-4 border-b border-slate-200">
          <h3 class="text-sm font-bold text-slate-900">Báo Giao Hàng Thất Bại</h3>
          <button @click="failModal.isOpen = false" class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg p-2 text-slate-400 hover:text-slate-600">
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>
        <div class="p-4 space-y-3">
          <div class="bg-slate-50 rounded-lg p-3 border border-slate-200 text-xs">
            <div class="font-mono font-bold text-slate-900">{{ failModal.order.orderCode }}</div>
            <div class="text-slate-600 mt-0.5">{{ failModal.order.customerName }} - {{ failModal.order.deliveryAddress }}</div>
          </div>
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">
              Lý do giao thất bại <span class="text-rose-600">*</span>
            </label>
            <textarea
              v-model="failModal.reason"
              rows="3"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800 resize-none"
              placeholder="Ví dụ: Khách không nghe máy, khách vắng nhà, khách hủy đơn..."
            ></textarea>
            <p v-if="failModal.error" class="text-xs text-rose-600 mt-1">{{ failModal.error }}</p>
          </div>
        </div>
        <div class="flex items-center justify-end gap-2 p-4 border-t border-slate-200">
          <button
            @click="failModal.isOpen = false"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Hủy
          </button>
          <button
            @click="submitFail"
            :disabled="failing"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-rose-600 hover:bg-rose-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            {{ failing ? 'Đang xử lý...' : 'Xác nhận giao thất bại' }}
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

const loading = ref(false)
const completing = ref(false)
const failing = ref(false)
const processingId = ref(null)
const orders = ref([])
const activeTab = ref('ALL')
const inventoryList = ref([])

const toast = reactive({ message: '', type: 'success' })

const tabs = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'ASSIGNED', label: 'Chờ nhận' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'COMPLETED', label: 'Hoàn thành' },
  { value: 'FAILED', label: 'Giao thất bại' }
]

const paymentOptions = [
  { value: 'PAID', label: 'Đã thu tiền', activeClass: 'bg-emerald-600 border-emerald-600 text-white' },
  { value: 'DEBT', label: 'Ghi nợ', activeClass: 'bg-rose-600 border-rose-600 text-white' },
  { value: 'TRANSFER', label: 'Chuyển khoản', activeClass: 'bg-blue-600 border-blue-600 text-white' }
]

const completeModal = reactive({
  isOpen: false,
  order: null,
  form: {
    paymentStatus: 'PAID',
    actualReceived: 0,
    receiptUrl: '',
    shellReturns: [],
    notes: ''
  }
})

const failModal = reactive({
  isOpen: false,
  order: null,
  reason: '',
  error: ''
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
    completeModal.form.actualReceived = completeModal.order?.totalAmount || 0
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

function openCompleteModal(order) {
  completeModal.order = order
  completeModal.form = {
    paymentStatus: 'PAID',
    actualReceived: order.totalAmount || 0,
    receiptUrl: '',
    shellReturns: [],
    notes: ''
  }
  completeModal.isOpen = true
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
  if (form.paymentStatus === 'TRANSFER' && (!form.receiptUrl || !form.receiptUrl.trim())) {
    toast.message = 'Chuyển khoản bắt buộc phải có biên lai'
    toast.type = 'error'
    return
  }

  // Validate shell returns
  const validShellReturns = form.shellReturns
    .filter(s => (s.inventoryId || s.isForeign) && (s.quantity > 0 || s.damagedQty > 0))
    .map(s => ({
      inventoryId: s.isForeign ? null : s.inventoryId,
      isForeign: s.isForeign || false,
      extraAmount: s.isForeign ? (s.extraAmount || 0) : 0,
      quantity: s.quantity || 0,
      damagedQty: s.damagedQty || 0
    }))

  completing.value = true
  try {
    await customerOrderService.completeOrder(completeModal.order.id, {
      paymentStatus: form.paymentStatus,
      actualReceived: form.paymentStatus === 'PAID' ? form.actualReceived : 0,
      receiptUrl: form.receiptUrl || null,
      shellReturns: validShellReturns,
      notes: form.notes || null
    })
    toast.message = `Đã hoàn thành đơn ${completeModal.order.orderCode}`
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

function openFailModal(order) {
  failModal.order = order
  failModal.reason = ''
  failModal.error = ''
  failModal.isOpen = true
}

async function submitFail() {
  if (!failModal.order || failing.value) return
  const reason = (failModal.reason || '').trim()
  if (!reason) {
    failModal.error = 'Vui lòng nhập lý do giao hàng thất bại'
    return
  }
  failing.value = true
  failModal.error = ''
  try {
    await customerOrderService.failOrder(failModal.order.id, reason)
    toast.message = `Đã ghi nhận giao thất bại đơn ${failModal.order.orderCode}`
    toast.type = 'success'
    failModal.isOpen = false
    await loadOrders()
  } catch (err) {
    failModal.error = err?.response?.data?.message || err.message || 'Không cập nhật được kết quả giao hàng'
  } finally {
    failing.value = false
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
