<template>
  <EmployeeLayout :wide="true" @refresh="refreshAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-5 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-amber-500"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Quản Lý Shipper</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-amber-100 text-amber-700 border border-amber-200">
            Admin
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Phân công đơn hàng, lập phiếu bàn giao và duyệt báo cáo giao hàng của shipper</p>
      </div>
      <div class="flex items-center gap-2 self-start sm:self-auto">
        <button
          @click="refreshAll"
          class="inline-flex min-h-[44px] items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M4 4v5h.582m15.356 2A8.001 8.001 0 004.582 9m0 0H9m11 11v-5h-.581m0 0a8.003 8.003 0 01-15.357-2m15.357 2H15" />
          </svg>
          <span>Làm mới</span>
        </button>
        <button
          @click="openCreate()"
          class="inline-flex min-h-[44px] items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors"
        >
          <span>+ Lập phiếu bàn giao</span>
        </button>
      </div>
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

    <!-- KPI Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-5">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Đội giao hàng</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ shippers.length }}</div>
        <div class="text-[10px] text-slate-400">{{ activeShipperCount }} shipper đang có ca mở</div>
      </div>
      <div class="bg-white border border-blue-200 p-4 rounded-xl shadow-2xs bg-blue-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-blue-700 uppercase mb-1">Phiếu đang mở</div>
        <div class="text-2xl font-bold font-mono text-blue-700">{{ openShiftCount }}</div>
        <div class="text-[10px] text-blue-500">Chờ nhận / đang giao / điều chỉnh</div>
      </div>
      <div class="bg-white border border-violet-200 p-4 rounded-xl shadow-2xs bg-violet-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-violet-700 uppercase mb-1">Chờ duyệt báo cáo</div>
        <div class="text-2xl font-bold font-mono text-violet-700">{{ pendingApprovalCount }}</div>
        <div class="text-[10px] text-violet-500">Shipper đã gửi báo cáo cuối ca</div>
      </div>
      <div class="bg-white border border-emerald-200 p-4 rounded-xl shadow-2xs bg-emerald-50/30">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Tổng tiền đã thu</div>
        <div class="text-xl font-bold font-mono text-emerald-700 leading-tight">{{ formatCurrency(totalMoneyCollected) }}</div>
        <div class="text-[10px] text-emerald-600">Theo báo cáo giao gas</div>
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
        </button>
      </div>
    </div>

    <!-- ===== TAB: TEAM ===== -->
    <template v-if="activeTab === 'TEAM'">
      <div class="mb-4">
        <input
          v-model="shipperKeyword"
          type="text"
          placeholder="Tìm shipper theo tên, tài khoản hoặc số điện thoại..."
          class="w-full sm:max-w-sm px-3 py-2 bg-white border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
        />
      </div>

      <div v-if="loadingShippers" class="text-center py-12">
        <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
        <p class="text-xs text-slate-500 mt-2">Đang tải danh sách shipper...</p>
      </div>

      <div v-else-if="filteredShippers.length === 0" class="text-center py-16 bg-white rounded-xl border border-slate-200">
        <div class="text-3xl mb-2">🛵</div>
        <p class="text-sm text-slate-500">Không có shipper nào phù hợp</p>
        <p class="text-xs text-slate-400 mt-1">Tài khoản nhân viên (EMPLOYEE) được cấp trong mục Nhân sự &amp; Phân quyền</p>
      </div>

      <div v-else class="grid grid-cols-1 md:grid-cols-2 gap-3.5">
        <div
          v-for="shipper in filteredShippers"
          :key="shipper.id"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs flex flex-col"
        >
          <div class="flex items-start gap-3">
            <div class="grid h-10 w-10 shrink-0 place-items-center rounded-full bg-slate-800 text-xs font-bold text-white">
              {{ initials(shipper.name) }}
            </div>
            <div class="min-w-0 flex-1">
              <div class="flex flex-wrap items-center gap-1.5">
                <span class="font-bold text-slate-900 text-sm truncate">{{ shipper.name || shipper.username }}</span>
                <span
                  class="px-1.5 py-0.5 rounded text-[10px] font-bold border"
                  :class="shipper.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-slate-100 text-slate-500 border-slate-200'"
                >
                  {{ shipper.status === 'ACTIVE' ? 'Đang làm việc' : 'Tạm nghỉ' }}
                </span>
              </div>
              <div class="text-[11px] text-slate-500 font-mono mt-0.5">{{ shipper.username }}<template v-if="shipper.phone"> · {{ shipper.phone }}</template></div>
            </div>
          </div>

          <!-- Active shift -->
          <div v-if="shipper.activeShiftId" class="mt-3 rounded-lg border p-3 text-xs" :class="shiftMeta(shipper.activeShiftStatus, shipper.activeShiftStatusLabel).badge">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <div class="min-w-0">
                <div class="font-mono font-bold">{{ shipper.activeShiftCode }}</div>
                <div class="text-[10px] mt-0.5 opacity-80">Ngày giao: {{ formatDate(shipper.activeShiftDate) }} · {{ shipper.activeShiftStatusLabel || shiftMeta(shipper.activeShiftStatus).label }}</div>
              </div>
              <button
                @click="openDetail(shipper.activeShiftId)"
                class="inline-flex min-h-[44px] items-center justify-center px-2.5 py-1 bg-white/80 hover:bg-white border border-current/20 text-[11px] font-semibold rounded-md transition-colors"
              >
                Xem ca
              </button>
            </div>
          </div>
          <div v-else class="mt-3 rounded-lg border border-dashed border-slate-200 p-2.5 text-[11px] text-slate-400 italic">
            Chưa có ca giao hàng nào đang mở
          </div>

          <!-- Order stats -->
          <div class="mt-3 grid grid-cols-4 gap-1.5 text-center">
            <div class="rounded-lg bg-indigo-50/70 border border-indigo-100 py-1.5">
              <div class="font-mono font-bold text-indigo-700 text-sm">{{ shipper.assignedOrderCount || 0 }}</div>
              <div class="text-[9px] uppercase tracking-wide text-indigo-500 font-semibold">Chờ giao</div>
            </div>
            <div class="rounded-lg bg-blue-50/70 border border-blue-100 py-1.5">
              <div class="font-mono font-bold text-blue-700 text-sm">{{ shipper.deliveringOrderCount || 0 }}</div>
              <div class="text-[9px] uppercase tracking-wide text-blue-500 font-semibold">Đang giao</div>
            </div>
            <div class="rounded-lg bg-emerald-50/70 border border-emerald-100 py-1.5">
              <div class="font-mono font-bold text-emerald-700 text-sm">{{ shipper.completedOrderCount || 0 }}</div>
              <div class="text-[9px] uppercase tracking-wide text-emerald-500 font-semibold">Thành công</div>
            </div>
            <div class="rounded-lg bg-rose-50/70 border border-rose-100 py-1.5">
              <div class="font-mono font-bold text-rose-700 text-sm">{{ shipper.failedOrderCount || 0 }}</div>
              <div class="text-[9px] uppercase tracking-wide text-rose-500 font-semibold">Thất bại</div>
            </div>
          </div>

          <!-- Performance row -->
          <div class="mt-3 flex flex-wrap gap-x-4 gap-y-1 text-[11px] text-slate-600">
            <span>Tổng ca: <span class="font-mono font-semibold text-slate-800">{{ shipper.totalShiftCount || 0 }}</span></span>
            <span>Bình đã giao: <span class="font-mono font-semibold text-slate-800">{{ shipper.deliveredCylinderCount || 0 }}</span></span>
            <span>Tiền đã thu: <span class="font-mono font-semibold text-emerald-700">{{ formatCurrency(shipper.totalMoneyCollected) }}</span></span>
          </div>

          <div class="mt-3 pt-3 border-t border-slate-100 flex items-center justify-end gap-2">
            <button
              @click="openCreate(shipper)"
              :disabled="!!shipper.activeShiftId || shipper.status !== 'ACTIVE'"
              class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-[11px] font-semibold rounded-lg transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
              :title="shipper.activeShiftId ? 'Shipper đang có ca giao hàng chưa duyệt' : (shipper.status !== 'ACTIVE' ? 'Shipper đang tạm nghỉ' : '')"
            >
              Lập phiếu bàn giao
            </button>
          </div>
        </div>
      </div>
    </template>

    <!-- ===== TAB: SHIFTS ===== -->
    <template v-else>
      <!-- Filters -->
      <div class="bg-white rounded-xl border border-slate-200 p-3.5 mb-4 shadow-2xs">
        <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-2.5">
          <div>
            <label class="block text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Trạng thái</label>
            <select
              v-model="shiftFilters.status"
              @change="loadShifts"
              class="w-full min-h-[44px] px-2.5 py-1.5 bg-white border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
            >
              <option value="">Tất cả trạng thái</option>
              <option v-for="(meta, key) in shiftStatusOptions" :key="key" :value="key">{{ meta.label }}</option>
            </select>
          </div>
          <div>
            <label class="block text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Shipper</label>
            <select
              v-model="shiftFilters.shipperId"
              @change="loadShifts"
              class="w-full min-h-[44px] px-2.5 py-1.5 bg-white border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
            >
              <option value="">Tất cả shipper</option>
              <option v-for="s in shippers" :key="s.id" :value="s.id">{{ s.name || s.username }}</option>
            </select>
          </div>
          <div>
            <label class="block text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Từ ngày</label>
            <input
              v-model="shiftFilters.fromDate"
              @change="loadShifts"
              type="date"
              class="w-full min-h-[44px] px-2.5 py-1.5 bg-white border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
            />
          </div>
          <div>
            <label class="block text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Đến ngày</label>
            <input
              v-model="shiftFilters.toDate"
              @change="loadShifts"
              type="date"
              class="w-full min-h-[44px] px-2.5 py-1.5 bg-white border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
            />
          </div>
          <div class="flex items-end">
            <button
              @click="clearShiftFilters"
              class="inline-flex min-h-[44px] w-full items-center justify-center px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
            >
              Xóa bộ lọc
            </button>
          </div>
        </div>
      </div>

      <!-- Loading -->
      <div v-if="loadingShifts" class="text-center py-12">
        <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
        <p class="text-xs text-slate-500 mt-2">Đang tải phiếu bàn giao...</p>
      </div>

      <!-- Empty -->
      <div v-else-if="shifts.length === 0" class="text-center py-16 bg-white rounded-xl border border-slate-200">
        <div class="text-3xl mb-2">📋</div>
        <p class="text-sm text-slate-500">Chưa có phiếu bàn giao nào</p>
        <p class="text-xs text-slate-400 mt-1">Bấm "+ Lập phiếu bàn giao" để phân công đơn hàng cho shipper</p>
      </div>

      <!-- Shift list -->
      <div v-else class="space-y-3">
        <div
          v-for="shift in shifts"
          :key="shift.id"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:shadow-sm transition-shadow"
        >
          <div class="flex flex-col lg:flex-row lg:items-start justify-between gap-3">
            <div class="flex-1 min-w-0">
              <div class="flex flex-wrap items-center gap-2 mb-1.5">
                <span class="font-mono font-bold text-slate-900 text-sm">{{ shift.code }}</span>
                <span class="inline-flex items-center gap-1.5 rounded border px-2 py-0.5 text-[10px] font-bold" :class="shiftMeta(shift.status, shift.statusLabel).badge">
                  <span class="w-1.5 h-1.5 rounded-full" :class="shiftMeta(shift.status, shift.statusLabel).dot"></span>
                  {{ shift.statusLabel || shiftMeta(shift.status).label }}
                </span>
              </div>
              <div class="grid grid-cols-1 sm:grid-cols-2 gap-x-6 gap-y-1 text-xs">
                <div>
                  <span class="text-slate-500">Shipper:</span>
                  <span class="ml-1 font-semibold text-slate-800">{{ shift.shipperName || '—' }}</span>
                  <span v-if="shift.shipperPhone" class="ml-1 font-mono text-slate-500">· {{ shift.shipperPhone }}</span>
                </div>
                <div>
                  <span class="text-slate-500">Ngày giao:</span>
                  <span class="ml-1 font-semibold text-slate-800">{{ formatDate(shift.deliveryDate) }}</span>
                </div>
                <div>
                  <span class="text-slate-500">Đơn hàng:</span>
                  <span class="ml-1 font-semibold text-slate-800">{{ shift.totalOrders || 0 }}</span>
                  <span class="ml-1 text-[11px] text-slate-500">({{ shift.successOrders || 0 }} thành công · {{ shift.failedOrders || 0 }} thất bại)</span>
                </div>
                <div>
                  <span class="text-slate-500">Bình giao / vỏ thu:</span>
                  <span class="ml-1 font-mono font-semibold text-slate-800">{{ shift.totalDeliveredCylinders || 0 }} / {{ shift.totalEmptyReturned || 0 }}</span>
                </div>
                <div>
                  <span class="text-slate-500">Hàng còn lại:</span>
                  <span class="ml-1 font-mono font-semibold text-amber-700">{{ shift.totalRemainingQuantity || 0 }}</span>
                </div>
                <div>
                  <span class="text-slate-500">Tiền đã thu:</span>
                  <span class="ml-1 font-mono font-bold text-emerald-700">{{ formatCurrency(shift.totalMoneyCollected) }}</span>
                </div>
              </div>
              <p v-if="shift.adjustmentReason && shift.status === 'ADJUSTMENT_REQUESTED'" class="mt-2 text-[11px] text-rose-600">
                Yêu cầu điều chỉnh: {{ shift.adjustmentReason }}
              </p>
            </div>

            <div class="flex flex-wrap lg:flex-col gap-1.5 shrink-0">
              <button
                @click="openDetail(shift.id)"
                class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
              >
                Chi tiết báo cáo
              </button>
              <template v-if="shift.status === 'SUBMITTED'">
                <button
                  @click="approveShiftFromList(shift)"
                  :disabled="actionId === shift.id"
                  class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
                >
                  {{ actionId === shift.id ? 'Đang duyệt...' : 'Duyệt báo cáo' }}
                </button>
                <button
                  @click="openDetail(shift.id, true)"
                  class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold rounded-lg transition-colors"
                >
                  Yêu cầu điều chỉnh
                </button>
              </template>
            </div>
          </div>
        </div>
      </div>
    </template>

    <!-- ===== Create shift modal ===== -->
    <div
      v-if="createModal.isOpen"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/40 p-4"
      @click.self="createModal.isOpen = false"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-2xl my-4">
        <div class="flex items-center justify-between p-4 border-b border-slate-200">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Lập Phiếu Bàn Giao Hàng Hóa Cho Shipper</h3>
            <p class="text-[11px] text-slate-500 mt-0.5">Chọn shipper, đơn hàng được phân công và số lượng bình gas bàn giao</p>
          </div>
          <button @click="createModal.isOpen = false" class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg p-2 text-slate-400 hover:text-slate-600">
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <div class="p-4 space-y-4 max-h-[72vh] overflow-y-auto">
          <div v-if="createModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
            {{ createModal.error }}
          </div>

          <!-- Shipper + date -->
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Shipper nhận bàn giao <span class="text-rose-600">*</span></label>
              <select
                v-model="createModal.shipperId"
                class="w-full min-h-[44px] px-2.5 py-2 bg-white border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
              >
                <option value="">-- Chọn shipper --</option>
                <option
                  v-for="s in shippers"
                  :key="s.id"
                  :value="s.id"
                  :disabled="s.status !== 'ACTIVE' || !!s.activeShiftId"
                >
                  {{ s.name || s.username }}{{ s.activeShiftId ? ` (đang có ca ${s.activeShiftCode})` : (s.status !== 'ACTIVE' ? ' (tạm nghỉ)' : '') }}
                </option>
              </select>
            </div>
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Ngày giao hàng</label>
              <input
                v-model="createModal.deliveryDate"
                type="date"
                class="w-full min-h-[44px] px-2.5 py-2 bg-white border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800"
              />
            </div>
          </div>

          <!-- Eligible orders -->
          <div>
            <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2 mb-1.5">
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                Đơn hàng phân công <span class="text-rose-600">*</span>
                <span class="ml-1 normal-case font-normal text-slate-400">(chọn {{ createModal.selectedOrderIds.length }} đơn)</span>
              </label>
              <input
                v-model="createModal.searchKeyword"
                type="text"
                placeholder="Tìm mã đơn, khách hàng..."
                class="min-h-[44px] px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800 sm:w-56"
              />
            </div>

            <div v-if="createModal.loadingOrders" class="py-6 text-center text-xs text-slate-500">
              <div class="inline-block w-5 h-5 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
              <p class="mt-1.5">Đang tải đơn hàng...</p>
            </div>
            <div v-else-if="filteredEligibleOrders.length === 0" class="rounded-lg border border-dashed border-slate-300 py-6 text-center text-xs text-slate-400 italic">
              Không có đơn hàng nào chờ phân công (đơn PENDING / ASSIGNED chưa thuộc phiếu bàn giao)
            </div>
            <div v-else class="max-h-56 overflow-y-auto rounded-lg border border-slate-200 divide-y divide-slate-100">
              <label
                v-for="order in filteredEligibleOrders"
                :key="order.id"
                class="flex items-start gap-2.5 px-3 py-2.5 hover:bg-slate-50 cursor-pointer transition-colors"
              >
                <input
                  type="checkbox"
                  :checked="createModal.selectedOrderIds.includes(order.id)"
                  @change="toggleOrder(order)"
                  class="mt-0.5 accent-slate-900"
                />
                <span class="flex-1 min-w-0 text-xs">
                  <span class="flex flex-wrap items-center gap-1.5">
                    <span class="font-mono font-bold text-slate-900">{{ order.orderCode }}</span>
                    <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border" :class="orderMeta(order.status).badge">{{ orderMeta(order.status).short }}</span>
                    <span class="text-slate-500">{{ order.assignedEmployeeName ? `Đã giao cho: ${order.assignedEmployeeName}` : 'Chưa phân công' }}</span>
                    <span class="ml-auto font-mono font-bold text-slate-900">{{ formatCurrency(order.totalAmount) }}</span>
                  </span>
                  <span class="block text-[11px] text-slate-500 mt-0.5 truncate">
                    {{ order.customerName }} · {{ order.customerPhone || '—' }} · {{ order.deliveryAddress }}
                  </span>
                  <span class="block text-[10px] text-slate-500 mt-0.5">
                    {{ (order.items || []).map(i => `${i.containerType} x${i.quantity}`).join(' · ') || 'Chưa có mặt hàng' }}
                  </span>
                </span>
              </label>
            </div>
          </div>

          <!-- Handover items -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">
              Số lượng bình gas bàn giao <span class="text-rose-600">*</span>
            </label>
            <div v-if="createModal.handoverRows.length === 0" class="rounded-lg border border-dashed border-slate-300 py-4 text-center text-xs text-slate-400 italic">
              Chọn đơn hàng để tự động tính số lượng bình cần bàn giao (có thể tăng thêm số bình dự phòng)
            </div>
            <div v-else class="rounded-lg border border-slate-200 overflow-hidden">
              <table class="w-full text-xs text-left">
                <thead class="bg-slate-50 text-[10px] uppercase tracking-wider text-slate-500 border-b border-slate-200">
                  <tr>
                    <th class="py-2 px-3">Loại bình</th>
                    <th class="py-2 px-3 text-center">Đơn cần</th>
                    <th class="py-2 px-3 text-center">Tồn kho</th>
                    <th class="py-2 px-3 text-center">Bàn giao</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="row in createModal.handoverRows" :key="row.inventoryId">
                    <td class="py-2 px-3 font-semibold text-slate-800">{{ row.containerType }}</td>
                    <td class="py-2 px-3 text-center font-mono text-slate-700">{{ row.required }}</td>
                    <td class="py-2 px-3 text-center font-mono" :class="row.available != null && row.available < row.required ? 'text-rose-600 font-bold' : 'text-slate-600'">
                      {{ row.available != null ? row.available : '—' }}
                    </td>
                    <td class="py-2 px-3 text-center">
                      <input
                        v-model.number="row.quantity"
                        type="number"
                        :min="row.required"
                        class="min-h-[44px] w-20 px-2 py-1 border border-slate-300 rounded text-center font-mono text-slate-900 focus:outline-none focus:border-slate-800"
                      />
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>
            <p class="text-[10px] text-slate-500 mt-1.5">
              Tồn kho bình đầy sẽ được trừ ngay khi lập phiếu bàn giao. Khi admin duyệt báo cáo, số bình chưa giao sẽ được hoàn lại kho.
            </p>
          </div>

          <!-- Notes -->
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Ghi chú bàn giao</label>
            <textarea
              v-model="createModal.notes"
              rows="2"
              class="w-full px-3 py-2 border border-slate-300 rounded-lg text-xs focus:outline-none focus:border-slate-800 resize-none"
              placeholder="Ghi chú cho shipper (nếu có)..."
            ></textarea>
          </div>
        </div>

        <div class="flex items-center justify-end gap-2 p-4 border-t border-slate-200">
          <button
            type="button"
            @click="createModal.isOpen = false"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
          >
            Hủy
          </button>
          <button
            type="button"
            @click="submitCreate"
            :disabled="createModal.saving"
            class="inline-flex min-h-[44px] items-center justify-center px-4 py-2 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            {{ createModal.saving ? 'Đang lập phiếu...' : 'Lập phiếu & phân công shipper' }}
          </button>
        </div>
      </div>
    </div>

    <!-- ===== Shift detail modal ===== -->
    <div
      v-if="detail.isOpen"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto bg-black/40 p-4"
      @click.self="detail.isOpen = false"
    >
      <div class="bg-white rounded-2xl shadow-2xl w-full max-w-3xl my-6">
        <div class="flex items-center justify-between p-4 border-b border-slate-200 bg-slate-50 rounded-t-2xl">
          <div class="flex flex-wrap items-center gap-2 min-w-0">
            <h3 class="font-mono font-bold text-slate-900 text-sm">{{ detail.shift?.code || 'Chi tiết ca giao hàng' }}</h3>
            <span v-if="detail.shift" class="inline-flex items-center gap-1.5 rounded border px-2 py-0.5 text-[10px] font-bold" :class="shiftMeta(detail.shift.status, detail.shift.statusLabel).badge">
              <span class="w-1.5 h-1.5 rounded-full" :class="shiftMeta(detail.shift.status, detail.shift.statusLabel).dot"></span>
              {{ detail.shift.statusLabel || shiftMeta(detail.shift.status).label }}
            </span>
          </div>
          <button @click="detail.isOpen = false" class="inline-flex min-h-[44px] min-w-[44px] items-center justify-center rounded-lg p-2 text-slate-400 hover:text-slate-600">
            <svg class="w-5 h-5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
            </svg>
          </button>
        </div>

        <div class="p-4 sm:p-5">
          <div v-if="detail.loading" class="py-10 text-center">
            <div class="inline-block w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin"></div>
            <p class="text-xs text-slate-500 mt-2">Đang tải chi tiết ca...</p>
          </div>

          <div v-else-if="detail.shift" class="space-y-4">
            <div v-if="detail.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {{ detail.error }}
            </div>

            <!-- Info -->
            <div class="flex flex-wrap gap-x-5 gap-y-1 text-xs text-slate-600">
              <span>Shipper: <span class="font-semibold text-slate-900">{{ detail.shift.shipperName || '—' }}</span></span>
              <span v-if="detail.shift.shipperPhone">SĐT: <span class="font-mono">{{ detail.shift.shipperPhone }}</span></span>
              <span>Ngày giao: <span class="font-semibold text-slate-900">{{ formatDate(detail.shift.deliveryDate) }}</span></span>
              <span v-if="detail.shift.createdByName">Người lập: <span class="font-semibold text-slate-800">{{ detail.shift.createdByName }}</span></span>
            </div>
            <div class="flex flex-wrap gap-x-5 gap-y-1 text-[11px] text-slate-500">
              <span v-if="detail.shift.confirmedAt">Shipper nhận ca: <span class="font-mono text-slate-700">{{ formatDateTime(detail.shift.confirmedAt) }}</span></span>
              <span v-if="detail.shift.reportedAt">Gửi báo cáo: <span class="font-mono text-slate-700">{{ formatDateTime(detail.shift.reportedAt) }}</span></span>
              <span v-if="detail.shift.approvedAt">Duyệt báo cáo: <span class="font-mono text-slate-700">{{ formatDateTime(detail.shift.approvedAt) }}</span></span>
              <span v-if="detail.shift.approvedByName">Người duyệt: <span class="font-semibold text-slate-700">{{ detail.shift.approvedByName }}</span></span>
            </div>

            <!-- Report stat cards -->
            <div class="grid grid-cols-2 lg:grid-cols-4 gap-3">
              <div class="rounded-lg border border-slate-200 p-3">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Tổng đơn được giao</div>
                <div class="text-xl font-bold font-mono text-slate-900">{{ detail.shift.totalOrders || 0 }}</div>
                <div class="text-[10px] text-slate-400">{{ detail.shift.pendingOrders || 0 }} chưa xử lý</div>
              </div>
              <div class="rounded-lg border border-emerald-200 bg-emerald-50/40 p-3">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700">Thành công / Thất bại</div>
                <div class="text-xl font-bold font-mono text-emerald-700">{{ detail.shift.successOrders || 0 }} <span class="text-rose-600">/ {{ detail.shift.failedOrders || 0 }}</span></div>
                <div class="text-[10px] text-emerald-600">Đơn giao thành công / thất bại</div>
              </div>
              <div class="rounded-lg border border-slate-200 p-3">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Bình đã giao</div>
                <div class="text-xl font-bold font-mono text-slate-900">{{ detail.shift.totalDeliveredCylinders || 0 }}</div>
                <div class="text-[10px] text-slate-400">Bàn giao: {{ detail.shift.totalHandoverQuantity || 0 }} · Còn lại: {{ detail.shift.totalRemainingQuantity || 0 }}</div>
              </div>
              <div class="rounded-lg border border-emerald-200 bg-emerald-50/40 p-3">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700">Tổng tiền đã thu</div>
                <div class="text-base font-bold font-mono text-emerald-700 leading-tight">{{ formatCurrency(detail.shift.totalMoneyCollected) }}</div>
                <div class="text-[10px] text-emerald-600">Tổng giá trị đơn: {{ formatCurrency(detail.shift.totalOrderAmount) }}</div>
              </div>
              <div class="rounded-lg border border-slate-200 p-3">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Vỏ bình thu hồi</div>
                <div class="text-lg font-bold font-mono text-slate-900">{{ detail.shift.totalEmptyReturned || 0 }}</div>
                <div class="text-[10px] text-slate-400">Vỏ hỏng: {{ detail.shift.totalDamagedEmpty || 0 }}</div>
              </div>
              <div class="rounded-lg border border-slate-200 p-3">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Hàng còn lại</div>
                <div class="text-lg font-bold font-mono text-amber-700">{{ detail.shift.totalRemainingQuantity || 0 }}</div>
                <div class="text-[10px] text-slate-400">Bình chưa giao sẽ hoàn kho khi duyệt</div>
              </div>
              <div class="rounded-lg border border-slate-200 p-3 col-span-2">
                <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Ghi chú &amp; lý do phát sinh</div>
                <div class="text-[11px] text-slate-700 space-y-1">
                  <div v-if="detail.shift.notes"><span class="text-slate-500">Bàn giao:</span> {{ detail.shift.notes }}</div>
                  <div v-if="detail.shift.reportNote"><span class="text-slate-500">Báo cáo:</span> {{ detail.shift.reportNote }}</div>
                  <div v-if="!detail.shift.notes && !detail.shift.reportNote" class="text-slate-400 italic">Không có ghi chú</div>
                </div>
              </div>
            </div>

            <!-- Handover table -->
            <div class="rounded-lg border border-slate-200 overflow-hidden">
              <div class="px-3 py-2 bg-slate-50 border-b border-slate-200 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
                Phiếu bàn giao hàng hóa
              </div>
              <div class="overflow-x-auto">
                <table class="w-full text-xs text-left">
                  <thead class="bg-slate-50/60 text-[10px] uppercase tracking-wider text-slate-500 border-b border-slate-200">
                    <tr>
                      <th class="py-2 px-3">Loại bình</th>
                      <th class="py-2 px-3 text-center">Bàn giao</th>
                      <th class="py-2 px-3 text-center">Đã giao</th>
                      <th class="py-2 px-3 text-center">Còn lại</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-slate-100">
                    <tr v-for="item in detail.shift.handoverItems || []" :key="item.inventoryId">
                      <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType }}</td>
                      <td class="py-2 px-3 text-center font-mono text-slate-700">{{ item.handoverQuantity }}</td>
                      <td class="py-2 px-3 text-center font-mono text-emerald-700 font-semibold">{{ item.deliveredQuantity }}</td>
                      <td class="py-2 px-3 text-center font-mono text-amber-700 font-semibold">{{ item.remainingQuantity }}</td>
                    </tr>
                    <tr v-if="!(detail.shift.handoverItems || []).length">
                      <td colspan="4" class="py-3 px-3 text-center text-slate-400 italic text-[11px]">Không có dòng bàn giao</td>
                    </tr>
                  </tbody>
                </table>
              </div>
            </div>

            <!-- Orders -->
            <div>
              <h4 class="text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-2">Danh sách đơn hàng được phân công</h4>
              <div v-if="!(detail.shift.orders || []).length" class="text-xs text-slate-400 italic py-3">Chưa có đơn hàng</div>
              <div v-else class="space-y-2">
                <div v-for="order in detail.shift.orders" :key="order.id" class="rounded-lg border border-slate-200 p-3 text-xs">
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="font-mono font-bold text-slate-900">{{ order.orderCode }}</span>
                    <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border" :class="orderMeta(order.status).badge">{{ orderMeta(order.status).label }}</span>
                    <span class="text-slate-700 font-semibold">{{ order.customerName }}</span>
                    <span class="font-mono text-slate-500">{{ order.customerPhone }}</span>
                    <span class="ml-auto font-mono font-bold text-slate-900">{{ formatCurrency(order.totalAmount) }}</span>
                  </div>
                  <div class="mt-1 text-[11px] text-slate-500">{{ order.deliveryAddress }}</div>
                  <div class="mt-1 flex flex-wrap gap-1">
                    <span
                      v-for="item in (order.items || [])"
                      :key="item.id"
                      class="inline-flex items-center gap-1 px-1.5 py-0.5 rounded bg-slate-100 text-[10px] text-slate-700 border border-slate-200"
                    >
                      {{ item.containerType }} x{{ item.quantity }}
                    </span>
                  </div>
                  <div v-if="order.failureReason" class="mt-1.5 rounded border border-rose-200 bg-rose-50 px-2 py-1 text-[11px] text-rose-700">
                    <span class="font-semibold">Giao thất bại:</span> {{ order.failureReason }}
                  </div>
                  <div v-else-if="order.cancelReason" class="mt-1.5 rounded border border-slate-200 bg-slate-50 px-2 py-1 text-[11px] text-slate-600">
                    <span class="font-semibold">Đã hủy:</span> {{ order.cancelReason }}
                  </div>
                </div>
              </div>
            </div>

            <!-- Reports -->
            <div>
              <h4 class="text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-2">Phiếu báo cáo giao gas</h4>
              <div v-if="!(detail.shift.reports || []).length" class="text-xs text-slate-400 italic py-3">Chưa có phiếu báo cáo giao gas</div>
              <div v-else class="space-y-2">
                <div v-for="rp in detail.shift.reports" :key="rp.id" class="rounded-lg border border-slate-200 p-3 text-xs">
                  <div class="flex flex-wrap items-center gap-2">
                    <span class="font-mono font-bold text-slate-900">{{ rp.containerType }} x{{ rp.quantity }}</span>
                    <span class="px-1.5 py-0.5 rounded text-[10px] font-bold border" :class="paymentMeta(rp.paymentStatus).badge">{{ paymentMeta(rp.paymentStatus).label }}</span>
                    <span class="text-slate-600">{{ rp.customerName }}</span>
                    <span class="ml-auto font-mono font-bold text-emerald-700">Thực thu: {{ formatCurrency(rp.actualReceived) }}</span>
                  </div>
                  <div class="mt-1 flex flex-wrap gap-x-4 text-[11px] text-slate-600">
                    <span>Đơn giá: <span class="font-mono">{{ formatCurrency(rp.unitPrice) }}</span></span>
                    <span>Thành tiền: <span class="font-mono">{{ formatCurrency(rp.total) }}</span></span>
                    <span>Vỏ thu: {{ rp.emptyReturnedQty || 0 }}<template v-if="rp.damagedEmptyQty"> / {{ rp.damagedEmptyQty }} hỏng</template></span>
                    <span v-if="rp.reportDate">Ngày: {{ formatDate(rp.reportDate) }}</span>
                  </div>
                  <p v-if="rp.notes" class="mt-1 text-slate-500 italic">{{ rp.notes }}</p>
                  <a v-if="rp.receiptUrl" :href="rp.receiptUrl" target="_blank" class="mt-1 inline-flex min-h-[44px] items-center text-[11px] font-semibold text-blue-600 hover:underline">
                    Xem biên lai chuyển khoản
                  </a>
                </div>
              </div>
            </div>

            <!-- Adjustment alerts -->
            <div v-if="detail.shift.status === 'ADJUSTMENT_REQUESTED'" class="rounded-lg border border-rose-200 bg-rose-50 p-3 text-xs text-rose-700">
              <span class="font-semibold">Đang yêu cầu shipper điều chỉnh báo cáo.</span>
              <span v-if="detail.shift.adjustmentReason"> Lý do: {{ detail.shift.adjustmentReason }}</span>
            </div>
            <div v-else-if="detail.shift.status === 'APPROVED'" class="rounded-lg border border-emerald-200 bg-emerald-50 p-3 text-xs text-emerald-700">
              <span class="font-semibold">Báo cáo đã được duyệt.</span>
              <span v-if="detail.shift.approvedByName"> Người duyệt: {{ detail.shift.approvedByName }}.</span>
              <span v-if="detail.shift.approvedAt"> Lúc {{ formatDateTime(detail.shift.approvedAt) }}.</span>
            </div>

            <!-- Request adjustment form -->
            <div v-if="detail.showAdjustForm && detail.shift.status === 'SUBMITTED'" class="rounded-lg border border-rose-200 bg-rose-50/60 p-3">
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-rose-700 mb-1.5">Lý do yêu cầu shipper điều chỉnh <span>*</span></label>
              <textarea
                v-model="detail.adjustReason"
                rows="2"
                class="w-full px-3 py-2 bg-white border border-rose-300 rounded-lg text-xs focus:outline-none focus:border-rose-600 resize-none"
                placeholder="Ví dụ: Sai số bình đã giao, thiếu vỏ thu hồi, số tiền thực thu chưa đúng..."
              ></textarea>
              <p v-if="detail.adjustError" class="text-[11px] text-rose-600 mt-1">{{ detail.adjustError }}</p>
              <div class="flex justify-end gap-2 mt-2">
                <button
                  @click="detail.showAdjustForm = false; detail.adjustError = ''"
                  class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-50 transition-colors"
                >
                  Hủy
                </button>
                <button
                  @click="submitRequestAdjustment"
                  :disabled="detail.actionLoading"
                  class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-rose-600 hover:bg-rose-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
                >
                  {{ detail.actionLoading ? 'Đang gửi...' : 'Gửi yêu cầu điều chỉnh' }}
                </button>
              </div>
            </div>
          </div>
        </div>

        <div v-if="!detail.loading && detail.shift" class="px-4 sm:px-5 py-3.5 border-t border-slate-200 bg-slate-50 rounded-b-2xl flex flex-wrap items-center justify-end gap-2">
          <template v-if="detail.shift.status === 'SUBMITTED'">
            <button
              @click="detail.showAdjustForm = !detail.showAdjustForm"
              :disabled="detail.actionLoading"
              class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
            >
              Yêu cầu điều chỉnh
            </button>
            <button
              @click="submitApproveDetail"
              :disabled="detail.actionLoading"
              class="inline-flex min-h-[44px] items-center justify-center px-3.5 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg transition-colors disabled:opacity-50"
            >
              {{ detail.actionLoading ? 'Đang xử lý...' : 'Duyệt báo cáo' }}
            </button>
          </template>
          <button
            @click="detail.isOpen = false"
            class="inline-flex min-h-[44px] items-center justify-center px-3 py-1.5 bg-white border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg hover:bg-slate-100 transition-colors"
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

