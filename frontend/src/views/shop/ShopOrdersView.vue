<template>
  <ShopShell>
    <div class="mx-auto max-w-[1400px] px-5 py-10 sm:px-8 sm:py-14">
      <div class="flex flex-wrap items-end justify-between gap-5 border-b border-shop-line pb-8">
        <div>
          <p class="shop-eyebrow text-shop-primary">Lịch sử đặt gas</p>
          <h1 v-reveal="{ variant: 'mask', delay: 60 }" class="shop-display mt-3 text-[clamp(2.2rem,5vw,3.6rem)] text-shop-ink">
            Đơn gas<span class="text-shop-primary">.</span>
          </h1>
          <p class="mt-3 max-w-lg text-[13px] leading-6 text-shop-muted">
            Theo dõi tiến độ giao gas, xem lại lịch sử và tự huỷ đơn khi cần.
          </p>
        </div>
        <RouterLink to="/shop" class="shop-pill text-[13px]">
          Đặt thêm gas
          <span class="shop-pill-chip"><ShopIcon name="plus" size="sm" /></span>
        </RouterLink>
      </div>

      <!-- Bộ lọc trạng thái -->
      <div class="mt-6 flex gap-6 overflow-x-auto border-b border-shop-line pb-0">
        <button
          v-for="tab in tabs"
          :key="tab.value"
          type="button"
          class="shop-eyebrow shrink-0 border-b-2 pb-3 transition duration-200"
          :class="activeTab === tab.value
            ? 'border-shop-primary text-shop-primary'
            : 'border-transparent text-shop-faint hover:text-shop-ink'"
          @click="activeTab = tab.value"
        >
          {{ tab.label }}
        </button>
      </div>

      <!-- Đang tải -->
      <div v-if="loading" class="mt-8 space-y-4">
        <div v-for="n in 3" :key="n" class="h-44 animate-pulse rounded-2xl border border-shop-line bg-shop-panel"></div>
      </div>

      <div v-else-if="errorMessage" class="mt-8 rounded-xl border border-shop-accent/40 bg-shop-accent-soft px-5 py-4 text-sm text-shop-accent">
        {{ errorMessage }}
        <button type="button" class="ml-2 font-bold underline" @click="loadOrders">Thử lại</button>
      </div>

      <!-- Chưa đăng nhập -->
      <div v-else-if="!isLoggedIn" class="mt-8 rounded-2xl border border-dashed border-shop-line px-6 py-20 text-center">
        <span class="mx-auto grid h-14 w-14 place-items-center rounded-full border border-shop-line text-shop-primary">
          <ShopIcon name="user" size="lg" />
        </span>
        <p class="shop-cond mt-5 text-2xl text-shop-ink">Bạn chưa đăng nhập</p>
        <p class="mt-2 text-[13px] text-shop-muted">Đăng nhập bằng tài khoản khách hàng để xem đơn gas đã đặt.</p>
        <RouterLink to="/login" class="shop-pill mt-6 text-[13px]">
          Đăng nhập ngay
          <span class="shop-pill-chip"><ShopIcon name="arrowRight" size="sm" /></span>
        </RouterLink>
      </div>

      <!-- Danh sách đơn -->
      <div v-else-if="filteredOrders.length" class="mt-6 space-y-4">
        <article
          v-for="order in filteredOrders"
          :key="order.id"
          class="overflow-hidden rounded-2xl border border-shop-line bg-shop-panel"
        >
          <header class="flex flex-wrap items-center justify-between gap-3 border-b border-shop-line px-5 py-4">
            <div class="flex flex-wrap items-center gap-3">
              <p class="shop-num text-sm font-bold text-shop-ink">{{ order.orderCode }}</p>
              <span class="shop-eyebrow flex items-center gap-2 rounded-full border px-2.5 py-1.5" :class="toneOf(order.status)">
                <span class="h-1.5 w-1.5 rounded-full bg-current"></span>
                {{ order.statusLabel || statusMeta(order.status).label }}
              </span>
            </div>
            <p class="shop-eyebrow text-shop-faint">{{ formatDateTime(order.createdAt) }}</p>
          </header>

          <!-- Tiến trình -->
          <div v-if="order.status !== 'CANCELLED' && order.status !== 'REJECTED'" class="border-b border-shop-line px-5 py-5">
            <ol class="flex items-start">
              <li v-for="(step, index) in progressFor(order)" :key="step.value" class="flex flex-1 items-start last:flex-none">
                <div class="flex w-16 flex-col items-center gap-2.5">
                  <span
                    class="grid h-7 w-7 place-items-center rounded-full border text-[11px] font-bold"
                    :class="step.reached ? 'border-shop-primary bg-shop-primary text-shop-cream' : 'border-shop-line text-shop-faint'"
                  >
                    <ShopIcon v-if="step.reached" name="check" size="sm" />
                    <template v-else>{{ index + 1 }}</template>
                  </span>
                  <span class="shop-eyebrow whitespace-nowrap" :class="step.reached ? 'text-shop-ink' : 'text-shop-faint'">
                    {{ step.label }}
                  </span>
                </div>
                <span
                  v-if="index < progressSteps.length - 1"
                  class="mt-3.5 h-px flex-1"
                  :class="step.reached ? 'bg-shop-primary/50' : 'bg-shop-line'"
                ></span>
              </li>
            </ol>
          </div>

          <!-- Chờ báo giá -->
          <div v-else-if="order.status === 'QUOTE_REQUESTED'" class="border-b border-shop-line bg-amber-50 px-5 py-3">
            <p class="text-xs font-medium text-amber-700">
              Đang chờ PolyGas báo giá. Chúng tôi sẽ thông báo khi có báo giá.
            </p>
          </div>

          <!-- Đã từ chối -->
          <div v-else-if="order.status === 'REJECTED'" class="border-b border-shop-line bg-shop-accent-soft px-5 py-3">
            <p class="text-xs font-medium text-shop-danger">
              Bạn đã từ chối báo giá đơn này.
            </p>
          </div>

          <!-- Đã huỷ -->
          <div v-else-if="order.status === 'CANCELLED'" class="border-b border-shop-line bg-shop-accent-soft px-5 py-3">
            <p class="text-xs font-medium text-shop-danger">
              Đơn đã huỷ<span v-if="order.cancelReason"> · Lý do: {{ order.cancelReason }}</span>
            </p>
          </div>

          <!-- Sản phẩm -->
          <ul class="divide-y divide-shop-line">
            <li v-for="item in order.items" :key="item.id" class="flex items-center gap-4 px-5 py-4">
              <RouterLink
                :to="`/shop/product/${item.inventoryId}`"
                class="h-14 w-14 shrink-0 overflow-hidden rounded-lg border border-shop-line bg-shop-surface"
              >
                <img
                  :src="resolveImageUrl(imageFor(item.inventoryId))"
                  :alt="item.containerType"
                  class="h-full w-full object-contain p-1.5"
                  @error="(e) => (e.target.src = FALLBACK_IMAGE_DARK)"
                />
              </RouterLink>
              <div class="min-w-0 flex-1">
                <RouterLink
                  :to="`/shop/product/${item.inventoryId}`"
                  class="shop-cond block truncate text-lg text-shop-ink transition hover:text-shop-primary"
                >
                  {{ item.containerType }}
                </RouterLink>
                <p class="mt-0.5 text-xs text-shop-muted">
                  {{ item.quantity }} bình<span v-if="item.unitPrice"> × {{ formatCurrency(item.unitPrice) }}</span>
                </p>
              </div>
              <p class="shop-display shrink-0 text-lg text-shop-ink">
                  {{ item.subtotal ? formatCurrency(item.subtotal) : '' }}
                </p>
            </li>
          </ul>

          <!-- Chân thẻ -->
          <footer class="flex flex-wrap items-start justify-between gap-4 border-t border-shop-line px-5 py-4">
            <div class="min-w-0 space-y-1.5 text-xs text-shop-muted">
              <p class="flex items-start gap-1.5">
                <ShopIcon name="mapPin" size="sm" class="mt-0.5 shrink-0 text-shop-primary" />
                <span class="line-clamp-2">{{ order.deliveryAddress }}</span>
              </p>
              <p v-if="order.notes" class="flex items-start gap-1.5">
                <ShopIcon name="receipt" size="sm" class="mt-0.5 shrink-0 text-shop-primary" />
                <span class="line-clamp-1">{{ order.notes }}</span>
              </p>
              <p v-if="order.assignedEmployeeName" class="flex items-center gap-1.5 font-semibold text-shop-ink">
                <ShopIcon name="truck" size="sm" class="text-shop-primary" />
                Shipper: {{ order.assignedEmployeeName }}
              </p>
            </div>

            <div class="flex items-center gap-3">
              <div class="text-right">
                <p class="shop-label">Tổng tiền</p>
                <p class="shop-display mt-1 text-xl text-shop-ink">
                  {{ order.totalAmount ? formatCurrency(order.totalAmount) : 'Chờ báo giá' }}
                </p>
              </div>
              <!-- Xác nhận / Từ chối báo giá -->
              <template v-if="order.status === 'QUOTED'">
                <button
                  type="button"
                  class="rounded-full border border-emerald-500 bg-emerald-50 px-4 py-2.5 text-xs font-bold text-emerald-700 transition hover:bg-emerald-100 disabled:cursor-not-allowed disabled:opacity-60"
                  :disabled="processingId === order.id"
                  @click="confirmQuote(order)"
                >
                  {{ processingId === order.id ? 'Đang xử lý…' : 'Xác nhận báo giá' }}
                </button>
                <button
                  type="button"
                  class="rounded-full border border-shop-danger/40 px-4 py-2.5 text-xs font-bold text-shop-danger transition hover:border-shop-danger disabled:cursor-not-allowed disabled:opacity-60"
                  :disabled="processingId === order.id"
                  @click="rejectQuote(order)"
                >
                  Từ chối
                </button>
              </template>
              <button
                v-if="order.status === 'QUOTE_REQUESTED' || order.status === 'PENDING'"
                type="button"
                class="rounded-full border border-shop-line px-4 py-2.5 text-xs font-bold text-shop-danger transition hover:border-shop-danger disabled:cursor-not-allowed disabled:opacity-60"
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
      <div v-else class="mt-8 rounded-2xl border border-dashed border-shop-line px-6 py-20 text-center">
        <span class="mx-auto grid h-14 w-14 place-items-center rounded-full border border-shop-line text-shop-primary">
          <ShopIcon name="package" size="lg" />
        </span>
        <p class="shop-cond mt-5 text-2xl text-shop-ink">
          {{ activeTab === 'ALL' ? 'Bạn chưa có đơn gas nào' : 'Không có đơn ở trạng thái này' }}
        </p>
        <p class="mt-2 text-[13px] text-shop-muted">Đặt bình gas đầu tiên, chúng tôi sẽ báo giá sớm nhất.</p>
        <RouterLink to="/shop" class="shop-pill mt-6 text-[13px]">
          Xem sản phẩm
          <span class="shop-pill-chip"><ShopIcon name="arrowRight" size="sm" /></span>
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
  FALLBACK_IMAGE_DARK,
  formatCurrency,
  formatDateTime,
  resolveImageUrl,
  statusMeta
} from '../../utils/shop.js'

