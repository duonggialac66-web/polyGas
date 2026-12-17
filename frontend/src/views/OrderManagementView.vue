<template>
  <EmployeeLayout :wide="true" @refresh="loadAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Điều Phối Đơn Đặt Gas</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">
            Đơn Online
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Tiếp nhận đơn từ cổng khách hàng, phân công shipper và chốt giao gas</p>
      </div>

      <div class="flex items-center gap-2 self-start sm:self-auto">
        <button
          @click="openCreateModal"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors"
        >
          <ShopIcon name="package" size="sm" />
          <span>Tạo đơn</span>
        </button>
        <button
          @click="loadAll"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
        >
          <ShopIcon name="road" size="sm" />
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

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Đơn Trong Bộ Lọc</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ stats.total }} <span class="text-xs font-normal text-slate-500">đơn</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">
          {{ stats.bottles }} bình · {{ formatCurrency(stats.filteredAmount) }}
        </div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Chờ Cập Nhật Giá</div>
        <div class="text-2xl font-bold font-mono text-amber-700">
          {{ stats.pending }} <span class="text-xs font-normal text-slate-500">đơn</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Cần tiếp nhận trong hôm nay</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-blue-700 uppercase mb-1">Đang Giao</div>
        <div class="text-2xl font-bold font-mono text-blue-700">
          {{ stats.onTheWay }} <span class="text-xs font-normal text-slate-500">đơn</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">{{ stats.assigned }} đã phân công · {{ stats.delivering }} trên đường</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Doanh Thu Đã Giao</div>
        <div class="text-xl font-bold font-mono text-emerald-700">
          {{ formatCurrency(stats.completedAmount) }}
        </div>
        <div class="text-[10px] text-slate-400 mt-1">{{ stats.completed }} đơn hoàn thành</div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white rounded-xl border border-slate-200 mb-4 shadow-2xs overflow-hidden">
      <div class="flex items-center gap-1 px-2.5 pt-2.5 pb-2 overflow-x-auto whitespace-nowrap">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          @click="filters.status = tab.value"
          class="px-3 py-1 rounded-md text-[11px] font-semibold border transition-colors"
          :class="filters.status === tab.value
            ? 'bg-slate-900 text-white border-slate-900'
            : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
        >
          {{ tab.label }}
          <span
            class="ml-1 font-mono text-[10px]"
            :class="filters.status === tab.value ? 'text-slate-300' : 'text-slate-400'"
          >{{ countByStatus(tab.value) }}</span>
        </button>
      </div>

      <div class="flex flex-wrap items-end gap-2 px-2.5 pb-2.5 pt-2 border-t border-slate-100">
        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Từ ngày</span>
          <input
            v-model="filters.fromDate"
            type="date"
            class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
          />
        </label>

        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Đến ngày</span>
          <input
            v-model="filters.toDate"
            type="date"
            class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
          />
        </label>

        <label class="flex flex-col gap-1 min-w-[200px] flex-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Khách hàng / mã đơn</span>
          <input
            v-model="filters.keyword"
            type="text"
            placeholder="Tên khách, số điện thoại hoặc mã đơn..."
            class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
          />
        </label>

        <button
          v-if="hasFilter"
          @click="clearFilters"
          class="px-2.5 py-1.5 text-[11px] font-semibold text-slate-600 hover:text-slate-900 border border-slate-200 hover:bg-slate-50 rounded-lg transition-colors"
        >
          Xoá lọc
        </button>

        <span class="ml-auto text-[11px] text-slate-500 font-medium pb-1.5">
          {{ filteredOrders.length }} / {{ orders.length }} đơn
        </span>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải đơn đặt gas...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="filteredOrders.length === 0" class="text-center py-14 bg-white rounded-xl border border-dashed border-slate-300">
      <div class="w-10 h-10 rounded-full bg-slate-100 flex items-center justify-center mx-auto mb-3">
        <ShopIcon name="package" size="md" class="text-slate-400" />
      </div>
      <p class="text-sm font-semibold text-slate-700">
        {{ orders.length === 0 ? 'Chưa có đơn đặt gas nào' : 'Không có đơn khớp bộ lọc' }}
      </p>
      <p class="text-xs text-slate-500 mt-1">
        {{ orders.length === 0
          ? 'Đơn khách đặt trên cổng /shop sẽ xuất hiện tại đây ngay khi gửi.'
          : 'Thử đổi trạng thái, khoảng ngày hoặc từ khoá tìm kiếm.' }}
      </p>
    </div>

    <!-- Table -->
    <div v-else class="bg-white rounded-xl border border-slate-200 shadow-2xs overflow-x-auto">
      <table class="w-full text-xs text-left">
        <thead class="bg-slate-50 text-[10px] uppercase tracking-wider text-slate-500 border-b border-slate-200">
          <tr>
            <th class="py-2.5 px-4">Mã Đơn</th>
            <th class="py-2.5 px-4">Khách Hàng</th>
            <th class="py-2.5 px-4">Địa Chỉ Giao</th>
            <th class="py-2.5 px-4 text-center">Số Bình</th>
            <th class="py-2.5 px-4 text-right">Tổng Tiền</th>
            <th class="py-2.5 px-4">Shipper</th>
            <th class="py-2.5 px-4">Trạng Thái</th>
            <th class="py-2.5 px-4">Đặt Lúc</th>
            <th class="py-2.5 px-4 text-right">Thao Tác</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="order in filteredOrders" :key="order.id" class="hover:bg-slate-50/70 transition-colors">
            <td class="py-3 px-4">
              <button @click="openDetail(order)" class="font-mono font-bold text-slate-900 hover:underline">
                {{ order.orderCode }}
              </button>
              <div class="text-[10px] text-slate-400 mt-0.5">{{ order.items?.length || 0 }} mặt hàng</div>
            </td>

            <td class="py-3 px-4">
              <div class="font-semibold text-slate-800">{{ order.customerName || '—' }}</div>
              <div class="text-[11px] text-slate-500 font-mono">{{ order.customerPhone || '—' }}</div>
            </td>

            <td class="py-3 px-4 max-w-[220px]">
              <span class="line-clamp-2 text-slate-600">{{ order.deliveryAddress || '—' }}</span>
            </td>

            <td class="py-3 px-4 text-center font-mono font-semibold text-slate-700">{{ bottlesOf(order) }}</td>

            <td class="py-3 px-4 text-right font-mono font-bold text-slate-900">
              {{ order.totalAmount ? formatCurrency(order.totalAmount) : '—' }}
            </td>

            <td class="py-3 px-4">
              <span v-if="order.assignedEmployeeName" class="text-slate-700 font-medium">{{ order.assignedEmployeeName }}</span>
              <span v-else class="text-[11px] text-slate-400 italic">Chưa phân công</span>
            </td>

            <td class="py-3 px-4">
              <span class="inline-flex items-center gap-1.5 rounded border px-2 py-0.5 text-[10px] font-bold" :class="orderStatusMeta(order.status).badge">
                <span class="w-1.5 h-1.5 rounded-full" :class="orderStatusMeta(order.status).dot"></span>
                {{ orderStatusMeta(order.status).short }}
              </span>
            </td>

            <td class="py-3 px-4 text-[11px] text-slate-500 font-mono whitespace-nowrap">
              {{ formatDateTime(order.createdAt) }}
            </td>

            <td class="py-3 px-4">
              <div class="flex items-center justify-end gap-1 whitespace-nowrap">
                <button
                  v-if="['QUOTE_REQUESTED', 'PENDING'].includes(order.status)"
                  @click="openQuoteModal(order)"
                  :disabled="savingId === order.id"
                  class="px-2 py-1 text-[11px] font-semibold text-violet-700 hover:bg-violet-50 border border-violet-200 rounded transition-colors disabled:opacity-50"
                >
                  Cập nhật giá
                </button>
                <button
                  v-if="['PENDING', 'CONFIRMED', 'FAILED'].includes(order.status)"
                  @click="openAssign(order)"
                  :disabled="savingId === order.id"
                  class="px-2 py-1 text-[11px] font-semibold text-indigo-700 hover:bg-indigo-50 border border-indigo-200 rounded transition-colors disabled:opacity-50"
                >
                  Phân công
                </button>
                <button
                  v-if="order.status === 'ASSIGNED'"
                  @click="changeStatus(order, { status: 'DELIVERING' })"
                  :disabled="savingId === order.id"
                  class="px-2 py-1 text-[11px] font-semibold text-blue-700 hover:bg-blue-50 border border-blue-200 rounded transition-colors disabled:opacity-50"
                >
                  Bắt đầu giao
                </button>
                <button
                  @click="openDetail(order)"
                  class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
                >
                  Chi tiết
                </button>
              </div>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- ===== Detail Modal ===== -->
    <div
      v-if="detail.isOpen && detail.order"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="detail.isOpen = false"
    >
      <div class="bg-white w-full max-w-2xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div class="flex items-center gap-2 min-w-0">
            <h3 class="text-sm font-bold text-slate-900 font-mono truncate">{{ detail.order.orderCode }}</h3>
            <span class="shrink-0 inline-flex items-center gap-1.5 rounded border px-2 py-0.5 text-[10px] font-bold" :class="orderStatusMeta(detail.order.status).badge">
              <span class="w-1.5 h-1.5 rounded-full" :class="orderStatusMeta(detail.order.status).dot"></span>
              {{ orderStatusMeta(detail.order.status).label }}
            </span>
          </div>
          <button @click="detail.isOpen = false" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <div class="p-5 space-y-4">
          <!-- Thông tin khách -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Khách Hàng</div>
              <div class="font-semibold text-slate-900">{{ detail.order.customerName || '—' }}</div>
              <div class="text-slate-500 font-mono mt-0.5">{{ detail.order.customerPhone || '—' }}</div>
              <div class="text-[11px] text-slate-500 mt-1">Hạng: <span class="font-semibold text-slate-700">{{ detail.order.customerTier || 'Thường' }}</span></div>
            </div>

            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Giao Hàng</div>
              <div class="text-slate-700 leading-relaxed">{{ detail.order.deliveryAddress || '—' }}</div>
              <div class="text-[11px] mt-1">
                <span class="text-slate-500">Shipper:</span>
                <span v-if="detail.order.assignedEmployeeName" class="font-semibold text-slate-800">{{ detail.order.assignedEmployeeName }}</span>
                <span v-else class="text-slate-400 italic">Chưa phân công</span>
              </div>
              <div v-if="detail.order.latitude && detail.order.longitude" class="text-[10px] text-slate-400 font-mono mt-1">
                GPS: {{ detail.order.latitude }}, {{ detail.order.longitude }}
              </div>
            </div>
          </div>

          <div class="flex flex-wrap gap-x-6 gap-y-1 text-[11px] text-slate-500">
            <span>Đặt lúc: <span class="font-mono text-slate-700">{{ formatDateTime(detail.order.createdAt) }}</span></span>
            <span>Cập nhật: <span class="font-mono text-slate-700">{{ formatDateTime(detail.order.updatedAt) }}</span></span>
          </div>

          <div v-if="detail.order.notes" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Ghi Chú Của Khách</div>
            <p class="text-slate-700 whitespace-pre-line">{{ detail.order.notes }}</p>
          </div>

          <!-- Thanh toán và biên lai chuyển khoản -->
          <div
            v-if="detail.reportsLoading"
            class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs text-slate-500"
          >
            Đang tải thông tin thanh toán...
          </div>
          <div
            v-else-if="detail.reports.length"
            class="rounded-lg border border-slate-200 p-3"
          >
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-2">
              Thanh Toán &amp; Biên Lai
            </div>
            <div class="space-y-2">
              <div
                v-for="report in detail.reports"
                :key="report.id"
                class="flex flex-wrap items-center justify-between gap-3 rounded-lg bg-slate-50 px-3 py-2"
              >
                <div class="text-xs text-slate-700">
                  <div class="flex flex-wrap items-center gap-x-2 gap-y-0.5">
                    <span class="font-semibold">{{ paymentStatusLabel(report.paymentStatus) }}</span>
                    <span class="text-slate-400">·</span>
                    Thực thu:
                    <span class="font-mono font-bold text-slate-900">{{ formatCurrency(report.actualReceived) }}</span>
                    <span v-if="reportRemainingDebt(report) > 0" class="text-rose-600 font-semibold">
                      · Còn nợ: <span class="font-mono">{{ formatCurrency(reportRemainingDebt(report)) }}</span>
                    </span>
                  </div>
                  <div
                    v-if="(report.cashReceived || 0) > 0 || (report.transferReceived || 0) > 0"
                    class="mt-0.5 text-[11px] text-slate-500"
                  >
                    Tiền mặt: <span class="font-mono">{{ formatCurrency(report.cashReceived || 0) }}</span>
                    <span class="mx-1">·</span>
                    Chuyển khoản: <span class="font-mono">{{ formatCurrency(report.transferReceived || 0) }}</span>
                  </div>
                </div>
                <a
                  v-if="report.receiptUrl"
                  :href="resolveImageUrl(report.receiptUrl)"
                  target="_blank"
                  rel="noopener"
                  class="inline-flex items-center gap-1.5 rounded-lg border border-blue-200 bg-white px-2.5 py-1.5 text-xs font-semibold text-blue-700 hover:bg-blue-50"
                >
                  Xem biên lai chuyển khoản
                </a>
              </div>
            </div>
          </div>

          <div v-if="detail.order.status === 'CANCELLED'" class="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">
            <span class="font-semibold">Đơn đã huỷ.</span>
            <span v-if="detail.order.cancelReason"> Lý do: {{ detail.order.cancelReason }}</span>
          </div>

          <div v-else-if="detail.order.status === 'REJECTED'" class="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">
            <span class="font-semibold">Khách hàng đã từ chối báo giá.</span>
          </div>

          <div v-else-if="detail.order.status === 'FAILED'" class="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">
            <span class="font-semibold">Giao hàng thất bại.</span>
            Có thể phân công lại shipper hoặc huỷ đơn.
          </div>

          <!-- Tiến trình -->
          <div v-else class="rounded-lg border border-slate-200 p-3">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-2">Tiến Trình Giao Gas</div>
            <ol class="flex items-center">
              <li v-for="(step, index) in progressFor(detail.order)" :key="step.value" class="flex flex-1 items-center last:flex-none">
                <div class="flex flex-col items-center gap-1">
                  <span
                    class="w-6 h-6 rounded-full flex items-center justify-center text-[10px] font-bold border"
                    :class="step.reached ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-400 border-slate-300'"
                  >
                    <ShopIcon v-if="step.reached" name="check" size="sm" />
                    <template v-else>{{ index + 1 }}</template>
                  </span>
                  <span class="text-[10px] font-semibold" :class="step.reached ? 'text-slate-800' : 'text-slate-400'">{{ step.label }}</span>
                </div>
                <span
                  v-if="index < progressFor(detail.order).length - 1"
                  class="mx-2 mb-4 h-0.5 flex-1 rounded-full"
                  :class="step.reached ? 'bg-slate-800/40' : 'bg-slate-200'"
                ></span>
              </li>
            </ol>
          </div>

          <!-- Mặt hàng -->
          <div class="rounded-lg border border-slate-200 overflow-hidden">
            <table class="w-full text-xs text-left">
              <thead class="bg-slate-50 text-[10px] uppercase tracking-wider text-slate-500 border-b border-slate-200">
                <tr>
                  <th class="py-2 px-3">Loại Bình</th>
                  <th class="py-2 px-3 text-center">SL</th>
                  <th class="py-2 px-3 text-right">Đơn Giá</th>
                  <th class="py-2 px-3 text-right">Thành Tiền</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="item in detail.order.items || []" :key="item.id">
                  <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType || '—' }}</td>
                  <td class="py-2 px-3 text-center font-mono text-slate-700">{{ item.quantity }}</td>
                  <td class="py-2 px-3 text-right font-mono text-slate-600">{{ item.unitPrice ? formatCurrency(item.unitPrice) : 'Chờ báo giá' }}</td>
                  <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">{{ item.subtotal ? formatCurrency(item.subtotal) : '—' }}</td>
                </tr>
                <tr v-if="!(detail.order.items || []).length">
                  <td colspan="4" class="py-3 px-3 text-center text-[11px] text-slate-400 italic">Đơn chưa có mặt hàng</td>
                </tr>
              </tbody>
              <tfoot class="bg-slate-50 border-t border-slate-200">
                <tr>
                  <td colspan="3" class="py-2 px-3 text-right text-[11px] font-semibold text-slate-600">Tổng cộng</td>
                  <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">{{ formatCurrency(detail.order.totalAmount) }}</td>
                </tr>
              </tfoot>
            </table>
          </div>
        </div>

        <div class="px-5 py-3.5 border-t border-slate-200 bg-slate-50 flex flex-wrap items-center justify-end gap-2">
          <template v-if="!isTerminal(detail.order.status)">
            <button
              v-if="['QUOTE_REQUESTED', 'PENDING'].includes(detail.order.status)"
              @click="openQuoteModal(detail.order)"
              :disabled="savingId === detail.order.id"
              class="px-3 py-1.5 bg-violet-600 hover:bg-violet-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
            >
              Cập Nhật Giá
            </button>
            <button
              v-if="['PENDING', 'CONFIRMED', 'FAILED'].includes(detail.order.status)"
              @click="openAssign(detail.order)"
              :disabled="savingId === detail.order.id"
              class="px-3 py-1.5 bg-white hover:bg-indigo-50 border border-indigo-200 text-indigo-700 text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
            >
              {{ detail.order.assignedEmployeeId ? 'Đổi Shipper' : 'Phân Công Shipper' }}
            </button>
            <button
              v-if="detail.order.status === 'ASSIGNED'"
              @click="changeStatus(detail.order, { status: 'DELIVERING' })"
              :disabled="savingId === detail.order.id"
              class="px-3 py-1.5 bg-blue-600 hover:bg-blue-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
            >
              Bắt Đầu Giao
            </button>
            <button
              @click="openCancel(detail.order)"
              :disabled="savingId === detail.order.id"
              class="px-3 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
            >
              Huỷ Đơn
            </button>
          </template>
          <button
            v-if="detail.order.status === 'QUOTE_REQUESTED' || detail.order.status === 'PENDING' || detail.order.status === 'CANCELLED'"
            @click="removeOrder(detail.order)"
            :disabled="savingId === detail.order.id"
            class="px-3 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            Xoá Đơn
          </button>
          <button
            @click="detail.isOpen = false"
            class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
          >
            Đóng
          </button>
        </div>
      </div>
    </div>

    <!-- ===== Assign Modal ===== -->
    <div
      v-if="assignModal.isOpen && assignModal.order"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="assignModal.isOpen = false"
    >
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Phân Công Shipper</h3>
          <button @click="assignModal.isOpen = false" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitAssign" class="p-5 space-y-4 text-xs">
          <div class="rounded-lg border border-slate-200 bg-slate-50 p-3">
            <div class="font-mono font-bold text-slate-900">{{ assignModal.order.orderCode }}</div>
            <div class="text-slate-600 mt-0.5">{{ assignModal.order.customerName }} · {{ assignModal.order.customerPhone }}</div>
            <div class="text-[11px] text-slate-500 mt-1 line-clamp-2">{{ assignModal.order.deliveryAddress }}</div>
            <div class="text-[11px] mt-1 text-slate-600">
              {{ bottlesOf(assignModal.order) }} bình · <span class="font-mono font-semibold">{{ formatCurrency(assignModal.order.totalAmount) }}</span>
            </div>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Nhân Viên Giao Hàng <span class="text-rose-500">*</span></label>
            <select
              v-model="assignModal.employeeId"
              :class="[
                'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                assignModal.error ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            >
              <option value="">— Chọn shipper đang hoạt động —</option>
              <option v-for="emp in staff" :key="emp.id" :value="emp.id">
                {{ emp.name }}{{ emp.phone ? ' · ' + emp.phone : '' }}
              </option>
            </select>
            <p v-if="assignModal.error" class="text-rose-600 mt-1 font-medium">{{ assignModal.error }}</p>
            <p v-if="!staff.length" class="text-amber-700 bg-amber-50 border border-amber-200 rounded p-2 mt-2">
              Chưa có nhân viên nào có vai trò giao hàng (SHIPPER). Vào màn hình <span class="font-semibold">Vai Trò</span> để gán vai trò SHIPPER cho nhân viên.
            </p>
          </div>

          <div class="flex items-center justify-end gap-2 pt-1">
            <button
              type="button"
              @click="assignModal.isOpen = false"
              class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
            >
              Đóng
            </button>
            <button
              type="submit"
              :disabled="savingId === assignModal.order.id"
              class="px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white text-xs font-semibold rounded-lg transition-colors"
            >
              {{ savingId === assignModal.order.id ? 'Đang lưu...' : 'Giao Cho Shipper' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Cancel Modal ===== -->
    <div
      v-if="cancelModal.isOpen && cancelModal.order"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="cancelModal.isOpen = false"
    >
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Huỷ Đơn Đặt Gas</h3>
          <button @click="cancelModal.isOpen = false" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitCancel" class="p-5 space-y-4 text-xs">
          <div class="rounded-lg border border-rose-200 bg-rose-50 p-3 text-rose-700">
            <div class="font-mono font-bold">{{ cancelModal.order.orderCode }}</div>
            <div class="mt-0.5">{{ cancelModal.order.customerName }} · {{ formatCurrency(cancelModal.order.totalAmount) }}</div>
            <p class="mt-1 text-[11px]">Khách hàng sẽ nhận thông báo kèm lý do huỷ. Đơn đã huỷ không thể mở lại.</p>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Lý Do Huỷ <span class="text-rose-500">*</span></label>
            <textarea
              v-model="cancelModal.reason"
              rows="3"
              placeholder="Ví dụ: Khách đổi sang loại bình khác, hết hàng, khách không nghe máy..."
              :class="[
                'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors',
                cancelModal.error ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            ></textarea>
            <p v-if="cancelModal.error" class="text-rose-600 mt-1 font-medium">{{ cancelModal.error }}</p>
          </div>

          <div class="flex items-center justify-end gap-2 pt-1">
            <button
              type="button"
              @click="cancelModal.isOpen = false"
              class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
            >
              Giữ Đơn
            </button>
            <button
              type="submit"
              :disabled="savingId === cancelModal.order.id"
              class="px-3.5 py-1.5 bg-rose-600 hover:bg-rose-700 disabled:opacity-50 text-white text-xs font-semibold rounded-lg transition-colors"
            >
              {{ savingId === cancelModal.order.id ? 'Đang huỷ...' : 'Xác Nhận Huỷ' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Quote Modal ===== -->
    <div
      v-if="quoteModal.isOpen && quoteModal.order"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="quoteModal.isOpen = false"
    >
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div class="flex items-center gap-2">
            <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Cập Nhật Giá Đơn {{ quoteModal.order.orderCode }}</h3>
          </div>
          <button @click="quoteModal.isOpen = false" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitQuote" class="p-5 space-y-4 text-xs">
          <div class="rounded-lg border border-slate-200 bg-slate-50 p-3">
            <div class="font-semibold text-slate-800">{{ quoteModal.order.customerName }}</div>
            <div class="text-[11px] text-slate-500 mt-0.5">{{ quoteModal.order.deliveryAddress }}</div>
          </div>

          <div class="rounded-lg border border-slate-200 overflow-hidden">
            <table class="w-full text-xs text-left">
              <thead class="bg-slate-50 text-[10px] uppercase tracking-wider text-slate-500 border-b border-slate-200">
                <tr>
                  <th class="py-2 px-3">Loại Bình</th>
                  <th class="py-2 px-3 text-center">SL</th>
                  <th class="py-2 px-3 text-right">Đơn Giá (₫)</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="(item, idx) in quoteModal.items" :key="item.inventoryId">
                  <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType }}</td>
                  <td class="py-2 px-3 text-center font-mono text-slate-700">{{ item.quantity }}</td>
                  <td class="py-2 px-3 text-right">
                    <input
                      v-model.number="item.unitPrice"
                      type="number"
                      class="w-28 px-2 py-1 border rounded text-right font-mono text-slate-900 focus:outline-none focus:border-slate-800"
                      :class="quoteFieldError(idx) ? 'border-rose-400 bg-rose-50' : 'border-slate-300'"
                      placeholder="Nhập đơn giá"
                    />
                    <p v-if="quoteFieldError(idx)" class="mt-1 text-[11px] text-rose-600 font-medium text-right">
                      {{ quoteFieldError(idx) }}
                    </p>
                  </td>
                </tr>
              </tbody>
              <tfoot class="bg-slate-50 border-t border-slate-200">
                <tr>
                  <td colspan="2" class="py-2 px-3 text-right text-[11px] font-semibold text-slate-600">Tổng cộng</td>
                  <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">
                    {{ formatCurrency(quoteModal.items.reduce((sum, i) => sum + (Number(i.unitPrice) || 0) * (Number(i.quantity) || 0), 0)) }}
                  </td>
                </tr>
              </tfoot>
            </table>
          </div>

          <p v-if="quoteModal.error" class="text-rose-600 font-medium">{{ quoteModal.error }}</p>

          <div class="flex items-center justify-end gap-2 pt-1">
            <button
              type="button"
              @click="quoteModal.isOpen = false"
              class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
            >
              Hủy
            </button>
            <button
              type="submit"
              :disabled="savingId === quoteModal.order.id"
              class="px-3.5 py-1.5 bg-violet-600 hover:bg-violet-700 disabled:opacity-50 text-white text-xs font-semibold rounded-lg transition-colors"
            >
              {{ savingId === quoteModal.order.id ? 'Đang gửi...' : 'Cập Nhật Giá' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Create Modal ===== -->
    <div
      v-if="createModal.isOpen"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="createModal.isOpen = false"
    >
      <div class="bg-white w-full max-w-2xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Tạo Đơn Hàng</h3>
          <button @click="createModal.isOpen = false" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitCreate" class="p-5 space-y-4 text-xs">
          <!-- Khách hàng -->
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Khách Hàng <span class="text-rose-500">*</span></label>
            <select
              v-model="createModal.customerId"
              @change="onCreateCustomerChange"
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            >
              <option value="">— Chọn khách hàng —</option>
              <option v-for="c in customers" :key="c.id" :value="c.id">
                {{ c.name }}{{ c.phone ? ' · ' + c.phone : '' }}
              </option>
            </select>
          </div>

          <!-- Địa chỉ giao -->
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Địa Chỉ Giao Hàng <span class="text-rose-500">*</span></label>
            <input
              v-model="createModal.deliveryAddress"
              type="text"
              placeholder="Số nhà, đường, phường/xã, quận/huyện..."
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800"
            />
          </div>

          <!-- Sản phẩm & đơn giá -->
          <div>
            <div class="flex items-center justify-between mb-1">
              <label class="font-semibold text-slate-700">Sản Phẩm & Đơn Giá <span class="text-rose-500">*</span></label>
              <button
                type="button"
                @click="addCreateLine"
                class="text-[11px] font-semibold text-slate-700 hover:text-slate-900 border border-slate-200 hover:bg-slate-50 rounded px-2 py-1 transition-colors"
              >
                + Thêm dòng
              </button>
            </div>
            <div class="rounded-lg border border-slate-200 overflow-hidden">
              <table class="w-full text-xs text-left">
                <thead class="bg-slate-50 text-[10px] uppercase tracking-wider text-slate-500 border-b border-slate-200">
                  <tr>
                    <th class="py-2 px-3">Loại Bình</th>
                    <th class="py-2 px-3 text-center w-20">SL</th>
                    <th class="py-2 px-3 text-right w-32">Đơn Giá (₫)</th>
                    <th class="py-2 px-3 w-10"></th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="(line, idx) in createModal.items" :key="idx">
                    <td class="py-2 px-3">
                      <select
                        v-model="line.inventoryId"
                        @change="onCreateInventoryChange(line)"
                        class="w-full px-2 py-1 border border-slate-300 rounded focus:outline-none focus:border-slate-800"
                      >
                        <option value="">— Chọn bình —</option>
                        <option v-for="inv in inventories" :key="inv.id" :value="inv.id">
                          {{ inv.containerType }}
                        </option>
                      </select>
                    </td>
                    <td class="py-2 px-3">
                      <input
                        v-model.number="line.quantity"
                        type="number"
                        min="1"
                        class="w-full px-2 py-1 border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-slate-800"
                      />
                    </td>
                    <td class="py-2 px-3">
                      <input
                        v-model.number="line.unitPrice"
                        type="number"
                        min="0"
                        placeholder="0"
                        class="w-full px-2 py-1 border border-slate-300 rounded text-right font-mono focus:outline-none focus:border-slate-800"
                      />
                    </td>
                    <td class="py-2 px-3 text-center">
                      <button
                        type="button"
                        @click="removeCreateLine(idx)"
                        :disabled="createModal.items.length <= 1"
                        class="text-slate-400 hover:text-rose-600 disabled:opacity-30"
                        aria-label="Xoá dòng"
                      >
                        <ShopIcon name="close" size="sm" />
                      </button>
                    </td>
                  </tr>
                </tbody>
                <tfoot class="bg-slate-50 border-t border-slate-200">
                  <tr>
                    <td colspan="2" class="py-2 px-3 text-right text-[11px] font-semibold text-slate-600">Tổng cộng</td>
                    <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">{{ formatCurrency(createTotal) }}</td>
                    <td></td>
                  </tr>
                </tfoot>
              </table>
            </div>
          </div>

          <!-- Phân công shipper (tuỳ chọn) -->
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Phân Công Shipper (tuỳ chọn)</label>
            <select
              v-model="createModal.assignedEmployeeId"
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            >
              <option value="">— Chưa phân công —</option>
              <option v-for="emp in staff" :key="emp.id" :value="emp.id">
                {{ emp.name }}{{ emp.phone ? ' · ' + emp.phone : '' }}
              </option>
            </select>
            <p v-if="!staff.length" class="text-amber-700 bg-amber-50 border border-amber-200 rounded p-2 mt-2">
              Chưa có nhân viên nào có vai trò giao hàng (SHIPPER). Vào màn hình <span class="font-semibold">Vai Trò</span> để gán vai trò SHIPPER cho nhân viên.
            </p>
          </div>

          <!-- Ghi chú -->
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ghi Chú</label>
            <textarea
              v-model="createModal.notes"
              rows="2"
              placeholder="Yêu cầu riêng của khách, giờ giao mong muốn..."
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800"
            ></textarea>
          </div>

          <p v-if="createModal.error" class="text-rose-600 font-medium">{{ createModal.error }}</p>

          <div class="flex items-center justify-end gap-2 pt-1">
            <button
              type="button"
              @click="createModal.isOpen = false"
              class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
            >
              Hủy
            </button>
            <button
              type="submit"
              :disabled="createModal.saving"
              class="px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white text-xs font-semibold rounded-lg transition-colors"
            >
              {{ createModal.saving ? 'Đang tạo...' : 'Tạo Đơn Hàng' }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import customerOrderService, { orderStatusMeta, ORDER_PROGRESS_STEPS } from '../services/customerOrderService.js'
import customerService from '../services/customerService.js'
import deliveryReportService from '../services/deliveryReportService.js'
import inventoryService from '../services/inventoryService.js'
import { formatCurrency, formatDateTime, resolveImageUrl } from '../utils/shop.js'

const tabs = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'QUOTE_REQUESTED', label: 'Chờ cập nhật giá' },
  { value: 'PENDING', label: 'Chờ phân công' },
  { value: 'ASSIGNED', label: 'Đã phân công' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'COMPLETED', label: 'Hoàn thành' },
  { value: 'FAILED', label: 'Giao thất bại' },
  { value: 'REJECTED', label: 'Đã từ chối' },
  { value: 'CANCELLED', label: 'Đã huỷ' }
]

const TERMINAL = ['COMPLETED', 'CANCELLED', 'REJECTED']

/** Đơn giá tối thiểu khi cập nhật giá đơn (đồng) — khớp ràng buộc backend */
const MIN_QUOTE_UNIT_PRICE = 1000

const orders = ref([])
const staff = ref([])
const loading = ref(false)
const savingId = ref(null)
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({ status: 'ALL', fromDate: '', toDate: '', keyword: '' })

const detail = reactive({ isOpen: false, order: null, reports: [], reportsLoading: false })
const assignModal = reactive({ isOpen: false, order: null, employeeId: '', error: '' })
const cancelModal = reactive({ isOpen: false, order: null, reason: '', error: '' })
const quoteModal = reactive({ isOpen: false, order: null, items: [], error: '', fieldErrors: {} })
const createModal = reactive({
  isOpen: false,
  saving: false,
  error: '',
  customerId: '',
  assignedEmployeeId: '',
  deliveryAddress: '',
  notes: '',
  items: []
})

const customers = ref([])
const inventories = ref([])

let toastTimer = null

const hasFilter = computed(() =>
  filters.status !== 'ALL' || !!filters.fromDate || !!filters.toDate || filters.keyword.trim() !== ''
)

/** Lọc client-side để tab trạng thái/khoảng ngày/từ khoá phản hồi tức thì mà không gọi lại API */
const filteredOrders = computed(() => {
  const keyword = filters.keyword.trim().toLowerCase()
  return orders.value.filter(order => {
    if (filters.status !== 'ALL' && order.status !== filters.status) return false

    const createdDate = (order.createdAt || '').slice(0, 10)
    if (filters.fromDate && createdDate < filters.fromDate) return false
    if (filters.toDate && createdDate > filters.toDate) return false

    if (!keyword) return true
    return [order.orderCode, order.customerName, order.customerPhone, order.deliveryAddress, order.assignedEmployeeName]
      .some(value => String(value || '').toLowerCase().includes(keyword))
  })
})

const stats = computed(() => {
  const list = filteredOrders.value
  const countBy = status => list.filter(o => o.status === status).length
  const sum = (arr, pick) => arr.reduce((total, item) => total + (Number(pick(item)) || 0), 0)

  const completed = list.filter(o => o.status === 'COMPLETED')
  const assigned = countBy('ASSIGNED')
  const delivering = countBy('DELIVERING')

  return {
    total: list.length,
    bottles: sum(list, o => bottlesOf(o)),
    filteredAmount: sum(list, o => o.totalAmount),
    pending: countBy('QUOTE_REQUESTED'),
    assigned,
    delivering,
    onTheWay: assigned + delivering,
    completed: completed.length,
    completedAmount: sum(completed, o => o.totalAmount)
  }
})

const createTotal = computed(() =>
  createModal.items.reduce((sum, line) => sum + (Number(line.unitPrice) || 0) * (Number(line.quantity) || 0), 0)
)

function bottlesOf(order) {
  return (order?.items || []).reduce((total, item) => total + (Number(item.quantity) || 0), 0)
}

function isTerminal(status) {
  return TERMINAL.includes(status)
}

function countByStatus(status) {
  if (status === 'ALL') return orders.value.length
  return orders.value.filter(order => order.status === status).length
}

function progressFor(order) {
  const currentStep = orderStatusMeta(order.status).step
  return ORDER_PROGRESS_STEPS.map(step => ({
    ...step,
    reached: currentStep >= 0 && orderStatusMeta(step.value).step <= currentStep
  }))
}

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.message = '' }, 4000)
}