const tabs = [
  { value: 'TEAM', label: 'Đội giao hàng' },
  { value: 'SHIFTS', label: 'Phiếu bàn giao & báo cáo' }
]

const activeTab = ref('TEAM')
const loadingShippers = ref(false)
const loadingShifts = ref(false)
const actionId = ref(null)

const shippers = ref([])
const shifts = ref([])
const allShifts = ref([])
const inventories = ref([])
const eligibleOrders = ref([])

const shipperKeyword = ref('')
const shiftFilters = reactive({ status: '', shipperId: '', fromDate: '', toDate: '' })

const toast = reactive({ message: '', type: 'success' })
let toastTimer = null

const createModal = reactive({
  isOpen: false,
  loadingOrders: false,
  saving: false,
  error: '',
  shipperId: '',
  deliveryDate: '',
  notes: '',
  searchKeyword: '',
  selectedOrderIds: [],
  handoverRows: []
})

const detail = reactive({
  isOpen: false,
  loading: false,
  shift: null,
  actionLoading: false,
  showAdjustForm: false,
  adjustReason: '',
  adjustError: '',
  error: ''
})

const shiftStatusOptions = DELIVERY_SHIFT_STATUS_META

const OPEN_STATUSES = ['WAITING_CONFIRM', 'IN_PROGRESS', 'SUBMITTED', 'ADJUSTMENT_REQUESTED']

