<template>
  <EmployeeLayout :wide="true" @refresh="fetchLogs">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Nhật Ký Thay Đổi Dữ Liệu</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">
            Audit Trail
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Mọi thao tác tạo/sửa/huỷ chứng từ đều được ghi lại kèm người thực hiện và giá trị trước ↔ sau</p>
      </div>

      <button
        @click="fetchLogs"
        class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg transition-colors self-start sm:self-auto"
      >
        <ShopIcon name="road" size="sm" />
        <span>Làm mới</span>
      </button>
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
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Bản Ghi Trong Bộ Lọc</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ stats.total }} <span class="text-xs font-normal text-slate-500">lần</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Sắp xếp mới nhất trước</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-sky-700 uppercase mb-1">Chứng Từ Bị Tác Động</div>
        <div class="text-2xl font-bold font-mono text-sky-700">
          {{ stats.documents }} <span class="text-xs font-normal text-slate-500">chứng từ</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">{{ stats.types }} loại chứng từ</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Người Thao Tác</div>
        <div class="text-2xl font-bold font-mono text-slate-700">
          {{ stats.actors }} <span class="text-xs font-normal text-slate-500">tài khoản</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Gồm mọi vai trò nội bộ</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-indigo-700 uppercase mb-1">Phát Sinh Hôm Nay</div>
        <div class="text-2xl font-bold font-mono text-indigo-700">
          {{ stats.today }} <span class="text-xs font-normal text-slate-500">lần</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Theo ngày tạo bản ghi</div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white rounded-xl border border-slate-200 mb-4 shadow-2xs p-2.5">
      <div class="flex flex-wrap items-end gap-2">
        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Loại chứng từ</span>
          <select
            v-model="filters.documentType"
            class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs bg-white focus:outline-none focus:border-slate-800 font-medium min-w-[170px]"
          >
            <option value="">Tất cả loại</option>
            <option v-for="type in typeOptions" :key="type" :value="type">
              {{ documentTypeMeta(type).label }} ({{ type }})
            </option>
          </select>
        </label>

        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Hành động</span>
          <select
            v-model="filters.actionType"
            class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs bg-white focus:outline-none focus:border-slate-800 font-medium min-w-[150px]"
          >
            <option value="">Tất cả hành động</option>
            <option v-for="action in actionOptions" :key="action" :value="action">
              {{ actionTypeMeta(action).label }} ({{ action }})
            </option>
          </select>
        </label>

        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Người thực hiện</span>
          <select
            v-model="filters.performedById"
            class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs bg-white focus:outline-none focus:border-slate-800 font-medium min-w-[170px]"
          >
            <option value="">Tất cả tài khoản</option>
            <option v-for="user in users" :key="user.id" :value="user.id">
              {{ user.name }}{{ user.username ? ' · ' + user.username : '' }}
            </option>
          </select>
        </label>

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
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Từ khoá</span>
          <input
            v-model="filters.keyword"
            type="text"
            placeholder="Mã chứng từ, lý do, người thao tác..."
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
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải nhật ký thay đổi...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="logs.length === 0" class="text-center py-14 bg-white rounded-xl border border-dashed border-slate-300">
      <div class="w-10 h-10 rounded-full bg-slate-100 flex items-center justify-center mx-auto mb-3">
        <ShopIcon name="receipt" size="md" class="text-slate-400" />
      </div>
      <p class="text-sm font-semibold text-slate-700">Chưa có bản ghi nhật ký nào</p>
      <p class="text-xs text-slate-500 mt-1">
        Thử xoá bộ lọc, hoặc sửa tồn kho / lập phiếu kiểm kê để sinh bản ghi đầu tiên.
      </p>
    </div>

    <!-- Table -->
    <div v-else class="bg-white rounded-xl border border-slate-200 shadow-2xs overflow-x-auto">
      <table class="w-full text-xs text-left">
        <thead class="bg-slate-50 text-[10px] uppercase tracking-wider text-slate-500 border-b border-slate-200">
          <tr>
            <th class="py-2.5 px-4">Thời Điểm</th>
            <th class="py-2.5 px-4">Chứng Từ</th>
            <th class="py-2.5 px-4">Hành Động</th>
            <th class="py-2.5 px-4">Người Thực Hiện</th>
            <th class="py-2.5 px-4">Lý Do</th>
            <th class="py-2.5 px-4 text-right">Chi Tiết</th>
          </tr>
        </thead>
        <tbody class="divide-y divide-slate-100">
          <tr v-for="log in logs" :key="log.id" class="hover:bg-slate-50/70 transition-colors">
            <td class="py-3 px-4 whitespace-nowrap">
              <div class="font-mono text-slate-700">{{ formatDateTime(log.createdAt) }}</div>
              <div class="text-[10px] text-slate-400 font-mono">{{ shortId(log.id) }}</div>
            </td>

            <td class="py-3 px-4">
              <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-semibold" :class="documentTypeMeta(log.documentType).badge">
                {{ documentTypeMeta(log.documentType).label }}
              </span>
              <div class="font-semibold text-slate-800 mt-1">{{ log.documentCode || '—' }}</div>
              <div class="text-[10px] text-slate-400 font-mono">{{ shortId(log.documentId) }}</div>
            </td>

            <td class="py-3 px-4">
              <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-bold" :class="actionTypeMeta(log.actionType).badge">
                {{ actionTypeMeta(log.actionType).label }}
              </span>
            </td>

            <td class="py-3 px-4">
              <div class="font-semibold text-slate-800">{{ log.performedByName || '—' }}</div>
              <div class="text-[11px] text-slate-500 font-mono">{{ log.performedByUsername || '' }}</div>
            </td>

            <td class="py-3 px-4 max-w-[320px]">
              <span class="line-clamp-2 text-slate-600">{{ log.reason || '—' }}</span>
            </td>

            <td class="py-3 px-4 text-right">
              <button
                @click="openDetail(log)"
                class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
              >
                Xem
              </button>
            </td>
          </tr>
        </tbody>
      </table>
    </div>

    <!-- ===== Detail Modal ===== -->
    <div
      v-if="detail.isOpen && detail.log"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="detail.isOpen = false"
    >
      <div class="bg-white w-full max-w-2xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div class="flex flex-wrap items-center gap-2 min-w-0">
            <h3 class="text-sm font-bold text-slate-900">Chi Tiết Nhật Ký</h3>
            <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-semibold" :class="documentTypeMeta(detail.log.documentType).badge">
              {{ documentTypeMeta(detail.log.documentType).label }}
            </span>
            <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-bold" :class="actionTypeMeta(detail.log.actionType).badge">
              {{ actionTypeMeta(detail.log.actionType).label }}
            </span>
          </div>
          <button @click="detail.isOpen = false" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <div class="p-5 space-y-4">
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 text-xs">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Chứng Từ</div>
              <div class="font-semibold text-slate-900">{{ detail.log.documentCode || '—' }}</div>
              <div class="text-[10px] text-slate-400 font-mono mt-0.5">{{ detail.log.documentType }} · {{ detail.log.documentId }}</div>
            </div>

            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Người Thực Hiện</div>
              <div class="font-semibold text-slate-900">{{ detail.log.performedByName || '—' }}</div>
              <div class="text-[11px] text-slate-500 font-mono">{{ detail.log.performedByUsername || '' }}</div>
              <div class="text-[10px] text-slate-400 font-mono mt-1">{{ formatDateTime(detail.log.createdAt) }}</div>
            </div>
          </div>

          <div class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-xs">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Lý Do Thay Đổi</div>
            <p class="text-slate-700 whitespace-pre-line">{{ detail.log.reason || '—' }}</p>
          </div>

          <!-- Bảng so sánh cũ → mới -->
          <div v-if="diffRows.length" class="rounded-lg border border-slate-200 overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 border-b border-slate-200 flex items-center justify-between">
              <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Thay Đổi Giá Trị</span>
              <span class="text-[10px] text-slate-400">{{ changedCount }} trường thay đổi</span>
            </div>
            <table class="w-full text-xs text-left">
              <thead class="bg-white text-[10px] uppercase tracking-wider text-slate-400 border-b border-slate-100">
                <tr>
                  <th class="py-2 px-3">Trường</th>
                  <th class="py-2 px-3">Giá Trị Cũ</th>
                  <th class="py-2 px-3">Giá Trị Mới</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="row in diffRows" :key="row.key" :class="row.changed ? 'bg-amber-50/40' : ''">
                  <td class="py-2 px-3">
                    <div class="font-semibold text-slate-700">{{ row.label }}</div>
                    <div v-if="row.label !== row.key" class="text-[10px] text-slate-400 font-mono">{{ row.key }}</div>
                  </td>
                  <td class="py-2 px-3 font-mono" :class="row.changed ? 'text-rose-700 line-through decoration-rose-300' : 'text-slate-500'">
                    {{ row.oldValue }}
                  </td>
                  <td class="py-2 px-3 font-mono" :class="row.changed ? 'text-emerald-700 font-bold' : 'text-slate-500'">
                    {{ row.newValue }}
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div v-else class="space-y-2">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Dữ Liệu Cũ</div>
              <pre class="text-[11px] text-slate-600 whitespace-pre-wrap break-words font-mono">{{ prettyJson(detail.log.oldDataJson) }}</pre>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Dữ Liệu Mới</div>
              <pre class="text-[11px] text-slate-600 whitespace-pre-wrap break-words font-mono">{{ prettyJson(detail.log.newDataJson) }}</pre>
            </div>
          </div>
        </div>

        <div class="px-5 py-3.5 border-t border-slate-200 bg-slate-50 flex items-center justify-end">
          <button
            @click="detail.isOpen = false"
            class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
          >
            Đóng
          </button>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import documentChangeLogService, {
  actionTypeMeta,
  documentTypeMeta,
  CHANGE_FIELD_LABELS
} from '../services/documentChangeLogService.js'
import userService from '../services/userService.js'
import { formatCurrency, formatDateTime } from '../utils/shop.js'

