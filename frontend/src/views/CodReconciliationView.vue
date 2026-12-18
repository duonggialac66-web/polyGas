<template>
  <EmployeeLayout :wide="true" @refresh="refreshAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-amber-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">COD &amp; Đối Soát Tiền Mặt</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-amber-100 text-amber-700 border border-amber-200">Tài chính</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Ghi nhận shipper thu tiền COD, nộp quỹ và mở / xác nhận phiếu đối soát ca giao hàng.</p>
      </div>
      <div class="flex items-center gap-2 self-start sm:self-auto">
        <button v-if="canRecordPayment" @click="openRecordPayment" class="px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg">+ Ghi nhận thu tiền</button>
        <button v-if="canReconcile" @click="openCreateSettlement" class="px-3.5 py-1.5 bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold rounded-lg">+ Mở phiếu đối soát</button>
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
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Phiếu Đối Soát</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ settlements.length }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Theo bộ lọc hiện tại</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Đang Mở</div>
        <div class="text-2xl font-bold font-mono text-amber-700">{{ countSettlement('OPEN') }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Chờ đối soát thực nộp</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-sky-700 uppercase mb-1">Chờ Xác Nhận</div>
        <div class="text-2xl font-bold font-mono text-sky-700">{{ countSettlement('PENDING_CONFIRM') }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Kế toán / quản lý duyệt</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-rose-700 uppercase mb-1">Chênh Lệch (chưa chốt)</div>
        <div class="text-xl font-bold font-mono text-rose-700">{{ formatCurrency(openDifference) }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Các phiếu OPEN / PENDING_CONFIRM</div>
      </div>
    </div>

    <!-- Tabs -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-wrap items-center gap-2">
      <button
        v-for="tab in mainTabs"
        :key="tab.value"
        @click="activeTab = tab.value"
        class="px-3 py-1.5 rounded-lg text-[11px] font-semibold border transition-colors"
        :class="activeTab === tab.value ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
      >{{ tab.label }}</button>
    </div>

    <!-- ===== SETTLEMENTS TAB ===== -->
    <div v-if="activeTab === 'settlements'">
      <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-wrap items-end gap-2">
        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Trạng thái</span>
          <select v-model="settlementFilters.status" @change="fetchSettlements" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg">
            <option value="">Tất cả</option>
            <option v-for="(meta, key) in SETTLEMENT_STATUS_META" :key="key" :value="key">{{ meta.label }}</option>
          </select>
        </label>
        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Từ ngày</span>
          <input v-model="settlementFilters.from" @change="fetchSettlements" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg" />
        </label>
        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Đến ngày</span>
          <input v-model="settlementFilters.to" @change="fetchSettlements" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg" />
        </label>
        <button @click="resetSettlementFilters" class="px-3 py-1.5 text-[11px] font-semibold text-slate-600 border border-slate-200 rounded-lg hover:bg-slate-50">Xoá lọc</button>
      </div>

      <div v-if="loadingSettlements" class="text-center py-14 bg-white rounded-xl border border-slate-200">
        <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin mx-auto mb-2"></div>
        <p class="text-xs text-slate-500">Đang tải phiếu đối soát...</p>
      </div>
      <div v-else-if="settlements.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
        <p class="text-sm font-semibold text-slate-700">Chưa có phiếu đối soát nào</p>
        <p class="text-xs text-slate-500 mt-1">Mở phiếu đối soát ca cho shipper để bắt đầu đối chiếu tiền COD.</p>
      </div>
      <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
                <th class="py-2.5 px-4">Ngày Ca</th>
                <th class="py-2.5 px-4">Shipper</th>
                <th class="py-2.5 px-4 text-right">Phải Thu</th>
                <th class="py-2.5 px-4 text-right">Thực Nộp</th>
                <th class="py-2.5 px-4 text-center">Chênh Lệch</th>
                <th class="py-2.5 px-4 text-center">Số GD</th>
                <th class="py-2.5 px-4 text-center">Trạng Thái</th>
                <th class="py-2.5 px-4 text-right">Thao Tác</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="s in settlements" :key="s.id" class="hover:bg-slate-50/70">
                <td class="py-3 px-4 font-mono text-slate-700">{{ formatDate(s.settlementDate) }}</td>
                <td class="py-3 px-4 font-semibold text-slate-800">{{ s.shipperName || '—' }}</td>
                <td class="py-3 px-4 text-right font-mono font-semibold text-slate-900">{{ formatCurrency(s.expectedAmount) }}</td>
                <td class="py-3 px-4 text-right font-mono text-slate-700">{{ s.submittedAmount != null ? formatCurrency(s.submittedAmount) : '—' }}</td>
                <td class="py-3 px-4 text-center">
                  <span v-if="s.submittedAmount != null" class="font-mono font-bold" :class="(Number(s.difference) || 0) === 0 ? 'text-emerald-700' : 'text-rose-600'">{{ s.differenceLabel || formatCurrency(s.difference) }}</span>
                  <span v-else class="text-slate-400">—</span>
                </td>
                <td class="py-3 px-4 text-center font-mono text-slate-600">{{ s.paymentCount ?? 0 }}</td>
                <td class="py-3 px-4 text-center">
                  <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="settlementStatusMeta(s.status).classes">{{ s.statusLabel || settlementStatusMeta(s.status).label }}</span>
                </td>
                <td class="py-3 px-4 text-right">
                  <div class="flex flex-wrap items-center justify-end gap-1">
                    <button v-if="s.status === 'OPEN' && canReconcile" @click="openSettlementAction(s, 'reconcile')" class="px-2 py-1 text-[11px] font-semibold text-sky-700 hover:bg-sky-50 border border-sky-200 rounded">Đối soát</button>
                    <button v-if="s.status === 'PENDING_CONFIRM' && canConfirmSettlement" @click="openSettlementAction(s, 'confirm')" class="px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded">Xác nhận</button>
                    <button v-if="s.status === 'PENDING_CONFIRM' && canConfirmSettlement" @click="openSettlementAction(s, 'reject')" class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded">Từ chối</button>
                    <button @click="openSettlementDetail(s)" class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-300 rounded">Chi tiết</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- ===== COLLECTIONS TAB ===== -->
    <div v-else-if="activeTab === 'collections'">
      <div class="bg-white p-3 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col sm:flex-row sm:items-end gap-2">
        <label class="flex flex-col gap-1 flex-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Shipper</span>
          <select v-model="collectionShipperId" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg">
            <option value="">— Chọn shipper để xem khoản chưa đối soát —</option>
            <option v-for="s in shippers" :key="s.id" :value="s.id">{{ s.name }} ({{ s.username }})</option>
          </select>
        </label>
        <button @click="fetchUnreconciled" :disabled="!collectionShipperId || loadingPayments" class="px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white text-xs font-semibold rounded-lg">{{ loadingPayments ? 'Đang tải...' : 'Tải khoản chưa đối soát' }}</button>
      </div>

      <div v-if="loadingPayments" class="text-center py-14 bg-white rounded-xl border border-slate-200">
        <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin mx-auto mb-2"></div>
        <p class="text-xs text-slate-500">Đang tải giao dịch...</p>
      </div>
      <div v-else-if="payments.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
        <p class="text-sm font-semibold text-slate-700">Không có khoản thu nào chưa đối soát</p>
        <p class="text-xs text-slate-500 mt-1">Chọn shipper ở trên để tra cứu các giao dịch COD đang chờ nộp quỹ / đối soát.</p>
      </div>
      <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
                <th class="py-2.5 px-4">Đơn Hàng</th>
                <th class="py-2.5 px-4">Khách</th>
                <th class="py-2.5 px-4 text-right">Số Tiền</th>
                <th class="py-2.5 px-4 text-center">Phương Thức</th>
                <th class="py-2.5 px-4 text-center">Trạng Thái</th>
                <th class="py-2.5 px-4">Thời Gian Thu</th>
                <th class="py-2.5 px-4 text-right">Thao Tác</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="p in payments" :key="p.id" class="hover:bg-slate-50/70">
                <td class="py-3 px-4">
                  <div class="font-mono font-bold text-slate-900">{{ p.orderCode || '—' }}</div>
                  <div v-if="p.referenceNumber" class="text-[10px] text-slate-500">Ref: {{ p.referenceNumber }}</div>
                </td>
                <td class="py-3 px-4 text-slate-700">{{ p.customerName || '—' }}</td>
                <td class="py-3 px-4 text-right font-mono font-bold text-slate-900">{{ formatCurrency(p.amount) }}</td>
                <td class="py-3 px-4 text-center">
                  <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="paymentMethodMeta(p.method).classes">{{ p.methodLabel || paymentMethodMeta(p.method).label }}</span>
                </td>
                <td class="py-3 px-4 text-center">
                  <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="paymentCollectionMeta(p.collectionStatus).classes">{{ p.collectionStatusLabel || paymentCollectionMeta(p.collectionStatus).label }}</span>
                </td>
                <td class="py-3 px-4 font-mono text-[11px] text-slate-600">{{ formatDateTime(p.collectedAt || p.createdAt) }}</td>
                <td class="py-3 px-4 text-right">
                  <button
                    v-if="canRecordPayment && p.collectionStatus === 'COLLECTED_BY_SHIPPER'"
                    @click="submitPayment(p)"
                    class="px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded"
                  >Nộp Quỹ</button>
                  <span v-else class="text-[11px] text-slate-400">—</span>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </div>

    <!-- ===== SHIFT CLOSING TAB ===== -->
    <div v-else-if="activeTab === 'shift-closing'">
      <div class="bg-white p-4 rounded-xl border border-slate-200 mb-4 shadow-2xs">
        <h3 class="text-sm font-bold text-slate-900 mb-3">Chốt Ca Nhân Viên</h3>
        <div class="flex flex-col sm:flex-row gap-3 mb-4">
          <label class="flex flex-col gap-1 flex-1">
            <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Nhân viên <span class="text-rose-500">*</span></span>
            <select v-model="shiftClosing.selectedEmployeeId" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg">
              <option value="">— Chọn nhân viên —</option>
              <option v-for="emp in shippers" :key="emp.id" :value="emp.id">{{ emp.name }} ({{ emp.username }})</option>
            </select>
          </label>
          <label class="flex flex-col gap-1">
            <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Ngày đối soát</span>
            <input v-model="shiftClosing.settlementDate" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg font-mono" />
          </label>
          <button 
            @click="loadShiftData" 
            :disabled="!shiftClosing.selectedEmployeeId || shiftClosing.loadingData"
            class="self-end px-3.5 py-1.5 bg-sky-600 hover:bg-sky-700 disabled:opacity-50 disabled:cursor-not-allowed text-white text-xs font-semibold rounded-lg"
          >
            {{ shiftClosing.loadingData ? 'Đang tải...' : 'Tải dữ liệu ca' }}
          </button>
        </div>

        <div v-if="shiftClosing.shiftData" class="border-t border-slate-200 pt-4">
          <div class="grid grid-cols-2 md:grid-cols-4 gap-3 mb-4">
            <div class="bg-slate-50 border border-slate-200 p-3 rounded-lg">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Số đơn giao</div>
              <div class="text-xl font-bold font-mono text-slate-900">{{ shiftClosing.shiftData.deliveryCount }}</div>
            </div>
            <div class="bg-emerald-50 border border-emerald-200 p-3 rounded-lg">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700 mb-1">Tổng thu</div>
              <div class="text-lg font-bold font-mono text-emerald-700">{{ formatCurrency(shiftClosing.shiftData.totalCollected) }}</div>
            </div>
            <div class="bg-rose-50 border border-rose-200 p-3 rounded-lg">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-rose-700 mb-1">Tổng chi</div>
              <div class="text-lg font-bold font-mono text-rose-700">{{ formatCurrency(shiftClosing.shiftData.totalExpenses) }}</div>
            </div>
            <div class="bg-amber-50 border border-amber-200 p-3 rounded-lg">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-amber-700 mb-1">Phải nộp</div>
              <div class="text-lg font-bold font-mono text-amber-700">{{ formatCurrency(shiftClosing.shiftData.expectedAmount) }}</div>
            </div>
          </div>

          <div class="space-y-3">
            <label class="flex flex-col gap-1">
              <span class="text-xs font-semibold text-slate-700">Số tiền thực nộp <span class="text-rose-500">*</span></span>
              <input 
                v-model.number="shiftClosing.actualSubmittedAmount" 
                type="number" 
                min="0" 
                step="1000"
                required 
                class="px-3 py-2 text-sm border border-slate-300 rounded-lg font-mono" 
                placeholder="Nhập số tiền nhân viên thực nộp"
              />
            </label>
            <label class="flex flex-col gap-1">
              <span class="text-xs font-semibold text-slate-700">Ghi chú</span>
              <textarea 
                v-model="shiftClosing.note" 
                rows="2" 
                class="px-3 py-2 text-sm border border-slate-300 rounded-lg" 
                placeholder="Ghi chú về ca làm việc..."
              ></textarea>
            </label>
            
            <div v-if="shiftClosing.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {{ shiftClosing.error }}
            </div>

            <div class="flex justify-end gap-2 pt-2">
              <button 
                @click="resetShiftClosing" 
                type="button"
                class="px-4 py-2 text-sm font-semibold text-slate-600 hover:bg-slate-100 border border-slate-300 rounded-lg"
              >
                Đặt lại
              </button>
              <button 
                @click="submitCloseShift"
                :disabled="shiftClosing.submitting || !shiftClosing.actualSubmittedAmount || !canCloseShift"
                class="px-4 py-2 text-sm font-semibold bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 disabled:cursor-not-allowed text-white rounded-lg"
              >
                {{ shiftClosing.submitting ? 'Đang chốt ca...' : 'Chốt ca' }}
              </button>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== Record Payment Modal ===== -->
    <div v-if="recordModal.isOpen && canRecordPayment" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="recordModal.isOpen = false">
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Ghi Nhận Thu Tiền COD</h3>
          <button @click="recordModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitRecordPayment" class="p-5 space-y-3.5 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Đơn hàng <span class="text-rose-500">*</span></label>
            <select v-model="recordModal.form.orderId" @change="onRecordOrderChange" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
              <option value="">— Chọn đơn hàng —</option>
              <option v-for="o in selectableOrders" :key="o.id" :value="o.id">
                {{ o.orderCode }} · {{ o.customerName || 'Khách' }} · {{ orderStatusMeta(o.status).label }} · {{ formatCurrency(o.totalAmount) }}
              </option>
            </select>
            <p v-if="!selectableOrders.length" class="text-[11px] text-amber-700 bg-amber-50 border border-amber-200 rounded p-2 mt-1">Chưa tải được danh sách đơn hàng.</p>
          </div>
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số tiền thu <span class="text-rose-500">*</span></label>
              <input v-model.number="recordModal.form.amount" type="number" min="1" required class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Phương thức</label>
              <select v-model="recordModal.form.method" class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option v-for="(meta, key) in PAYMENT_METHOD_META" :key="key" :value="key">{{ meta.label }}</option>
              </select>
            </div>
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Số tham chiếu (mã giao dịch / mã thẻ)</label>
            <input v-model="recordModal.form.referenceNumber" type="text" class="w-full px-3 py-2 border border-slate-300 rounded-lg" />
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

    <!-- ===== Create Settlement Modal ===== -->
    <div v-if="createSettlementModal.isOpen && canReconcile" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="createSettlementModal.isOpen = false">
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Mở Phiếu Đối Soát Ca</h3>
          <button @click="createSettlementModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitCreateSettlement" class="p-5 space-y-3.5 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Shipper <span class="text-rose-500">*</span></label>
            <select v-model="createSettlementModal.form.shipperId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
              <option value="">— Chọn shipper —</option>
              <option v-for="s in shippers" :key="s.id" :value="s.id">{{ s.name }} ({{ s.username }})</option>
            </select>
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ngày đối soát</label>
            <input v-model="createSettlementModal.form.settlementDate" type="date" class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ghi chú</label>
            <input v-model="createSettlementModal.form.note" type="text" class="w-full px-3 py-2 border border-slate-300 rounded-lg" />
          </div>
          <div v-if="createSettlementModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ createSettlementModal.error }}</div>
          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="createSettlementModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Hủy</button>
            <button type="submit" :disabled="createSettlementModal.submitting" class="px-4 py-1.5 bg-amber-600 hover:bg-amber-700 disabled:opacity-50 text-white rounded-lg font-semibold">{{ createSettlementModal.submitting ? 'Đang mở...' : 'Mở Phiếu' }}</button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Settlement Action Modal ===== -->
    <div v-if="actionModal.isOpen && actionModal.settlement && ((actionModal.mode === 'reconcile' && canReconcile) || (actionModal.mode !== 'reconcile' && canConfirmSettlement))" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="actionModal.isOpen = false">
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ actionModal.mode === 'reconcile' ? 'Đối Soát Thực Nộp' : actionModal.mode === 'confirm' ? 'Xác Nhận Phiếu' : 'Từ Chối Phiếu' }}
          </h3>
          <button @click="actionModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitSettlementAction" class="p-5 space-y-3.5 text-xs">
          <div class="rounded-lg border border-slate-200 bg-slate-50 p-3 space-y-1">
            <div class="font-semibold text-slate-800">{{ actionModal.settlement.shipperName }} · {{ formatDate(actionModal.settlement.settlementDate) }}</div>
            <div class="text-slate-600">Phải thu: <strong class="font-mono">{{ formatCurrency(actionModal.settlement.expectedAmount) }}</strong></div>
          </div>
          <template v-if="actionModal.mode === 'reconcile'">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số tiền thực nộp <span class="text-rose-500">*</span></label>
              <input v-model.number="actionModal.actualAmount" type="number" min="0" required class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Lý do chênh lệch (bắt buộc nếu lệch)</label>
              <textarea v-model="actionModal.reason" rows="2" class="w-full px-3 py-2 border border-slate-300 rounded-lg"></textarea>
            </div>
          </template>
          <template v-else-if="actionModal.mode === 'confirm'">
            <p class="text-slate-600">Xác nhận số tiền shipper đã nộp quỹ là <strong class="font-mono text-slate-900">{{ formatCurrency(actionModal.settlement.submittedAmount ?? actionModal.settlement.actualAmount) }}</strong> và chốt phiếu đối soát?</p>
            <div v-if="confirmShortfall > 0" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">
              <p class="font-semibold">Thiếu {{ formatCurrency(confirmShortfall) }} so với số phải thu ({{ formatCurrency(actionModal.settlement.expectedAmount) }}).</p>
              <p class="mt-1 text-[11px]">Khoản thiếu sẽ được <strong>khấu trừ vào lương</strong> tháng tương ứng của shipper khi xác nhận.</p>
            </div>
            <div v-else class="rounded-lg border border-emerald-200 bg-emerald-50 px-3 py-2 text-emerald-700 text-[11px]">
              Số tiền nộp đủ / thừa so với số phải thu. Không phát sinh khấu trừ lương.
            </div>
          </template>
          <template v-else>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Lý do từ chối</label>
              <textarea v-model="actionModal.reason" rows="2" placeholder="Nhập lý do từ chối..." class="w-full px-3 py-2 border border-slate-300 rounded-lg"></textarea>
            </div>
          </template>
          <div v-if="actionModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ actionModal.error }}</div>
          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="actionModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Đóng</button>
            <button type="submit" :disabled="actionModal.submitting" class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold">{{ actionModal.submitting ? 'Đang xử lý...' : 'Xác Nhận' }}</button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Settlement Detail Modal ===== -->
    <div v-if="detailModal.isOpen && detailModal.settlement" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="detailModal.isOpen = false">
      <div class="bg-white w-full max-w-xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div class="flex items-center gap-2">
            <h3 class="text-sm font-bold text-slate-900">Chi Tiết Phiếu Đối Soát</h3>
            <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="settlementStatusMeta(detailModal.settlement.status).classes">{{ detailModal.settlement.statusLabel || settlementStatusMeta(detailModal.settlement.status).label }}</span>
          </div>
          <button @click="detailModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <div v-if="detailModal.loading" class="py-12 text-center"><div class="w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin mx-auto"></div></div>
        <div v-else class="p-5 grid grid-cols-2 gap-3 text-xs">
          <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Shipper</div><div class="font-semibold text-slate-900">{{ detailModal.settlement.shipperName || '—' }}</div></div>
          <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Ngày đối soát</div><div class="font-mono text-slate-900">{{ formatDate(detailModal.settlement.settlementDate) }}</div></div>
          <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Phải thu</div><div class="font-mono font-bold text-slate-900">{{ formatCurrency(detailModal.settlement.expectedAmount) }}</div></div>
          <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Đã thu</div><div class="font-mono text-slate-700">{{ formatCurrency(detailModal.settlement.collectedAmount) }}</div></div>
          <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Thực nộp</div><div class="font-mono text-slate-700">{{ detailModal.settlement.submittedAmount != null ? formatCurrency(detailModal.settlement.submittedAmount) : '—' }}</div></div>
          <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Chênh lệch</div><div class="font-mono font-bold" :class="(Number(detailModal.settlement.difference) || 0) === 0 ? 'text-emerald-700' : 'text-rose-600'">{{ detailModal.settlement.submittedAmount != null ? (detailModal.settlement.differenceLabel || formatCurrency(detailModal.settlement.difference)) : '—' }}</div></div>
          <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Số giao dịch</div><div class="font-mono text-slate-900">{{ detailModal.settlement.paymentCount ?? 0 }}</div></div>
          <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Người xác nhận</div><div class="text-slate-900">{{ detailModal.settlement.confirmedByName || '—' }}</div></div>
          <div v-if="detailModal.settlement.note" class="col-span-2 rounded-lg border border-slate-200 bg-slate-50 p-3 text-slate-600 italic">"{{ detailModal.settlement.note }}"</div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import paymentService, { PAYMENT_METHOD_META, paymentCollectionMeta } from '../services/paymentService.js'
import cashSettlementService, { SETTLEMENT_STATUS_META, settlementStatusMeta } from '../services/cashSettlementService.js'
import customerOrderService, { orderStatusMeta } from '../services/customerOrderService.js'
import { usePermissions } from '../composables/usePermissions.js'
import { formatCurrency, formatDateTime } from '../utils/shop.js'

const { hasPermission, hasAnyPermission } = usePermissions()
const canRecordPayment = computed(() => hasPermission('PAYMENT_RECORD'))
const canReconcile = computed(() => hasPermission('COD_RECONCILE'))
const canConfirmSettlement = computed(() => hasPermission('COD_SETTLEMENT_CONFIRM'))
const canCloseShift = computed(() => hasAnyPermission(['COD_RECONCILE', 'COD_SHIFT_CLOSE']))
const canViewOrders = computed(() => hasAnyPermission(['SALES_ORDER_VIEW', 'DRIVER_OWN_DELIVERIES_VIEW', 'COD_VIEW']))

const activeTab = ref('settlements')
const mainTabs = computed(() => {
  const tabs = [
    { value: 'settlements', label: 'Phiếu đối soát' },
    { value: 'collections', label: 'Khoản thu / Nộp quỹ' }
  ]
  if (canCloseShift.value) tabs.push({ value: 'shift-closing', label: 'Chốt ca nhân viên' })
  return tabs
})

const loadingSettlements = ref(false)
const loadingPayments = ref(false)
const settlements = ref([])
const payments = ref([])
const shippers = ref([])
const orders = ref([])
const collectionShipperId = ref('')
const toast = reactive({ message: '', type: 'success' })

const settlementFilters = reactive({ status: '', from: '', to: '' })

const recordModal = reactive({
  isOpen: false, submitting: false, error: '',
  form: { orderId: '', amount: 0, method: 'CASH', referenceNumber: '', note: '' }
})
const createSettlementModal = reactive({
  isOpen: false, submitting: false, error: '',
  form: { shipperId: '', settlementDate: new Date().toISOString().slice(0, 10), note: '' }
})
const actionModal = reactive({
  isOpen: false, mode: 'reconcile', settlement: null, actualAmount: 0, reason: '', submitting: false, error: ''
})
const detailModal = reactive({ isOpen: false, loading: false, settlement: null })

// Shift Closing state
const shiftClosing = reactive({
  selectedEmployeeId: '',
  settlementDate: new Date().toISOString().slice(0, 10),
  shiftData: null,
  actualSubmittedAmount: null,
  note: '',
  loadingData: false,
  submitting: false,
  error: ''
})

const selectableOrders = computed(() =>
  orders.value.filter(o => o.status !== 'CANCELLED' && o.status !== 'REJECTED')
)

const openDifference = computed(() =>
  settlements.value
    .filter(s => ['OPEN', 'PENDING_CONFIRM'].includes(s.status) && s.submittedAmount != null)
    .reduce((sum, s) => sum + Math.abs(Number(s.difference) || 0), 0)
)

// Khoản thiếu của phiếu đang xác nhận (nếu < 0 nghĩa là thiếu tiền → khấu trừ lương)
const confirmShortfall = computed(() => {
  const s = actionModal.settlement
  if (!s) return 0
  const submitted = s.submittedAmount ?? s.actualAmount
  if (submitted == null) return 0
  const diff = (Number(submitted) || 0) - (Number(s.expectedAmount) || 0)
  return diff < 0 ? Math.abs(diff) : 0
})

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
}

