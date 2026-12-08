<template>
  <EmployeeLayout :wide="true" @refresh="loadAllData">
    <!-- Header Section (Executive Corporate Command Center) -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Trung Tâm Điều Hành Doanh Nghiệp</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-900 text-white">Admin Hub</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Giám sát tổng quan tình hình xuất nhập tồn kho gas, doanh thu ca trực và đối soát dòng tiền</p>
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

    <!-- Executive KPI Row: Số liệu thực từ DashboardService (T3.5) -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <!-- 1. Doanh Thu Tháng -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase">Doanh Thu Tháng</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-mono font-semibold bg-slate-100 text-slate-600">{{ summary.month || currentMonthLabel }}</span>
        </div>
        <div class="text-2xl font-bold font-mono text-slate-900 tracking-tight">
          {{ formatCurrency(summary.monthlyRevenue) }}
        </div>
        <div class="text-xs text-slate-500 mt-1 flex items-center justify-between">
          <span>Hôm nay: <strong class="text-slate-800 font-mono">{{ formatCurrency(summary.todayRevenue) }}</strong></span>
          <span>Thực thu: <strong class="text-emerald-700 font-mono">{{ formatCurrency(summary.todayCollectedCash) }}</strong></span>
        </div>
      </div>

      <!-- 2. Đơn Hàng & Giao Hôm Nay -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-sky-700 uppercase">Đơn & Giao Hôm Nay</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-sky-50 text-sky-700 border border-sky-200">Hôm nay</span>
        </div>
        <div class="text-2xl font-bold font-mono text-slate-900 tracking-tight">
          {{ summary.todayOrdersCount }} <span class="text-xs font-normal text-slate-500">đơn đặt</span>
        </div>
        <div class="text-xs text-slate-500 mt-1 flex items-center justify-between">
          <span>Phiếu giao: <strong class="text-slate-800">{{ summary.todayDeliveriesCount }}</strong></span>
          <span>Xuất: <strong class="text-slate-800">{{ summary.todayDeliveredCylinders }} bình</strong></span>
        </div>
      </div>

      <!-- 3. Tổng Nợ Chưa Thu Toàn Hệ Thống -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="summary.uncollectedDebtAmount > 0 ? 'border-rose-300 bg-rose-50/15' : ''">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-rose-600 uppercase">Nợ Chưa Thu</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-rose-50 text-rose-700 border border-rose-200">Toàn hệ thống</span>
        </div>
        <div class="text-2xl font-bold font-mono text-rose-600 tracking-tight">
          {{ formatCurrency(summary.uncollectedDebtAmount) }}
        </div>
        <div class="text-xs text-slate-500 mt-1 flex items-center justify-between">
          <span>{{ summary.uncollectedDebtCount }} phiếu chưa thanh toán đủ</span>
          <router-link to="/debts" class="font-semibold text-rose-700 hover:underline">Sổ nợ &rarr;</router-link>
        </div>
      </div>

      <!-- 4. Cảnh Báo Bình Sắp Hết (fullQuantity <= warningThreshold) -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="summary.lowStockCount > 0 ? 'border-amber-300 bg-amber-50/20' : ''">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase">Bình Sắp Hết</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-amber-50 text-amber-700 border border-amber-200">Ngưỡng tồn</span>
        </div>
        <div class="text-2xl font-bold font-mono" :class="summary.lowStockCount > 0 ? 'text-amber-700' : 'text-emerald-700'">
          {{ summary.lowStockCount }} <span class="text-xs font-normal text-slate-500">loại bình</span>
        </div>
        <div class="text-xs text-slate-500 mt-1 truncate">
          {{ summary.lowStockCount > 0 ? summary.lowStockItems.map(i => i.containerType).join(', ') : 'Tất cả mặt hàng đạt ngưỡng an toàn' }}
        </div>
      </div>
    </div>

    <!-- Analytics Row: Biểu đồ xuất/nhập kho 12 tháng (T3.2) & Cảnh báo vỏ nợ (T3.3) -->
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
      <!-- Biểu đồ Xuất/Nhập Kho 12 Tháng (2 cols) -->
      <div class="lg:col-span-2 bg-white border border-slate-200 rounded-xl p-5 shadow-2xs">
        <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-2 pb-3 mb-4 border-b border-slate-100">
          <div>
            <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Biểu Đồ Xuất / Nhập Kho 12 Tháng</h3>
            <p class="text-[11px] text-slate-500 mt-0.5">
              {{ stockMovement.dataSourceNote || 'Theo dõi biến động nhập/xuất bình đầy và vỏ rỗng theo từng tháng' }}
            </p>
          </div>
          <select
            v-model="stockFilterType"
            @change="loadStockMovement"
            class="text-xs font-semibold text-slate-700 bg-slate-50 border border-slate-200 rounded-lg px-2.5 py-1.5 focus:outline-none focus:border-slate-800"
          >
            <option value="ALL">Tất cả loại bình</option>
            <option v-for="inv in inventoryList" :key="inv.id" :value="inv.containerType">
              {{ inv.containerType }}
            </option>
          </select>
        </div>

        <BarChart :series="stockMovement.series" :unit="stockMovement.unit || 'bình'" />
      </div>

      <!-- Widget Cảnh Báo Vỏ Nợ NCC & Khách Hàng (T3.3) -->
      <div class="bg-white border border-slate-200 rounded-xl p-5 shadow-2xs flex flex-col justify-between">
        <div>
          <div class="flex items-center justify-between pb-3 mb-3 border-b border-slate-100">
            <div>
              <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Cảnh Báo Vỏ Nợ</h3>
              <p class="text-[11px] text-slate-500 mt-0.5">Ưu tiên thu hồi & đối soát vỏ rỗng</p>
            </div>
            <span class="text-[11px] font-mono font-bold px-2 py-0.5 rounded bg-amber-50 text-amber-700 border border-amber-200">
              {{ cylinderDebts.totalCustomerOwedEmpty + cylinderDebts.totalSupplierOwedEmpty }} vỏ
            </span>
          </div>

          <div class="flex gap-1.5 mb-3">
            <button
              type="button"
              @click="debtTab = 'CUSTOMERS'"
              class="flex-1 py-1.5 px-2 rounded-lg text-xs font-semibold border transition-colors"
              :class="debtTab === 'CUSTOMERS' ? 'bg-slate-900 text-white border-slate-900' : 'bg-slate-50 text-slate-600 border-slate-200 hover:bg-slate-100'"
            >
              Khách Giữ Vỏ ({{ cylinderDebts.totalCustomerDebtsCount }})
            </button>
            <button
              type="button"
              @click="debtTab = 'SUPPLIERS'"
              class="flex-1 py-1.5 px-2 rounded-lg text-xs font-semibold border transition-colors"
              :class="debtTab === 'SUPPLIERS' ? 'bg-slate-900 text-white border-slate-900' : 'bg-slate-50 text-slate-600 border-slate-200 hover:bg-slate-100'"
            >
              Vỏ NCC ({{ cylinderDebts.totalSupplierDebtsCount }})
            </button>
          </div>

          <!-- List Khách Hàng Đang Giữ Vỏ -->
          <div v-if="debtTab === 'CUSTOMERS'" class="space-y-2 max-h-64 overflow-y-auto pr-1">
            <div
              v-if="cylinderDebts.customerDebts.length === 0"
              class="py-8 text-center text-xs text-slate-400 border border-dashed border-slate-200 rounded-lg"
            >
              Không có khách hàng nào đang nợ vỏ.
            </div>
            <button
              v-for="item in cylinderDebts.customerDebts"
              :key="item.customerId"
              type="button"
              @click="goToCustomerDebt(item.customerId)"
              class="w-full text-left p-2.5 rounded-lg border border-slate-200 hover:border-amber-400 hover:bg-amber-50/30 transition-colors flex items-center justify-between gap-2"
            >
              <div class="min-w-0">
                <div class="text-xs font-bold text-slate-900 truncate">{{ item.customerName }}</div>
                <div class="text-[11px] text-slate-500 mt-0.5">
                  {{ item.daysOutstanding !== null ? `Để lâu ${item.daysOutstanding} ngày` : 'Chưa có phiếu giao gần nhất' }}
                </div>
              </div>
              <span class="shrink-0 px-2 py-0.5 rounded font-mono text-xs font-bold bg-amber-50 text-amber-800 border border-amber-200">
                {{ item.owedEmptyQty }} vỏ
              </span>
            </button>
          </div>

          <!-- List NCC Đang Nợ Vỏ -->
          <div v-else class="space-y-2 max-h-64 overflow-y-auto pr-1">
            <div
              v-if="cylinderDebts.supplierDebts.length === 0"
              class="py-8 text-center text-xs text-slate-400 border border-dashed border-slate-200 rounded-lg"
            >
              Không có nhà cung cấp nào đang nợ vỏ.
            </div>
            <button
              v-for="item in cylinderDebts.supplierDebts"
              :key="item.supplierId"
              type="button"
              @click="goToSupplierDebt()"
              class="w-full text-left p-2.5 rounded-lg border border-slate-200 hover:border-rose-400 hover:bg-rose-50/30 transition-colors flex items-center justify-between gap-2"
            >
              <div class="min-w-0">
                <div class="text-xs font-bold text-slate-900 truncate">{{ item.supplierName }}</div>
                <div class="text-[11px] text-slate-500 mt-0.5">
                  {{ item.daysOutstanding !== null ? `Từ đơn ${item.lastOrderCode || ''} · ${item.daysOutstanding} ngày` : 'Chưa có đơn gần nhất' }}
                </div>
              </div>
              <span class="shrink-0 px-2 py-0.5 rounded font-mono text-xs font-bold bg-rose-50 text-rose-700 border border-rose-200">
                {{ item.owedEmptyQty }} vỏ
              </span>
            </button>
          </div>
        </div>

        <div class="mt-3 pt-2 border-t border-slate-100 flex items-center justify-between text-[11px]">
          <router-link to="/customers" class="font-semibold text-slate-700 hover:underline">Mở Khách Hàng &rarr;</router-link>
          <router-link to="/suppliers" class="font-semibold text-slate-700 hover:underline">Mở NCC &rarr;</router-link>
        </div>
      </div>
    </div>

    <!-- Main Workspace Split: Tồn Kho & Cảnh Báo (Trái) + Đối Soát Ca & Lối Tắt (Phải) -->
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
      <!-- Cột Trái (2 cols): Bảng Tồn Kho Gas & Vỏ Rỗng Thời Gian Thực -->
      <div class="lg:col-span-2 bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs flex flex-col justify-between">
        <div class="p-4 border-b border-slate-100 flex items-center justify-between">
          <div>
            <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight flex items-center gap-2">
              <span class="w-2 h-2 rounded-full bg-slate-800"></span>
              Tình Trạng Tồn Kho Gas Thực Tế
            </h3>
            <p class="text-xs text-slate-500 mt-0.5">Giám sát số lượng bình gas đầy sẵn sàng xuất kho và vỏ rỗng tồn bãi</p>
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
              <tr v-if="inventoryList.length === 0">
                <td colspan="5" class="py-6 text-center text-slate-400 text-xs">
                  Đang tải dữ liệu tồn kho...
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

      <!-- Cột Phải (1 col): Đối Soát Quyết Toán Ca & Chi Phí -->
      <div class="bg-white border border-slate-200 rounded-xl p-5 shadow-2xs flex flex-col justify-between">
        <div>
          <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-3">
            <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Đối Soát Nộp Két Ca Trực</h3>
            <span class="text-[10px] font-semibold text-slate-400">Quyết toán ca</span>
          </div>

          <div class="space-y-3 text-xs mb-4">
            <div class="flex justify-between py-1.5 border-b border-slate-100">
              <span class="text-slate-500">Tổng tiền thực thu từ khách:</span>
              <span class="font-mono font-bold text-slate-800">{{ formatCurrency(salesMetrics.paidAmount) }}</span>
            </div>
            <div class="flex justify-between py-1.5 border-b border-slate-100">
              <span class="text-slate-500">Chi phí vận hành ca (xăng xe/ăn trưa):</span>
              <span class="font-mono font-bold text-rose-600">- {{ formatCurrency(expensesMetrics.totalAmount) }}</span>
            </div>
            <div class="flex justify-between py-2 bg-slate-50 px-2.5 rounded-lg border border-slate-200">
              <span class="font-bold text-slate-900">Tiền mặt thực tế nộp két:</span>
              <span class="font-mono font-extrabold text-emerald-700 text-sm">
                {{ formatCurrency(Math.max(0, salesMetrics.paidAmount - expensesMetrics.totalAmount)) }}
              </span>
            </div>
          </div>
        </div>

        <div>
          <router-link 
            to="/admin/view_report" 
            class="w-full inline-flex items-center justify-center gap-1.5 px-4 py-2 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors shadow-2xs"
          >
            <span>Xuất Báo Cáo & In Phiếu Đối Soát</span>
            <span>&rarr;</span>
          </router-link>
        </div>
      </div>
    </div>

    <!-- Phân Hệ Quản Trị Trung Tâm (Executive Quick Launchpad) -->
    <div>
      <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight mb-3">Phân Hệ Nghiệp Vụ Doanh Nghiệp</h3>
      
      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-5 gap-4">
        <!-- 1. Quản Lý Kho Gas -->
        <router-link 
          to="/inventory" 
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 hover:shadow-xs transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-2">
              <span class="text-xs font-bold text-slate-900 group-hover:text-slate-700">1. Kho Gas & Vỏ Rỗng</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Nhập hàng từ nhà máy, kiểm soát xuất kho giao hàng, quản lý vỏ rỗng và điều chỉnh ngưỡng an toàn.
            </p>
          </div>
          <div class="mt-4 pt-2 border-t border-slate-100 text-[11px] font-semibold text-slate-600">
            Truy cập phân hệ &raquo;
          </div>
        </router-link>

        <!-- 2. Đối Soát Thu Chi Ca Trực -->
        <router-link 
          to="/admin/view_report" 
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 hover:shadow-xs transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-2">
              <span class="text-xs font-bold text-slate-900 group-hover:text-slate-700">2. Đối Soát & Báo Cáo</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Kiểm tra doanh thu nhân viên theo ngày, tổng kết tiền nộp két, xuất file Excel và in phiếu quyết toán.
            </p>
          </div>
          <div class="mt-4 pt-2 border-t border-slate-100 text-[11px] font-semibold text-slate-600">
            Truy cập phân hệ &raquo;
          </div>
        </router-link>

        <!-- 3. Quản Lý Nhân Sự & Phân Quyền -->
        <router-link 
          to="/users" 
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 hover:shadow-xs transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-2">
              <span class="text-xs font-bold text-slate-900 group-hover:text-slate-700">3. Nhân Sự & Phân Quyền</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Cấp tài khoản nhân viên, phân quyền ADMIN / SHIPPER, quản lý lương cơ bản và khóa tài khoản khi cần.
            </p>
          </div>
          <div class="mt-4 pt-2 border-t border-slate-100 text-[11px] font-semibold text-slate-600">
            Truy cập phân hệ &raquo;
          </div>
        </router-link>

        <!-- 4. Danh Bạ Khách Hàng -->
        <router-link 
          to="/customers" 
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 hover:shadow-xs transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-2">
              <span class="text-xs font-bold text-slate-900 group-hover:text-slate-700">4. Danh Bạ Khách Hàng</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Quản lý hồ sơ khách hàng, phân loại đại lý / nhà hàng, định vị tọa độ GPS dẫn đường giao nhận.
            </p>
          </div>
          <div class="mt-4 pt-2 border-t border-slate-100 text-[11px] font-semibold text-slate-600">
            Truy cập phân hệ &raquo;
          </div>
        </router-link>

        <!-- 5. Chi Phí Vận Hành -->
        <router-link 
          to="/expenses" 
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 hover:shadow-xs transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-2">
              <span class="text-xs font-bold text-slate-900 group-hover:text-slate-700">5. Chi Phí Vận Hành</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Kiểm soát các khoản tạm ứng tiền xăng xe, bảo trì xe máy và ăn uống ca trực của đội ngũ shipper.
            </p>
          </div>
          <div class="mt-4 pt-2 border-t border-slate-100 text-[11px] font-semibold text-slate-600">
            Truy cập phân hệ &raquo;
          </div>
        </router-link>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import BarChart from '../components/chart/BarChart.vue'