const logs = ref([])
const users = ref([])
const loading = ref(false)
const toast = reactive({ message: '', type: 'success' })
const detail = reactive({ isOpen: false, log: null })

const filters = reactive({
  documentType: '',
  actionType: '',
  performedById: '',
  fromDate: '',
  toDate: '',
  keyword: ''
})

// Danh mục lọc "dính" (giữ lại giá trị đã từng thấy để không mất lựa chọn khi lọc chéo)
const typeOptions = ref([])
const actionOptions = ref([])

let toastTimer = null
let keywordTimer = null

const hasFilter = computed(() =>
  !!filters.documentType || !!filters.actionType || !!filters.performedById ||
  !!filters.fromDate || !!filters.toDate || filters.keyword.trim() !== ''
)

const stats = computed(() => {
  const list = logs.value
  const today = new Date().toISOString().slice(0, 10)
  return {
    total: list.length,
    documents: new Set(list.map(log => log.documentId).filter(Boolean)).size,
    types: new Set(list.map(log => log.documentType).filter(Boolean)).size,
    actors: new Set(list.map(log => log.performedById).filter(Boolean)).size,
    today: list.filter(log => (log.createdAt || '').slice(0, 10) === today).length
  }
})

function parseJson(text) {
  if (!text) return null
  try {
    const parsed = JSON.parse(text)
    if (parsed && typeof parsed === 'object' && !Array.isArray(parsed)) return parsed
    return { value: parsed }
  } catch (error) {
    return null
  }
}