function formatDate(value) {
  if (!value) return '—'
  const [y, m, d] = String(value).slice(0, 10).split('-')
  return y ? `${d}/${m}/${y}` : value
}

function countSettlement(status) {
  return settlements.value.filter(s => s.status === status).length
}

function paymentMethodMeta(method) {
  return PAYMENT_METHOD_META[method] || { label: method || '—', classes: 'bg-slate-100 text-slate-600 border-slate-200' }
}

async function fetchSettlements() {
  loadingSettlements.value = true
  try {
    settlements.value = await cashSettlementService.search({
      status: settlementFilters.status,
      from: settlementFilters.from,
      to: settlementFilters.to
    })
  } catch (err) {
    showToast(err.message || 'Không tải được phiếu đối soát', 'error')
    settlements.value = []
  } finally {
    loadingSettlements.value = false
  }
}

function resetSettlementFilters() {
  settlementFilters.status = ''
  settlementFilters.from = ''
  settlementFilters.to = ''
  fetchSettlements()
}

async function fetchShippers() {
  try {
    // Endpoint assignable-shippers cho phép cả SALES_ORDER_VIEW và COD_VIEW
    shippers.value = await customerOrderService.getAssignableShippers()
  } catch (err) {
    shippers.value = []
  }
}

async function fetchOrders() {
  if (!canViewOrders.value) {
    orders.value = []
    return
  }
  try {
    orders.value = await customerOrderService.getOrders()
  } catch (err) {
    orders.value = []
  }
}

