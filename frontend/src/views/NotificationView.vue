<template>
  <EmployeeLayout @refresh="loadAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Trung Tâm Thông Báo</h2>
          <span
            v-if="notificationState.unreadCount > 0"
            class="px-2 py-0.5 rounded-full text-[10px] font-bold bg-rose-600 text-white"
          >
            {{ notificationState.unreadCount }} chưa đọc
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Đơn hàng, giá riêng, tồn kho và thông báo hệ thống của tài khoản bạn</p>
      </div>

      <div class="flex items-center gap-2 self-start sm:self-auto">
        <button
          @click="loadAll"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
        >
          Làm mới
        </button>
        <button
          @click="markAllRead"
          :disabled="!hasUnread || markingAll"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-40 disabled:cursor-not-allowed text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          <ShopIcon name="check" size="sm" />
          <span>{{ markingAll ? 'Đang xử lý...' : 'Đánh dấu tất cả đã đọc' }}</span>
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
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- Filter -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex items-center gap-1">
      <button
        v-for="tab in tabs"
        :key="tab.value"
        @click="filters.unreadOnly = tab.value; fetchNotifications()"
        class="px-3 py-1 rounded-md text-[11px] font-semibold border transition-colors"
        :class="filters.unreadOnly === tab.value
          ? 'bg-slate-900 text-white border-slate-900'
          : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
      >
        {{ tab.label }}
      </button>
      <span class="ml-auto text-[11px] text-slate-500 font-medium">
        {{ notifications.length }} thông báo
      </span>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải thông báo...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="notifications.length === 0" class="text-center py-14 bg-white rounded-xl border border-dashed border-slate-300">
      <div class="w-10 h-10 rounded-full bg-slate-100 flex items-center justify-center mx-auto mb-3">
        <ShopIcon name="check" size="md" class="text-slate-400" />
      </div>
      <p class="text-sm font-semibold text-slate-700">
        {{ filters.unreadOnly ? 'Bạn đã đọc hết thông báo' : 'Chưa có thông báo nào' }}
      </p>
      <p class="text-xs text-slate-500 mt-1">
        {{ filters.unreadOnly ? 'Chuyển sang tab "Tất cả" để xem lại thông báo cũ.' : 'Thông báo mới sẽ xuất hiện khi đơn hàng hoặc kho có thay đổi.' }}
      </p>
    </div>

    <!-- List -->
    <div v-else class="space-y-2">
      <article
        v-for="item in notifications"
        :key="item.id"
        class="bg-white border rounded-xl p-4 shadow-2xs transition-colors cursor-pointer hover:bg-slate-50"
        :class="item.isRead ? 'border-slate-200' : 'border-slate-200 border-l-4 border-l-sky-500'"
        @click="handleNotificationClick(item)"
      >
        <div class="flex items-start justify-between gap-3">
          <div class="min-w-0">
            <div class="flex flex-wrap items-center gap-2 mb-1">
              <span
                class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-semibold"
                :class="notificationTypeMeta(item.type).classes"
              >
                {{ notificationTypeMeta(item.type).label }}
              </span>
              <span v-if="!item.isRead" class="inline-flex items-center gap-1 text-[10px] font-bold text-sky-700 uppercase tracking-wider">
                <span class="w-1.5 h-1.5 rounded-full bg-sky-500"></span> Mới
              </span>
              <span class="text-[11px] text-slate-400 font-mono">{{ timeAgo(item.createdAt) }}</span>
            </div>

            <h3 class="text-sm font-bold text-slate-900 leading-snug">{{ item.title }}</h3>
            <p class="text-xs text-slate-600 mt-1 leading-relaxed">{{ item.message }}</p>

            <p class="text-[10px] text-slate-400 mt-2 font-mono">
              {{ formatDateTime(item.createdAt) }}
              <span v-if="item.referenceId"> · Tham chiếu: {{ shortRef(item.referenceId) }}</span>
            </p>
          </div>

          <button
            v-if="!item.isRead"
            @click="markRead(item)"
            :disabled="markingId === item.id"
            class="shrink-0 px-2.5 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-300 rounded transition-colors disabled:opacity-50"
          >
            {{ markingId === item.id ? 'Đang lưu...' : 'Đã đọc' }}
          </button>
          <span v-else class="shrink-0 text-[11px] text-slate-400 font-medium">Đã đọc</span>
        </div>
      </article>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import notificationService, {
  notificationState,
  notificationTypeMeta,
  refreshUnreadCount,
  decreaseUnreadCount,
  resetUnreadCount
} from '../services/notificationService.js'