function clearFilters() {
  filters.status = 'ALL'
  filters.fromDate = ''
  filters.toDate = ''
  filters.keyword = ''
}

async function openDetail(order) {
  detail.order = order
  detail.reports = []
  detail.reportsLoading = false
  detail.isOpen = true
  if (!order?.id) return

  detail.reportsLoading = true
  try {
    const response = await deliveryReportService.getReportsByOrder(order.id)
    const data = response?.data?.data !== undefined
      ? response.data.data
      : response?.data !== undefined
        ? response.data
        : response
    detail.reports = Array.isArray(data) ? data : []
  } catch (error) {
    detail.reports = []
  } finally {
    detail.reportsLoading = false
  }
}

function paymentStatusLabel(status) {
  return {
    PAID: 'Đã thu tiền',
    DEBT: 'Ghi nợ',
    TRANSFER: 'Chuyển khoản'
  }[status] || status || 'Chưa xác định'
}

function reportRemainingDebt(report) {
  if (!report) return 0
  return Math.max(0, (Number(report.total) || 0) - (Number(report.actualReceived) || 0))
}

function openAssign(order) {
  assignModal.order = order
  assignModal.employeeId = order.assignedEmployeeId || ''
  assignModal.error = ''
  assignModal.isOpen = true
}

function openCancel(order) {
  cancelModal.order = order
  cancelModal.reason = ''
  cancelModal.error = ''
  cancelModal.isOpen = true
}