function displayValue(key, value) {
  if (value === undefined || value === null || value === '') return '—'
  if (typeof value === 'number' && /price|amount|salary/i.test(key)) return formatCurrency(value)
  if (typeof value === 'object') return JSON.stringify(value)
  if (typeof value === 'boolean') return value ? 'Có' : 'Không'
  return String(value)
}

/** So sánh old/new JSON để dựng bảng diff theo từng trường */
const diffRows = computed(() => {
  const log = detail.log
  if (!log) return []
  const oldData = parseJson(log.oldDataJson)
  const newData = parseJson(log.newDataJson)
  if (!oldData && !newData) return []

  const keys = [...new Set([...Object.keys(oldData || {}), ...Object.keys(newData || {})])]
  return keys.map(key => {
    const oldValue = displayValue(key, oldData ? oldData[key] : undefined)
    const newValue = displayValue(key, newData ? newData[key] : undefined)
    return {
      key,
      label: CHANGE_FIELD_LABELS[key] || key,
      oldValue,
      newValue,
      changed: oldValue !== newValue
    }
  })
})

const changedCount = computed(() => diffRows.value.filter(row => row.changed).length)

function prettyJson(text) {
  if (!text) return '—'
  const parsed = parseJson(text)
  if (!parsed) return String(text)
  try {
    return JSON.stringify(parsed, null, 2)
  } catch (error) {
    return String(text)
  }
}

