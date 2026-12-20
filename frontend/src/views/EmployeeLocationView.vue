<template>
  <EmployeeLayout :wide="true" @refresh="refreshAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-emerald-500 animate-pulse"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">{{ canViewTeam ? 'Bản Đồ Vị Trí Shipper' : 'Ghim Vị Trí Của Tôi' }}</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-emerald-50 text-emerald-700 border border-emerald-200">
            GPS Live
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          <template v-if="canViewTeam">
            Vị trí GPS và trạng thái sẵn sàng của nhân viên giao gas · tự đồng bộ mỗi {{ POLL_SECONDS }} giây
          </template>
          <template v-else>
            Cập nhật vị trí GPS và trạng thái sẵn sàng nhận đơn của bạn
          </template>
        </p>
      </div>

      <div class="flex items-center gap-2 self-start sm:self-auto">
        <span class="text-[11px] text-slate-500 hidden sm:inline">
          <span class="inline-block w-1.5 h-1.5 rounded-full bg-emerald-500 mr-1"></span>
          Đồng bộ {{ secondsAgo === 0 ? 'vừa xong' : secondsAgo + 's trước' }}
        </span>
        <button
          @click="refreshAll"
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
    <div v-if="canViewTeam" class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Shipper Có GPS</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ stats.total }} <span class="text-xs font-normal text-slate-500">người</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đã từng ghim vị trí</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Sẵn Sàng Nhận Đơn</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">
          {{ stats.online }} <span class="text-xs font-normal text-slate-500">người</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Trạng thái ONLINE</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Đang Giao Hàng</div>
        <div class="text-2xl font-bold font-mono text-amber-700">
          {{ stats.busy }} <span class="text-xs font-normal text-slate-500">người</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">{{ stats.activeOrders }} đơn đang trong tay shipper</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-indigo-700 uppercase mb-1">Tín Hiệu Mới</div>
        <div class="text-2xl font-bold font-mono text-indigo-700">
          {{ stats.fresh }} <span class="text-xs font-normal text-slate-500">/ {{ stats.total }}</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Cập nhật trong {{ STALE_MINUTES }} phút gần đây</div>
      </div>
    </div>

    <div :class="canViewTeam ? 'grid grid-cols-1 lg:grid-cols-[minmax(0,1fr),340px] gap-4 items-start' : 'grid grid-cols-1 gap-4 items-start'">
      <!-- ===== Bản đồ ===== -->
      <div class="space-y-4">
        <div class="bg-white rounded-xl border border-slate-200 shadow-2xs overflow-hidden">
          <div class="px-3 py-2.5 border-b border-slate-200 flex flex-wrap items-center gap-2">
            <div class="flex items-center gap-1">
              <button
                v-for="tab in statusTabs"
                :key="tab.value"
                @click="statusFilter = tab.value"
                class="px-2.5 py-1 rounded-md text-[11px] font-semibold border transition-colors"
                :class="statusFilter === tab.value
                  ? 'bg-slate-900 text-white border-slate-900'
                  : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
              >
                {{ tab.label }}
                <span class="ml-1 font-mono text-[10px] opacity-70">{{ tab.count }}</span>
              </button>
            </div>

            <div class="ml-auto flex items-center gap-2">
              <label v-if="canViewOrders" class="inline-flex items-center gap-1.5 text-[11px] font-medium text-slate-600 cursor-pointer">
                <input v-model="showOrders" type="checkbox" class="accent-slate-900" />
                <span>Điểm giao hàng</span>
              </label>
              <button
                @click="resetMap"
                class="px-2.5 py-1 text-[11px] font-semibold text-slate-600 hover:text-slate-900 border border-slate-200 hover:bg-slate-50 rounded-md transition-colors"
              >
                Về kho
              </button>
            </div>
          </div>

          <div class="relative">
            <OsmMap
              :markers="mapMarkers"
              :center="mapCenter"
              :zoom="mapZoom"
              :height="470"
              :pickable="true"
              :selected-id="selectedId"
              @select="onMarkerSelect"
              @pick="onMapPick"
            />

            <div v-if="loading && locations.length === 0" class="absolute inset-0 bg-white/70 flex items-center justify-center">
              <div class="text-center">
                <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
                <p class="text-xs text-slate-500">Đang tải vị trí GPS...</p>
              </div>
            </div>
          </div>

          <div class="px-3 py-2 border-t border-slate-200 flex flex-wrap items-center gap-x-4 gap-y-1 text-[10px] text-slate-500">
            <span class="inline-flex items-center gap-1"><span class="w-2 h-2 rounded-full bg-emerald-500"></span> Sẵn sàng</span>
            <span class="inline-flex items-center gap-1"><span class="w-2 h-2 rounded-full bg-amber-500"></span> Đang giao</span>
            <span class="inline-flex items-center gap-1"><span class="w-2 h-2 rounded-full bg-slate-400"></span> Ngoại tuyến</span>
            <span class="inline-flex items-center gap-1"><span class="w-2 h-2 rounded-full bg-indigo-500"></span> Điểm giao hàng</span>
            <span class="inline-flex items-center gap-1"><span class="w-2 h-2 rounded-full bg-slate-900"></span> Vị trí đang chọn ghim</span>
            <span class="ml-auto">Kéo để di chuyển · nhấn lên bản đồ để chọn toạ độ</span>
          </div>
        </div>

        <!-- Thông tin điểm giao hàng được chọn -->
        <div v-if="selectedOrder" class="bg-white rounded-xl border border-indigo-200 shadow-2xs p-4">
          <div class="flex items-start justify-between gap-3">
            <div class="min-w-0">
              <div class="flex flex-wrap items-center gap-2">
                <span class="text-[10px] font-bold uppercase tracking-wider px-2 py-0.5 rounded border border-indigo-200 bg-indigo-50 text-indigo-700">Điểm giao</span>
                <span class="font-mono text-sm font-bold text-slate-900">{{ selectedOrder.orderCode }}</span>
                <span class="text-[10px] font-semibold px-2 py-0.5 rounded border" :class="orderStatusMeta(selectedOrder.status).badge">
                  {{ orderStatusMeta(selectedOrder.status).label }}
                </span>
              </div>
              <p class="text-xs text-slate-700 mt-1">{{ selectedOrder.customerName }} · {{ selectedOrder.customerPhone }}</p>
              <p class="text-[11px] text-slate-500 mt-0.5">{{ selectedOrder.deliveryAddress }}</p>
            </div>
            <div class="flex items-center gap-2 shrink-0">
              <router-link
                v-if="canOpenOrdersPage"
                to="/orders"
                class="px-2.5 py-1.5 text-[11px] font-semibold text-white bg-slate-900 hover:bg-slate-800 rounded-md transition-colors"
              >
                Điều phối
              </router-link>
              <button @click="selectedOrder = null" class="p-1 text-slate-400 hover:text-slate-600" aria-label="Đóng">
                <ShopIcon name="close" size="sm" />
              </button>
            </div>
          </div>
        </div>

        <!-- ===== Ghim vị trí của tôi ===== -->
        <div v-if="canUpdateLocation" class="bg-white rounded-xl border border-slate-200 shadow-2xs">
          <div class="px-4 py-3 border-b border-slate-200 flex items-center justify-between">
            <div class="flex items-center gap-2">
              <ShopIcon name="mapPin" size="sm" class="text-slate-700" />
              <h3 class="text-sm font-bold text-slate-900">Ghim Vị Trí Của Tôi</h3>
              <span class="text-[10px] font-semibold px-1.5 py-0.5 rounded bg-slate-100 text-slate-600 border border-slate-200 font-mono">
                {{ myUsername || 'chưa rõ tài khoản' }}
              </span>
            </div>
            <span class="text-[10px] text-slate-400">Shipper bấm ghim → quản trị thấy marker trong vài giây</span>
          </div>

          <div class="p-4 grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div class="space-y-2">
              <label class="flex flex-col gap-1">
                <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Trạng thái sẵn sàng</span>
                <select
                  v-model="pinForm.status"
                  class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs bg-white focus:outline-none focus:border-slate-800 font-medium"
                >
                  <option v-for="option in statusOptions" :key="option.value" :value="option.value">
                    {{ option.label }}
                  </option>
                </select>
              </label>

              <div class="grid grid-cols-2 gap-2">
                <label class="flex flex-col gap-1">
                  <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Vĩ độ</span>
                  <input
                    v-model.number="pinForm.lat"
                    type="number"
                    step="0.000001"
                    placeholder="10.776900"
                    class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs font-mono focus:outline-none focus:border-slate-800"
                  />
                </label>
                <label class="flex flex-col gap-1">
                  <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Kinh độ</span>
                  <input
                    v-model.number="pinForm.lng"
                    type="number"
                    step="0.000001"
                    placeholder="106.700900"
                    class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs font-mono focus:outline-none focus:border-slate-800"
                  />
                </label>
              </div>

              <div class="flex flex-wrap items-center gap-2 pt-1">
                <button
                  @click="useCurrentPosition"
                  :disabled="geo.locating"
                  class="inline-flex items-center gap-1.5 px-2.5 py-1.5 border border-slate-300 text-slate-700 text-[11px] font-semibold rounded-lg hover:bg-slate-50 transition-colors disabled:opacity-50"
                >
                  <ShopIcon name="mapPin" size="sm" />
                  <span>{{ geo.locating ? 'Đang lấy GPS...' : 'Lấy GPS hiện tại' }}</span>
                </button>

                <button
                  @click="submitPin"
                  :disabled="pinSaving"
                  class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-[11px] font-semibold rounded-lg transition-colors disabled:opacity-50"
                >
                  <ShopIcon name="check" size="sm" />
                  <span>{{ pinSaving ? 'Đang ghim...' : 'Ghim lên bản đồ' }}</span>
                </button>
              </div>

              <p v-if="geo.error" class="text-[11px] text-rose-600">{{ geo.error }}</p>
              <p v-else class="text-[11px] text-slate-500">
                Trình duyệt chỉ cho lấy GPS khi trang chạy HTTPS hoặc localhost. Không lấy được thì nhấn lên bản đồ để chọn toạ độ.
              </p>
            </div>

            <div class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-[11px] text-slate-600 space-y-1.5">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Vị trí hiện tại trên hệ thống</div>
              <template v-if="myLocation">
                <div class="flex items-center gap-2">
                  <span class="w-2 h-2 rounded-full" :class="availabilityMeta(myLocation.availabilityStatus).dot"></span>
                  <span class="font-semibold text-slate-800">{{ availabilityMeta(myLocation.availabilityStatus).label }}</span>
                </div>
                <div class="font-mono">{{ Number(myLocation.latitude).toFixed(6) }}, {{ Number(myLocation.longitude).toFixed(6) }}</div>
                <div>Cập nhật: {{ formatDateTime(myLocation.updatedAt) }}</div>
                <div>{{ myLocation.activeOrdersCount || 0 }} đơn đang trong tay</div>
              </template>
              <template v-else>
                <p>Chưa có bản ghi GPS nào cho tài khoản này.</p>
                <p>Bấm <span class="font-semibold text-slate-800">Ghim lên bản đồ</span> để tạo bản ghi đầu tiên.</p>
              </template>
            </div>
          </div>
        </div>
      </div>

      <!-- ===== Danh sách shipper (chỉ người có quyền xem toàn bộ) ===== -->
      <div v-if="canViewTeam" class="bg-white rounded-xl border border-slate-200 shadow-2xs">
        <div class="px-3.5 py-3 border-b border-slate-200 flex items-center justify-between">
          <h3 class="text-sm font-bold text-slate-900">Đội Giao Hàng</h3>
          <span class="text-[10px] font-mono text-slate-500">{{ filteredLocations.length }} người</span>
        </div>

        <div v-if="filteredLocations.length === 0" class="px-4 py-10 text-center">
          <div class="w-9 h-9 rounded-full bg-slate-100 flex items-center justify-center mx-auto mb-2">
            <ShopIcon name="mapPin" size="sm" class="text-slate-400" />
          </div>
          <p class="text-xs font-semibold text-slate-700">Chưa có shipper nào ghim vị trí</p>
          <p class="text-[11px] text-slate-500 mt-1">Dùng ô "Ghim Vị Trí Của Tôi" bên cạnh để tạo dữ liệu đầu tiên.</p>
        </div>

        <ul v-else class="divide-y divide-slate-100 max-h-[640px] overflow-y-auto">
          <li v-for="loc in filteredLocations" :key="loc.id">
            <button
              @click="focusLocation(loc)"
              class="w-full text-left px-3.5 py-2.5 hover:bg-slate-50 transition-colors"
              :class="selectedId === loc.id ? 'bg-slate-50' : ''"
            >
              <div class="flex items-start justify-between gap-2">
                <div class="min-w-0">
                  <div class="flex items-center gap-1.5">
                    <span class="w-2 h-2 rounded-full shrink-0" :class="availabilityMeta(loc.availabilityStatus).dot"></span>
                    <span class="text-xs font-bold text-slate-800 truncate">{{ loc.employeeName }}</span>
                    <span
                      v-if="isMe(loc)"
                      class="px-1 py-0.5 rounded text-[9px] font-bold uppercase bg-slate-900 text-white"
                    >Tôi</span>
                  </div>
                  <div class="text-[10px] text-slate-500 font-mono mt-0.5">{{ loc.employeeUsername }} · {{ loc.employeePhone || '—' }}</div>
                </div>

                <span class="text-[10px] font-semibold px-1.5 py-0.5 rounded border whitespace-nowrap" :class="availabilityMeta(loc.availabilityStatus).badge">
                  {{ availabilityMeta(loc.availabilityStatus).short }}
                </span>
              </div>

              <div class="flex flex-wrap items-center gap-x-3 gap-y-0.5 mt-1.5 text-[10px] text-slate-500">
                <span>{{ loc.activeOrdersCount || 0 }} đơn</span>
                <span><span class="font-mono">{{ distanceFromDepot(loc) }}</span> từ kho</span>
                <span :class="isStale(loc) ? 'text-amber-600 font-semibold' : ''">
                  {{ isStale(loc) ? 'Tín hiệu cũ' : 'Cập nhật' }} {{ agoText(loc.updatedAt) }}
                </span>
              </div>
            </button>
          </li>
        </ul>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { getUsername } from '../stores/auth.js'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import OsmMap from '../components/map/OsmMap.vue'