const router = useRouter()

const notifications = ref([])
const loading = ref(false)
const markingId = ref(null)
const markingAll = ref(false)
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({ unreadOnly: false })

const tabs = [
  { value: false, label: 'Tất cả' },
  { value: true, label: 'Chưa đọc' }
]

const hasUnread = computed(() =>
  notifications.value.some(item => !item.isRead) || notificationState.unreadCount > 0
)

let toastTimer = null
let clockTimer = null
// Tick mỗi 30s để nhãn "x phút trước" tự cập nhật
const now = ref(Date.now())

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.message = '' }, 4000)
}

function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return String(value)
  const pad = n => String(n).padStart(2, '0')
  return `${pad(date.getDate())}/${pad(date.getMonth() + 1)}/${date.getFullYear()} ${pad(date.getHours())}:${pad(date.getMinutes())}`
}

function timeAgo(value) {
  if (!value) return ''
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return ''
  const diffSeconds = Math.floor((now.value - date.getTime()) / 1000)
  if (diffSeconds < 60) return 'Vừa xong'
  const minutes = Math.floor(diffSeconds / 60)
  if (minutes < 60) return `${minutes} phút trước`
  const hours = Math.floor(minutes / 60)
  if (hours < 24) return `${hours} giờ trước`
  const days = Math.floor(hours / 24)
  if (days < 30) return `${days} ngày trước`
  return formatDateTime(value)
}

function shortRef(value) {
  const text = String(value)
  return text.length > 12 ? `${text.slice(0, 8)}…` : text
}

async function fetchNotifications() {
  loading.value = true
  try {
    notifications.value = await notificationService.getNotifications({ unreadOnly: filters.unreadOnly })
  } catch (err) {
    showToast(err.message || 'Không tải được thông báo', 'error')
  } finally {
    loading.value = false
  }
}

async function loadAll() {
  await Promise.all([fetchNotifications(), refreshUnreadCount()])
}

async function markRead(item) {
  if (!item || item.isRead) return
  markingId.value = item.id
  try {
    await notificationService.markAsRead(item.id)
    item.isRead = true
    decreaseUnreadCount(1)
    if (filters.unreadOnly) {
      notifications.value = notifications.value.filter(n => n.id !== item.id)
    }
  } catch (err) {
    showToast(err.message || 'Không đánh dấu đã đọc được', 'error')
  } finally {
    markingId.value = null
  }
}

async function markAllRead() {
  if (!hasUnread.value) return
  markingAll.value = true
  try {
    const result = await notificationService.markAllAsRead()
    notifications.value.forEach(item => { item.isRead = true })
    if (filters.unreadOnly) {
      notifications.value = []
    }
    resetUnreadCount()
    const updated = Number(result?.updated)
    showToast(updated > 0 ? `Đã đánh dấu ${updated} thông báo là đã đọc` : 'Đã đánh dấu tất cả thông báo là đã đọc')
  } catch (err) {
    showToast(err.message || 'Không đánh dấu được tất cả thông báo', 'error')
  } finally {
    markingAll.value = false
  }
}

onMounted(() => {
  loadAll()
  clockTimer = setInterval(() => { now.value = Date.now() }, 30000)
})

onBeforeUnmount(() => {
  clearTimeout(toastTimer)
  if (clockTimer) clearInterval(clockTimer)
})

/**
 * Xử lý click vào thông báo: đánh dấu đã đọc + điều hướng theo loại
 */
async function handleNotificationClick(item) {
  // Đánh dấu đã đọc nếu chưa đọc
  if (!item.isRead) {
    await markRead(item)
  }

  // Điều hướng theo loại thông báo
  const role = localStorage.getItem('role') || ''
  const isEmployee = role === 'EMPLOYEE' || role === 'ROLE_EMPLOYEE'

  if (item.type === 'ORDER_ASSIGNED' && isEmployee) {
    // Shipper được phân công đơn → điều hướng đến trang đơn shipper
    router.push({ name: 'ShipperOrders' })
  } else if (item.type === 'ORDER' || item.type === 'ORDER_ASSIGNED') {
    // Admin/Thông báo đơn hàng chung → điều hướng đến trang điều phối
    router.push({ name: 'Orders' })
  }
}
</script>