const tabs = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'QUOTE_REQUESTED', label: 'Chờ báo giá' },
  { value: 'QUOTED', label: 'Đã báo giá' },
  { value: 'PENDING', label: 'Chờ xác nhận' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'COMPLETED', label: 'Hoàn thành' },
  { value: 'REJECTED', label: 'Đã từ chối' },
  { value: 'CANCELLED', label: 'Đã huỷ' }
]

const progressSteps = [
  { value: 'QUOTE_REQUESTED', label: 'Đặt hàng' },
  { value: 'QUOTED', label: 'Báo giá' },
  { value: 'PENDING', label: 'Xác nhận' },
  { value: 'DELIVERING', label: 'Đang giao' },
  { value: 'COMPLETED', label: 'Hoàn thành' }
]

const STEP_ORDER = ['QUOTE_REQUESTED', 'QUOTED', 'PENDING', 'ASSIGNED', 'DELIVERING', 'COMPLETED']

// Tông màu trạng thái cho nền tối
const STATUS_TONE = {
  QUOTE_REQUESTED: 'border-[#f5c451]/40 text-[#f5c451]',
  QUOTED: 'border-[#a78bfa]/40 text-[#a78bfa]',
  PENDING: 'border-[#7cc7ff]/40 text-[#7cc7ff]',
  ASSIGNED: 'border-[#a99bff]/40 text-[#a99bff]',
  DELIVERING: 'border-shop-primary/50 text-shop-primary',
  COMPLETED: 'border-shop-primary/50 text-shop-primary',
  REJECTED: 'border-shop-danger/40 text-shop-danger',
  CANCELLED: 'border-shop-danger/40 text-shop-danger'
}