import { deliveryReportService } from '../services/deliveryReportService.js'
import { inventoryService } from '../services/inventoryService.js'
import { FALLBACK_IMAGE, resolveImageUrl } from '../utils/shop.js'
import { expenseService } from '../services/expenseService.js'
import { reportService } from '../services/reportService.js'

const router = useRouter()

const currentDate = ref(new Date().toISOString().split('T')[0])
const currentMonthLabel = computed(() => currentDate.value.slice(0, 7))
const reports = ref([])
const inventoryList = ref([])
const expensesList = ref([])
const stockFilterType = ref('ALL')
const debtTab = ref('CUSTOMERS')

const summary = reactive({
  month: '',
  monthlyRevenue: 0,
  todayRevenue: 0,
  todayCollectedCash: 0,
  todayExpenses: 0,
  todayOrdersCount: 0,
  todayDeliveriesCount: 0,
  todayDeliveredCylinders: 0,
  uncollectedDebtAmount: 0,
  uncollectedDebtCount: 0,
  lowStockCount: 0,
  lowStockItems: []
})

const stockMovement = reactive({
  unit: 'bình',
  dataSourceNote: '',
  series: []
})

const cylinderDebts = reactive({
  totalSupplierDebtsCount: 0,
  totalSupplierOwedEmpty: 0,
  totalCustomerDebtsCount: 0,
  totalCustomerOwedEmpty: 0,
  supplierDebts: [],
  customerDebts: []
})

