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
          Số liệu đồng bộ trực tiếp từ SQL Server: Kho gas, Đơn đặt gas /shop, Chi phí vận hành &amp; Nhập hàng NCC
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

    <!-- Executive KPI Row: 4 Metric Cards -->
    <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4 mb-6">
      <!-- 1. Đơn Đặt Gas Trong Ngày -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase">Đơn Đặt Gas Trong Ngày</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-mono font-semibold bg-slate-100 text-slate-600">{{ currentDate }}</span>
        </div>
        <div class="text-2xl font-bold font-mono text-slate-900 tracking-tight">
          {{ orderMetrics.todayCount }} <span class="text-xs font-normal text-slate-500">đơn</span>
        </div>
        <div class="text-xs text-slate-500 mt-1">
          Giá trị đơn: <strong class="text-slate-800">{{ formatCurrency(orderMetrics.todayAmount) }}</strong>
        </div>
      </div>

      <!-- 2. Đơn Chờ Điều Phối -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-orange-700 uppercase">Đơn Chờ Điều Phối</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold bg-orange-50 text-orange-700 border border-orange-200">Cần xử lý</span>
        </div>
        <div class="text-2xl font-bold font-mono text-orange-600 tracking-tight">
          {{ orderMetrics.pendingCount }} <span class="text-xs font-normal text-slate-500">đơn</span>
        </div>
        <div class="text-xs text-slate-500 mt-1">
          Đang giao: <strong class="text-slate-800">{{ orderMetrics.inProgressCount }}</strong> đơn
        </div>
      </div>

      <!-- 3. Tồn Bình Đầy Toàn Kho -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="lowStockCount > 0 ? 'border-rose-300 bg-rose-50/15' : ''">
        <div class="flex items-center justify-between mb-1">
          <span class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase">Bình Đầy Trong Kho</span>
          <span class="text-[10px] px-1.5 py-0.5 rounded font-bold" :class="lowStockCount > 0 ? 'bg-rose-50 text-rose-700 border border-rose-200' : 'bg-emerald-50 text-emerald-700 border border-emerald-200'">
            {{ lowStockCount > 0 ? `${lowStockCount} loại dưới ngưỡng` : 'Đủ cung ứng' }}
          </span>
        </div>
        <div class="text-2xl font-bold font-mono" :class="lowStockCount > 0 ? 'text-rose-600' : 'text-slate-900'">
          {{ totalFullStock }} <span class="text-xs font-normal text-slate-500">bình</span>
        </div>
        <div class="text-xs text-slate-500 mt-1">
          Vỏ rỗng tồn bãi: <strong class="text-slate-800">{{ totalEmptyStock }}</strong> vỏ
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
    <div class="grid grid-cols-1 lg:grid-cols-3 gap-6 mb-6">
      <!-- Cột Trái (2 cols): Tồn Kho Gas & Đơn Hàng Online -->
      <div class="lg:col-span-2 space-y-6">
        <!-- Bảng Tồn Kho -->
        <div class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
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
        <div class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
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
            <router-link to="/orders" class="text-xs font-semibold text-orange-700 hover:underline">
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

      <!-- Cột Phải (1 col): Chi Phí Vận Hành & Nhập Hàng NCC -->
      <div class="space-y-4">
        <div class="bg-white border border-slate-200 rounded-xl p-5 shadow-2xs flex flex-col justify-between">
          <div>
            <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-3">
              <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Chi Phí Vận Hành Trong Ngày</h3>
              <span class="text-[10px] font-mono font-semibold text-slate-500">{{ currentDate }}</span>
            </div>

            <div class="space-y-3 text-xs mb-4">
              <div class="flex justify-between py-1.5 border-b border-slate-100">
                <span class="text-slate-500">Số phiếu chi đã ghi:</span>
                <span class="font-mono font-bold text-slate-800">{{ expensesList.length }}</span>
              </div>
              <div class="flex justify-between py-2 bg-slate-50 px-2.5 rounded-lg border border-slate-200">
                <span class="font-bold text-slate-900">Tổng chi phí ngày chọn:</span>
                <span class="font-mono font-extrabold text-rose-600 text-sm">
                  - {{ formatCurrency(expensesMetrics.totalAmount) }}
                </span>
              </div>
            </div>
          </div>

          <router-link
            to="/expenses"
            class="w-full inline-flex items-center justify-center gap-1.5 px-4 py-2 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg transition-colors shadow-2xs"
          >
            <span>Quản Lý Chi Phí Vận Hành</span>
            <span>&rarr;</span>
          </router-link>
        </div>

        <!-- Nhập hàng từ Nhà Cung Cấp trong ngày -->
        <div class="bg-white border border-slate-200 rounded-xl p-5 shadow-2xs">
          <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-3">
            <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Nhập Hàng NCC Trong Ngày</h3>
            <router-link to="/purchase-report" class="text-[11px] font-semibold text-sky-700 hover:underline">
              Chi tiết
            </router-link>
          </div>
          <div class="space-y-2.5 text-xs">
            <div class="flex justify-between">
              <span class="text-slate-500">Số đơn đặt hàng NCC:</span>
              <span class="font-mono font-bold text-slate-900">{{ purchaseMetrics.orderCount }} đơn</span>
            </div>
            <div class="flex justify-between">
              <span class="text-slate-500">Tổng giá trị nhập ngày {{ currentDate }}:</span>
              <span class="font-mono font-bold text-slate-900">{{ formatCurrency(purchaseMetrics.totalAmount) }}</span>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- Phân Hệ Quản Trị Trung Tâm -->
    <div>
      <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight mb-3">Lối Tắt Nghiệp Vụ Quản Trị</h3>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-5 gap-4">
        <router-link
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
          to="/expenses"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="text-xs font-bold text-slate-900">4. Chi Phí Vận Hành</span>
              <span class="text-slate-400 group-hover:translate-x-0.5 transition-transform">&rarr;</span>
            </div>
            <p class="text-xs text-slate-500 leading-relaxed">
              Ghi nhận và kiểm soát các khoản chi phí phát sinh trong ngày.
            </p>
          </div>
        </router-link>

        <router-link
          to="/users"
          class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs hover:border-slate-400 transition-all flex flex-col justify-between group"
        >
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="text-xs font-bold text-slate-900">5. Nhân Sự &amp; Quyền Hạn</span>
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
import { expenseService } from '../services/expenseService.js'
import { inventoryService } from '../services/inventoryService.js'
import reportService from '../services/reportService.js'
import { FALLBACK_IMAGE, formatDateTime, resolveImageUrl } from '../utils/shop.js'

