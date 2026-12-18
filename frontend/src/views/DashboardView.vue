<template>
  <EmployeeLayout :wide="true" @refresh="loadAllData">
    <!-- Header Section -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-orange-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Trung Tâm Điều Hành Doanh Nghiệp</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-900 text-white">Live Data</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          Số liệu đồng bộ trực tiếp từ SQL Server: Kho gas, Giao hàng ca, Đơn online /shop, Công nợ &amp; Nhập hàng NCC
          <span v-if="lastUpdatedAt" class="ml-1 font-mono text-slate-600">· Cập nhật lúc {{ lastUpdatedAt }}</span>
        </p>
      </div>

      <div class="flex items-center gap-2">
        <span class="text-xs font-semibold text-slate-500">Ngày làm việc:</span>
        <input
          type="date"
          v-model="currentDate"
          @change="loadAllData"
          class="text-xs font-semibold text-slate-800 bg-white border border-slate-300 rounded-lg px-3 py-1.5 shadow-2xs focus:outline-none focus:border-slate-800 transition-colors cursor-pointer"
        />
      </div>
    </div>

    <!-- Error Notice if any endpoint failed -->
    <div
      v-if="loadError"
      class="mb-5 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-xs text-rose-700"
    >
      <span class="font-medium">{{ loadError }}</span>
      <button
        type="button"
        class="rounded-md bg-rose-700 px-3 py-1 font-bold text-white hover:bg-rose-800"
        @click="loadAllData"
      >
        Thử tải lại
      </button>
    </div>

    <!-- Phase 6B: Dashboard Summary & Financial -->
    <div class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs mb-6">
      <div class="flex flex-wrap items-center justify-between gap-2 mb-3">
        <div>
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Tổng Hợp Doanh Nghiệp &amp; Tài Chính</h3>
          <p class="text-xs text-slate-500 mt-0.5">
            Nguồn: /dashboard/summary và /dashboard/financial · Tổng toàn thời gian &amp; tháng
            <span v-if="reportMonthLabel" class="ml-1 font-mono text-slate-600">· {{ reportMonthLabel }}</span>
          </p>
        </div>
      </div>

      <div v-if="summaryError" class="mb-3 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
        {{ summaryError }}
      </div>

      <div v-if="dashboardSummary" class="grid grid-cols-2 lg:grid-cols-5 gap-3 mb-4">
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Tổng đơn hàng</div>
          <div class="text-xl font-bold font-mono text-slate-900 mt-1">{{ dashboardSummary.totalOrders ?? 0 }}</div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700">Tổng doanh thu</div>
          <div class="text-lg font-bold font-mono text-emerald-700 mt-1">{{ formatCurrency(dashboardSummary.totalRevenue) }}</div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Khách đang hoạt động</div>
          <div class="text-xl font-bold font-mono text-slate-900 mt-1">{{ dashboardSummary.activeCustomers ?? 0 }}</div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-amber-700">Mặt hàng sắp hết</div>
          <div class="text-xl font-bold font-mono text-amber-700 mt-1">{{ dashboardSummary.lowStockItems ?? 0 }}</div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-violet-700">Chờ phê duyệt</div>
          <div class="text-xl font-bold font-mono text-violet-700 mt-1">{{ dashboardSummary.pendingApprovals ?? 0 }}</div>
        </div>
      </div>

      <!-- Chỉ hiển thị khối tài chính khi có quyền FINANCIAL_DASHBOARD_VIEW -->
      <template v-if="hasPermission('FINANCIAL_DASHBOARD_VIEW')">
      <div v-if="financialError" class="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
        {{ financialError }}
      </div>

      <div v-else-if="hasFinancialData" class="space-y-4">
        <div class="grid grid-cols-1 lg:grid-cols-2 gap-3">
          <!-- Tổng toàn thời gian -->
          <div class="rounded-xl border border-slate-200 p-3.5">
            <div class="flex flex-wrap items-center justify-between gap-1 mb-2">
              <div class="text-[11px] font-bold uppercase tracking-wider text-slate-600">Tổng toàn thời gian</div>
              <span class="text-[10px] font-mono text-slate-400">
                {{ financialData.deliveryCount ?? 0 }} phiếu giao · {{ financialData.deliveredQuantity ?? 0 }} bình
              </span>
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Doanh thu</div>
                <div class="text-lg font-bold font-mono text-emerald-700 mt-0.5">{{ formatCurrency(financialData.revenue) }}</div>
              </div>
              <div>
                <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Tổng chi phí</div>
                <div class="text-lg font-bold font-mono text-rose-700 mt-0.5">
                  <span v-if="financialData.maskedCost" class="text-slate-400 text-xs">*** Đã ẩn (thiếu COST_VIEW)</span>
                  <span v-else>{{ formatCurrency(financialData.totalExpense) }}</span>
                </div>
              </div>
              <div>
                <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Lợi nhuận gộp</div>
                <div class="text-base font-bold font-mono mt-0.5" :class="profitClass(financialData.grossProfit)">
                  <span v-if="financialData.maskedProfit || financialData.grossProfit === null" class="text-slate-400 text-xs">*** Đã ẩn (thiếu PROFIT_VIEW)</span>
                  <span v-else>{{ formatCurrency(financialData.grossProfit) }}</span>
                </div>
              </div>
              <div>
                <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Lợi nhuận ròng</div>
                <div class="text-base font-bold font-mono mt-0.5" :class="profitClass(financialData.netProfit)">
                  <span v-if="financialData.maskedProfit || financialData.netProfit === null" class="text-slate-400 text-xs">*** Đã ẩn (thiếu PROFIT_VIEW)</span>
                  <span v-else>{{ formatCurrency(financialData.netProfit) }}</span>
                </div>
              </div>
            </div>
            <div class="mt-3 pt-2 border-t border-slate-100 flex flex-wrap gap-x-4 gap-y-1 text-[10px] text-slate-500">
              <span>Giá vốn (COGS): <strong class="font-mono" :class="financialData.maskedCost ? 'text-slate-400' : 'text-slate-700'">{{ financialData.maskedCost ? '***' : formatCurrency(financialData.cogs) }}</strong></span>
              <span>Chi phí vận hành: <strong class="font-mono" :class="financialData.maskedCost ? 'text-slate-400' : 'text-slate-700'">{{ financialData.maskedCost ? '***' : formatCurrency(financialData.operatingExpense) }}</strong></span>
              <span>Mua vỏ: <strong class="font-mono" :class="financialData.maskedCost ? 'text-slate-400' : 'text-slate-700'">{{ financialData.maskedCost ? '***' : formatCurrency(financialData.shellPurchaseCost) }}</strong></span>
              <span>Hóa đơn NCC: <strong class="font-mono" :class="financialData.maskedCost ? 'text-slate-400' : 'text-slate-700'">{{ financialData.maskedCost ? '***' : formatCurrency(financialData.supplierInvoiceCost) }}</strong></span>
            </div>
          </div>

          <!-- Tháng hiện tại -->
          <div class="rounded-xl border border-slate-200 p-3.5">
            <div class="flex flex-wrap items-center justify-between gap-1 mb-2">
              <div class="text-[11px] font-bold uppercase tracking-wider text-slate-600">
                Tháng <span class="font-mono">{{ reportMonthLabel || '—' }}</span>
              </div>
              <span class="text-[10px] text-slate-400">Doanh thu · Chi phí · Lợi nhuận</span>
            </div>
            <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
              <div>
                <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Doanh thu tháng</div>
                <div class="text-base font-bold font-mono text-emerald-700 mt-0.5">{{ formatCurrency(financialData.monthlyRevenue) }}</div>
              </div>
              <div>
                <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Chi phí tháng</div>
                <div class="text-base font-bold font-mono text-rose-700 mt-0.5">
                  <span v-if="financialData.maskedCost" class="text-slate-400 text-xs">*** Đã ẩn (COST_VIEW)</span>
                  <span v-else>{{ formatCurrency(financialData.monthlyExpense) }}</span>
                </div>
              </div>
              <div>
                <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold">Lợi nhuận tháng</div>
                <div class="text-base font-bold font-mono mt-0.5" :class="profitClass(financialData.monthlyProfit)">
                  <span v-if="financialData.maskedProfit || financialData.monthlyProfit === null" class="text-slate-400 text-xs">*** Đã ẩn (PROFIT_VIEW)</span>
                  <span v-else>{{ formatCurrency(financialData.monthlyProfit) }}</span>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- Tiền mặt / Chuyển khoản & AR / AP / Cash balance -->
        <div class="grid grid-cols-2 lg:grid-cols-5 gap-3">
          <div class="rounded-lg border border-slate-200 p-3">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700">Tiền mặt thu</div>
            <div class="text-base font-bold font-mono text-emerald-700 mt-1">{{ formatCurrency(financialData.cashReceived) }}</div>
          </div>
          <div class="rounded-lg border border-slate-200 p-3">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-sky-700">Chuyển khoản thu</div>
            <div class="text-base font-bold font-mono text-sky-700 mt-1">{{ formatCurrency(financialData.transferReceived) }}</div>
          </div>
          <div class="rounded-lg border border-slate-200 p-3">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-600">Số dư tiền mặt</div>
            <div class="text-base font-bold font-mono mt-1" :class="profitClass(financialData.cashBalance)">{{ formatCurrency(financialData.cashBalance) }}</div>
          </div>
          <div class="rounded-lg border border-slate-200 p-3">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-rose-700">Khoản phải thu (AR)</div>
            <div class="text-base font-bold font-mono text-rose-700 mt-1">{{ formatCurrency(financialData.accountsReceivable) }}</div>
          </div>
          <div class="rounded-lg border border-slate-200 p-3">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-amber-700">Khoản phải trả (AP)</div>
            <div class="text-base font-bold font-mono text-amber-700 mt-1">{{ formatCurrency(financialData.accountsPayable) }}</div>
          </div>
        </div>
      </div>
      </template>
    </div>

    <!-- Executive KPI Row: 4 Metric Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <!-- 1. Doanh Thu Toàn Hệ Thống -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase">Doanh Thu Toàn Hệ Thống</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-mono font-semibold bg-slate-100 text-slate-600">{{ reportMonthLabel || 'Tổng' }}</span>
        </div>
        <div class="text-2xl font-bold font-mono text-slate-900 tracking-tight">
          {{ formatCurrency(financialData.revenue ?? dashboardSummary?.totalRevenue) }}
        </div>
        <div class="text-xs text-slate-500 mt-1 flex flex-wrap items-center justify-between gap-1">
          <span>Tháng: <strong class="text-slate-800">{{ formatCurrency(financialData.monthlyRevenue ?? dashboardSummary?.monthlyRevenue) }}</strong></span>
          <span>Phiếu giao: <strong class="text-slate-800">{{ financialData.deliveryCount ?? dashboardSummary?.deliveryCount ?? 0 }}</strong></span>
        </div>
      </div>

      <!-- 2. Dòng Tiền Thực Thu (Tiền Mặt / Chuyển Khoản) -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase">Dòng Tiền Thực Thu</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">Toàn hệ thống</span>
        </div>
        <div class="text-2xl font-bold font-mono text-emerald-600 tracking-tight">
          {{ formatCurrency(totalReceived) }}
        </div>
        <div class="text-xs text-slate-500 mt-1">
          Tiền mặt: <strong class="text-slate-800">{{ formatCurrency(financialData.cashReceived ?? dashboardSummary?.cashReceived) }}</strong>
          · Chuyển khoản: <strong class="text-slate-800">{{ formatCurrency(financialData.transferReceived ?? dashboardSummary?.transferReceived) }}</strong>
        </div>
      </div>

      <!-- 3. Tổng Công Nợ Sổ Nợ -->
      <div v-if="hasAnyPermission(['CUSTOMER_CREDIT_VIEW', 'FINANCIAL_DASHBOARD_VIEW'])" class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="systemDebtMetrics.totalRemainingDebt > 0 ? 'border-rose-300 bg-rose-50/15' : ''">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-rose-600 uppercase">Tổng Công Nợ Sổ Nợ</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-rose-50 text-rose-700 border border-rose-200">Toàn hệ thống</span>
        </div>
        <div class="text-2xl font-bold font-mono text-rose-600 tracking-tight">
          {{ formatCurrency(systemDebtMetrics.totalRemainingDebt) }}
        </div>
        <div class="text-xs text-slate-500 mt-1">
          {{ systemDebtMetrics.unpaidBillsCount }} phiếu nợ · AR: <strong class="text-slate-700">{{ formatCurrency(financialData.accountsReceivable ?? dashboardSummary?.periodReceivable) }}</strong>
        </div>
      </div>

      <!-- 4. Tổng Vỏ Bình Khách Nợ Toàn Hệ Thống -->
      <div v-if="hasPermission('CUSTOMER_VIEW')" class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="systemShellMetrics.totalOwedShells > 0 ? 'border-amber-300 bg-amber-50/15' : ''">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase">Vỏ Bình Khách Đang Nợ</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-amber-50 text-amber-700 border border-amber-200">Toàn hệ thống</span>
        </div>
        <div class="text-2xl font-bold font-mono" :class="systemShellMetrics.totalOwedShells > 0 ? 'text-amber-700' : 'text-slate-900'">
          {{ systemShellMetrics.totalOwedShells }} <span class="text-xs font-normal text-slate-500">vỏ</span>
        </div>
        <div class="text-xs text-slate-500 mt-1">
          {{ systemShellMetrics.customersOwingCount }} khách nợ vỏ · {{ customersList.length }} khách hàng
        </div>
      </div>
    </div>

    <!-- Main Workspace Split -->
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
      <!-- Cột Trái (2 cols): Tồn Kho Gas & Đơn Hàng Online -->
      <div class="lg:col-span-2 space-y-6">
        <!-- Bảng Tồn Kho -->
        <div v-if="hasPermission('INVENTORY_VIEW')" class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
          <div class="p-4 border-b border-slate-100 flex items-center justify-between">
            <div>
              <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight flex items-center gap-2">
                <span class="w-2 h-2 rounded-full bg-slate-800"></span>
                Tình Trạng Tồn Kho Gas Thực Tế
              </h3>
              <p class="text-xs text-slate-500 mt-0.5">
                {{ lowStockCount > 0 ? `${lowStockCount} loại bình đang dưới ngưỡng an toàn` : 'Tất cả loại bình đều đạt ngưỡng tồn kho an toàn' }}
              </p>
            </div>
            <router-link
              to="/inventory"
              class="text-xs font-semibold text-slate-700 hover:text-slate-900 hover:underline"
            >
              Vào Quản Lý Kho &rarr;
            </router-link>
          </div>

          <div class="overflow-x-auto">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
                  <th class="py-2.5 px-4">Loại Bình Gas</th>
                  <th class="py-2.5 px-4 text-center">Bình Đầy Sẵn Có</th>
                  <th class="py-2.5 px-4 text-center">Vỏ Rỗng Tồn Bãi</th>
                  <th class="py-2.5 px-4 text-center">Ngưỡng An Toàn</th>
                  <th class="py-2.5 px-4 text-center">Trạng Thái Kho</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="inv in inventoryList" :key="inv.id" class="hover:bg-slate-50/70 transition-colors">
                  <td class="py-2.5 px-4">
                    <div class="flex items-center gap-2.5">
                      <span class="grid h-9 w-9 shrink-0 place-items-center overflow-hidden rounded-lg border border-slate-200 bg-slate-50">
                        <img
                          :src="resolveImageUrl(inv.imageUrl)"
                          :alt="inv.containerType"
                          class="h-full w-full object-contain p-0.5"
                          @error="(e) => (e.target.src = FALLBACK_IMAGE)"
                        />
                      </span>
                      <span class="font-bold text-slate-800">{{ inv.containerType }}</span>
                    </div>
                  </td>
                  <td class="py-3 px-4 text-center font-mono font-bold text-slate-900 text-sm">
                    {{ inv.fullQuantity }} <span class="text-[10px] font-normal text-slate-500">bình</span>
                  </td>
                  <td class="py-3 px-4 text-center font-mono text-slate-600">
                    {{ inv.emptyQuantity }} <span class="text-[10px] font-normal text-slate-400">vỏ</span>
                  </td>
                  <td class="py-3 px-4 text-center font-mono text-slate-500">
                    {{ inv.warningThreshold }}
                  </td>
                  <td class="py-3 px-4 text-center">
                    <span
                      v-if="inv.fullQuantity <= inv.warningThreshold"
                      class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-bold bg-rose-50 text-rose-700 border border-rose-200"
                    >
                      Báo động: Sắp hết
                    </span>
                    <span
                      v-else
                      class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200"
                    >
                      Đủ lượng cung ứng
                    </span>
                  </td>
                </tr>
                <tr v-if="!loading && inventoryList.length === 0">
                  <td colspan="5" class="py-6 text-center text-slate-400 text-xs">
                    Chưa có loại bình gas nào trong cơ sở dữ liệu kho.
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="p-3 bg-slate-50 border-t border-slate-100 flex items-center justify-between text-xs text-slate-600">
            <span>Tổng bình đầy toàn kho: <strong class="text-slate-900 font-mono">{{ totalFullStock }}</strong> bình</span>
            <span>Tổng vỏ rỗng sẵn sàng nạp: <strong class="text-slate-900 font-mono">{{ totalEmptyStock }}</strong> vỏ</span>
          </div>
        </div>

        <!-- Đơn Đặt Gas Online từ /shop -->
        <div v-if="hasAnyPermission(['SALES_ORDER_VIEW', 'DRIVER_OWN_DELIVERIES_VIEW'])" class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
          <div class="p-4 border-b border-slate-100 flex items-center justify-between gap-2">
            <div>
              <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight flex items-center gap-2">
                <span class="w-2 h-2 rounded-full bg-orange-600"></span>
                Đơn Đặt Gas Online Mới Nhất (/shop)
              </h3>
              <p class="text-xs text-slate-500 mt-0.5">
                {{ orderMetrics.pendingCount }} đơn chờ điều phối · {{ orderMetrics.inProgressCount }} đơn đang xử lý giao
              </p>
            </div>
            <router-link v-if="hasPermission('SALES_ORDER_VIEW')" to="/orders" class="text-xs font-semibold text-orange-700 hover:underline">
              Điều Phối Đơn &rarr;
            </router-link>
          </div>

          <div v-if="recentOnlineOrders.length" class="divide-y divide-slate-100">
            <div
              v-for="ord in recentOnlineOrders"
              :key="ord.id"
              class="flex flex-wrap items-center justify-between gap-3 px-4 py-3 text-xs hover:bg-slate-50"
            >
              <div class="min-w-0">
                <div class="flex items-center gap-2">
                  <span class="font-mono font-bold text-slate-900">#{{ ord.orderCode }}</span>
                  <span class="rounded border px-1.5 py-0.5 text-[10px] font-bold" :class="orderStatusMeta(ord.status).badge">
                    {{ ord.statusLabel || orderStatusMeta(ord.status).label }}
                  </span>
                </div>
                <p class="mt-0.5 text-slate-600 truncate">
                  {{ ord.customerName || 'Khách hàng' }} · {{ ord.deliveryAddress }}
                </p>
              </div>
              <div class="text-right shrink-0">
                <p class="font-mono font-bold text-slate-900">{{ formatCurrency(ord.totalAmount) }}</p>
                <p class="text-[10px] text-slate-500">{{ formatDateTime(ord.createdAt) }}</p>
              </div>
            </div>
          </div>
          <p v-else class="px-4 py-6 text-center text-xs text-slate-400">
            Chưa có đơn đặt gas trực tuyến nào từ cổng khách hàng.
          </p>
        </div>
      </div>
    </div>

    <!-- Phân Hệ Quản Trị Trung Tâm -->
    <div v-if="hasAnyPermission(['SALES_ORDER_VIEW', 'INVENTORY_VIEW', 'STOREFRONT_SETTING_MANAGE', 'USER_VIEW'])">
      <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight mb-3">Lối Tắt Nghiệp Vụ Quản Trị</h3>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <router-link
          v-if="hasPermission('SALES_ORDER_VIEW')"
          to="/orders"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="text-xs font-bold text-slate-900">1. Điều Phối Đơn Khách</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Duyệt đơn đặt từ /shop, gán shipper và theo dõi trạng thái giao.
            </p>
          </div>
        </router-link>

        <router-link
          v-if="hasPermission('INVENTORY_VIEW')"
          to="/inventory"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="text-xs font-bold text-slate-900">2. Kho Gas &amp; Sản Phẩm</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Quản lý tồn bình đầy, vỏ rỗng, giá bán tham khảo và kiểm kê kho.
            </p>
          </div>
        </router-link>

        <router-link
          v-if="hasPermission('STOREFRONT_SETTING_MANAGE')"
          to="/storefront-settings"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-orange-500 transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="text-xs font-bold text-slate-900">3. Cửa Hàng &amp; Trưng Bày 3D</span>
              <span class="text-orange-600 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Chọn bình gas từ Kho đưa lên vòng xoay 3D trang khách /shop.
            </p>
          </div>
        </router-link>

        <router-link
          v-if="hasPermission('USER_VIEW')"
          to="/users"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="text-xs font-bold text-slate-900">4. Nhân Sự &amp; Quyền Hạn</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Tạo tài khoản nhân viên, bổ nhiệm quản lý và theo dõi lương.
            </p>
          </div>
        </router-link>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import customerOrderService, { orderStatusMeta } from '../services/customerOrderService.js'