import employeeLocationService, {
  availabilityMeta,
  DEPOT_LOCATION,
  distanceKm
} from '../services/employeeLocationService.js'
import customerOrderService, { orderStatusMeta } from '../services/customerOrderService.js'
import { formatDateTime } from '../utils/shop.js'
import { usePermissions } from '../composables/usePermissions.js'

const { hasPermission, hasAnyPermission } = usePermissions()
const canViewTeam = computed(() => hasPermission('EMPLOYEE_LOCATION_VIEW'))
const canUpdateLocation = computed(() => hasPermission('EMPLOYEE_LOCATION_UPDATE'))
const canViewOrders = computed(() => hasAnyPermission(['SALES_ORDER_VIEW', 'DRIVER_OWN_DELIVERIES_VIEW', 'COD_VIEW']))
const canOpenOrdersPage = computed(() => hasPermission('SALES_ORDER_VIEW'))

const POLL_SECONDS = 20
const STALE_MINUTES = 10

const statusOptions = [
  { value: 'ONLINE', label: 'Sẵn sàng nhận đơn (ONLINE)' },
  { value: 'BUSY', label: 'Đang giao hàng (BUSY)' },
  { value: 'OFFLINE', label: 'Ngoại tuyến (OFFLINE)' }
]

const locations = ref([])
const orders = ref([])
const loading = ref(false)
const pinSaving = ref(false)
const selectedId = ref(null)
const selectedOrder = ref(null)
const statusFilter = ref('')
const showOrders = ref(false)
const mapCenter = ref({ ...DEPOT_LOCATION })
const mapZoom = ref(12)