async function fetchUnreconciled() {
  if (!collectionShipperId.value) return
  loadingPayments.value = true
  try {
    payments.value = await paymentService.getUnreconciled(collectionShipperId.value)
  } catch (err) {
    showToast(err.message || 'Không tải được khoản chưa đối soát', 'error')
    payments.value = []
  } finally {
    loadingPayments.value = false
  }
}

function openRecordPayment() {
  if (!canRecordPayment.value) return
  recordModal.error = ''
  recordModal.form = { orderId: '', amount: 0, method: 'CASH', referenceNumber: '', note: '' }
  recordModal.isOpen = true
  if (!orders.value.length) fetchOrders()
}

function onRecordOrderChange() {
  const order = orders.value.find(o => o.id === recordModal.form.orderId)
  if (order) recordModal.form.amount = Number(order.totalAmount) || 0
}

function makeIdempotencyKey(prefix) {
  return `${prefix}-${Date.now()}-${Math.random().toString(36).slice(2, 10)}`
}

async function submitRecordPayment() {
  if (!canRecordPayment.value) return
  recordModal.error = ''
  recordModal.submitting = true
  try {
    const f = recordModal.form
    await paymentService.record({
      orderId: f.orderId,
      amount: Number(f.amount),
      method: f.method,
      referenceNumber: f.referenceNumber?.trim() || null,
      note: f.note?.trim() || null,
      idempotencyKey: makeIdempotencyKey('payment')
    })
    recordModal.isOpen = false
    showToast('Đã ghi nhận khoản thu tiền COD')
    if (activeTab.value === 'collections' && collectionShipperId.value) await fetchUnreconciled()
  } catch (err) {
    recordModal.error = err.message || 'Ghi nhận thu tiền thất bại'
  } finally {
    recordModal.submitting = false
  }
}