import customerService from '../services/customerService.js'
import debtService from '../services/debtService.js'
import { expenseService } from '../services/expenseService.js'
import { inventoryService } from '../services/inventoryService.js'
import dashboardService from '../services/dashboardService.js'
import { usePermissions } from '../composables/usePermissions.js'
import { FALLBACK_IMAGE, formatDateTime, resolveImageUrl } from '../utils/shop.js'

const { hasPermission, hasAnyPermission } = usePermissions()

const currentDate = ref(new Date().toISOString().split('T')[0])
const inventoryList = ref([])
const expensesList = ref([])
const customerOrders = ref([])
const debtsList = ref([])
const customersList = ref([])
const loading = ref(true)
const loadError = ref('')
const lastUpdatedAt = ref('')
const dashboardSummary = ref(null)
const financialData = ref({})
const summaryError = ref('')
const financialError = ref('')

const hasFinancialData = computed(() => Object.keys(financialData.value || {}).length > 0)
const reportMonthLabel = computed(() => financialData.value?.monthLabel || dashboardSummary.value?.monthLabel || '')

const totalReceived = computed(() => {
  const cash = Number(financialData.value?.cashReceived ?? dashboardSummary.value?.cashReceived) || 0
  const transfer = Number(financialData.value?.transferReceived ?? dashboardSummary.value?.transferReceived) || 0
  return cash + transfer
})