const toast = reactive({ message: '', type: 'success' })
const geo = reactive({ locating: false, error: '' })
const pinForm = reactive({ status: 'ONLINE', lat: null, lng: null })

const myUsername = computed(() => getUsername())
const secondsAgo = ref(0)

let pollTimer = null
let tickTimer = null
let toastTimer = null

const myLocation = computed(() =>
  locations.value.find(loc => loc.employeeUsername && loc.employeeUsername === myUsername.value) || null
)

const filteredLocations = computed(() =>
  statusFilter.value
    ? locations.value.filter(loc => (loc.availabilityStatus || '').toUpperCase() === statusFilter.value)
    : locations.value
)

const statusTabs = computed(() => [
  { value: '', label: 'Tất cả', count: locations.value.length },
  { value: 'ONLINE', label: 'Sẵn sàng', count: countStatus('ONLINE') },
  { value: 'BUSY', label: 'Đang giao', count: countStatus('BUSY') },
  { value: 'OFFLINE', label: 'Ngoại tuyến', count: countStatus('OFFLINE') }
])

const stats = computed(() => ({
  total: locations.value.length,
  online: countStatus('ONLINE'),
  busy: countStatus('BUSY'),
  activeOrders: locations.value.reduce((total, loc) => total + (Number(loc.activeOrdersCount) || 0), 0),
  fresh: locations.value.filter(loc => !isStale(loc)).length
}))

