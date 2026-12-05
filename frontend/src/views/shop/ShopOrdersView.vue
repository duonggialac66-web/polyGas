<template>
  <ShopShell>
    <div class="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h1 class="text-2xl font-extrabold tracking-tight text-shop-ink sm:text-3xl">Đơn gas của tôi</h1>
          <p class="mt-2 text-sm text-shop-muted">Theo dõi tiến độ giao gas, xem lại lịch sử và tự huỷ đơn khi cần.</p>
        </div>
        <RouterLink
          to="/shop"
          class="inline-flex items-center gap-2 rounded-xl border border-shop-line bg-white px-4 py-2.5 text-sm font-bold text-shop-ink transition hover:border-shop-primary hover:text-shop-primary"
        >
          <ShopIcon name="plus" size="sm" />
          Đặt thêm gas
        </RouterLink>
      </div>

      <!-- Bộ lọc trạng thái -->
      <div class="mt-6 flex gap-2 overflow-x-auto pb-1">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          class="shrink-0 rounded-full border px-4 py-2 text-xs font-bold transition"
          :class="
            activeTab === tab.value
              ? 'border-shop-primary bg-shop-primary text-white'
              : 'border-shop-line bg-white text-shop-muted hover:border-shop-primary hover:text-shop-primary'
          "
          @click="activeTab = tab.value"
        >
          {{ tab.label }}
        </button>
      </div>

      <!-- Đang tải -->
      <div v-if="loading" class="mt-6 space-y-4">
        <div v-for="n in 3" :key="n" class="h-40 animate-pulse rounded-2xl border border-shop-line bg-white"></div>
      </div>

      <div v-else-if="errorMessage" class="mt-6 rounded-2xl border border-rose-200 bg-rose-50 px-5 py-4 text-sm text-rose-700">
        {{ errorMessage }}
        <button type="button" class="ml-2 font-bold underline" @click="loadOrders">Thử lại</button>
      </div>

      <!-- Chưa đăng nhập -->
      <div v-else-if="!isLoggedIn" class="mt-6 rounded-2xl border border-dashed border-shop-line bg-white px-6 py-16 text-center">
        <span class="mx-auto grid h-14 w-14 place-items-center rounded-full bg-shop-surface text-shop-primary">
          <ShopIcon name="user" size="lg" />
        </span>
        <p class="mt-4 text-base font-bold text-shop-ink">Bạn chưa đăng nhập</p>
        <p class="mt-1 text-sm text-shop-muted">Đăng nhập bằng tài khoản khách hàng để xem đơn gas đã đặt.</p>
        <RouterLink to="/login" class="mt-5 inline-flex rounded-xl bg-shop-primary px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-primary-dark">
          Đăng nhập ngay
        </RouterLink>
      </div>

      <!-- Danh sách đơn -->
      <div v-else-if="filteredOrders.length" class="mt-6 space-y-4">
        <article
          v-for="order in filteredOrders"
          :key="order.id"
          class="overflow-hidden rounded-2xl border border-shop-line bg-white"
        >
          <header class="flex flex-wrap items-center justify-between gap-3 border-b border-shop-line bg-shop-canvas/60 px-5 py-3.5">
            <div class="flex flex-wrap items-center gap-3">
              <p class="text-sm font-extrabold tracking-tight text-shop-ink">{{ order.orderCode }}</p>
              <span class="rounded-full px-2.5 py-1 text-[11px] font-bold ring-1" :class="statusMeta(order.status).classes">
                {{ order.statusLabel || statusMeta(order.status).label }}
              </span>
            </div>
            <p class="text-xs font-medium text-shop-muted">{{ formatDateTime(order.createdAt) }}</p>
          </header>

          <!-- Tiến trình -->
          <div v-if="order.status !== 'CANCELLED'" class="border-b border-shop-line px-5 py-4">
            <ol class="flex items-center">
              <li v-for="(step, index) in progressFor(order)" :key="step.value" class="flex flex-1 items-center last:flex-none">
                <div class="flex flex-col items-center gap-1.5">
                  <span
                    class="grid h-7 w-7 place-items-center rounded-full text-[11px] font-bold ring-1"
                    :class="step.reached ? 'bg-shop-primary text-white ring-shop-primary' : 'bg-white text-shop-muted ring-shop-line'"
                  >
                    <ShopIcon v-if="step.reached" name="check" size="sm" />
                    <template v-else>{{ index + 1 }}</template>
                  </span>
                  <span
                    class="whitespace-nowrap text-[11px] font-semibold"
                    :class="step.reached ? 'text-shop-ink' : 'text-shop-muted'"
                  >
                    {{ step.label }}
                  </span>
                </div>
                <span
                  v-if="index < progressSteps.length - 1"
                  class="mx-2 mb-5 h-0.5 flex-1 rounded-full"
                  :class="step.reached ? 'bg-shop-primary/40' : 'bg-shop-line'"
                ></span>
              </li>
            </ol>
          </div>

          <div v-else class="border-b border-shop-line bg-rose-50/40 px-5 py-3">
            <p class="text-xs font-medium text-rose-700">
              Đơn đã huỷ<span v-if="order.cancelReason"> · Lý do: {{ order.cancelReason }}</span>
            </p>
          </div>

          <!-- Sản phẩm -->
          <ul class="divide-y divide-shop-line">
            <li v-for="item in order.items" :key="item.id" class="flex items-center gap-4 px-5 py-3.5">
              <RouterLink
                :to="`/shop/product/${item.inventoryId}`"
                class="h-16 w-16 shrink-0 overflow-hidden rounded-xl bg-shop-surface"
              >
                <img
                  :src="resolveImageUrl(imageFor(item.inventoryId))"
                  :alt="item.containerType"
                  class="h-full w-full object-contain p-1"
                  @error="(e) => (e.target.src = FALLBACK_IMAGE)"
                />
              </RouterLink>
              <div class="min-w-0 flex-1">
                <RouterLink :to="`/shop/product/${item.inventoryId}`" class="block truncate text-sm font-bold text-shop-ink hover:text-shop-primary">
                  {{ item.containerType }}
                </RouterLink>
                <p class="mt-0.5 text-xs text-shop-muted">
                  {{ item.quantity }} bình × {{ formatCurrency(item.unitPrice) }}
                </p>
              </div>
              <p class="shrink-0 text-sm font-extrabold text-shop-ink">{{ formatCurrency(item.subtotal) }}</p>
            </li>
          </ul>

          <!-- Chân thẻ -->
          <footer class="flex flex-wrap items-start justify-between gap-4 border-t border-shop-line px-5 py-4">
            <div class="min-w-0 space-y-1 text-xs text-shop-muted">
              <p class="flex items-start gap-1.5">
                <ShopIcon name="mapPin" size="sm" class="mt-0.5 shrink-0" />
                <span class="line-clamp-2">{{ order.deliveryAddress }}</span>
              </p>
              <p v-if="order.notes" class="flex items-start gap-1.5">
                <ShopIcon name="receipt" size="sm" class="mt-0.5 shrink-0" />
                <span class="line-clamp-1">{{ order.notes }}</span>
              </p>
              <p v-if="order.assignedEmployeeName" class="flex items-center gap-1.5 font-semibold text-shop-ink">
                <ShopIcon name="truck" size="sm" />
                Shipper: {{ order.assignedEmployeeName }}
              </p>
            </div>

            <div class="flex items-center gap-3">
              <div class="text-right">
                <p class="text-[11px] font-semibold uppercase tracking-wide text-shop-muted">Tổng tiền</p>
                <p class="text-lg font-extrabold text-shop-primary">{{ formatCurrency(order.totalAmount) }}</p>
              </div>
              <button
                v-if="order.status === 'PENDING'"
                type="button"
                class="rounded-xl border border-shop-line px-4 py-2.5 text-xs font-bold text-shop-danger transition hover:border-shop-danger hover:bg-rose-50 disabled:cursor-not-allowed disabled:opacity-60"
                :disabled="cancellingId === order.id"
                @click="cancelOrder(order)"
              >
                {{ cancellingId === order.id ? 'Đang huỷ…' : 'Huỷ đơn' }}
              </button>
            </div>
          </footer>
        </article>
      </div>

      <!-- Trống -->
      <div v-else class="mt-6 rounded-2xl border border-dashed border-shop-line bg-white px-6 py-16 text-center">
        <span class="mx-auto grid h-14 w-14 place-items-center rounded-full bg-shop-surface text-shop-primary">
          <ShopIcon name="package" size="lg" />
        </span>
        <p class="mt-4 text-base font-bold text-shop-ink">
          {{ activeTab === 'ALL' ? 'Bạn chưa có đơn gas nào' : 'Không có đơn ở trạng thái này' }}
        </p>
        <p class="mt-1 text-sm text-shop-muted">Đặt bình gas đầu tiên, chúng tôi giao trong 2 giờ nội thành.</p>
        <RouterLink to="/shop" class="mt-5 inline-flex items-center gap-2 rounded-xl bg-shop-primary px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-primary-dark">
          Xem bảng giá gas
          <ShopIcon name="arrowRight" size="sm" />
        </RouterLink>
      </div>
    </div>
  </ShopShell>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import ShopIcon from '../../components/shop/ShopIcon.vue'