function profitClass(value) {
  if (value === null || value === undefined) return 'text-slate-400'
  return Number(value) < 0 ? 'text-rose-700' : 'text-emerald-700'
}

const systemDebtMetrics = computed(() => {
  const totalRemainingDebt = debtsList.value.reduce(
    (sum, d) => sum + (Number(d.remainingDebt) || 0),
    0
  )
  return {
    totalRemainingDebt,
    unpaidBillsCount: debtsList.value.length
  }
})

const systemShellMetrics = computed(() => {
  let totalOwedShells = 0
  let customersOwingCount = 0
  for (const c of customersList.value) {
    const qty = Number(c.owedEmptyQty) || 0
    if (qty > 0) {
      totalOwedShells += qty
      customersOwingCount += 1
    }
  }
  return { totalOwedShells, customersOwingCount }
})

const orderMetrics = computed(() => {
  const pendingCount = customerOrders.value.filter((o) => o.status === 'QUOTE_REQUESTED' || o.status === 'QUOTED' || o.status === 'PENDING').length
  const inProgressCount = customerOrders.value.filter((o) =>
    ['ASSIGNED', 'DELIVERING'].includes(o.status)
  ).length
  const todayOrders = customerOrders.value.filter((o) =>
    String(o.createdAt || '').startsWith(currentDate.value)
  )
  const todayAmount = todayOrders.reduce((sum, o) => sum + (Number(o.totalAmount) || 0), 0)
  return {
    pendingCount,
    inProgressCount,
    todayCount: todayOrders.length,
    todayAmount
  }
})