const activeOrders = computed(() =>
  orders.value.filter(order =>
    ['QUOTE_REQUESTED', 'QUOTED', 'PENDING', 'ASSIGNED', 'DELIVERING'].includes(order.status) &&
    Number.isFinite(Number(order.latitude)) && Number.isFinite(Number(order.longitude))
  )
)

const mapMarkers = computed(() => {
  const markers = filteredLocations.value.map(loc => ({
    id: loc.id,
    kind: 'shipper',
    lat: Number(loc.latitude),
    lng: Number(loc.longitude),
    label: loc.employeeName,
    color: availabilityMeta(loc.availabilityStatus).pin
  }))

  if (showOrders.value) {
    activeOrders.value.forEach(order => {
      markers.push({
        id: `order-${order.id}`,
        kind: 'order',
        lat: Number(order.latitude),
        lng: Number(order.longitude),
        label: order.orderCode,
        color: '#6366f1',
        rawOrder: order
      })
    })
  }

  if (Number.isFinite(Number(pinForm.lat)) && Number.isFinite(Number(pinForm.lng))) {
    markers.push({
      id: 'pending-pin',
      kind: 'shipper',
      lat: Number(pinForm.lat),
      lng: Number(pinForm.lng),
      label: 'Vị trí chọn',
      color: '#0f172a'
    })
  }

  return markers
})