const salesMetrics = computed(() => {
  const totalBills = reports.value.length
  const totalQuantity = reports.value.reduce((sum, r) => sum + (Number(r.quantity) || 0), 0)
  const totalAmount = reports.value.reduce((sum, r) => sum + (Number(r.total) || 0), 0)
  const paidAmount = reports.value
    .filter(r => r.paymentStatus === 'PAID')
    .reduce((sum, r) => sum + (Number(r.actualReceived !== undefined ? r.actualReceived : r.total) || 0), 0)
  const debtAmount = Math.max(0, totalAmount - paidAmount)
  const debtBillsCount = reports.value.filter(r => r.paymentStatus === 'DEBT').length
  const debtShells = reports.value.reduce((sum, r) => sum + (Number(r.debtShells) || 0), 0)

  return { totalBills, totalQuantity, totalAmount, paidAmount, debtAmount, debtBillsCount, debtShells }
})

const expensesMetrics = computed(() => {
  const totalAmount = expensesList.value.reduce((sum, e) => sum + (Number(e.amount) || 0), 0)
  return { totalAmount }
})

const totalFullStock = computed(() => {
  return inventoryList.value.reduce((sum, i) => sum + (Number(i.fullQuantity) || 0), 0)
})

const totalEmptyStock = computed(() => {
  return inventoryList.value.reduce((sum, i) => sum + (Number(i.emptyQuantity) || 0), 0)
})