const filteredShippers = computed(() => {
  const kw = shipperKeyword.value.trim().toLowerCase()
  if (!kw) return shippers.value
  return shippers.value.filter(s =>
    [s.name, s.username, s.phone].some(v => String(v || '').toLowerCase().includes(kw))
  )
})

const activeShipperCount = computed(() => shippers.value.filter(s => !!s.activeShiftId).length)
const openShiftCount = computed(() => allShifts.value.filter(s => OPEN_STATUSES.includes(s.status)).length)
const pendingApprovalCount = computed(() => allShifts.value.filter(s => s.status === 'SUBMITTED').length)
const totalMoneyCollected = computed(() =>
  shippers.value.reduce((sum, s) => sum + (Number(s.totalMoneyCollected) || 0), 0)
)

const filteredEligibleOrders = computed(() => {
  const kw = createModal.searchKeyword.trim().toLowerCase()
  if (!kw) return eligibleOrders.value
  return eligibleOrders.value.filter(o =>
    [o.orderCode, o.customerName, o.customerPhone, o.deliveryAddress, o.assignedEmployeeName]
      .some(v => String(v || '').toLowerCase().includes(kw))
  )
})

function shiftMeta(status, fallbackLabel) {
  return DELIVERY_SHIFT_STATUS_META[status] || {
    label: fallbackLabel || status || '—',
    short: fallbackLabel || status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200',
    dot: 'bg-slate-400'
  }
}