function openQuoteModal(order) {
  quoteModal.order = order
  quoteModal.error = ''
  quoteModal.fieldErrors = {}
  quoteModal.items = (order.items || []).map(item => ({
    inventoryId: item.inventoryId,
    containerType: item.containerType || '—',
    quantity: item.quantity || 0,
    unitPrice: item.unitPrice || 0
  }))
  quoteModal.isOpen = true
}

async function submitQuote() {
  if (!quoteModal.order) return
  quoteModal.error = ''
  quoteModal.fieldErrors = {}

  // Bắt lỗi đơn giá tối thiểu 1.000 ₫ ngay tại ô nhập
  const fieldErrors = {}
  quoteModal.items.forEach((item, idx) => {
    const price = Number(item.unitPrice)
    if (item.unitPrice === '' || item.unitPrice === null || Number.isNaN(price) || price < MIN_QUOTE_UNIT_PRICE) {
      fieldErrors[`items[${idx}].unitPrice`] = 'Đơn giá phải từ 1.000 ₫ trở lên'
    }
  })
  if (Object.keys(fieldErrors).length) {
    quoteModal.fieldErrors = fieldErrors
    quoteModal.error = 'Vui lòng nhập đơn giá từ 1.000 ₫ trở lên cho mọi sản phẩm'
    return
  }

  savingId.value = quoteModal.order.id
  try {
    const payload = {
      items: quoteModal.items.map(i => ({
        inventoryId: i.inventoryId,
        unitPrice: i.unitPrice === '' || i.unitPrice === null ? null : Number(i.unitPrice)
      }))
    }
    const updated = await customerOrderService.submitQuote(quoteModal.order.id, payload)
    const index = orders.value.findIndex(item => item.id === updated.id)
    if (index >= 0) orders.value[index] = updated
    if (detail.order && detail.order.id === updated.id) detail.order = updated
    quoteModal.isOpen = false
    showToast(`Đã cập nhật giá đơn ${quoteModal.order.orderCode}`)
  } catch (err) {
    // Lỗi validation từ DTO backend: map theo từng dòng sản phẩm (items[idx].unitPrice)
    quoteModal.fieldErrors = err.fieldErrors || {}
    quoteModal.error = err.message || 'Không cập nhật được giá'
  } finally {
    savingId.value = null
  }
}

