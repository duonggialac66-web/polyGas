<template>
  <EmployeeLayout :wide="true" @refresh="loadShifts">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-blue-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Công Việc Của Tôi</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-blue-100 text-blue-700 border border-blue-200">
            Shipper
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Ca giao hàng được phân công, cập nhật kết quả giao và gửi báo cáo cuối ca</p>
      </div>
      <button
        @click="loadShifts"
        class="inline-flex min-h-[44px] items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors self-start sm:self-auto"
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

    <!-- Loading -->
    <div v-if="loading" class="text-center py-12">
      <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
      <p class="text-xs text-slate-500 mt-2">Đang tải ca giao hàng...</p>
    </div>

    <!-- Empty: chưa có ca nào -->
    <div v-else-if="shifts.length === 0" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="text-3xl mb-2">🚚</div>
      <p class="text-sm font-semibold text-slate-600">Chưa có ca giao hàng nào được phân công</p>
      <p class="text-xs text-slate-400 mt-1">Admin sẽ lập phiếu bàn giao và giao đơn cho bạn khi có đơn cần giao</p>
    </div>

    <template v-else>
      <!-- ===== Ca hiện tại ===== -->
      <template v-if="currentShift">
        <div class="bg-white border border-slate-200 rounded-xl shadow-2xs overflow-hidden mb-5">
          <!-- Shift header -->
          <div class="p-4 sm:p-5 border-b border-slate-200 bg-slate-50/60">
            <div class="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
              <div class="min-w-0">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="font-mono font-bold text-slate-900 text-base">{{ currentShift.code }}</span>
                  <span class="inline-flex items-center gap-1.5 rounded border px-2 py-0.5 text-[10px] font-bold" :class="shiftMeta(currentShift).badge">
                    <span class="w-1.5 h-1.5 rounded-full" :class="shiftMeta(currentShift).dot"></span>
                    {{ shiftMeta(currentShift).label }}
                  </span>
                </div>
                <div class="mt-1.5 flex flex-wrap gap-x-4 gap-y-1 text-xs text-slate-600">
                  <span>Ngày giao: <span class="font-semibold text-slate-800">{{ formatDate(currentShift.deliveryDate) }}</span></span>
                  <span v-if="currentShift.createdByName">Người lập: <span class="font-semibold text-slate-800">{{ currentShift.createdByName }}</span></span>
                  <span v-if="currentShift.confirmedAt">Đã nhận ca: <span class="font-mono text-slate-700">{{ formatDateTime(currentShift.confirmedAt) }}</span></span>
                </div>
                <p v-if="currentShift.notes" class="mt-1.5 text-xs text-slate-500 italic">
                  Ghi chú bàn giao: {{ currentShift.notes }}
                </p>
              </div>
              <!-- Confirm button when WAITING_CONFIRM -->
              <div v-if="currentShift.status === 'WAITING_CONFIRM'" class="shrink-0">
                <button
                  @click="confirmShift"
                  :disabled="actionLoading"
                  class="inline-flex min-h-[44px] w-full items-center justify-center px-4 py-2 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50 sm:w-auto"
                >
                  {{ actionLoading ? 'Đang xác nhận...' : 'Xác nhận nhận ca giao hàng' }}
                </button>
              </div>
            </div>

            <!-- Status banners -->
            <div v-if="currentShift.status === 'WAITING_CONFIRM'" class="mt-3 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
              Vui lòng kiểm tra số lượng bình được bàn giao và bấm <span class="font-bold">Xác nhận nhận ca</span> để bắt đầu giao hàng.
            </div>
            <div v-else-if="currentShift.status === 'SUBMITTED'" class="mt-3 rounded-lg border border-violet-200 bg-violet-50 px-3 py-2 text-xs text-violet-800">
              Bạn đã gửi báo cáo cuối ca. Vui lòng chờ admin kiểm tra và duyệt báo cáo.
            </div>
            <div v-else-if="currentShift.status === 'ADJUSTMENT_REQUESTED'" class="mt-3 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-800">
              <p class="font-bold">Admin yêu cầu điều chỉnh báo cáo ca giao hàng</p>
              <p v-if="currentShift.adjustmentReason" class="mt-0.5">Lý do: {{ currentShift.adjustmentReason }}</p>
              <p class="mt-1">Hãy bấm <span class="font-semibold">Điều chỉnh</span> trên đơn cần sửa, cập nhật lại kết quả giao rồi gửi báo cáo lại.</p>
            </div>
          </div>

          <!-- Handover items -->
          <div class="p-4 sm:p-5 border-b border-slate-200">
            <h3 class="text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-2.5">Hàng hóa được bàn giao</h3>
            <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-3">
              <div
                v-for="item in currentShift.handoverItems || []"
                :key="item.inventoryId"
                class="rounded-lg border border-slate-200 bg-slate-50/60 p-3"
              >
                <div class="text-xs font-bold text-slate-900">{{ item.containerType }}</div>
                <div class="mt-2 grid grid-cols-3 gap-2 text-center">
                  <div>
                    <div class="text-[10px] text-slate-500 uppercase tracking-wide">Bàn giao</div>
                    <div class="font-mono font-bold text-slate-900 text-lg leading-tight">{{ item.handoverQuantity }}</div>
                  </div>
                  <div>
                    <div class="text-[10px] text-emerald-600 uppercase tracking-wide">Đã giao</div>
                    <div class="font-mono font-bold text-emerald-700 text-lg leading-tight">{{ item.deliveredQuantity }}</div>
                  </div>
                  <div>
                    <div class="text-[10px] text-amber-600 uppercase tracking-wide">Còn lại</div>
                    <div class="font-mono font-bold text-amber-700 text-lg leading-tight">{{ item.remainingQuantity }}</div>
                  </div>
                </div>
              </div>
              <div v-if="!(currentShift.handoverItems || []).length" class="text-xs text-slate-400 italic">Không có hàng bàn giao</div>
            </div>
          </div>

          <!-- Stat cards -->
          <div class="p-4 sm:p-5 grid grid-cols-2 lg:grid-cols-4 gap-3">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Tổng đơn</div>
              <div class="text-xl font-bold font-mono text-slate-900">{{ currentShift.totalOrders || 0 }}</div>
              <div class="text-[10px] text-slate-400">{{ currentShift.pendingOrders || 0 }} chưa xử lý</div>
            </div>
            <div class="rounded-lg border border-emerald-200 bg-emerald-50/40 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700">Giao thành công</div>
              <div class="text-xl font-bold font-mono text-emerald-700">{{ currentShift.successOrders || 0 }}</div>
              <div class="text-[10px] text-emerald-600">{{ currentShift.totalDeliveredCylinders || 0 }} bình đã giao</div>
            </div>
            <div class="rounded-lg border border-rose-200 bg-rose-50/40 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-rose-700">Giao thất bại</div>
              <div class="text-xl font-bold font-mono text-rose-700">{{ currentShift.failedOrders || 0 }}</div>
              <div class="text-[10px] text-rose-600">{{ currentShift.totalEmptyReturned || 0 }} vỏ thu hồi</div>
            </div>
            <div class="rounded-lg border border-blue-200 bg-blue-50/40 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-blue-700">Tiền đã thu</div>
              <div class="text-lg font-bold font-mono text-blue-700 leading-tight">{{ formatCurrency(currentShift.totalMoneyCollected) }}</div>
              <div class="text-[10px] text-blue-600">Tổng đơn: {{ formatCurrency(currentShift.totalOrderAmount) }}</div>
            </div>
          </div>
        </div>

        <!-- ===== Orders of current shift ===== -->
        <div class="mb-5">
          <div class="flex items-center justify-between mb-3">
            <h3 class="text-sm font-bold text-slate-900">Danh sách đơn được phân công</h3>
            <span class="text-[11px] text-slate-500">{{ (currentShift.orders || []).length }} đơn</span>
          </div>

          <div v-if="!(currentShift.orders || []).length" class="text-center py-10 bg-white rounded-xl border border-slate-200 text-xs text-slate-400 italic">
            Ca này chưa có đơn hàng nào
          </div>

          <div v-else class="space-y-3">
            <div
              v-for="order in currentShift.orders"
              :key="order.id"
              class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs"
            >
              <div class="flex flex-col sm:flex-row sm:items-start justify-between gap-3">
                <div class="flex-1 min-w-0">
                  <div class="flex flex-wrap items-center gap-2 mb-2">
                    <span class="font-mono font-bold text-slate-900 text-sm">{{ order.orderCode }}</span>
                    <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border" :class="orderMeta(order.status).badge">
                      {{ orderMeta(order.status).label }}
                    </span>
                  </div>
                  <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-1 text-xs">
                    <div>
                      <span class="text-slate-500">Khách hàng:</span>
                      <span class="ml-1 font-semibold text-slate-800">{{ order.customerName || '—' }}</span>
                    </div>
                    <div>
                      <span class="text-slate-500">Điện thoại:</span>
                      <a v-if="order.customerPhone" :href="`tel:${order.customerPhone}`" class="-my-3 ml-1 inline-flex min-h-[44px] items-center font-mono font-semibold text-blue-600 hover:underline">{{ order.customerPhone }}</a>
                      <span v-else class="ml-1 text-slate-400">—</span>
                    </div>
                    <div class="sm:col-span-2">
                      <span class="text-slate-500">Địa chỉ:</span>
                      <span class="ml-1 text-slate-700">{{ order.deliveryAddress || '—' }}</span>
                    </div>
                    <div>
                      <span class="text-slate-500">Tổng tiền:</span>
                      <span class="ml-1 font-mono font-bold text-slate-900">{{ formatCurrency(order.totalAmount) }}</span>
                    </div>
                    <div v-if="order.notes">
                      <span class="text-slate-500">Ghi chú khách:</span>
                      <span class="ml-1 text-slate-700">{{ order.notes }}</span>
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

                  <!-- Failure reason -->
                  <div v-if="order.status === 'FAILED'" class="mt-2 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
                    <span class="font-semibold">Giao thất bại.</span>
                    <span v-if="order.failureReason"> Lý do: {{ order.failureReason }}</span>
                  </div>
                  <div v-else-if="order.status === 'CANCELLED'" class="mt-2 rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 text-xs text-slate-600">
                    <span class="font-semibold">Đơn đã hủy.</span>
                    <span v-if="order.cancelReason"> Lý do: {{ order.cancelReason }}</span>
                  </div>

                  <!-- Reports of this order (compact) -->
                  <div v-if="reportsForOrder(order.id).length" class="mt-2 rounded-lg border border-emerald-200 bg-emerald-50/50 px-3 py-2 text-[11px] text-emerald-800 space-y-1">
                    <div v-for="rp in reportsForOrder(order.id)" :key="rp.id" class="flex flex-wrap gap-x-4 gap-y-0.5">
                      <span class="font-semibold">{{ rp.containerType }} x{{ rp.quantity }}</span>
                      <span>Thực thu: <span class="font-mono font-bold">{{ formatCurrency(rp.actualReceived) }}</span></span>
                      <span>Vỏ thu: {{ rp.emptyReturnedQty || 0 }}<template v-if="rp.damagedEmptyQty"> / {{ rp.damagedEmptyQty }} hỏng</template></span>
                      <span v-if="rp.paymentStatus">· {{ paymentMeta(rp.paymentStatus).label }}</span>
                    </div>
                  </div>
                </div>

                <!-- Actions -->
                <div class="flex flex-col gap-1.5 shrink-0 sm:w-44">
                  <template v-if="currentShift.status === 'IN_PROGRESS'">
                    <button
                      v-if="order.status === 'ASSIGNED'"
                      @click="acceptOrder(order)"
                      :disabled="processingId === order.id"
                      class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
                    >
                      {{ processingId === order.id ? 'Đang xử lý...' : 'Nhận đơn & bắt đầu giao' }}
                    </button>
                    <template v-if="order.status === 'DELIVERING'">
                      <button
                        @click="openCompleteModal(order, false)"
                        class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors"
                      >
                        Giao thành công
                      </button>
                      <button
                        @click="openFailModal(order)"
                        class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold rounded-lg transition-colors"
                      >
                        Giao thất bại
                      </button>
                    </template>
                  </template>

                  <span
                    v-if="order.status === 'COMPLETED'"
                    class="px-3 py-1.5 bg-emerald-50 text-emerald-700 text-xs font-semibold rounded-lg border border-emerald-200 text-center"
                  >
                    Đã giao thành công
                  </span>
                  <span
                    v-if="order.status === 'FAILED'"
                    class="px-3 py-1.5 bg-rose-50 text-rose-700 text-xs font-semibold rounded-lg border border-rose-200 text-center"
                  >
                    Giao thất bại
                  </span>
                  <button
                    v-if="currentShift.status === 'ADJUSTMENT_REQUESTED' && order.status === 'COMPLETED'"
                    @click="openCompleteModal(order, true)"
                    class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-amber-500 hover:bg-amber-600 text-white text-xs font-semibold rounded-lg transition-colors"
                  >
                    Điều chỉnh báo cáo
                  </button>
                  <span
                    v-if="currentShift.status === 'WAITING_CONFIRM'"
                    class="text-[10px] text-slate-400 italic text-center"
                  >
                    Xác nhận ca để giao đơn
                  </span>
                  <span
                    v-if="currentShift.status === 'SUBMITTED'"
                    class="text-[10px] text-slate-400 italic text-center"
                  >
                    Đang chờ admin duyệt
                  </span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- ===== End shift & submit report ===== -->
        <div
          v-if="currentShift.status === 'IN_PROGRESS' || currentShift.status === 'ADJUSTMENT_REQUESTED'"
          class="bg-white border border-slate-200 rounded-xl p-4 sm:p-5 shadow-2xs mb-5"
        >
          <h3 class="text-sm font-bold text-slate-900 mb-1">Kết thúc ca &amp; gửi báo cáo</h3>
          <p class="text-xs text-slate-500 mb-3">Kiểm tra lại số bình đã giao, vỏ thu hồi và tiền đã thu trước khi gửi báo cáo cho admin.</p>

          <div
            v-if="unfinishedOrders.length"
            class="mb-3 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800"
          >
            <span class="font-semibold">Chưa thể gửi báo cáo:</span>
            còn <span class="font-bold">{{ unfinishedOrders.length }}</span> đơn chưa có kết quả giao
            ({{ unfinishedOrders.map(o => o.orderCode).join(', ') }}). Vui lòng cập nhật đủ kết quả giao trước khi gửi báo cáo.
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-4 mb-3">
            <div class="rounded-lg border border-slate-200 bg-slate-50/60 p-3 text-xs space-y-1">
              <div class="flex justify-between"><span class="text-slate-500">Tổng đơn được giao:</span><span class="font-mono font-bold">{{ currentShift.totalOrders || 0 }}</span></div>
              <div class="flex justify-between"><span class="text-slate-500">Thành công / Thất bại:</span><span class="font-mono font-bold">{{ currentShift.successOrders || 0 }} / {{ currentShift.failedOrders || 0 }}</span></div>
              <div class="flex justify-between"><span class="text-slate-500">Bình gas đã giao:</span><span class="font-mono font-bold">{{ currentShift.totalDeliveredCylinders || 0 }}</span></div>
              <div class="flex justify-between"><span class="text-slate-500">Vỏ bình thu hồi:</span><span class="font-mono font-bold">{{ currentShift.totalEmptyReturned || 0 }}</span></div>
              <div class="flex justify-between"><span class="text-slate-500">Hàng còn lại:</span><span class="font-mono font-bold">{{ currentShift.totalRemainingQuantity || 0 }}</span></div>
              <div class="flex justify-between"><span class="text-slate-500">Tiền đã thu:</span><span class="font-mono font-bold text-blue-700">{{ formatCurrency(currentShift.totalMoneyCollected) }}</span></div>
            </div>
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Ghi chú cuối ca</label>
              <textarea
                v-model="reportNote"
                rows="5"
                class="w-full px-3 py-2 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800 resize-none"
                placeholder="Ghi chú và lý do phát sinh trong ca (nếu có)..."
              ></textarea>
            </div>
          </div>

          <div class="flex flex-col items-stretch gap-2 sm:flex-row sm:items-center sm:justify-end">
            <p
              v-if="reportBlockReason"
              id="report-block-reason"
              class="text-[11px] font-medium text-amber-700 sm:mr-2 sm:text-right"
            >
              {{ reportBlockReason }}
            </p>
            <button
              @click="submitReport"
              :disabled="!!reportBlockReason"
              :title="reportBlockReason || 'Gửi báo cáo cuối ca cho admin duyệt'"
              :aria-describedby="reportBlockReason ? 'report-block-reason' : undefined"
              class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
            >
              {{ submitting ? 'Đang gửi báo cáo...' : 'Kết thúc ca & gửi báo cáo' }}
            </button>
          </div>
        </div>

        <!-- ===== Report summary (submitted / adjustment / approved) ===== -->
        <div
          v-if="currentShift.status === 'SUBMITTED' || currentShift.status === 'ADJUSTMENT_REQUESTED'"
          class="bg-white border border-slate-200 rounded-xl p-4 sm:p-5 shadow-2xs mb-5"
        >
          <h3 class="text-sm font-bold text-slate-900 mb-3">Tổng hợp báo cáo đã gửi</h3>
          <div class="grid grid-cols-2 lg:grid-cols-4 gap-3 mb-4">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Đơn thành công</div>
              <div class="text-xl font-bold font-mono text-emerald-700">{{ currentShift.successOrders || 0 }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Đơn thất bại</div>
              <div class="text-xl font-bold font-mono text-rose-700">{{ currentShift.failedOrders || 0 }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Bình đã giao / vỏ thu</div>
              <div class="text-xl font-bold font-mono text-slate-900">{{ currentShift.totalDeliveredCylinders || 0 }} / {{ currentShift.totalEmptyReturned || 0 }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Tiền đã thu</div>
              <div class="text-lg font-bold font-mono text-blue-700">{{ formatCurrency(currentShift.totalMoneyCollected) }}</div>
            </div>
          </div>
          <div v-if="currentShift.reportNote" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Ghi chú báo cáo</div>
            <p class="text-slate-700 whitespace-pre-line">{{ currentShift.reportNote }}</p>
          </div>
        </div>
      </template>

      <!-- ===== Lịch sử ca giao hàng ===== -->
      <div class="mt-2">
        <div class="flex items-center justify-between mb-3">
          <h3 class="text-sm font-bold text-slate-900">{{ currentShift ? 'Ca giao hàng khác' : 'Ca giao hàng của tôi' }}</h3>
          <span class="text-[11px] text-slate-500">{{ historyShifts.length }} ca</span>
        </div>
        <div v-if="historyShifts.length === 0" class="text-center py-8 bg-white rounded-xl border border-slate-200 text-xs text-slate-400 italic">
          Chưa có ca giao hàng nào khác
        </div>
        <div v-else class="space-y-2.5">
          <div
            v-for="shift in historyShifts"
            :key="shift.id"
            class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs flex flex-col sm:flex-row sm:items-center justify-between gap-3"
          >
            <div class="min-w-0">
              <div class="flex flex-wrap items-center gap-2">
                <span class="font-mono font-bold text-slate-900 text-sm">{{ shift.code }}</span>
                <span class="inline-flex items-center gap-1.5 rounded border px-2 py-0.5 text-[10px] font-bold" :class="shiftMeta(shift).badge">
                  <span class="w-1.5 h-1.5 rounded-full" :class="shiftMeta(shift).dot"></span>
                  {{ shiftMeta(shift).short }}
                </span>
                <span class="text-[11px] text-slate-500">Ngày giao: {{ formatDate(shift.deliveryDate) }}</span>
              </div>
              <div class="mt-1 flex flex-wrap gap-x-4 gap-y-0.5 text-[11px] text-slate-600">
                <span>Đơn: {{ shift.totalOrders || 0 }} ({{ shift.successOrders || 0 }} thành công / {{ shift.failedOrders || 0 }} thất bại)</span>
                <span>Bình giao: {{ shift.totalDeliveredCylinders || 0 }}</span>
                <span>Vỏ thu: {{ shift.totalEmptyReturned || 0 }}</span>
                <span>Tiền thu: <span class="font-mono font-semibold">{{ formatCurrency(shift.totalMoneyCollected) }}</span></span>
              </div>
            </div>
            <button
              @click="openHistoryDetail(shift)"
              class="inline-flex min-h-[44px] items-center justify-center self-start px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors sm:self-auto"
            >
              Xem báo cáo
            </button>
          </div>
        </div>
      </div>
    </template>

    <!-- ===== Complete / Adjust order modal ===== -->
    <div
      v-if="completeModal.isOpen && completeModal.order"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      @click.self="completeModal.isOpen = false"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-lg max-h-[90vh] overflow-y-auto">
        <div class="flex items-center justify-between p-4 border-b border-slate-200">
          <h3 class="text-sm font-bold text-slate-900">
            {{ completeModal.adjustMode ? 'Điều Chỉnh Báo Cáo Giao Hàng' : 'Hoàn Thành Đơn Hàng' }}
          </h3>
          <button @click="completeModal.isOpen = false" class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg p-2 text-slate-400 hover:text-slate-600">
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <div class="p-4 space-y-4">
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

          <div v-if="completeModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
            {{ completeModal.error }}
          </div>

          <!-- Payment Status -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Trạng thái thanh toán</label>
            <div class="grid grid-cols-3 gap-2">
              <button
                v-for="ps in paymentOptions"
                :key="ps.value"
                type="button"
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
            <p class="text-[10px] text-slate-500 mt-1">Tổng đơn: {{ formatCurrency(completeModal.order.totalAmount) }}</p>
          </div>

          <div v-if="completeModal.form.paymentStatus === 'DEBT'" class="bg-rose-50 border border-rose-200 rounded-lg p-3">
            <p class="text-xs text-rose-700 font-semibold">Ghi nợ: Khách chưa thanh toán. Thực nhận = 0.</p>
          </div>
          <div v-if="completeModal.form.paymentStatus === 'TRANSFER'" class="bg-blue-50 border border-blue-200 rounded-lg p-3">
            <p class="text-xs text-blue-700 font-semibold">Chuyển khoản: Yêu cầu có biên lai để admin đối soát.</p>
          </div>

          <div v-if="completeModal.form.paymentStatus === 'TRANSFER'">
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Biên lai chuyển khoản *</label>
            <input
              v-model="completeModal.form.receiptUrl"
              type="text"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-sm focus:outline-none focus:border-slate-800"
              placeholder="Dán link ảnh biên lai hoặc URL..."
            />
          </div>

          <!-- Shell Collection -->
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500">Thu vỏ (theo loại)</label>
              <button type="button" @click="addShellReturn" class="inline-flex min-h-[44px] items-center px-1 text-[10px] font-semibold text-blue-600 hover:text-blue-800">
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
                  <option v-for="inv in availableShellTypes" :key="inv.id" :value="inv.id">
                    {{ inv.containerType }}
                  </option>
                  <option value="FOREIGN">🔄 Vỏ lạ (không có trong hệ thống)</option>
                </select>
                <button type="button" @click="removeShellReturn(idx)" class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg p-2 text-slate-400 hover:text-rose-500 transition-colors" title="Xóa">
                  <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                    <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
                  </svg>
                </button>
              </div>
              <div class="flex items-center gap-2 mt-2">
                <input v-model.number="shell.quantity" type="number" min="0" class="min-h-[44px] w-16 px-2 py-1.5 border border-slate-300 rounded-lg text-xs text-center focus:outline-none focus:border-slate-800" placeholder="Đạt" title="Vỏ đạt chuẩn" />
                <input v-model.number="shell.damagedQty" type="number" min="0" class="min-h-[44px] w-16 px-2 py-1.5 border border-slate-300 rounded-lg text-xs text-center focus:outline-none focus:border-slate-800" placeholder="Hỏng" title="Vỏ hỏng" />
                <div v-if="shell.isForeign" class="flex items-center gap-1">
                  <input v-model.number="shell.extraAmount" type="number" min="0" class="min-h-[44px] w-24 px-2 py-1.5 border border-amber-300 bg-amber-50 rounded-lg text-xs text-center focus:outline-none focus:border-amber-600" placeholder="Tiền bù" title="Tiền bù vỏ lạ" />
                  <span class="text-[10px] text-amber-600">₫ bù</span>
                </div>
              </div>
            </div>
            <div class="flex gap-4 text-[10px] text-slate-500 mt-1">
              <span>Cột 1: Vỏ đạt / Cột 2: Vỏ hỏng</span>
              <span v-if="hasForeignShell" class="text-amber-600">Cột 3: Tiền bù vỏ lạ</span>
            </div>
          </div>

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
            type="button"
            @click="completeModal.isOpen = false"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Hủy
          </button>
          <button
            type="button"
            @click="submitComplete"
            :disabled="completing"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
            :class="completeModal.adjustMode ? 'bg-amber-500 hover:bg-amber-600' : 'bg-emerald-600 hover:bg-emerald-700'"
          >
            {{ completing ? 'Đang xử lý...' : (completeModal.adjustMode ? 'Lưu điều chỉnh' : 'Xác nhận giao thành công') }}
          </button>
        </div>
      </div>
    </div>

    <!-- ===== Fail order modal ===== -->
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
            type="button"
            @click="failModal.isOpen = false"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Hủy
          </button>
          <button
            type="button"
            @click="submitFail"
            :disabled="failing"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-rose-600 hover:bg-rose-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            {{ failing ? 'Đang xử lý...' : 'Xác nhận giao thất bại' }}
          </button>
        </div>
      </div>
    </div>

    <!-- ===== History detail modal ===== -->
    <div
      v-if="historyDetail.isOpen && historyDetail.shift"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/40 p-4"
      @click.self="historyDetail.isOpen = false"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-3xl my-6">
        <div class="flex items-center justify-between p-4 border-b border-slate-200 bg-slate-50 rounded-t-2xl">
          <div class="flex flex-wrap items-center gap-2 min-w-0">
            <h3 class="font-mono font-bold text-slate-900 text-sm">{{ historyDetail.shift.code }}</h3>
            <span class="inline-flex items-center gap-1.5 rounded border px-2 py-0.5 text-[10px] font-bold" :class="shiftMeta(historyDetail.shift).badge">
              <span class="w-1.5 h-1.5 rounded-full" :class="shiftMeta(historyDetail.shift).dot"></span>
              {{ shiftMeta(historyDetail.shift).label }}
            </span>
          </div>
          <button @click="historyDetail.isOpen = false" class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg p-2 text-slate-400 hover:text-slate-600">
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>
        <div class="p-4 sm:p-5 space-y-4">
          <div class="flex flex-wrap gap-x-5 gap-y-1 text-xs text-slate-600">
            <span>Shipper: <span class="font-semibold text-slate-900">{{ historyDetail.shift.shipperName || '—' }}</span></span>
            <span>Ngày giao: <span class="font-semibold text-slate-900">{{ formatDate(historyDetail.shift.deliveryDate) }}</span></span>
            <span v-if="historyDetail.shift.reportedAt">Gửi báo cáo: <span class="font-mono">{{ formatDateTime(historyDetail.shift.reportedAt) }}</span></span>
            <span v-if="historyDetail.shift.approvedAt">Duyệt: <span class="font-mono">{{ formatDateTime(historyDetail.shift.approvedAt) }}</span></span>
          </div>

          <div class="grid grid-cols-2 lg:grid-cols-4 gap-3">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Tổng đơn</div>
              <div class="text-lg font-bold font-mono text-slate-900">{{ historyDetail.shift.totalOrders || 0 }}</div>
              <div class="text-[10px] text-slate-400">{{ historyDetail.shift.successOrders || 0 }} thành công · {{ historyDetail.shift.failedOrders || 0 }} thất bại</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Bình đã giao</div>
              <div class="text-lg font-bold font-mono text-slate-900">{{ historyDetail.shift.totalDeliveredCylinders || 0 }}</div>
              <div class="text-[10px] text-slate-400">Bàn giao: {{ historyDetail.shift.totalHandoverQuantity || 0 }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Vỏ thu hồi</div>
              <div class="text-lg font-bold font-mono text-slate-900">{{ historyDetail.shift.totalEmptyReturned || 0 }}</div>
              <div class="text-[10px] text-slate-400">Hỏng: {{ historyDetail.shift.totalDamagedEmpty || 0 }} · Còn lại: {{ historyDetail.shift.totalRemainingQuantity || 0 }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Tiền đã thu</div>
              <div class="text-base font-bold font-mono text-blue-700">{{ formatCurrency(historyDetail.shift.totalMoneyCollected) }}</div>
              <div class="text-[10px] text-slate-400">Tổng đơn: {{ formatCurrency(historyDetail.shift.totalOrderAmount) }}</div>
            </div>
          </div>

          <!-- Handover table -->
          <div class="rounded-lg border border-slate-200 overflow-hidden">
            <table class="w-full text-xs text-left">
              <thead class="bg-slate-50 text-[10px] uppercase tracking-wider text-slate-500 border-b border-slate-200">
                <tr>
                  <th class="py-2 px-3">Loại bình</th>
                  <th class="py-2 px-3 text-center">Bàn giao</th>
                  <th class="py-2 px-3 text-center">Đã giao</th>
                  <th class="py-2 px-3 text-center">Còn lại</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="item in historyDetail.shift.handoverItems || []" :key="item.inventoryId">
                  <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType }}</td>
                  <td class="py-2 px-3 text-center font-mono text-slate-700">{{ item.handoverQuantity }}</td>
                  <td class="py-2 px-3 text-center font-mono text-emerald-700 font-semibold">{{ item.deliveredQuantity }}</td>
                  <td class="py-2 px-3 text-center font-mono text-amber-700 font-semibold">{{ item.remainingQuantity }}</td>
                </tr>
              </tbody>
            </table>
          </div>

          <!-- Orders -->
          <div>
            <h4 class="text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-2">Đơn hàng trong ca</h4>
            <div class="space-y-2">
              <div v-for="order in historyDetail.shift.orders || []" :key="order.id" class="rounded-lg border border-slate-200 p-3 text-xs">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="font-mono font-bold text-slate-900">{{ order.orderCode }}</span>
                  <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border" :class="orderMeta(order.status).badge">{{ orderMeta(order.status).label }}</span>
                  <span class="text-slate-600">{{ order.customerName }}</span>
                  <span class="ml-auto font-mono font-bold text-slate-900">{{ formatCurrency(order.totalAmount) }}</span>
                </div>
                <div v-if="order.failureReason" class="mt-1 text-rose-600">Lý do thất bại: {{ order.failureReason }}</div>
              </div>
            </div>
          </div>

          <!-- Reports -->
          <div v-if="(historyDetail.shift.reports || []).length">
            <h4 class="text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-2">Phiếu báo cáo giao gas</h4>
            <div class="space-y-2">
              <div v-for="rp in historyDetail.shift.reports" :key="rp.id" class="rounded-lg border border-slate-200 p-3 text-xs">
                <div class="flex flex-wrap items-center gap-2">
                  <span class="font-mono font-bold text-slate-900">{{ rp.containerType }} x{{ rp.quantity }}</span>
                  <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border" :class="paymentMeta(rp.paymentStatus).badge">{{ paymentMeta(rp.paymentStatus).label }}</span>
                  <span class="text-slate-600">{{ rp.customerName }}</span>
                  <span class="ml-auto font-mono font-bold text-emerald-700">Thực thu: {{ formatCurrency(rp.actualReceived) }}</span>
                </div>
                <div class="mt-1 flex flex-wrap gap-x-4 text-[11px] text-slate-600">
                  <span>Thành tiền: <span class="font-mono">{{ formatCurrency(rp.total) }}</span></span>
                  <span>Vỏ thu: {{ rp.emptyReturnedQty || 0 }}<template v-if="rp.damagedEmptyQty"> / {{ rp.damagedEmptyQty }} hỏng</template></span>
                  <span v-if="rp.reportDate">Ngày: {{ formatDate(rp.reportDate) }}</span>
                </div>
                <p v-if="rp.notes" class="mt-1 text-slate-500 italic">{{ rp.notes }}</p>
              </div>
            </div>
          </div>

          <div v-if="historyDetail.shift.notes" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Ghi chú bàn giao</div>
            <p class="text-slate-700 whitespace-pre-line">{{ historyDetail.shift.notes }}</p>
          </div>
          <div v-if="historyDetail.shift.reportNote" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Ghi chú báo cáo</div>
            <p class="text-slate-700 whitespace-pre-line">{{ historyDetail.shift.reportNote }}</p>
          </div>
          <div v-if="historyDetail.shift.adjustmentReason" class="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">
            <span class="font-semibold">Admin yêu cầu điều chỉnh:</span> {{ historyDetail.shift.adjustmentReason }}
          </div>
        </div>
        <div class="flex justify-end p-4 border-t border-slate-200">
          <button
            @click="historyDetail.isOpen = false"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Đóng
          </button>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import customerOrderService, { CUSTOMER_ORDER_STATUS_META, PAYMENT_STATUS_META } from '../services/customerOrderService.js'
import deliveryShiftService, { DELIVERY_SHIFT_STATUS_META } from '../services/deliveryShiftService.js'
import inventoryService from '../services/inventoryService.js'

const loading = ref(false)
const actionLoading = ref(false)
const submitting = ref(false)
const completing = ref(false)
const failing = ref(false)
const processingId = ref(null)
const shifts = ref([])
const inventoryList = ref([])
const reportNote = ref('')

const toast = reactive({ message: '', type: 'success' })
let toastTimer = null

const paymentOptions = [
  { value: 'PAID', label: 'Đã thu tiền', activeClass: 'bg-emerald-600 border-emerald-600 text-white' },
  { value: 'DEBT', label: 'Ghi nợ', activeClass: 'bg-rose-600 border-rose-600 text-white' },
  { value: 'TRANSFER', label: 'Chuyển khoản', activeClass: 'bg-blue-600 border-blue-600 text-white' }
]

const completeModal = reactive({
  isOpen: false,
  order: null,
  adjustMode: false,
  error: '',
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

const historyDetail = reactive({ isOpen: false, shift: null })

/** Ca đang mở (chưa được admin duyệt) */
const currentShift = computed(() =>
  shifts.value.find(s => s.status !== 'APPROVED') || null
)

/** Các ca còn lại (lịch sử) */
const historyShifts = computed(() =>
  shifts.value.filter(s => !currentShift.value || s.id !== currentShift.value.id)
)

/** Đơn chưa có kết quả giao trong ca hiện tại */
const unfinishedOrders = computed(() => {
  const orders = currentShift.value?.orders || []
  const terminal = ['COMPLETED', 'FAILED', 'CANCELLED']
  return orders.filter(o => !terminal.includes(o.status))
})

/** Lý do khóa nút gửi báo cáo cuối ca (rỗng nếu đủ điều kiện gửi) */
const reportBlockReason = computed(() => {
  const shift = currentShift.value
  if (!shift) return 'Không có ca giao hàng đang mở'
  if (submitting.value) return 'Đang gửi báo cáo...'
  if (shift.status !== 'IN_PROGRESS' && shift.status !== 'ADJUSTMENT_REQUESTED') {
    return 'Ca giao hàng không ở trạng thái có thể gửi báo cáo'
  }
  if (unfinishedOrders.value.length > 0) {
    const codes = unfinishedOrders.value.map(o => o.orderCode).join(', ')
    return `Còn ${unfinishedOrders.value.length} đơn chưa có kết quả giao (${codes})`
  }
  return ''
})

const availableShellTypes = computed(() => inventoryList.value)

const hasForeignShell = computed(() =>
  completeModal.form.shellReturns.some(s => s.isForeign)
)

function shiftMeta(shift) {
  return DELIVERY_SHIFT_STATUS_META[shift?.status] || {
    label: shift?.statusLabel || shift?.status || '—',
    short: shift?.statusLabel || shift?.status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200',
    dot: 'bg-slate-400'
  }
}

function orderMeta(status) {
  return CUSTOMER_ORDER_STATUS_META[status] || {
    label: status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

function paymentMeta(status) {
  return PAYMENT_STATUS_META[status] || {
    label: status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

function reportsForOrder(orderId) {
  return (currentShift.value?.reports || []).filter(r => r.customerOrderId === orderId)
}

function formatCurrency(value) {
  if (value == null) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(value)
}

function formatDate(dateStr) {
  if (!dateStr) return '—'
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return dateStr
  return d.toLocaleDateString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric' })
}

function formatDateTime(dateStr) {
  if (!dateStr) return '—'
  const d = new Date(dateStr)
  if (Number.isNaN(d.getTime())) return dateStr
  return d.toLocaleString('vi-VN', { day: '2-digit', month: '2-digit', year: 'numeric', hour: '2-digit', minute: '2-digit' })
}

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.message = '' }, 4000)
}

function replaceShift(updated) {
  if (!updated) return
  const idx = shifts.value.findIndex(s => s.id === updated.id)
  if (idx >= 0) shifts.value[idx] = updated
  else shifts.value.unshift(updated)
}

async function loadShifts() {
  loading.value = true
  try {
    shifts.value = await deliveryShiftService.getMyShifts()
    if (currentShift.value && !reportNote.value && currentShift.value.reportNote && currentShift.value.status === 'ADJUSTMENT_REQUESTED') {
      reportNote.value = currentShift.value.reportNote
    }
  } catch (err) {
    showToast(err?.response?.data?.message || err.message || 'Không tải được ca giao hàng', 'error')
  } finally {
    loading.value = false
  }
}

async function loadInventories() {
  try {
    const result = await inventoryService.getInventories()
    inventoryList.value = result?.data || result || []
  } catch (err) {
    console.warn('Không tải được danh mục tồn kho:', err?.message || err)
  }
}

async function confirmShift() {
  if (!currentShift.value || actionLoading.value) return
  actionLoading.value = true
  try {
    const updated = await deliveryShiftService.confirmShift(currentShift.value.id)
    replaceShift(updated)
    showToast(`Đã xác nhận nhận ca giao hàng ${updated.code || ''}`)
  } catch (err) {
    showToast(err?.response?.data?.message || err.message || 'Không xác nhận được ca giao hàng', 'error')
  } finally {
    actionLoading.value = false
  }
}

async function acceptOrder(order) {
  if (!order || processingId.value) return
  processingId.value = order.id
  try {
    await customerOrderService.acceptOrder(order.id)
    showToast(`Đã nhận đơn ${order.orderCode}, bắt đầu giao hàng`)
    await loadShifts()
  } catch (err) {
    showToast(err?.response?.data?.message || err.message || 'Không nhận được đơn hàng', 'error')
  } finally {
    processingId.value = null
  }
}

function buildForm(order, adjustMode) {
  let paymentStatus = 'PAID'
  let actualReceived = order.totalAmount || 0
  let receiptUrl = ''
  let notes = ''
  let shellReturns = []

  if (adjustMode) {
    const reps = reportsForOrder(order.id)
    if (reps.length) {
      const first = reps[0]
      paymentStatus = first.paymentStatus || 'PAID'
      actualReceived = first.actualReceived || 0
      receiptUrl = first.receiptUrl || ''
      notes = first.notes || ''
      const grouped = {}
      reps.forEach(r => {
        if (!r.inventoryId) return
        if (!grouped[r.inventoryId]) {
          grouped[r.inventoryId] = { inventoryId: r.inventoryId, isForeign: false, extraAmount: 0, quantity: 0, damagedQty: 0 }
        }
        grouped[r.inventoryId].quantity += Number(r.emptyReturnedQty) || 0
        grouped[r.inventoryId].damagedQty += Number(r.damagedEmptyQty) || 0
      })
      shellReturns = Object.values(grouped).filter(s => s.quantity > 0 || s.damagedQty > 0)
    }
  }

  return { paymentStatus, actualReceived, receiptUrl, shellReturns, notes }
}

function openCompleteModal(order, adjustMode = false) {
  completeModal.order = order
  completeModal.adjustMode = adjustMode
  completeModal.error = ''
  completeModal.form = buildForm(order, adjustMode)
  completeModal.isOpen = true
}

function selectPaymentStatus(status) {
  completeModal.form.paymentStatus = status
  if (status === 'DEBT' || status === 'TRANSFER') {
    completeModal.form.actualReceived = 0
  } else if (status === 'PAID') {
    completeModal.form.actualReceived = completeModal.order?.totalAmount || 0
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
  if (!completeModal.order || completing.value) return
  const form = completeModal.form

  if (form.paymentStatus === 'TRANSFER' && (!form.receiptUrl || !form.receiptUrl.trim())) {
    completeModal.error = 'Chuyển khoản bắt buộc phải có biên lai'
    return
  }
  if (form.paymentStatus === 'PAID' && (form.actualReceived == null || Number(form.actualReceived) < 0)) {
    completeModal.error = 'Số tiền thực nhận không hợp lệ'
    return
  }

  const validShellReturns = form.shellReturns
    .filter(s => (s.inventoryId || s.isForeign) && ((Number(s.quantity) || 0) > 0 || (Number(s.damagedQty) || 0) > 0))
    .map(s => ({
      inventoryId: s.isForeign ? null : s.inventoryId,
      isForeign: s.isForeign || false,
      extraAmount: s.isForeign ? (Number(s.extraAmount) || 0) : 0,
      quantity: Number(s.quantity) || 0,
      damagedQty: Number(s.damagedQty) || 0
    }))

  const payload = {
    paymentStatus: form.paymentStatus,
    actualReceived: form.paymentStatus === 'PAID' ? (Number(form.actualReceived) || 0) : 0,
    receiptUrl: form.receiptUrl ? form.receiptUrl.trim() : null,
    shellReturns: validShellReturns,
    notes: form.notes ? form.notes.trim() : null
  }

  completing.value = true
  completeModal.error = ''
  try {
    if (completeModal.adjustMode) {
      await deliveryShiftService.adjustOrderDelivery(currentShift.value.id, completeModal.order.id, payload)
      showToast(`Đã điều chỉnh báo cáo giao hàng đơn ${completeModal.order.orderCode}`)
    } else {
      await customerOrderService.completeOrder(completeModal.order.id, payload)
      showToast(`Đã giao thành công đơn ${completeModal.order.orderCode}`)
    }
    completeModal.isOpen = false
    await loadShifts()
  } catch (err) {
    completeModal.error = err?.response?.data?.message || err.message || 'Không lưu được kết quả giao hàng'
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
    showToast(`Đã ghi nhận giao thất bại đơn ${failModal.order.orderCode}`)
    failModal.isOpen = false
    await loadShifts()
  } catch (err) {
    failModal.error = err?.response?.data?.message || err.message || 'Không cập nhật được kết quả giao hàng'
  } finally {
    failing.value = false
  }
}

async function submitReport() {
  if (!currentShift.value || submitting.value) return
  if (unfinishedOrders.value.length > 0) {
    showToast('Còn đơn chưa cập nhật kết quả giao, không thể gửi báo cáo', 'error')
    return
  }
  const confirmed = window.confirm(
    `Kết thúc ca ${currentShift.value.code} và gửi báo cáo cho admin?\n` +
    `Thành công: ${currentShift.value.successOrders || 0} · Thất bại: ${currentShift.value.failedOrders || 0}\n` +
    `Bình đã giao: ${currentShift.value.totalDeliveredCylinders || 0} · Vỏ thu: ${currentShift.value.totalEmptyReturned || 0}\n` +
    `Tiền đã thu: ${formatCurrency(currentShift.value.totalMoneyCollected)}`
  )
  if (!confirmed) return
  submitting.value = true
  try {
    const updated = await deliveryShiftService.submitReport(currentShift.value.id, reportNote.value ? reportNote.value.trim() : null)
    replaceShift(updated)
    showToast('Đã gửi báo cáo ca giao hàng cho admin')
  } catch (err) {
    showToast(err?.response?.data?.message || err.message || 'Không gửi được báo cáo', 'error')
  } finally {
    submitting.value = false
  }
}

async function openHistoryDetail(shift) {
  historyDetail.shift = shift
  historyDetail.isOpen = true
  try {
    const fresh = await deliveryShiftService.getMyShiftById(shift.id)
    if (fresh) {
      historyDetail.shift = fresh
      replaceShift(fresh)
    }
  } catch (err) {
    console.warn('Không tải được chi tiết ca:', err?.message || err)
  }
}

onMounted(() => {
  loadShifts()
  loadInventories()
})
</script>