const recentOnlineOrders = computed(() => customerOrders.value.slice(0, 5))

const expensesMetrics = computed(() => {
  const totalAmount = expensesList.value.reduce((sum, e) => sum + (Number(e.amount) || 0), 0)
  return { totalAmount }
})

const totalFullStock = computed(() =>
  inventoryList.value.reduce((sum, i) => sum + (Number(i.fullQuantity) || 0), 0)
)

const totalEmptyStock = computed(() =>
  inventoryList.value.reduce((sum, i) => sum + (Number(i.emptyQuantity) || 0), 0)
)

const lowStockCount = computed(
  () => inventoryList.value.filter((i) => Number(i.fullQuantity) <= Number(i.warningThreshold)).length
)

function formatCurrency(amount) {
  if (amount === undefined || amount === null) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount)
}

async function loadSummary() {
  summaryError.value = ''
  try {
    dashboardSummary.value = await dashboardService.getSummary()
  } catch (err) {
    dashboardSummary.value = null
    const status = err?.status || err?.response?.status
    summaryError.value = status === 403
      ? 'Không đủ quyền xem tổng hợp dashboard (cần quyền DASHBOARD_VIEW).'
      : (err?.message || 'Không tải được dữ liệu tổng hợp dashboard.')
  }
}

async function loadFinancial() {
  financialError.value = ''
  financialData.value = {}
  try {
    financialData.value = await dashboardService.getFinancial()
  } catch (err) {
    financialData.value = {}
    const status = err?.status || err?.response?.status
    financialError.value = status === 403
      ? 'Không đủ quyền xem báo cáo tài chính (cần quyền FINANCIAL_DASHBOARD_VIEW).'
      : (err?.message || 'Không tải được báo cáo tài chính.')
  }
}