/** Lấy thông báo lỗi của ô đơn giá theo dòng, do DTO backend trả về (fieldErrors) */
function quoteFieldError(idx) {
  const errors = quoteModal.fieldErrors || {}
  return errors[`items[${idx}].unitPrice`] || ''
}

async function fetchOrders() {
  loading.value = true
  try {
    orders.value = await customerOrderService.getOrders()
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách đơn hàng', 'error')
  } finally {
    loading.value = false
  }
}

async function fetchStaff() {
  try {
    // Chỉ lấy nhân viên đang giữ vai trò giao hàng (mã vai trò SHIPPER)
    staff.value = await customerOrderService.getAssignableShippers()
  } catch (err) {
    // Không chặn màn hình: chỉ ẩn danh sách shipper kèm thông báo
    staff.value = []
    console.warn('Không tải được danh sách shipper:', err?.message || err)
  }
}

async function fetchCustomers() {
  try {
    customers.value = (await customerService.getCustomers()) || []
  } catch (err) {
    console.warn('Không tải được danh sách khách hàng:', err?.message || err)
  }
}

async function fetchInventories() {
  try {
    const result = await inventoryService.getInventories()
    inventories.value = Array.isArray(result?.data) ? result.data : []
  } catch (err) {
    console.warn('Không tải được danh mục bình gas:', err?.message || err)
  }
}