function countStatus(status) {
  return locations.value.filter(loc => (loc.availabilityStatus || '').toUpperCase() === status).length
}

function isMe(loc) {
  return !!myUsername.value && loc.employeeUsername === myUsername.value
}

function isStale(loc) {
  if (!loc.updatedAt) return true
  return Date.now() - new Date(loc.updatedAt).getTime() > STALE_MINUTES * 60 * 1000
}

function agoText(value) {
  if (!value) return '—'
  const diffMinutes = Math.floor((Date.now() - new Date(value).getTime()) / 60000)
  if (diffMinutes < 1) return 'vừa xong'
  if (diffMinutes < 60) return `${diffMinutes} phút trước`
  const diffHours = Math.floor(diffMinutes / 60)
  if (diffHours < 24) return `${diffHours} giờ trước`
  return `${Math.floor(diffHours / 24)} ngày trước`
}

function distanceFromDepot(loc) {
  const km = distanceKm(DEPOT_LOCATION, { lat: Number(loc.latitude), lng: Number(loc.longitude) })
  return km === null ? '—' : `${km.toFixed(1)} km`
}

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.message = '' }, 4000)
}

async function fetchLocations(silent = false) {
  if (!silent) loading.value = true
  try {
    if (canViewTeam.value) {
      locations.value = await employeeLocationService.getLiveLocations()
    } else if (canUpdateLocation.value) {
      const mine = await employeeLocationService.getMyLocation()
      locations.value = mine ? [mine] : []
    } else {
      locations.value = []
    }
    secondsAgo.value = 0
    if (selectedId.value && !locations.value.some(loc => loc.id === selectedId.value)) {
      selectedId.value = null
    }
  } catch (error) {
    if (!silent) showToast(error.message || 'Không tải được danh sách vị trí GPS', 'error')
  } finally {
    loading.value = false
  }
}

async function fetchOrders(silent = false) {
  if (!canViewOrders.value) {
    orders.value = []
    return
  }
  try {
    orders.value = await customerOrderService.getOrders()
  } catch (error) {
    if (!silent) showToast(error.message || 'Không tải được danh sách đơn hàng', 'error')
  }
}

async function refreshAll() {
  await Promise.all([fetchLocations(), fetchOrders()])
}