import ShopShell from '../../components/shop/ShopShell.vue'
import { isLoggedIn as checkLoggedIn } from '../../services/api.js'
import shopService from '../../services/shopService.js'
import {
  FALLBACK_IMAGE,
  formatCurrency,
  formatDateTime,
  resolveImageUrl,
  statusMeta
} from '../../utils/shop.js'

const tabs = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'PENDING', label: 'Chờ xác nhận' },
  { value: 'CONFIRMED', label: 'Đã xác nhận' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'COMPLETED', label: 'Hoàn thành' },
  { value: 'CANCELLED', label: 'Đã huỷ' }
]

const progressSteps = [
  { value: 'PENDING', label: 'Đã đặt' },
  { value: 'CONFIRMED', label: 'Xác nhận' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'COMPLETED', label: 'Hoàn thành' }
]

const STEP_ORDER = ['PENDING', 'CONFIRMED', 'ASSIGNED', 'DELIVERING', 'COMPLETED']

const isLoggedIn = ref(checkLoggedIn())
const orders = ref([])
const imageMap = ref({})
const loading = ref(true)
const errorMessage = ref('')
const activeTab = ref('ALL')
const cancellingId = ref(null)

const filteredOrders = computed(() => {
  if (activeTab.value === 'ALL') return orders.value
  return orders.value.filter((order) => {
    if (activeTab.value === 'CONFIRMED') {
      return order.status === 'CONFIRMED' || order.status === 'ASSIGNED'
    }
    return order.status === activeTab.value
  })
})