function loadAll() {
  return Promise.all([fetchOrders(), fetchStaff()])
}

/** Gọi PATCH trạng thái và đồng bộ lại đúng dòng trong bảng + modal đang mở */
async function changeStatus(order, payload, successMessage) {
  if (!order || savingId.value) return
  savingId.value = order.id
  try {
    const updated = await customerOrderService.updateStatus(order.id, payload)
    const index = orders.value.findIndex(item => item.id === updated.id)
    if (index >= 0) orders.value[index] = updated
    if (detail.order && detail.order.id === updated.id) detail.order = updated
    showToast(successMessage || 'Đã cập nhật trạng thái đơn hàng')
    return updated
  } catch (err) {
    showToast(err.message || 'Không cập nhật được trạng thái đơn hàng', 'error')
    return null
  } finally {
    savingId.value = null
  }
}

async function submitAssign() {
  if (!assignModal.order) return
  if (!assignModal.employeeId) {
    assignModal.error = 'Vui lòng chọn nhân viên giao hàng'
    return
  }
  assignModal.error = ''
  const employee = staff.value.find(item => item.id === assignModal.employeeId)
  const updated = await changeStatus(
    assignModal.order,
    { status: 'ASSIGNED', assignedEmployeeId: assignModal.employeeId },
    `Đã giao đơn ${assignModal.order.orderCode} cho ${employee?.name || 'shipper'}`
  )
  if (updated) assignModal.isOpen = false
}