function shortId(value) {
  const text = String(value || '')
  return text.length > 8 ? `${text.slice(0, 8)}…` : text || '—'
}

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.message = '' }, 4000)
}

function openDetail(log) {
  detail.log = log
  detail.isOpen = true
}

function clearFilters() {
  filters.documentType = ''
  filters.actionType = ''
  filters.performedById = ''
  filters.fromDate = ''
  filters.toDate = ''
  filters.keyword = ''
}

function buildParams() {
  const params = {}
  if (filters.documentType) params.documentType = filters.documentType
  if (filters.actionType) params.actionType = filters.actionType
  if (filters.performedById) params.performedById = filters.performedById
  if (filters.fromDate) params.fromDate = filters.fromDate
  if (filters.toDate) params.toDate = filters.toDate
  if (filters.keyword.trim()) params.keyword = filters.keyword.trim()
  return params
}

async function fetchLogs() {
  loading.value = true
  try {
    logs.value = await documentChangeLogService.getChangeLogs(buildParams())
    typeOptions.value = [...new Set([...typeOptions.value, ...logs.value.map(log => log.documentType).filter(Boolean)])]
      .sort((a, b) => a.localeCompare(b))
    actionOptions.value = [...new Set([...actionOptions.value, ...logs.value.map(log => log.actionType).filter(Boolean)])]
      .sort((a, b) => a.localeCompare(b))
  } catch (err) {
    showToast(err.message || 'Không tải được nhật ký thay đổi', 'error')
  } finally {
    loading.value = false
  }
}

async function fetchUsers() {
  try {
    const result = await userService.getUsers()
    users.value = Array.isArray(result?.data) ? result.data : []
  } catch (err) {
    users.value = []
    console.warn('Không tải được danh sách nhân viên:', err?.message || err)
  }
}

// Đổi bộ lọc (trừ từ khoá) → gọi lại API ngay
watch(
  () => [filters.documentType, filters.actionType, filters.performedById, filters.fromDate, filters.toDate],
  () => fetchLogs()
)

// Từ khoá: debounce 350ms để không bắn request mỗi ký tự
watch(
  () => filters.keyword,
  () => {
    clearTimeout(keywordTimer)
    keywordTimer = setTimeout(fetchLogs, 350)
  }
)

onMounted(() => {
  fetchLogs()
  fetchUsers()
})

onBeforeUnmount(() => {
  clearTimeout(toastTimer)
  clearTimeout(keywordTimer)
})
</script>