async function loadAllData() {
  loading.value = true
  loadError.value = ''
  let failedEndpoints = 0
  const track = (promise, fallback) =>
    promise.catch(() => {
      failedEndpoints += 1
      return fallback
    })

  const canInventory = hasPermission('INVENTORY_VIEW')
  const canExpenses = hasPermission('EXPENSE_MANAGE')
  const canOrders = hasAnyPermission(['SALES_ORDER_VIEW', 'DRIVER_OWN_DELIVERIES_VIEW'])
  const canDebts = hasPermission('CUSTOMER_CREDIT_VIEW')
  const canCustomers = hasPermission('CUSTOMER_VIEW')
  const canSummary = hasPermission('DASHBOARD_VIEW')
  const canFinancial = hasPermission('FINANCIAL_DASHBOARD_VIEW')

  // Chỉ gọi các API người dùng thực sự có quyền, tránh lỗi 403 giả trong dashboard.
  if (!canInventory) inventoryList.value = []
  if (!canExpenses) expensesList.value = []
  if (!canOrders) customerOrders.value = []
  if (!canDebts) debtsList.value = []
  if (!canCustomers) customersList.value = []
  if (!canSummary) { dashboardSummary.value = null; summaryError.value = '' }
  if (!canFinancial) { financialData.value = {}; financialError.value = '' }

  try {
    const [invRes, expRes, ordersRes, debtsRes, custRes] = await Promise.all([
      canInventory ? track(inventoryService.getInventories(), { data: [] }) : Promise.resolve({ data: [] }),
      canExpenses ? track(expenseService.getTodayExpenses(currentDate.value), { data: [] }) : Promise.resolve({ data: [] }),
      canOrders ? track(customerOrderService.getOrders(), []) : Promise.resolve([]),
      canDebts ? track(debtService.getDebts(), []) : Promise.resolve([]),
      canCustomers ? track(customerService.getAll(), { data: [] }) : Promise.resolve({ data: [] }),
      canSummary ? loadSummary() : Promise.resolve(),
      canFinancial ? loadFinancial() : Promise.resolve()
    ])

    inventoryList.value = invRes?.data || []
    expensesList.value = expRes?.data || []
    customerOrders.value = Array.isArray(ordersRes) ? ordersRes : []
    debtsList.value = Array.isArray(debtsRes) ? debtsRes : []
    customersList.value = Array.isArray(custRes?.data) ? custRes.data : (Array.isArray(custRes) ? custRes : [])
    lastUpdatedAt.value = new Date().toLocaleTimeString('vi-VN', { hour12: false })

    if (failedEndpoints > 0) {
      loadError.value = `Không đồng bộ được ${failedEndpoints} nguồn dữ liệu từ máy chủ. Kiểm tra lại kết nối Spring Boot (:8080).`
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadAllData()
})
</script>