async function removeOrder(order) {
  if (!order || savingId.value) return
  const confirmed = window.confirm(`Xoá đơn ${order.orderCode}?\nĐơn sẽ bị xoá khỏi hệ thống và không thể khôi phục.`)
  if (!confirmed) return
  savingId.value = order.id
  try {
    await customerOrderService.deleteOrder(order.id)
    orders.value = orders.value.filter(item => item.id !== order.id)
    detail.isOpen = false
    detail.order = null
    showToast(`Đã xoá đơn ${order.orderCode}`)
  } catch (err) {
    showToast(err.message || 'Không xoá được đơn hàng', 'error')
  } finally {
    savingId.value = null
  }
}

async function submitCancel() {
  if (!cancelModal.order) return
  const reason = cancelModal.reason.trim()
  if (reason.length < 5) {
    cancelModal.error = 'Vui lòng nhập lý do huỷ (ít nhất 5 ký tự)'
    return
  }
  cancelModal.error = ''
  const updated = await changeStatus(cancelModal.order, { status: 'CANCELLED', cancelReason: reason }, 'Đã huỷ đơn hàng')
  if (updated) cancelModal.isOpen = false
}

function openCreateModal() {
  createModal.customerId = ''
  createModal.assignedEmployeeId = ''
  createModal.deliveryAddress = ''
  createModal.notes = ''
  createModal.error = ''
  createModal.saving = false
  createModal.items = [{ inventoryId: '', quantity: 1, unitPrice: 0 }]
  createModal.isOpen = true
  if (!customers.value.length) fetchCustomers()
  if (!inventories.value.length) fetchInventories()
}