function formatCurrency(amount) {
  if (amount === undefined || amount === null) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount)
}

function goToCustomerDebt(customerId) {
  router.push({ path: '/customers', query: { customerId } })
}

function goToSupplierDebt() {
  router.push({ path: '/suppliers' })
}

async function loadStockMovement() {
  try {
    const res = await reportService.getStockMovement({
      containerType: stockFilterType.value,
      months: 12
    })
    if (res) {
      stockMovement.unit = res.unit || 'bình'
      stockMovement.dataSourceNote = res.dataSourceNote || ''
      stockMovement.series = Array.isArray(res.series) ? res.series : []
    }
  } catch (err) {
    console.warn('Lỗi tải biểu đồ xuất nhập kho:', err)
  }
}

async function loadAllData() {
  try {
    const [repRes, invRes, expRes, dashRes, debtRes] = await Promise.all([
      deliveryReportService.getTodayReports(currentDate.value).catch(() => ({ data: [] })),
      inventoryService.getInventories().catch(() => ({ data: [] })),
      expenseService.getTodayExpenses(currentDate.value).catch(() => ({ data: [] })),
      reportService.getDashboardSummary(currentDate.value).catch(() => null),
      reportService.getCylinderDebts().catch(() => null)
    ])

    reports.value = repRes.data || []
    inventoryList.value = invRes.data || []
    expensesList.value = expRes.data || []

    if (dashRes) {
      summary.month = dashRes.month || ''
      summary.monthlyRevenue = Number(dashRes.monthlyRevenue) || 0
      summary.todayRevenue = Number(dashRes.todayRevenue) || 0
      summary.todayCollectedCash = Number(dashRes.todayCollectedCash) || 0
      summary.todayExpenses = Number(dashRes.todayExpenses) || 0
      summary.todayOrdersCount = Number(dashRes.todayOrdersCount) || 0
      summary.todayDeliveriesCount = Number(dashRes.todayDeliveriesCount) || 0
      summary.todayDeliveredCylinders = Number(dashRes.todayDeliveredCylinders) || 0
      summary.uncollectedDebtAmount = Number(dashRes.uncollectedDebtAmount) || 0
      summary.uncollectedDebtCount = Number(dashRes.uncollectedDebtCount) || 0
      summary.lowStockCount = Number(dashRes.lowStockCount) || 0
      summary.lowStockItems = Array.isArray(dashRes.lowStockItems) ? dashRes.lowStockItems : []
    }

    if (debtRes) {
      cylinderDebts.totalSupplierDebtsCount = Number(debtRes.totalSupplierDebtsCount) || 0
      cylinderDebts.totalSupplierOwedEmpty = Number(debtRes.totalSupplierOwedEmpty) || 0
      cylinderDebts.totalCustomerDebtsCount = Number(debtRes.totalCustomerDebtsCount) || 0
      cylinderDebts.totalCustomerOwedEmpty = Number(debtRes.totalCustomerOwedEmpty) || 0
      cylinderDebts.supplierDebts = Array.isArray(debtRes.supplierDebts) ? debtRes.supplierDebts : []
      cylinderDebts.customerDebts = Array.isArray(debtRes.customerDebts) ? debtRes.customerDebts : []
    }

    await loadStockMovement()
  } catch (err) {
    console.error('Lỗi nạp dữ liệu Dashboard Admin:', err)
  }
}

onMounted(() => {
  loadAllData()
})
</script>