const isLoggedIn = computed(() => checkLoggedIn())
const orders = ref([])
const imageMap = ref({})
const loading = ref(true)
const errorMessage = ref('')
const activeTab = ref('ALL')
const cancellingId = ref(null)
const processingId = ref(null)

const filteredOrders = computed(() => {
  if (activeTab.value === 'ALL') return orders.value
  return orders.value.filter((order) => {
    if (activeTab.value === 'PENDING') {
      return order.status === 'PENDING' || order.status === 'ASSIGNED'
    }
    return order.status === activeTab.value
  })
})

function toneOf(status) {
  return STATUS_TONE[status] || 'border-shop-line text-shop-muted'
}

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

async function confirmQuote(order) {
  if (!window.confirm(`Xác nhận đồng ý với báo giá đơn ${order.orderCode}?`)) return
  processingId.value = order.id
  try {
    const updated = await shopService.confirmQuote(order.id)
    const index = orders.value.findIndex((item) => item.id === order.id)
    if (index >= 0) orders.value[index] = { ...orders.value[index], ...updated }
  } catch (error) {
    window.alert(error.message || 'Không xác nhận được báo giá.')
  } finally {
    processingId.value = null
  }
}

async function rejectQuote(order) {
  if (!window.confirm(`Từ chối báo giá đơn ${order.orderCode}?`)) return
  processingId.value = order.id
  try {
    const updated = await shopService.rejectQuote(order.id)
    const index = orders.value.findIndex((item) => item.id === order.id)
    if (index >= 0) orders.value[index] = { ...orders.value[index], ...updated }
  } catch (error) {
    window.alert(error.message || 'Không từ chối được báo giá.')
  } finally {
    processingId.value = null
  }
}

onMounted(loadOrders)
</script>