function addCreateLine() {
  createModal.items.push({ inventoryId: '', quantity: 1, unitPrice: 0 })
}

function removeCreateLine(index) {
  if (createModal.items.length <= 1) return
  createModal.items.splice(index, 1)
}

/** Chọn khách → tự điền địa chỉ giao mặc định theo hồ sơ khách */
function onCreateCustomerChange() {
  const customer = customers.value.find(c => c.id === createModal.customerId)
  if (customer?.address) createModal.deliveryAddress = customer.address
}

/** Chọn loại bình → gợi ý đơn giá mặc định của kho khi admin chưa nhập giá */
function onCreateInventoryChange(line) {
  const inv = inventories.value.find(i => i.id === line.inventoryId)
  if (inv && !(Number(line.unitPrice) > 0)) {
    line.unitPrice = Number(inv.defaultMinPrice) || 0
  }
}

async function submitCreate() {
  if (createModal.saving) return
  if (!createModal.customerId) {
    createModal.error = 'Vui lòng chọn khách hàng'
    return
  }
  const address = createModal.deliveryAddress.trim()
  if (address.length < 5) {
    createModal.error = 'Địa chỉ giao hàng phải từ 5 ký tự'
    return
  }
  if (!createModal.items.length) {
    createModal.error = 'Đơn phải có ít nhất 1 sản phẩm'
    return
  }
  const missing = createModal.items.find(line => !line.inventoryId || !(Number(line.quantity) >= 1))
  if (missing) {
    createModal.error = 'Vui lòng chọn loại bình và nhập số lượng cho mọi dòng'
    return
  }
  const unpriced = createModal.items.find(line => !(Number(line.unitPrice) > 0))
  if (unpriced) {
    createModal.error = 'Vui lòng nhập đơn giá cho mọi sản phẩm'
    return
  }
  createModal.error = ''
  createModal.saving = true
  try {
    const payload = {
      customerId: createModal.customerId,
      assignedEmployeeId: createModal.assignedEmployeeId || null,
      deliveryAddress: address,
      notes: createModal.notes.trim() || null,
      items: createModal.items.map(line => ({
        inventoryId: line.inventoryId,
        quantity: Number(line.quantity) || 0,
        unitPrice: Number(line.unitPrice) || 0
      }))
    }
    const created = await customerOrderService.createOrder(payload)
    orders.value = [created, ...orders.value]
    createModal.isOpen = false
    showToast(`Đã tạo đơn ${created.orderCode}`)
  } catch (err) {
    createModal.error = err.message || 'Không tạo được đơn hàng'
  } finally {
    createModal.saving = false
  }
}

onMounted(loadAll)

onBeforeUnmount(() => {
  clearTimeout(toastTimer)
})
</script>