const currentDate = ref(new Date().toISOString().split('T')[0])
const inventoryList = ref([])
const expensesList = ref([])
const customerOrders = ref([])
const customersList = ref([])
const purchaseReport = ref(null)
const loading = ref(true)
const loadError = ref('')
const lastUpdatedAt = ref('')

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
  const pendingCount = customerOrders.value.filter((o) => o.status === 'PENDING').length
  const inProgressCount = customerOrders.value.filter((o) =>
    ['CONFIRMED', 'ASSIGNED', 'DELIVERING'].includes(o.status)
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

const purchaseMetrics = computed(() => {
  const pr = purchaseReport.value
  return {
    orderCount: Number(pr?.totalOrders ?? pr?.items?.length ?? 0),
    totalAmount: Number(pr?.totalAmount ?? 0)
  }
})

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

async function loadAllData() {
  loading.value = true
  loadError.value = ''
  let failedEndpoints = 0
  const track = (promise, fallback) =>
    promise.catch(() => {
      failedEndpoints += 1
      return fallback
    })

  try {
    const [invRes, expRes, ordersRes, custRes, poRes] = await Promise.all([
      track(inventoryService.getInventories(), { data: [] }),
      track(expenseService.getTodayExpenses(currentDate.value), { data: [] }),
      track(customerOrderService.getOrders(), []),
      track(customerService.getAll(), { data: [] }),
      track(reportService.getPurchaseReport({ from: currentDate.value, to: currentDate.value, includeUnreceived: true }), null)
    ])

    inventoryList.value = invRes?.data || []
    expensesList.value = expRes?.data || []
    customerOrders.value = Array.isArray(ordersRes) ? ordersRes : []
    customersList.value = Array.isArray(custRes?.data) ? custRes.data : (Array.isArray(custRes) ? custRes : [])
    purchaseReport.value = poRes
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