function focusLocation(loc) {
  selectedId.value = loc.id
  selectedOrder.value = null
  mapCenter.value = { lat: Number(loc.latitude), lng: Number(loc.longitude) }
  mapZoom.value = 15
}

function resetMap() {
  selectedId.value = null
  selectedOrder.value = null
  mapCenter.value = { ...DEPOT_LOCATION }
  mapZoom.value = 12
}

function onMarkerSelect(marker) {
  if (!marker) return
  if (marker.kind === 'order') {
    selectedOrder.value = marker.rawOrder
    selectedId.value = marker.id
    return
  }
  if (marker.id === 'pending-pin') return
  const loc = locations.value.find(item => item.id === marker.id)
  if (loc) focusLocation(loc)
}

function onMapPick(point) {
  pinForm.lat = point.lat
  pinForm.lng = point.lng
  geo.error = ''
}

function useCurrentPosition() {
  geo.error = ''
  if (!navigator.geolocation) {
    geo.error = 'Trình duyệt không hỗ trợ định vị GPS.'
    return
  }
  geo.locating = true
  navigator.geolocation.getCurrentPosition(
    position => {
      pinForm.lat = Number(position.coords.latitude.toFixed(6))
      pinForm.lng = Number(position.coords.longitude.toFixed(6))
      mapCenter.value = { lat: pinForm.lat, lng: pinForm.lng }
      mapZoom.value = 16
      geo.locating = false
      showToast('Đã lấy toạ độ GPS thiết bị — bấm "Ghim lên bản đồ" để lưu')
    },
    error => {
      geo.locating = false
      const messages = {
        1: 'Bạn đã từ chối quyền truy cập vị trí. Hãy bật lại trong cài đặt trình duyệt.',
        2: 'Không xác định được vị trí thiết bị (GPS yếu).',
        3: 'Hết thời gian chờ lấy GPS.'
      }
      geo.error = messages[error.code] || 'Không lấy được vị trí GPS.'
    },
    { enableHighAccuracy: true, timeout: 12000, maximumAge: 30000 }
  )
}

async function submitPin() {
  if (!canUpdateLocation.value) return
  const lat = Number(pinForm.lat)
  const lng = Number(pinForm.lng)
  if (!Number.isFinite(lat) || !Number.isFinite(lng)) {
    showToast('Vui lòng nhập hoặc chọn toạ độ trước khi ghim', 'error')
    return
  }
  if (lat < -90 || lat > 90 || lng < -180 || lng > 180) {
    showToast('Toạ độ không hợp lệ (vĩ độ -90..90, kinh độ -180..180)', 'error')
    return
  }

  pinSaving.value = true
  try {
    const saved = await employeeLocationService.updateMyLocation({
      latitude: lat,
      longitude: lng,
      availabilityStatus: pinForm.status,
      activeOrdersCount: myLocation.value?.activeOrdersCount ?? 0
    })
    await fetchLocations(true)
    selectedId.value = saved?.id || myLocation.value?.id || null
    mapCenter.value = { lat, lng }
    mapZoom.value = Math.max(mapZoom.value, 14)
    showToast('Đã ghim vị trí GPS. Quản trị sẽ thấy marker này ở lần đồng bộ kế tiếp (≤ ' + POLL_SECONDS + 's).')
  } catch (error) {
    showToast(error.message || 'Không ghim được vị trí GPS', 'error')
  } finally {
    pinSaving.value = false
  }
}

onMounted(async () => {
  await refreshAll()

  // Điền sẵn toạ độ đã ghim trước đó (nếu có) để shipper chỉ cần bấm ghim lại
  if (myLocation.value) {
    pinForm.status = myLocation.value.availabilityStatus || 'ONLINE'
    pinForm.lat = Number(myLocation.value.latitude)
    pinForm.lng = Number(myLocation.value.longitude)
  }

  pollTimer = setInterval(() => {
    fetchLocations(true)
    if (showOrders.value && canViewOrders.value) fetchOrders(true)
  }, POLL_SECONDS * 1000)
  tickTimer = setInterval(() => { secondsAgo.value += 1 }, 1000)
})

onBeforeUnmount(() => {
  if (pollTimer) clearInterval(pollTimer)
  if (tickTimer) clearInterval(tickTimer)
  if (toastTimer) clearTimeout(toastTimer)
})
</script>