async function submitPayment(payment) {
  if (!canRecordPayment.value) return
  const input = window.prompt(`Nhập số tiền shipper thực nộp quỹ cho đơn ${payment.orderCode || ''}:`, String(payment.amount ?? ''))
  if (input === null) return
  const submittedAmount = Number(input)
  if (Number.isNaN(submittedAmount) || submittedAmount < 0) {
    showToast('Số tiền nộp không hợp lệ', 'error')
    return
  }
  try {
    await paymentService.submitToFund(payment.id, submittedAmount)
    showToast('Đã ghi nhận nộp quỹ')
    await fetchUnreconciled()
  } catch (err) {
    showToast(err.message || 'Ghi nhận nộp quỹ thất bại', 'error')
  }
}

function openCreateSettlement() {
  if (!canReconcile.value) return
  createSettlementModal.error = ''
  createSettlementModal.form = {
    shipperId: '',
    settlementDate: new Date().toISOString().slice(0, 10),
    note: ''
  }
  createSettlementModal.isOpen = true
}

async function submitCreateSettlement() {
  if (!canReconcile.value) return
  createSettlementModal.error = ''
  createSettlementModal.submitting = true
  try {
    const f = createSettlementModal.form
    await cashSettlementService.create({
      shipperId: f.shipperId,
      settlementDate: f.settlementDate || null,
      note: f.note?.trim() || null
    })
    createSettlementModal.isOpen = false
    showToast('Đã mở phiếu đối soát ca')
    await fetchSettlements()
  } catch (err) {
    createSettlementModal.error = err.message || 'Mở phiếu đối soát thất bại'
  } finally {
    createSettlementModal.submitting = false
  }
}

