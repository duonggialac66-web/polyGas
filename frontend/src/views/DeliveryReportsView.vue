<template>
  <EmployeeLayout :wide="true" @refresh="loadReports">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-emerald-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Báo Cáo Giao Gas</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-emerald-100 text-emerald-700 border border-emerald-200">
            Shipper
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Lịch sử phiếu giao hàng và đối soát thanh toán</p>
      </div>
      <div class="flex items-center gap-2">
        <button
          v-if="canViewCod && canCloseShift"
          @click="openCloseShiftModal"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold rounded-lg transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M9 12l2 2 4-4m6 2a9 9 0 11-18 0 9 9 0 0118 0z" />
          </svg>
          <span>Kết ca</span>
        </button>
        <button
          v-if="canCreateReport"
          @click="openCreateModal"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M12 4v16m8-8H4" />
          </svg>
          <span>Tạo báo cáo</span>
        </button>
        <button
          @click="loadReports"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
          </svg>
          <span>Làm mới</span>
        </button>
      </div>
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

    <!-- KPI Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng phiếu</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ reports.length }}</div>
      </div>
      <div class="bg-white border border-emerald-200 p-4 rounded-xl shadow-2xs bg-emerald-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Đã thu tiền</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">{{ countByPayment('PAID') }}</div>
      </div>
      <div class="bg-white border border-rose-200 p-4 rounded-xl shadow-2xs bg-rose-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-rose-700 uppercase mb-1">Ghi nợ</div>
        <div class="text-2xl font-bold font-mono text-rose-700">{{ countByPayment('DEBT') }}</div>
      </div>
      <div class="bg-white border border-blue-200 p-4 rounded-xl shadow-2xs bg-blue-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-blue-700 uppercase mb-1">Chuyển khoản</div>
        <div class="text-2xl font-bold font-mono text-blue-700">{{ countByPayment('TRANSFER') }}</div>
      </div>
    </div>

    <!-- Filter Tabs -->
    <div class="bg-white rounded-xl border border-slate-200 mb-4 shadow-2xs overflow-hidden">
      <div class="flex items-center gap-1 px-2.5 pt-2.5 pb-2 overflow-x-auto whitespace-nowrap">
        <button
          v-for="tab in filterTabs"
          :key="tab.value"
          @click="activeFilter = tab.value"
          class="px-3 py-1 rounded-md text-[11px] font-semibold border transition-colors"
          :class="activeFilter === tab.value
            ? 'bg-slate-900 text-white border-slate-900'
            : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
        >
          {{ tab.label }}
          <span class="ml-1 font-mono text-[10px]" :class="activeFilter === tab.value ? 'text-slate-300' : 'text-slate-400'">
            {{ tab.value === 'ALL' ? reports.length : countByPayment(tab.value) }}
          </span>
        </button>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-12">
      <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
      <p class="text-xs text-slate-500 mt-2">Đang tải báo cáo...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="filteredReports.length === 0" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="text-3xl mb-2">📋</div>
      <p class="text-sm text-slate-500">Chưa có báo cáo giao gas nào</p>
      <p class="text-xs text-slate-400 mt-1">Bấm "Tạo báo cáo" để lập phiếu giao hàng trực tiếp</p>
    </div>

    <!-- Reports List -->
    <div v-else class="space-y-3">
      <div
        v-for="report in filteredReports"
        :key="report.id"
        class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:shadow-sm transition-shadow"
      >
        <div class="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
          <div class="flex-1 min-w-0">
            <!-- Top row: container type + quantity + payment badge -->
            <div class="flex items-center gap-2 mb-2.5">
              <span class="font-mono font-bold text-slate-900 text-sm">{{ report.containerType }}</span>
              <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border bg-slate-100 text-slate-700 border-slate-200">
                {{ report.quantity }} bình
              </span>
              <span
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border"
                :class="paymentMeta(report.paymentStatus).badge"
              >
                {{ paymentMeta(report.paymentStatus).label }}
              </span>
              <span
                v-if="report.paymentStatus === 'TRANSFER'"
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border bg-blue-50 text-blue-700 border-blue-200"
              >
                Cần đối soát
              </span>
              <span
                v-if="report.deliveryResult"
                class="px-1.5 py-0.5 rounded text-[10px] font-bold border"
                :class="deliveryResultMeta(report.deliveryResult).badge"
              >
                {{ report.deliveryResultLabel || deliveryResultMeta(report.deliveryResult).label }}
              </span>
            </div>

            <!-- Details grid -->
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-1.5 text-xs">
              <div>
                <span class="text-slate-500">Khách hàng:</span>
                <span class="ml-1 font-bold text-slate-900">{{ report.customerName }}</span>
              </div>
              <div>
                <span class="text-slate-500">Ngày giao:</span>
                <span class="ml-1 font-semibold text-slate-800">{{ formatDate(report.reportDate) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Đơn giá:</span>
                <span class="ml-1 font-mono text-slate-800">{{ formatCurrency(report.unitPrice) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Thành tiền:</span>
                <span class="ml-1 font-mono font-bold text-slate-900">{{ formatCurrency(report.total) }}</span>
              </div>
              <div>
                <span class="text-slate-500">Vỏ thu về:</span>
                <span class="ml-1 font-semibold text-slate-800">
                  {{ report.emptyReturnedQty || 0 }} đạt
                  <span v-if="report.damagedEmptyQty" class="text-rose-600">/ {{ report.damagedEmptyQty }} hỏng</span>
                </span>
              </div>
              <div>
                <span class="text-slate-500">Thực thu:</span>
                <span class="ml-1 font-mono font-bold" :class="report.actualReceived > 0 ? 'text-emerald-700' : 'text-slate-500'">
                  {{ formatCurrency(report.actualReceived) }}
                </span>
                <span
                  v-if="(report.cashReceived || 0) > 0 || (report.transferReceived || 0) > 0"
                  class="block text-[10px] text-slate-500 mt-0.5"
                >
                  TM {{ formatCurrency(report.cashReceived || 0) }} · CK {{ formatCurrency(report.transferReceived || 0) }}
                  <span v-if="(report.remainingDebt || 0) > 0" class="text-rose-600 font-semibold">
                    · còn nợ {{ formatCurrency(report.remainingDebt) }}
                  </span>
                </span>
              </div>
            </div>

            <!-- Failure reason -->
            <p v-if="report.failureReason" class="text-xs text-rose-700 mt-2 border-t border-rose-100 pt-2">
              <span class="font-semibold">Lý do giao thất bại / hoàn hàng:</span> {{ report.failureReason }}
            </p>

            <!-- Notes -->
            <p v-if="report.notes" class="text-xs text-slate-500 mt-2 italic border-t border-slate-100 pt-2">
              {{ report.notes }}
            </p>

            <!-- Receipt link for TRANSFER -->
            <div v-if="report.receiptUrl" class="mt-2 flex items-center gap-1.5">
              <svg class="w-3.5 h-3.5 text-blue-500" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                <path stroke-linecap="round" stroke-linejoin="round" d="M13.828 10.172a4 4 0 00-5.656 0l-4 4a4 4 0 105.656 5.656l1.102-1.101m-.758-4.899a4 4 0 005.656 0l4-4a4 4 0 00-5.656-5.656l-1.1 1.1" />
              </svg>
              <a :href="resolveImageUrl(report.receiptUrl)" target="_blank" rel="noopener" class="text-xs text-blue-600 hover:underline font-semibold">
                Xem biên lai chuyển khoản
              </a>
            </div>
          </div>

          <!-- Right: Created timestamp -->
          <div class="shrink-0 text-[10px] text-slate-400 font-mono">
            {{ formatDateTime(report.createdAt) }}
          </div>
        </div>
      </div>
    </div>

    <!-- ===== CREATE REPORT MODAL ===== -->
    <div
      v-if="createModal.isOpen && canCreateReport"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      @click.self="createModal.isOpen = false"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-lg max-h-[90vh] overflow-y-auto">
        <!-- Modal Header -->
        <div class="flex items-center justify-between p-4 border-b border-slate-200 sticky top-0 bg-white z-10">
          <h3 class="text-sm font-bold text-slate-900">Tạo Báo Cáo Giao Gas</h3>
          <button @click="createModal.isOpen = false" class="text-slate-400 hover:text-slate-600">
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <!-- Modal Body -->
        <div class="p-4 space-y-4">
          <!-- Customer -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Khách hàng</label>
            <select
              v-model="createModal.form.customerId"
              @change="onCustomerSelect"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800"
            >
              <option value="">-- Chọn khách hàng (hoặc nhập tay) --</option>
              <option
                v-for="c in customers"
                :key="c.id"
                :value="c.id"
              >
                {{ c.name }} - {{ c.phone || 'Chưa có SĐT' }}
              </option>
            </select>
            <input
              v-model="createModal.form.customerName"
              type="text"
              class="w-full mt-2 px-3 py-2 border rounded-lg text-sm focus:outline-none focus:border-slate-800"
              :class="createModal.errors.customerName ? 'border-rose-400 bg-rose-50' : 'border-slate-300'"
              placeholder="Hoặc nhập tên khách hàng vãng lai..."
            />
            <p v-if="createModal.errors.customerName" class="text-[11px] text-rose-600 mt-1 font-semibold">
              {{ createModal.errors.customerName }}
            </p>
          </div>

          <!-- Gas Type + Quantity -->
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Loại bình *</label>
              <select
                v-model="createModal.form.inventoryId"
                @change="onInventorySelect"
                class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800"
              >
                <option value="" disabled>Chọn loại bình</option>
                <option
                  v-for="inv in inventories"
                  :key="inv.id"
                  :value="inv.id"
                >
                  {{ inv.containerType }}
                </option>
              </select>
            </div>
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Số lượng *</label>
              <input
                v-model.number="createModal.form.quantity"
                type="number"
                min="1"
                class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800"
                placeholder="1"
              />
            </div>
          </div>

          <!-- Unit Price + Total -->
          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Đơn giá *</label>
              <input
                v-model.number="createModal.form.unitPrice"
                type="number"
                min="1000"
                step="1000"
                class="w-full px-3 py-2 border rounded-lg text-sm font-mono focus:outline-none focus:border-slate-800"
                :class="createModal.errors.unitPrice ? 'border-rose-400 bg-rose-50' : 'border-slate-300'"
                placeholder="0"
              />
              <p v-if="createModal.errors.unitPrice" class="text-[11px] text-rose-600 mt-1 font-semibold">
                {{ createModal.errors.unitPrice }}
              </p>
            </div>
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Thành tiền</label>
              <div class="px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg text-sm font-mono font-bold text-slate-900">
                {{ formatCurrency(computedTotal) }}
              </div>
            </div>
          </div>

          <!-- Payment Status -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Trạng thái thanh toán *</label>
            <div class="grid grid-cols-3 gap-2">
              <button
                v-for="ps in availablePaymentOptions"
                :key="ps.value"
                @click="selectPaymentStatus(ps.value)"
                class="px-2 py-2 rounded-lg border text-xs font-semibold transition-colors text-center"
                :class="createModal.form.paymentStatus === ps.value
                  ? ps.activeClass
                  : 'bg-white border-slate-200 text-slate-600 hover:bg-slate-50'"
              >
                {{ ps.label }}
              </button>
            </div>
          </div>

          <!-- Actual Received (only for PAID) -->
          <div v-if="createModal.form.paymentStatus === 'PAID'">
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Số tiền thực nhận *</label>
            <input
              v-model.number="createModal.form.actualReceived"
              @input="actualReceivedTouched = true"
              type="number"
              min="0"
              class="w-full px-3 py-2 border rounded-lg text-sm font-mono focus:outline-none focus:border-slate-800"
              :class="createModal.errors.actualReceived ? 'border-rose-400 bg-rose-50' : 'border-slate-300'"
              placeholder="Nhập số tiền thu được"
            />
            <p v-if="createModal.errors.actualReceived" class="text-[11px] text-rose-600 mt-1 font-semibold">
              {{ createModal.errors.actualReceived }}
            </p>
            <p class="text-[10px] text-slate-500 mt-1">
              Tổng đơn: {{ formatCurrency(computedTotal) }}
            </p>
          </div>

          <!-- Info for DEBT/TRANSFER -->
          <div v-if="createModal.form.paymentStatus === 'DEBT'" class="bg-rose-50 border border-rose-200 rounded-lg p-3">
            <p class="text-xs text-rose-700 font-semibold">Ghi nợ: Khách chưa thanh toán. Thực nhận = 0.</p>
            <p class="text-[10px] text-rose-600 mt-1">Khoản nợ sẽ được ghi vào sổ công nợ để thu hồi sau.</p>
          </div>
          <div v-if="createModal.form.paymentStatus === 'TRANSFER'" class="bg-blue-50 border border-blue-200 rounded-lg p-3">
            <p class="text-xs text-blue-700 font-semibold">Chuyển khoản: Yêu cầu upload biên lai để admin đối soát.</p>
            <p class="text-[10px] text-blue-600 mt-1">Thực nhận = 0 cho đến khi admin xác nhận chuyển khoản.</p>
          </div>

          <!-- Biên lai chuyển khoản: upload ảnh hoặc chụp webcam -->
          <div v-if="createModal.form.paymentStatus === 'TRANSFER' && canUploadReceipt">
            <ReceiptUpload v-model="createModal.form.receiptUrl" label="Biên lai chuyển khoản" />
          </div>

          <!-- Shell Collection -->
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500">Thu vỏ (theo loại)</label>
              <button
                @click="addShellReturn"
                class="text-[10px] font-semibold text-blue-600 hover:text-blue-800"
              >
                + Thêm loại vỏ
              </button>
            </div>
            <div v-if="createModal.form.shellReturns.length === 0" class="text-[10px] text-slate-400 italic py-2">
              Không thu vỏ nào
            </div>
            <div
              v-for="(shell, idx) in createModal.form.shellReturns"
              :key="idx"
              class="bg-slate-50 p-2 rounded-lg border border-slate-200 mb-2"
            >
              <div class="flex items-center gap-2">
                <select
                  v-model="shell.inventoryId"
                  class="flex-1 px-2 py-1.5 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
                >
                  <option value="" disabled>Chọn loại vỏ</option>
                  <option
                    v-for="inv in inventories"
                    :key="inv.id"
                    :value="inv.id"
                  >
                    {{ inv.containerType }}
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
              </div>
            </div>
          </div>

          <!-- Report Date -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Ngày giao</label>
            <input
              v-model="createModal.form.reportDate"
              type="date"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800"
            />
          </div>

          <!-- Notes -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Ghi chú</label>
            <textarea
              v-model="createModal.form.notes"
              rows="2"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800 resize-none"
              placeholder="Ghi chú giao hàng (tình trạng vỏ, khách vắng...)"
            ></textarea>
          </div>
        </div>

        <!-- Modal Footer -->
        <div class="flex items-center justify-end gap-2 p-4 border-t border-slate-200 sticky bottom-0 bg-white">
          <button
            @click="createModal.isOpen = false"
            class="px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Hủy
          </button>
          <button
            @click="submitCreate"
            :disabled="creating"
            class="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            {{ creating ? 'Đang tạo...' : 'Tạo báo cáo' }}
          </button>
        </div>
      </div>
    </div>

    <!-- ===== CLOSE SHIFT MODAL ===== -->
    <div
      v-if="closeShiftModal.isOpen && canViewCod && canCloseShift"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      @click.self="closeShiftModal.isOpen = false"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-2xl max-h-[90vh] overflow-y-auto">
        <!-- Header -->
        <div class="flex items-center justify-between p-4 border-b border-slate-200 sticky top-0 bg-white z-10">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Kết Ca &amp; Gửi Đối Soát</h3>
            <p class="text-[11px] text-slate-500 mt-0.5">Tổng hợp đơn giao trong ca và gửi tiền COD cho admin đối soát</p>
          </div>
          <button @click="closeShiftModal.isOpen = false" class="text-slate-400 hover:text-slate-600">
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <!-- Body -->
        <div class="p-4 space-y-4">
          <!-- Date picker + load -->
          <div class="flex flex-wrap items-end gap-2">
            <label class="flex flex-col gap-1">
              <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Ngày ca</span>
              <input
                v-model="closeShiftModal.settlementDate"
                type="date"
                class="px-2.5 py-2 text-sm bg-slate-50 border border-slate-200 rounded-lg font-mono focus:outline-none focus:border-slate-800"
              />
            </label>
            <button
              @click="loadShiftData"
              :disabled="closeShiftModal.loading"
              class="px-3.5 py-2 bg-sky-600 hover:bg-sky-700 disabled:opacity-50 text-white text-xs font-semibold rounded-lg"
            >
              {{ closeShiftModal.loading ? 'Đang tải...' : 'Tải dữ liệu ca' }}
            </button>
          </div>

          <!-- Loading -->
          <div v-if="closeShiftModal.loading" class="text-center py-10">
            <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
            <p class="text-xs text-slate-500 mt-2">Đang tải dữ liệu ca...</p>
          </div>

          <!-- Shift data -->
          <template v-else-if="closeShiftModal.shiftData">
            <!-- Deliveries table -->
            <div>
              <div class="text-[11px] font-bold uppercase tracking-wider text-slate-600 mb-2">Đơn giao trong ca</div>
              <div v-if="!closeShiftModal.shiftData.deliveries?.length" class="text-xs text-slate-500 italic py-2 bg-slate-50 rounded-lg px-3">
                Không có đơn giao nào trong ca này.
              </div>
              <div v-else class="border border-slate-200 rounded-lg overflow-hidden">
                <div class="overflow-x-auto">
                  <table class="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr class="bg-slate-50 border-b border-slate-200 text-[10px] font-semibold text-slate-600 uppercase tracking-wider">
                        <th class="py-2 px-3">Loại bình</th>
                        <th class="py-2 px-3 text-center">SL</th>
                        <th class="py-2 px-3 text-right">Đơn giá</th>
                        <th class="py-2 px-3 text-right">Thành tiền</th>
                        <th class="py-2 px-3 text-right">Thực thu</th>
                      </tr>
                    </thead>
                    <tbody class="divide-y divide-slate-100">
                      <tr v-for="(d, idx) in closeShiftModal.shiftData.deliveries" :key="d.deliveryReportId || idx" class="hover:bg-slate-50/70">
                        <td class="py-2 px-3">
                          <div class="font-semibold text-slate-800">{{ d.containerType || '—' }}</div>
                          <div class="text-[10px] text-slate-400">{{ d.customerName || '' }}</div>
                        </td>
                        <td class="py-2 px-3 text-center font-mono">{{ d.quantity ?? 0 }}</td>
                        <td class="py-2 px-3 text-right font-mono text-slate-600">{{ formatCurrency(d.unitPrice) }}</td>
                        <td class="py-2 px-3 text-right font-mono font-semibold text-slate-900">{{ formatCurrency(d.total) }}</td>
                        <td class="py-2 px-3 text-right font-mono text-emerald-700">{{ formatCurrency(d.amountCollected) }}</td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </div>
            </div>

            <!-- Expenses -->
            <div v-if="closeShiftModal.shiftData.expenses?.length">
              <div class="text-[11px] font-bold uppercase tracking-wider text-slate-600 mb-2">Chi phí trong ca</div>
              <div class="border border-slate-200 rounded-lg overflow-hidden">
                <table class="w-full text-left border-collapse text-xs">
                  <tbody class="divide-y divide-slate-100">
                    <tr v-for="(e, idx) in closeShiftModal.shiftData.expenses" :key="e.expenseId || idx">
                      <td class="py-2 px-3 text-slate-700">{{ e.description || e.expenseType || 'Chi phí' }}</td>
                      <td class="py-2 px-3 text-right font-mono text-rose-600">{{ formatCurrency(e.amount) }}</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <!-- Totals -->
            <div class="grid grid-cols-3 gap-3">
              <div class="bg-emerald-50 border border-emerald-200 p-3 rounded-lg">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700 mb-1">Tổng thu</div>
                <div class="text-base font-bold font-mono text-emerald-700">{{ formatCurrency(closeShiftModal.shiftData.totalCollected) }}</div>
              </div>
              <div class="bg-rose-50 border border-rose-200 p-3 rounded-lg">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-rose-700 mb-1">Tổng chi</div>
                <div class="text-base font-bold font-mono text-rose-700">{{ formatCurrency(closeShiftModal.shiftData.totalExpenses) }}</div>
              </div>
              <div class="bg-amber-50 border border-amber-200 p-3 rounded-lg">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-amber-700 mb-1">Phải nộp</div>
                <div class="text-base font-bold font-mono text-amber-700">{{ formatCurrency(closeShiftModal.shiftData.expectedAmount) }}</div>
              </div>
            </div>

            <!-- Submitted amount -->
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Số tiền thực nộp *</label>
              <input
                v-model.number="closeShiftModal.submittedAmount"
                type="number"
                min="0"
                step="1000"
                class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm font-mono focus:outline-none focus:border-slate-800"
                placeholder="Nhập số tiền thực nộp"
              />
              <p
                v-if="closeShiftDifference < 0"
                class="text-[11px] text-rose-600 mt-1 font-semibold"
              >
                Thiếu {{ formatCurrency(Math.abs(closeShiftDifference)) }} so với số phải nộp — sẽ bị khấu trừ vào lương khi admin xác nhận.
              </p>
            </div>

            <!-- Notes -->
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Ghi chú</label>
              <textarea
                v-model="closeShiftModal.notes"
                rows="2"
                class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800 resize-none"
                placeholder="Ghi chú về ca làm việc..."
              ></textarea>
            </div>
          </template>

          <div v-else class="text-center py-10 bg-slate-50 rounded-lg border border-dashed border-slate-300">
            <p class="text-xs text-slate-500">Chọn ngày ca và bấm "Tải dữ liệu ca" để tổng hợp đơn giao.</p>
          </div>
        </div>

        <!-- Footer -->
        <div class="flex items-center justify-end gap-2 p-4 border-t border-slate-200 sticky bottom-0 bg-white">
          <button
            @click="closeShiftModal.isOpen = false"
            class="px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Hủy
          </button>
          <button
            @click="submitCloseShift"
            :disabled="closeShiftModal.submitting || !closeShiftModal.shiftData || closeShiftModal.submittedAmount == null"
            class="px-4 py-2 bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            {{ closeShiftModal.submitting ? 'Đang gửi...' : 'Gửi đối soát' }}
          </button>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, watch, onMounted } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ReceiptUpload from '../components/ReceiptUpload.vue'
import deliveryReportService from '../services/deliveryReportService'
import cashSettlementService from '../services/cashSettlementService'
import { PAYMENT_STATUS_META } from '../services/customerOrderService'
import customerService from '../services/customerService'
import inventoryService from '../services/inventoryService'
import { resolveImageUrl } from '../utils/shop.js'
import { getUserId } from '../stores/auth.js'
import { usePermissions } from '../composables/usePermissions.js'

const { hasPermission, hasAnyPermission } = usePermissions()
const canCreateReport = computed(() => hasPermission('DELIVERY_RESULT_UPDATE'))
const canViewCod = computed(() => hasPermission('COD_VIEW'))
const canCloseShift = computed(() => hasAnyPermission(['COD_RECONCILE', 'COD_SHIFT_CLOSE']))
const canUploadReceipt = computed(() => hasPermission('FILE_UPLOAD'))
const canViewCustomers = computed(() => hasPermission('CUSTOMER_VIEW'))
const canViewInventory = computed(() => hasPermission('INVENTORY_VIEW'))
const hasOwnDeliveries = computed(() => hasPermission('DRIVER_OWN_DELIVERIES_VIEW'))

const loading = ref(false)
const creating = ref(false)
const reports = ref([])
const customers = ref([])
const inventories = ref([])
const activeFilter = ref('ALL')

const toast = reactive({ message: '', type: 'success' })

const filterTabs = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'PAID', label: 'Đã thu' },
  { value: 'DEBT', label: 'Ghi nợ' },
  { value: 'TRANSFER', label: 'Chuyển khoản' }
]

const paymentOptions = [
  { value: 'PAID', label: 'Đã thu tiền', activeClass: 'bg-emerald-600 border-emerald-600 text-white' },
  { value: 'DEBT', label: 'Ghi nợ', activeClass: 'bg-rose-600 border-rose-600 text-white' },
  { value: 'TRANSFER', label: 'Chuyển khoản', activeClass: 'bg-blue-600 border-blue-600 text-white' }
]

const availablePaymentOptions = computed(() =>
  canUploadReceipt.value ? paymentOptions : paymentOptions.filter(p => p.value !== 'TRANSFER')
)

const DELIVERY_RESULT_META = {
  DELIVERED: { label: 'Giao đủ', badge: 'bg-emerald-50 text-emerald-700 border-emerald-200' },
  FAILED: { label: 'Giao thất bại', badge: 'bg-rose-50 text-rose-700 border-rose-200' },
  RETURNED: { label: 'Hoàn hàng', badge: 'bg-slate-100 text-slate-700 border-slate-200' }
}

function deliveryResultMeta(result) {
  return DELIVERY_RESULT_META[result] || {
    label: result || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

const createModal = reactive({
  isOpen: false,
  errors: {},
  form: {
    customerId: '',
    customerName: '',
    inventoryId: '',
    quantity: 1,
    unitPrice: 0,
    paymentStatus: 'PAID',
    actualReceived: 0,
    receiptUrl: '',
    shellReturns: [],
    reportDate: '',
    notes: ''
  }
})

const computedTotal = computed(() => {
  return (createModal.form.quantity || 0) * (createModal.form.unitPrice || 0)
})

// Đánh dấu người dùng đã tự sửa ô "Thực nhận" để không ghi đè giá trị của họ
const actualReceivedTouched = ref(false)

// Khi thành tiền thay đổi (đổi số lượng / đơn giá), đồng bộ "Thực nhận" = thành tiền
// để số tiền thu được luôn được ghi nhận đúng theo input của đơn.
watch(computedTotal, (total) => {
  if (createModal.form.paymentStatus === 'PAID' && !actualReceivedTouched.value) {
    createModal.form.actualReceived = total
  }
})

// ===== Close Shift (Kết ca) state =====
const closeShiftModal = reactive({
  isOpen: false,
  loading: false,
  submitting: false,
  settlementDate: '',
  shiftData: null,
  submittedAmount: null,
  notes: ''
})

const closeShiftDifference = computed(() => {
  if (!closeShiftModal.shiftData || closeShiftModal.submittedAmount == null) return 0
  const expected = Number(closeShiftModal.shiftData.expectedAmount) || 0
  return (Number(closeShiftModal.submittedAmount) || 0) - expected
})

function openCloseShiftModal() {
  if (!canViewCod.value || !canCloseShift.value) return
  closeShiftModal.settlementDate = new Date().toISOString().split('T')[0]
  closeShiftModal.shiftData = null
  closeShiftModal.submittedAmount = null
  closeShiftModal.notes = ''
  closeShiftModal.isOpen = true
  loadShiftData()
}

async function loadShiftData() {
  if (!canViewCod.value || !canCloseShift.value) return
  const employeeId = getUserId()
  if (!employeeId) {
    toast.message = 'Không xác định được nhân viên đăng nhập'
    toast.type = 'error'
    return
  }
  closeShiftModal.loading = true
  closeShiftModal.shiftData = null
  try {
    const data = await cashSettlementService.getShiftData(employeeId, closeShiftModal.settlementDate)
    closeShiftModal.shiftData = data || null
    closeShiftModal.submittedAmount = data?.expectedAmount != null ? Number(data.expectedAmount) : 0
  } catch (err) {
    toast.message = 'Lỗi tải dữ liệu ca: ' + (err?.response?.data?.message || err.message)
    toast.type = 'error'
  } finally {
    closeShiftModal.loading = false
  }
}

async function submitCloseShift() {
  if (!canViewCod.value || !canCloseShift.value) return
  const data = closeShiftModal.shiftData
  if (!data) return
  const employeeId = getUserId()
  if (closeShiftModal.submittedAmount == null || closeShiftModal.submittedAmount < 0) {
    toast.message = 'Số tiền thực nộp không hợp lệ'
    toast.type = 'error'
    return
  }
  closeShiftModal.submitting = true
  try {
    await cashSettlementService.closeShift({
      employeeId,
      settlementDate: closeShiftModal.settlementDate,
      expectedAmount: Number(data.expectedAmount) || 0,
      submittedAmount: Number(closeShiftModal.submittedAmount),
      notes: closeShiftModal.notes?.trim() || null,
      deliveryCount: data.deliveryCount ?? null,
      totalCollected: Number(data.totalCollected) || 0,
      totalExpenses: Number(data.totalExpenses) || 0
    })
    toast.message = 'Đã gửi đối soát, chờ admin xác nhận'
    toast.type = 'success'
    closeShiftModal.isOpen = false
    await loadReports()
  } catch (err) {
    toast.message = 'Lỗi gửi đối soát: ' + (err?.response?.data?.message || err.message)
    toast.type = 'error'
  } finally {
    closeShiftModal.submitting = false
  }
}

const filteredReports = computed(() => {
  if (activeFilter.value === 'ALL') return reports.value
  return reports.value.filter(r => r.paymentStatus === activeFilter.value)
})

function countByPayment(status) {
  return reports.value.filter(r => r.paymentStatus === status).length
}

function paymentMeta(status) {
  return PAYMENT_STATUS_META[status] || {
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
  return d.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' })
}

function formatDateTime(dateStr) {
  if (!dateStr) return ''
  const d = new Date(dateStr)
  return d.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', hour: '2-digit', minute: '2-digit' })
}

function selectPaymentStatus(status) {
  if (status === 'TRANSFER' && !canUploadReceipt.value) return
  createModal.form.paymentStatus = status
  actualReceivedTouched.value = false
  if (status === 'DEBT' || status === 'TRANSFER') {
    createModal.form.actualReceived = 0
  } else if (status === 'PAID') {
    createModal.form.actualReceived = computedTotal.value
  }
}

function onCustomerSelect() {
  const selected = customers.value.find(c => c.id === createModal.form.customerId)
  if (selected) {
    createModal.form.customerName = selected.name
  }
}

function onInventorySelect() {
  const selected = inventories.value.find(i => i.id === createModal.form.inventoryId)
  if (selected && selected.minPrice > 0) {
    createModal.form.unitPrice = selected.minPrice
  }
}

function addShellReturn() {
  createModal.form.shellReturns.push({
    inventoryId: '',
    quantity: 0,
    damagedQty: 0
  })
}

function removeShellReturn(idx) {
  createModal.form.shellReturns.splice(idx, 1)
}

function openCreateModal() {
  if (!canCreateReport.value) return
  const today = new Date().toISOString().split('T')[0]
  createModal.errors = {}
  actualReceivedTouched.value = false
  createModal.form = {
    customerId: '',
    customerName: '',
    inventoryId: '',
    quantity: 1,
    unitPrice: 0,
    paymentStatus: 'PAID',
    actualReceived: 0,
    receiptUrl: '',
    shellReturns: [],
    reportDate: today,
    notes: ''
  }
  createModal.isOpen = true
}

async function submitCreate() {
  if (!canCreateReport.value) return
  const form = createModal.form
  createModal.errors = {}

  // Validate
  if (!form.inventoryId) {
    toast.message = 'Vui lòng chọn loại bình gas'
    toast.type = 'error'
    return
  }
  if (!form.quantity || form.quantity < 1) {
    toast.message = 'Số lượng phải >= 1'
    toast.type = 'error'
    return
  }
  if (form.unitPrice == null || form.unitPrice < 1000) {
    createModal.errors.unitPrice = 'Đơn giá phải từ 1.000đ trở lên'
    toast.message = 'Đơn giá phải từ 1.000đ trở lên'
    toast.type = 'error'
    return
  }
  if (!form.customerId && !form.customerName?.trim()) {
    createModal.errors.customerName = 'Chọn khách hàng có sẵn hoặc nhập tên khách vãng lai'
    toast.message = 'Vui lòng chọn hoặc nhập tên khách hàng'
    toast.type = 'error'
    return
  }
  if (form.paymentStatus === 'PAID') {
    const received = Number(form.actualReceived)
    if (form.actualReceived === '' || form.actualReceived == null || Number.isNaN(received) || received <= 0) {
      createModal.errors.actualReceived = 'Vui lòng nhập số tiền thực nhận'
      toast.message = 'Vui lòng nhập số tiền thực nhận'
      toast.type = 'error'
      return
    }
    if (received > computedTotal.value) {
      createModal.errors.actualReceived = 'Số tiền thực nhận không được lớn hơn thành tiền'
      toast.message = 'Số tiền thực nhận không được lớn hơn thành tiền'
      toast.type = 'error'
      return
    }
  }
  if (form.paymentStatus === 'TRANSFER' && (!form.receiptUrl || !form.receiptUrl.trim())) {
    toast.message = 'Chuyển khoản bắt buộc phải có biên lai'
    toast.type = 'error'
    return
  }

  // Build payload
  const validShellReturns = form.shellReturns
    .filter(s => s.inventoryId && (s.quantity > 0 || s.damagedQty > 0))
    .map(s => ({
      inventoryId: s.inventoryId,
      quantity: s.quantity || 0,
      damagedQty: s.damagedQty || 0
    }))

  const payload = {
    customerId: form.customerId || null,
    customerName: form.customerName?.trim() || null,
    inventoryId: form.inventoryId,
    quantity: form.quantity,
    unitPrice: form.unitPrice,
    total: computedTotal.value,
    paymentStatus: form.paymentStatus,
    actualReceived: form.paymentStatus === 'PAID' ? form.actualReceived : 0,
    receiptUrl: form.receiptUrl || null,
    emptyReturnedQty: validShellReturns.reduce((sum, s) => sum + s.quantity, 0),
    reportDate: form.reportDate || null,
    notes: form.notes || null
  }

  creating.value = true
  try {
    await deliveryReportService.createReport(payload)
    toast.message = 'Đã tạo báo cáo giao gas thành công'
    toast.type = 'success'
    createModal.isOpen = false
    await loadReports()
  } catch (err) {
    if (err?.fieldErrors && typeof err.fieldErrors === 'object') {
      createModal.errors = { ...err.fieldErrors }
    }
    toast.message = 'Lỗi tạo báo cáo: ' + (err?.message || 'Không xác định')
    toast.type = 'error'
  } finally {
    creating.value = false
  }
}

async function loadReports() {
  loading.value = true
  try {
    const result = hasOwnDeliveries.value
      ? await deliveryReportService.getMyReports()
      : await deliveryReportService.getAllReports()
    reports.value = result?.data || result || []
  } catch (err) {
    toast.message = 'Lỗi tải báo cáo: ' + (err?.response?.data?.message || err.message)
    toast.type = 'error'
  } finally {
    loading.value = false
  }
}

async function loadCustomers() {
  if (!canViewCustomers.value) {
    customers.value = []
    return
  }
  try {
    const result = await customerService.getAll()
    customers.value = result?.data || result || []
  } catch (err) {
    console.error('Lỗi tải khách hàng:', err)
  }
}

async function loadInventories() {
  if (!canViewInventory.value) {
    inventories.value = []
    return
  }
  try {
    const result = await inventoryService.getInventories()
    inventories.value = result?.data || result || []
  } catch (err) {
    console.error('Lỗi tải tồn kho:', err)
  }
}

onMounted(() => {
  loadReports()
  loadCustomers()
  loadInventories()
})
</script>
