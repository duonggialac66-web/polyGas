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
            Nguồn: /dashboard/summary và /dashboard/financial
            <span v-if="dashboardSummary?.period" class="ml-1 font-mono text-slate-600">· Kỳ: {{ dashboardSummary.period }}</span>
          </p>
        </div>
      </div>

      <div v-if="summaryError" class="mb-3 rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
        {{ summaryError }}
      </div>

      <div v-if="dashboardSummary" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-3 mb-4">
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

      <div v-if="dashboardSummary?.financial" class="grid grid-cols-1 sm:grid-cols-2 gap-3 mb-4">
        <div class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Chi phí (kỳ)</div>
          <div class="mt-1 font-mono font-bold text-slate-900">
            <span v-if="dashboardSummary.financial.maskedCost" class="text-slate-400">*** Đã ẩn (thiếu quyền COST_VIEW)</span>
            <span v-else>{{ formatCurrency(dashboardSummary.financial.totalCost) }}</span>
          </div>
        </div>
        <div class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Lợi nhuận gộp</div>
          <div class="mt-1 font-mono font-bold text-slate-900">
            <span v-if="dashboardSummary.financial.maskedProfit" class="text-slate-400">*** Đã ẩn (thiếu quyền PROFIT_VIEW)</span>
            <span v-else>{{ formatCurrency(dashboardSummary.financial.grossProfit) }}</span>
          </div>
        </div>
      </div>

      <div v-if="financialError" class="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-xs text-amber-800">
        {{ financialError }}
      </div>

      <div v-else-if="hasFinancialData" class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Doanh thu</div>
          <div class="text-base font-bold font-mono text-slate-900 mt-1">{{ formatCurrency(financialData.revenue) }}</div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Giá vốn (COGS)</div>
          <div class="text-base font-bold font-mono text-slate-900 mt-1">
            <span v-if="financialData.maskedCost" class="text-xs text-slate-400">*** Đã ẩn (thiếu quyền COST_VIEW)</span>
            <span v-else>{{ formatCurrency(financialData.cogs) }}</span>
          </div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Chi phí vận hành</div>
          <div class="text-base font-bold font-mono text-slate-900 mt-1">{{ formatCurrency(financialData.operatingExpense) }}</div>
        </div>
        <div class="rounded-lg border border-emerald-200 bg-emerald-50/40 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-emerald-700">Lợi nhuận ròng</div>
          <div class="text-base font-bold font-mono text-emerald-700 mt-1">
            <span v-if="financialData.maskedProfit" class="text-xs text-slate-400">*** Đã ẩn (thiếu quyền PROFIT_VIEW)</span>
            <span v-else>{{ formatCurrency(financialData.netProfit) }}</span>
          </div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Số dư tiền mặt</div>
          <div class="text-base font-bold font-mono text-slate-900 mt-1">{{ formatCurrency(financialData.cashBalance) }}</div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-rose-700">Khoản phải thu</div>
          <div class="text-base font-bold font-mono text-rose-700 mt-1">{{ formatCurrency(financialData.accountsReceivable) }}</div>
        </div>
        <div class="rounded-lg border border-slate-200 p-3">
          <div class="text-[10px] font-semibold uppercase tracking-wider text-amber-700">Khoản phải trả</div>
          <div class="text-base font-bold font-mono text-amber-700 mt-1">{{ formatCurrency(financialData.accountsPayable) }}</div>
        </div>
      </div>
    </div>

    <!-- Executive KPI Row: 4 Metric Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <!-- 1. Doanh Thu Ca Trực -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase">Doanh Thu Ca Trực</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-mono font-semibold bg-slate-100 text-slate-600">{{ currentDate }}</span>
        </div>
        <div class="text-2xl font-bold font-mono text-slate-900 tracking-tight">
          {{ formatCurrency(salesMetrics.totalAmount) }}
        </div>
        <div class="text-xs text-slate-500 mt-1 flex items-center justify-between">
          <span>Số phiếu: <strong class="text-slate-800">{{ salesMetrics.totalBills }}</strong></span>
          <span>Bình giao: <strong class="text-slate-800">{{ salesMetrics.totalQuantity }}</strong></span>
        </div>
      </div>

      <!-- 2. Thực Thu Tiền Mặt -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase">Thực Thu Tiền Mặt</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">Trong ca</span>
        </div>
        <div class="text-2xl font-bold font-mono text-emerald-600 tracking-tight">
          {{ formatCurrency(salesMetrics.paidAmount) }}
        </div>
        <div class="text-xs text-slate-500 mt-1">
          <span v-if="canViewOrders">
            Đơn online ngày chọn: <strong class="text-slate-800">{{ orderMetrics.todayCount }}</strong> ({{ formatCurrency(orderMetrics.todayAmount) }})
          </span>
          <span v-else class="text-slate-400">
            Đơn online: Không thuộc phạm vi quyền
          </span>
        </div>
      </div>

      <!-- 3. Tổng Công Nợ Tiền Mặt Toàn Hệ Thống -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="systemDebtMetrics.totalRemainingDebt > 0 ? 'border-rose-300 bg-rose-50/15' : ''">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-rose-600 uppercase">Tổng Công Nợ Sổ Nợ</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-rose-50 text-rose-700 border border-rose-200">Toàn hệ thống</span>
        </div>
        <div class="text-2xl font-bold font-mono text-rose-600 tracking-tight">
          {{ formatCurrency(systemDebtMetrics.totalRemainingDebt) }}
        </div>
        <div class="text-xs text-slate-500 mt-1">
          {{ systemDebtMetrics.unpaidBillsCount }} phiếu nợ · Trong ngày: <strong class="text-slate-700">{{ formatCurrency(salesMetrics.todayDebtAmount) }}</strong>
        </div>
      </div>

      <!-- 4. Tổng Vỏ Bình Khách Nợ Toàn Hệ Thống -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="systemShellMetrics.totalOwedShells > 0 ? 'border-amber-300 bg-amber-50/15' : ''">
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
    <div class="grid grid-cols-1 xl:grid-cols-12 gap-6 mb-6 items-stretch">
      <!-- Bảng Tồn Kho -->
      <div class="xl:col-span-7 bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs flex flex-col">
          <div class="p-4 border-b border-slate-100 flex items-center justify-between">
            <div>
              <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight flex items-center gap-2">
                <span class="w-2 h-2 rounded-full bg-slate-800"></span>
                Tình Trạng Tồn Kho Gas Thực Tế
              </h3>
              <p v-if="canViewInventory" class="text-xs text-slate-500 mt-0.5">
                {{ lowStockCount > 0 ? `${lowStockCount} loại bình đang dưới ngưỡng an toàn` : 'Tất cả loại bình đều đạt ngưỡng tồn kho an toàn' }}
              </p>
              <p v-else class="text-xs text-slate-400 mt-0.5">
                Không thuộc phạm vi quyền xem tồn kho trực tiếp (cần quyền INVENTORY_VIEW).
              </p>
            </div>
            <router-link
              v-if="canViewInventory"
              to="/inventory"
              class="text-xs font-semibold text-slate-700 hover:text-slate-900 hover:underline"
            >
              Vào Quản Lý Kho &rarr;
            </router-link>
            <router-link
              v-else-if="canViewInventoryHistory"
              to="/inventory-history"
              class="text-xs font-semibold text-slate-700 hover:text-slate-900 hover:underline"
            >
              Xem Nhật Ký Kho &rarr;
            </router-link>
          </div>

          <div v-if="!canViewInventory" class="flex-1 px-4 py-6 text-center text-xs text-slate-400">
            Không thuộc phạm vi quyền — tài khoản hiện tại không xem chi tiết bảng tồn kho trực tiếp.
          </div>

          <template v-else>
          <div class="overflow-x-auto flex-1">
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

          <div class="mt-auto p-3 bg-slate-50 border-t border-slate-100 flex items-center justify-between text-xs text-slate-600">
            <span>Tổng bình đầy toàn kho: <strong class="text-slate-900 font-mono">{{ totalFullStock }}</strong> bình</span>
            <span>Tổng vỏ rỗng sẵn sàng nạp: <strong class="text-slate-900 font-mono">{{ totalEmptyStock }}</strong> vỏ</span>
          </div>
          </template>
      </div>

      <!-- Đơn Đặt Gas Online từ /shop -->
      <div class="xl:col-span-5 bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs flex flex-col">
          <div class="p-4 border-b border-slate-100 flex items-center justify-between gap-2">
            <div>
              <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight flex items-center gap-2">
                <span class="w-2 h-2 rounded-full bg-orange-600"></span>
                Đơn Đặt Gas Online Mới Nhất (/shop)
              </h3>
              <p v-if="canViewOrders" class="text-xs text-slate-500 mt-0.5">
                {{ orderMetrics.pendingCount }} đơn chờ điều phối · {{ orderMetrics.inProgressCount }} đơn đang xử lý giao
              </p>
              <p v-else class="text-xs text-slate-400 mt-0.5">
                Không thuộc phạm vi quyền xem đơn bán hàng (cần quyền SALES_ORDER_VIEW).
              </p>
            </div>
            <router-link v-if="canManageOrders" to="/orders" class="text-xs font-semibold text-orange-700 hover:underline">
              Điều Phối Đơn &rarr;
            </router-link>
          </div>

          <div v-if="!canViewOrders" class="px-4 py-6 text-center text-xs text-slate-400">
            Không thuộc phạm vi quyền — mục đơn đặt gas chỉ hiển thị cho nhân sự bán hàng / điều phối.
          </div>

          <div v-else-if="recentOnlineOrders.length" class="divide-y divide-slate-100">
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

    <!-- Phân Hệ Quản Trị Trung Tâm -->
    <div v-if="canManageOrders || canViewInventory || canViewStorefront || canViewUsers || canViewInventoryHistory || canViewAuditLogs">
      <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight mb-3">Lối Tắt Nghiệp Vụ Quản Trị</h3>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 gap-4">
        <router-link
          v-if="canManageOrders"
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
          v-if="canViewInventory"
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
          v-if="canViewStorefront"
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
          v-if="canViewUsers"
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

        <router-link
          v-if="canViewInventoryHistory"
          to="/inventory-history"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="text-xs font-bold text-slate-900">Nhật Ký Biến Động Kho</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Đối chiếu lịch sử nhập, xuất, điều chỉnh tồn kho với chứng từ NCC &amp; đơn giao.
            </p>
          </div>
        </router-link>

        <router-link
          v-if="canViewAuditLogs"
          to="/audit-logs"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="text-xs font-bold text-slate-900">Nhật Ký Kiểm Toán</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Tra cứu nhật ký thao tác tiền bạc, kho, vỏ bình &amp; phân quyền (chỉ đọc).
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
import { FALLBACK_IMAGE, formatDateTime, resolveImageUrl } from '../utils/shop.js'
import { usePermissions } from '../composables/usePermissions.js'