function openSettlementAction(settlement, mode) {
  if (mode === 'reconcile' && !canReconcile.value) return
  if (mode !== 'reconcile' && !canConfirmSettlement.value) return
  actionModal.mode = mode
  actionModal.settlement = settlement
  actionModal.actualAmount = Number(settlement.expectedAmount) || 0
  actionModal.reason = ''
  actionModal.error = ''
  actionModal.isOpen = true
}

async function submitSettlementAction() {
  const s = actionModal.settlement
  if (!s) return
  if (actionModal.mode === 'reconcile' && !canReconcile.value) return
  if (actionModal.mode !== 'reconcile' && !canConfirmSettlement.value) return
  actionModal.error = ''
  actionModal.submitting = true
  try {
    if (actionModal.mode === 'reconcile') {
      await cashSettlementService.reconcile(s.id, {
        actualAmount: Number(actionModal.actualAmount),
        reason: actionModal.reason?.trim() || null
      })
      showToast('Đã ghi nhận đối soát thực nộp')
    } else if (actionModal.mode === 'confirm') {
      await cashSettlementService.confirm(s.id)
      showToast('Đã xác nhận phiếu đối soát')
    } else {
      await cashSettlementService.reject(s.id, actionModal.reason?.trim() || '')
      showToast('Đã từ chối phiếu đối soát')
    }
    actionModal.isOpen = false
    await fetchSettlements()
  } catch (err) {
    actionModal.error = err.message || 'Thao tác thất bại'
  } finally {
    actionModal.submitting = false
  }
}