function orderMeta(status) {
  return CUSTOMER_ORDER_STATUS_META[status] || {
    label: status || '—',
    short: status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

function paymentMeta(status) {
  return PAYMENT_STATUS_META[status] || {
    label: status || '—',
    badge: 'bg-slate-100 text-slate-600 border-slate-200'
  }
}

function initials(name) {
  const n = String(name || '').trim()
  if (!n) return 'SH'
  const parts = n.split(/\s+/)
  return (parts.length > 1 ? parts[0][0] + parts[parts.length - 1][0] : n.slice(0, 2)).toUpperCase()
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

function todayISO() {
  const d = new Date()
  const off = d.getTimezoneOffset()
  return new Date(d.getTime() - off * 60000).toISOString().slice(0, 10)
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
  const allIdx = allShifts.value.findIndex(s => s.id === updated.id)
  if (allIdx >= 0) allShifts.value[allIdx] = updated
  else allShifts.value.unshift(updated)
}

async function loadShippers() {
  loadingShippers.value = true
  try {
    shippers.value = await deliveryShiftService.getShipperSummaries()
  } catch (err) {
    showToast(err?.response?.data?.message || err.message || 'Không tải được danh sách shipper', 'error')
  } finally {
    loadingShippers.value = false
  }
}

async function loadShifts() {
  loadingShifts.value = true
  try {
    const params = {}
    if (shiftFilters.status) params.status = shiftFilters.status
    if (shiftFilters.shipperId) params.shipperId = shiftFilters.shipperId
    if (shiftFilters.fromDate) params.fromDate = shiftFilters.fromDate
    if (shiftFilters.toDate) params.toDate = shiftFilters.toDate
    shifts.value = await deliveryShiftService.getShifts(params)
  } catch (err) {
    showToast(err?.response?.data?.message || err.message || 'Không tải được danh sách phiếu bàn giao', 'error')
  } finally {
    loadingShifts.value = false
  }
}

async function loadAllShifts() {
  try {
    allShifts.value = await deliveryShiftService.getShifts()
  } catch (err) {
    console.warn('Không tải được thống kê phiếu bàn giao:', err?.message || err)
  }
}

async function loadInventories() {
  try {
    const result = await inventoryService.getInventories()
    inventories.value = result?.data || result || []
  } catch (err) {
    console.warn('Không tải được tồn kho:', err?.message || err)
  }
}

async function refreshAll() {
  await Promise.all([loadShippers(), loadShifts(), loadAllShifts(), loadInventories()])
}

function clearShiftFilters() {
  shiftFilters.status = ''
  shiftFilters.shipperId = ''
  shiftFilters.fromDate = ''
  shiftFilters.toDate = ''
  loadShifts()
}

// ===== Create shift =====
function openCreate(shipper = null) {
  if (shipper && (shipper.activeShiftId || shipper.status !== 'ACTIVE')) {
    showToast('Shipper này đang có ca mở hoặc tạm nghỉ, không thể lập phiếu mới', 'error')
    return
  }
  createModal.isOpen = true
  createModal.error = ''
  createModal.saving = false
  createModal.shipperId = shipper?.id || ''
  createModal.deliveryDate = todayISO()
  createModal.notes = ''
  createModal.searchKeyword = ''
  createModal.selectedOrderIds = []
  createModal.handoverRows = []
  createModal.loadingOrders = true

  Promise.all([
    customerOrderService.getOrders(),
    loadInventories()
  ]).then(([orders]) => {
    const list = Array.isArray(orders) ? orders : []
    eligibleOrders.value = list.filter(o =>
      (o.status === 'PENDING' || o.status === 'ASSIGNED') && !o.deliveryShiftId
    )
  }).catch(err => {
    eligibleOrders.value = []
    createModal.error = err?.response?.data?.message || err.message || 'Không tải được danh sách đơn hàng'
  }).finally(() => {
    createModal.loadingOrders = false
  })
}

function isOrderSelected(orderId) {
  return createModal.selectedOrderIds.includes(orderId)
}

function toggleOrder(order) {
  const id = order.id
  const idx = createModal.selectedOrderIds.indexOf(id)
  if (idx >= 0) createModal.selectedOrderIds.splice(idx, 1)
  else createModal.selectedOrderIds.push(id)
  recomputeHandoverRows()
}

function recomputeHandoverRows() {
  const prevMap = {}
  createModal.handoverRows.forEach(row => { prevMap[row.inventoryId] = row })

  const requiredByInv = {}
  const typeByInv = {}
  createModal.selectedOrderIds.forEach(id => {
    const order = eligibleOrders.value.find(o => o.id === id)
    if (!order) return
    ;(order.items || []).forEach(item => {
      if (!item.inventoryId) return
      requiredByInv[item.inventoryId] = (requiredByInv[item.inventoryId] || 0) + (Number(item.quantity) || 0)
      if (!typeByInv[item.inventoryId]) typeByInv[item.inventoryId] = item.containerType
    })
  })

  const invById = {}
  inventories.value.forEach(inv => { invById[inv.id] = inv })

  // Sắp xếp theo thứ tự tồn kho, các loại không tìm thấy xếp cuối
  const orderedIds = Object.keys(requiredByInv).sort((a, b) => {
    const ia = inventories.value.findIndex(i => i.id === a)
    const ib = inventories.value.findIndex(i => i.id === b)
    return (ia < 0 ? 9999 : ia) - (ib < 0 ? 9999 : ib)
  })

  createModal.handoverRows = orderedIds.map(invId => {
    const required = requiredByInv[invId]
    const inv = invById[invId]
    const prev = prevMap[invId]
    const prevQty = prev ? Number(prev.quantity) : NaN
    return {
      inventoryId: invId,
      containerType: inv?.containerType || typeByInv[invId] || 'Loại bình',
      required,
      available: inv && inv.fullQuantity != null ? Number(inv.fullQuantity) : null,
      quantity: Number.isFinite(prevQty) && prevQty >= required ? prevQty : required
    }
  })
}

async function submitCreate() {
  if (createModal.saving) return
  createModal.error = ''

  if (!createModal.shipperId) {
    createModal.error = 'Vui lòng chọn shipper nhận bàn giao'
    return
  }
  if (createModal.selectedOrderIds.length === 0) {
    createModal.error = 'Vui lòng chọn ít nhất một đơn hàng để phân công'
    return
  }
  if (createModal.handoverRows.length === 0) {
    createModal.error = 'Không có hàng hóa để bàn giao cho các đơn đã chọn'
    return
  }
  for (const row of createModal.handoverRows) {
    const qty = Number(row.quantity)
    if (!Number.isInteger(qty) || qty < row.required) {
      createModal.error = `Số lượng bàn giao ${row.containerType} phải là số nguyên và tối thiểu ${row.required} bình`
      return
    }
    if (row.available != null && qty > row.available) {
      createModal.error = `Tồn kho ${row.containerType} chỉ còn ${row.available} bình, không đủ bàn giao ${qty} bình`
      return
    }
  }

  const shipper = shippers.value.find(s => s.id === createModal.shipperId)
  if (!shipper) {
    createModal.error = 'Không tìm thấy shipper nhận bàn giao'
    return
  }
  if (shipper.activeShiftId) {
    createModal.error = `Shipper ${shipper.name || shipper.username} đang có ca ${shipper.activeShiftCode || ''} chưa được duyệt, không thể lập phiếu mới`
    return
  }
  if (shipper.status !== 'ACTIVE') {
    createModal.error = `Shipper ${shipper.name || shipper.username} đang tạm nghỉ, không thể lập phiếu bàn giao`
    return
  }
  const payload = {
    shipperId: createModal.shipperId,
    deliveryDate: createModal.deliveryDate || null,
    notes: createModal.notes.trim() || null,
    orderIds: [...createModal.selectedOrderIds],
    items: createModal.handoverRows.map(row => ({
      inventoryId: row.inventoryId,
      quantity: Number(row.quantity)
    }))
  }

  createModal.saving = true
  try {
    const created = await deliveryShiftService.createShift(payload)
    createModal.isOpen = false
    showToast(`Đã lập phiếu bàn giao ${created?.code || ''} cho ${shipper?.name || 'shipper'}`)
    activeTab.value = 'SHIFTS'
    await Promise.all([loadShippers(), loadShifts(), loadAllShifts(), loadInventories()])
    if (created?.id) openDetail(created.id)
  } catch (err) {
    createModal.error = err?.response?.data?.message || err.message || 'Không lập được phiếu bàn giao'
  } finally {
    createModal.saving = false
  }
}

// ===== Shift detail / report =====
async function openDetail(id, showAdjustForm = false) {
  detail.isOpen = true
  detail.loading = true
  detail.shift = null
  detail.error = ''
  detail.showAdjustForm = !!showAdjustForm
  detail.adjustReason = ''
  detail.adjustError = ''
  try {
    const shift = await deliveryShiftService.getShiftById(id)
    detail.shift = shift
    replaceShift(shift)
  } catch (err) {
    detail.error = err?.response?.data?.message || err.message || 'Không tải được chi tiết ca giao hàng'
  } finally {
    detail.loading = false
  }
}

async function approveShiftFromList(shift) {
  if (!shift || actionId.value) return
  const confirmed = window.confirm(
    `Duyệt báo cáo ca ${shift.code} của ${shift.shipperName || 'shipper'}?\n` +
    `Bình đã giao: ${shift.totalDeliveredCylinders || 0} · Còn lại hoàn kho: ${shift.totalRemainingQuantity || 0}\n` +
    `Tiền đã thu: ${formatCurrency(shift.totalMoneyCollected)}`
  )
  if (!confirmed) return
  actionId.value = shift.id
  try {
    const updated = await deliveryShiftService.approveShift(shift.id)
    replaceShift(updated)
    showToast(`Đã duyệt báo cáo ca ${shift.code}`)
    await loadShippers()
    await loadInventories()
  } catch (err) {
    showToast(err?.response?.data?.message || err.message || 'Không duyệt được báo cáo', 'error')
  } finally {
    actionId.value = null
  }
}

async function submitApproveDetail() {
  if (!detail.shift || detail.actionLoading) return
  const shift = detail.shift
  const confirmed = window.confirm(
    `Duyệt báo cáo ca ${shift.code} của ${shift.shipperName || 'shipper'}?\n` +
    `Bình đã giao: ${shift.totalDeliveredCylinders || 0} · Còn lại hoàn kho: ${shift.totalRemainingQuantity || 0}\n` +
    `Tiền đã thu: ${formatCurrency(shift.totalMoneyCollected)}`
  )
  if (!confirmed) return
  detail.actionLoading = true
  detail.error = ''
  try {
    const updated = await deliveryShiftService.approveShift(shift.id)
    detail.shift = updated
    replaceShift(updated)
    showToast(`Đã duyệt báo cáo ca ${shift.code}`)
    detail.showAdjustForm = false
    await loadShippers()
    await loadInventories()
  } catch (err) {
    detail.error = err?.response?.data?.message || err.message || 'Không duyệt được báo cáo'
  } finally {
    detail.actionLoading = false
  }
}

async function submitRequestAdjustment() {
  if (!detail.shift || detail.actionLoading) return
  const reason = (detail.adjustReason || '').trim()
  if (!reason) {
    detail.adjustError = 'Vui lòng nhập lý do yêu cầu điều chỉnh'
    return
  }
  detail.actionLoading = true
  detail.adjustError = ''
  detail.error = ''
  try {
    const updated = await deliveryShiftService.requestAdjustment(detail.shift.id, reason)
    detail.shift = updated
    replaceShift(updated)
    detail.showAdjustForm = false
    detail.adjustReason = ''
    showToast(`Đã gửi yêu cầu điều chỉnh cho shipper ca ${updated.code || ''}`)
    await loadShippers()
  } catch (err) {
    detail.adjustError = err?.response?.data?.message || err.message || 'Không gửi được yêu cầu điều chỉnh'
  } finally {
    detail.actionLoading = false
  }
}

onMounted(() => {
  refreshAll()
})
</script>