// Đơn có thể ở ASSIGNED — vẫn tính là đã qua bước "Xác nhận" trên tiến trình
function progressFor(order) {
  const index = STEP_ORDER.indexOf(order.status)
  return progressSteps.map((step) => {
    const stepIndex = STEP_ORDER.indexOf(step.value)
    return { ...step, reached: index >= 0 && stepIndex <= index }
  })
}

function imageFor(inventoryId) {
  return imageMap.value[inventoryId] || null
}

async function loadOrders() {
  if (!isLoggedIn.value) {
    loading.value = false
    return
  }
  loading.value = true
  errorMessage.value = ''
  try {
    const [orderList, catalog] = await Promise.all([
      shopService.getMyOrders(),
      shopService.getCatalog().catch(() => [])
    ])
    orders.value = orderList
    imageMap.value = catalog.reduce((map, item) => {
      map[item.inventoryId] = item.imageUrl
      return map
    }, {})
  } catch (error) {
    errorMessage.value = error.message || 'Không tải được danh sách đơn hàng.'
  } finally {
    loading.value = false
  }
}

async function cancelOrder(order) {
  if (!window.confirm(`Huỷ đơn ${order.orderCode}? Thao tác này không thể hoàn tác.`)) return
  cancellingId.value = order.id
  try {
    const updated = await shopService.cancelOrder(order.id, 'Khách hàng tự huỷ trên cổng đặt gas')
    const index = orders.value.findIndex((item) => item.id === order.id)
    if (index >= 0) orders.value[index] = { ...orders.value[index], ...updated }
  } catch (error) {
    window.alert(error.message || 'Không huỷ được đơn hàng. Vui lòng gọi 1900 6868.')
  } finally {
    cancellingId.value = null
  }
}

onMounted(loadOrders)
</script>