async function openSettlementDetail(settlement) {
  detailModal.settlement = settlement
  detailModal.isOpen = true
  detailModal.loading = true
  try {
    detailModal.settlement = await cashSettlementService.getById(settlement.id)
  } catch (err) {
    showToast(err.message || 'Không tải được chi tiết phiếu', 'error')
  } finally {
    detailModal.loading = false
  }
}

async function refreshAll() {
  await Promise.all([fetchSettlements(), fetchShippers(), fetchOrders()])
  if (activeTab.value === 'collections' && collectionShipperId.value) await fetchUnreconciled()
}

// ============= Shift Closing Functions =============

async function loadShiftData() {
  if (!canCloseShift.value) return
  if (!shiftClosing.selectedEmployeeId) {
    shiftClosing.error = 'Vui lòng chọn nhân viên'
    return
  }
  shiftClosing.loadingData = true
  shiftClosing.error = ''
  try {
    shiftClosing.shiftData = await cashSettlementService.getShiftData(
      shiftClosing.selectedEmployeeId,
      shiftClosing.settlementDate
    )
    shiftClosing.actualSubmittedAmount = shiftClosing.shiftData.expectedAmount
  } catch (err) {
    shiftClosing.error = err.message || 'Không tải được dữ liệu ca làm việc'
    shiftClosing.shiftData = null
  } finally {
    shiftClosing.loadingData = false
  }
}