const { hasPermission, hasAnyPermission } = usePermissions()

const canViewInventory = computed(() => hasPermission('INVENTORY_VIEW'))
const canViewInventoryHistory = computed(() => hasPermission('INVENTORY_HISTORY_VIEW'))
const canViewOrders = computed(() => hasAnyPermission(['SALES_ORDER_VIEW', 'DRIVER_OWN_DELIVERIES_VIEW']))
const canManageOrders = computed(() => hasPermission('SALES_ORDER_VIEW'))
const canViewDebts = computed(() => hasPermission('CUSTOMER_CREDIT_VIEW'))
const canViewCustomers = computed(() => hasPermission('CUSTOMER_VIEW'))
const canViewExpenses = computed(() => hasPermission('EXPENSE_MANAGE'))
const canViewStorefront = computed(() => hasPermission('STOREFRONT_SETTING_MANAGE'))
const canViewUsers = computed(() => hasPermission('USER_VIEW'))
const canViewAuditLogs = computed(() => hasPermission('AUDIT_LOG_VIEW'))

function getTodayVietnamDate() {
  return new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Ho_Chi_Minh' })
}

const currentDate = ref(getTodayVietnamDate())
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

const salesMetrics = computed(() => {
  const s = dashboardSummary.value
  if (s) {
    return {
      totalBills: Number(s.deliveryBillsCount) || 0,
      totalQuantity: Number(s.deliveredQuantity) || 0,
      totalAmount: Number(s.totalRevenue) || 0,
      paidAmount: Number(s.actualCollectedAmount) || 0,
      todayDebtAmount: Number(s.periodDebtAmount) || 0,
      debtShells: 0
    }
  }
  return { totalBills: 0, totalQuantity: 0, totalAmount: 0, paidAmount: 0, todayDebtAmount: 0, debtShells: 0 }
})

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
    dashboardSummary.value = await dashboardService.getSummary({
      startDate: currentDate.value,
      endDate: currentDate.value
    })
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
    financialData.value = await dashboardService.getFinancial({
      startDate: currentDate.value,
      endDate: currentDate.value
    })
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
    promise.catch((err) => {
      const status = err?.status || err?.response?.status
      // Không coi 403 Forbidden là lỗi mất kết nối Spring Boot (:8080)
      if (status !== 403) {
        failedEndpoints += 1
      }
      return fallback
    })

  try {
    const [invRes, expRes, ordersRes, debtsRes, custRes] = await Promise.all([
      canViewInventory.value ? track(inventoryService.getInventories(), { data: [] }) : Promise.resolve({ data: [] }),
      canViewExpenses.value ? track(expenseService.getTodayExpenses(currentDate.value), { data: [] }) : Promise.resolve({ data: [] }),
      canViewOrders.value ? track(customerOrderService.getOrders(), []) : Promise.resolve([]),
      canViewDebts.value ? track(debtService.getDebts(), []) : Promise.resolve([]),
      canViewCustomers.value ? track(customerService.getAll(), { data: [] }) : Promise.resolve({ data: [] }),
      hasPermission('DASHBOARD_VIEW') ? loadSummary() : Promise.resolve(),
      hasPermission('FINANCIAL_DASHBOARD_VIEW') ? loadFinancial() : Promise.resolve()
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