async function submitCloseShift() {
  if (!canCloseShift.value) return
  if (!shiftClosing.shiftData) {
    shiftClosing.error = 'Vui lòng tải dữ liệu ca trước'
    return
  }
  if (shiftClosing.actualSubmittedAmount == null || shiftClosing.actualSubmittedAmount < 0) {
    shiftClosing.error = 'Số tiền thực nộp không hợp lệ'
    return
  }

  shiftClosing.submitting = true
  shiftClosing.error = ''
  try {
    await cashSettlementService.closeShift({
      employeeId: shiftClosing.selectedEmployeeId,
      settlementDate: shiftClosing.settlementDate,
      expectedAmount: Number(shiftClosing.shiftData.expectedAmount) || 0,
      submittedAmount: Number(shiftClosing.actualSubmittedAmount),
      notes: shiftClosing.note?.trim() || null,
      deliveryCount: shiftClosing.shiftData.deliveryCount ?? null,
      totalCollected: Number(shiftClosing.shiftData.totalCollected) || 0,
      totalExpenses: Number(shiftClosing.shiftData.totalExpenses) || 0
    })
    showToast('Chốt ca thành công!')
    resetShiftClosing()
    await fetchSettlements()
  } catch (err) {
    shiftClosing.error = err.message || 'Chốt ca thất bại'
  } finally {
    shiftClosing.submitting = false
  }
}

function resetShiftClosing() {
  shiftClosing.selectedEmployeeId = ''
  shiftClosing.settlementDate = new Date().toISOString().slice(0, 10)
  shiftClosing.shiftData = null
  shiftClosing.actualSubmittedAmount = null
  shiftClosing.note = ''
  shiftClosing.error = ''
}

onMounted(async () => {
  await refreshAll()
})
</script>
