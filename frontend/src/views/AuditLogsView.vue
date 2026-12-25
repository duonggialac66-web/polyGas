<template>
  <EmployeeLayout :wide="true" @refresh="fetchLogs">
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Nhật Ký Kiểm Toán</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">
            Chỉ đọc · Bất biến
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          Ghi nhận minh bạch toàn bộ thao tác nhạy cảm về đơn hàng, giá, giao nhận, vỏ bình, kho, nhà cung cấp, tiền bạc & phân quyền.
        </p>
      </div>
      <div class="text-[11px] font-medium text-slate-500 bg-white border border-slate-200 rounded-lg px-3 py-1.5 self-start sm:self-auto">
        Tổng: <strong class="text-slate-900 font-mono">{{ page.totalElements }}</strong> bản ghi
      </div>
    </div>

    <div v-if="errorMsg" class="mb-4 flex items-start justify-between gap-3 rounded-lg border border-rose-200 bg-rose-50 px-4 py-2.5 text-xs text-rose-700">
      <span>{{ errorMsg }}</span>
      <button class="font-bold" @click="errorMsg = ''">Đóng</button>
    </div>

    <!-- Bộ lọc -->
    <div class="w-full bg-white p-3 rounded-xl border border-slate-200 mb-4 shadow-2xs grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-6 gap-2.5 items-end">
      <label class="flex flex-col gap-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Người thực hiện</span>
        <input
          v-model="filters.actor"
          @keyup.enter="applyFilter"
          type="text"
          placeholder="Tên hoặc username..."
          class="px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white"
        />
      </label>

      <label class="flex flex-col gap-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Nhóm đối tượng</span>
        <select
          v-model="filters.entityType"
          @change="applyFilter"
          class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 text-slate-700"
        >
          <option value="">Tất cả đối tượng</option>
          <option v-for="(label, key) in AUDIT_ENTITY_LABELS" :key="key" :value="key">{{ label }}</option>
        </select>
      </label>

      <label class="flex flex-col gap-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Mã hành động</span>
        <input
          v-model="filters.actionCode"
          @keyup.enter="applyFilter"
          type="text"
          placeholder="VD: ORDER_, SALARY_, PO_"
          class="px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white"
        />
      </label>

      <label class="flex flex-col gap-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Từ ngày</span>
        <input
          v-model="filters.from"
          @change="applyFilter"
          type="date"
          class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800"
        />
      </label>

      <label class="flex flex-col gap-1">
        <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Đến ngày</span>
        <input
          v-model="filters.to"
          @change="applyFilter"
          type="date"
          class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800"
        />
      </label>

      <div class="flex items-center gap-2">
        <button
          @click="applyFilter"
          class="flex-1 px-3 py-1.5 text-xs font-semibold bg-slate-900 text-white hover:bg-slate-800 rounded-lg transition-colors"
        >
          Lọc
        </button>
        <button
          @click="resetFilters"
          class="px-3 py-1.5 text-xs font-semibold text-slate-600 hover:text-slate-900 border border-slate-200 hover:bg-slate-50 rounded-lg transition-colors"
        >
          Xóa
        </button>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải nhật ký kiểm toán...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="logs.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa có bản ghi kiểm toán nào khớp bộ lọc</p>
      <p class="text-xs text-slate-500 mt-1">Hệ thống tự động ghi nhận khi phát sinh thao tác trên đơn hàng, kho, vỏ bình, thanh toán và phân quyền.</p>
    </div>

    <!-- Bảng dữ liệu chỉ đọc -->
    <div v-else class="w-full bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="w-full overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-3 whitespace-nowrap">Thời gian</th>
              <th class="py-2.5 px-3 whitespace-nowrap">Ai thực hiện</th>
              <th class="py-2.5 px-3 whitespace-nowrap">Hành động</th>
              <th class="py-2.5 px-3 whitespace-nowrap">Đối tượng</th>
              <th class="py-2.5 px-3 whitespace-nowrap">Nội dung tóm tắt</th>
              <th class="py-2.5 px-3 text-right whitespace-nowrap w-[1%]">Chi tiết</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="item in logs" :key="item.id" class="hover:bg-slate-50/70 transition-colors align-top">
              <td class="py-2.5 px-3 font-mono text-[11px] text-slate-600 whitespace-nowrap">
                {{ formatDateTime(item.occurredAt) }}
              </td>
              <td class="py-2.5 px-3 whitespace-nowrap">
                <div class="font-semibold text-slate-800 max-w-[130px] truncate" :title="item.actorName || item.actorUsername || 'Hệ thống'">
                  {{ item.actorName || item.actorUsername || 'Hệ thống' }}
                </div>
                <div v-if="item.actorUsername" class="text-[10px] font-mono text-slate-400">@{{ item.actorUsername }}</div>
              </td>
              <td class="py-2.5 px-3">
                <div class="font-semibold text-slate-800">{{ auditActionLabel(item.actionCode) }}</div>
                <div class="mt-1 flex flex-wrap items-center gap-1">
                  <span class="inline-flex items-center rounded border px-1.5 py-0.5 text-[10px] font-bold font-mono" :class="auditActionBadge(item.actionCode)">
                    {{ item.actionCode }}
                  </span>
                  <span
                    v-if="isAccessDeniedReason(item.reason)"
                    class="inline-flex items-center rounded border border-rose-300 bg-rose-50 px-1.5 py-0.5 text-[10px] font-bold text-rose-700"
                  >
                    Bị từ chối (không đủ quyền)
                  </span>
                </div>
                <div v-if="item.reason" class="text-[10px] text-rose-600 mt-1 max-w-[190px] truncate" :title="decodeMojibake(item.reason)">
                  {{ isAccessDeniedReason(item.reason) ? 'Chi tiết: ' + decodeMojibake(item.reason) : 'Lỗi/Lý do: ' + decodeMojibake(item.reason) }}
                </div>
              </td>
              <td class="py-2.5 px-3 whitespace-nowrap">
                <div class="font-semibold text-slate-700">{{ auditEntityLabel(item.entityType) }}</div>
                <div class="text-[10px] font-mono text-slate-400" :title="item.entityId || ''">
                  {{ shortEntityId(item.entityId) }}
                </div>
              </td>
              <td class="py-2.5 px-3 min-w-0">
                <div class="w-full max-w-[200px] lg:max-w-[240px] xl:max-w-[340px] 2xl:max-w-[440px] space-y-1 text-[11px]">
                  <div v-if="item.beforeJson" class="truncate text-slate-600" :title="summarizeFriendlyAudit(item.beforeJson, 6)">
                    <span class="font-semibold text-slate-700">Đầu vào:</span> {{ summarizeFriendlyAudit(item.beforeJson, 3) }}
                  </div>
                  <div v-if="item.afterJson" class="truncate text-emerald-700" :title="summarizeFriendlyAudit(item.afterJson, 6)">
                    <span class="font-semibold">Kết quả:</span> {{ summarizeFriendlyAudit(item.afterJson, 3) }}
                  </div>
                  <div v-if="!item.beforeJson && !item.afterJson" class="text-slate-400">—</div>
                </div>
              </td>
              <td class="py-2.5 px-3 text-right whitespace-nowrap">
                <button
                  @click="selectedLog = item"
                  class="px-2.5 py-1 text-[11px] font-semibold text-slate-700 bg-slate-100 hover:bg-slate-200 rounded-md transition-colors"
                >
                  Xem chi tiết
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- Phân trang -->
      <div class="flex flex-col sm:flex-row items-center justify-between gap-2 px-4 py-3 border-t border-slate-100 bg-slate-50 text-[11px] text-slate-600">
        <div>
          Trang <strong class="text-slate-900">{{ (page.page ?? 0) + 1 }}</strong> / {{ Math.max(page.totalPages || 1, 1) }}
          · Tổng <strong>{{ page.totalElements || 0 }}</strong> bản ghi
        </div>
        <div class="flex items-center gap-2">
          <select v-model.number="filters.size" @change="applyFilter" class="px-2 py-1 text-[11px] bg-white border border-slate-200 rounded-md">
            <option :value="20">20 / trang</option>
            <option :value="50">50 / trang</option>
            <option :value="100">100 / trang</option>
          </select>
          <button
            @click="goPage((page.page ?? 0) - 1)"
            :disabled="!page.hasPrevious"
            class="px-2.5 py-1 rounded-md border border-slate-200 bg-white disabled:opacity-40 hover:bg-slate-100 font-semibold"
          >
            Trước
          </button>
          <button
            @click="goPage((page.page ?? 0) + 1)"
            :disabled="!page.hasNext"
            class="px-2.5 py-1 rounded-md border border-slate-200 bg-white disabled:opacity-40 hover:bg-slate-100 font-semibold"
          >
            Sau
          </button>
        </div>
      </div>
    </div>

    <!-- Modal xem chi tiết JSON (chỉ đọc) -->
    <div v-if="selectedLog" class="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4" @click.self="selectedLog = null">
      <div class="bg-white rounded-xl border border-slate-200 shadow-xl w-full max-w-3xl max-h-[85vh] flex flex-col overflow-hidden">
        <div class="flex items-center justify-between px-5 py-3.5 border-b border-slate-200 bg-slate-50">
          <div>
            <div class="flex flex-wrap items-center gap-2">
              <h3 class="text-sm font-bold text-slate-900">{{ auditActionLabel(selectedLog.actionCode) }}</h3>
              <span
                v-if="isAccessDeniedReason(selectedLog.reason)"
                class="inline-flex items-center rounded border border-rose-300 bg-rose-50 px-2 py-0.5 text-[10px] font-bold text-rose-700"
              >
                Bị từ chối (không đủ quyền)
              </span>
            </div>
            <p class="text-[11px] text-slate-500 font-mono mt-0.5">
              {{ selectedLog.actionCode }} · {{ auditEntityLabel(selectedLog.entityType) }} · {{ formatDateTime(selectedLog.occurredAt) }}
            </p>
          </div>
          <button @click="selectedLog = null" class="px-2.5 py-1 text-xs font-semibold text-slate-600 hover:bg-slate-200 rounded-md">Đóng</button>
        </div>

        <div class="p-5 overflow-y-auto space-y-4 text-xs">
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 bg-slate-50 p-3 rounded-lg border border-slate-200">
            <div><span class="text-slate-500">Người thực hiện:</span> <strong>{{ selectedLog.actorName || selectedLog.actorUsername || 'Hệ thống' }}</strong></div>
            <div><span class="text-slate-500">Mã đối tượng:</span> <span class="font-mono">{{ selectedLog.entityId || '—' }}</span></div>
            <div><span class="text-slate-500">Nguồn thao tác:</span> <span class="font-mono">{{ selectedLog.source || 'API' }}</span></div>
            <div><span class="text-slate-500">Lý do / Ghi chú:</span> <span>{{ selectedLog.reason ? decodeMojibake(selectedLog.reason) : 'Không có' }}</span></div>
          </div>

          <!-- Bảng thông tin tiếng Việt dễ hiểu (mặc định) -->
          <div class="grid grid-cols-1 md:grid-cols-2 gap-4">
            <div class="border border-slate-200 rounded-xl overflow-hidden bg-white">
              <div class="px-3.5 py-2 bg-slate-50 border-b border-slate-200 text-[11px] font-bold uppercase tracking-wider text-slate-700">
                Thông tin đầu vào / Trước
              </div>
              <div v-if="beforeEntries.length === 0" class="p-4 text-slate-400 italic">Không có dữ liệu đầu vào</div>
              <dl v-else class="divide-y divide-slate-100">
                <div v-for="row in beforeEntries" :key="row.key" class="px-3.5 py-2 flex items-start justify-between gap-3">
                  <dt class="text-slate-500 shrink-0">{{ row.label }}</dt>
                  <dd class="font-semibold text-slate-900 text-right break-words">{{ row.value }}</dd>
                </div>
              </dl>
            </div>

            <div class="border border-emerald-200 rounded-xl overflow-hidden bg-white">
              <div class="px-3.5 py-2 bg-emerald-50/70 border-b border-emerald-200 text-[11px] font-bold uppercase tracking-wider text-emerald-800">
                Kết quả thực hiện / Sau
              </div>
              <div v-if="afterEntries.length === 0" class="p-4 text-slate-400 italic">Không có dữ liệu kết quả</div>
              <dl v-else class="divide-y divide-slate-100">
                <div v-for="row in afterEntries" :key="row.key" class="px-3.5 py-2 flex items-start justify-between gap-3">
                  <dt class="text-slate-500 shrink-0">{{ row.label }}</dt>
                  <dd class="font-semibold text-slate-900 text-right break-words">{{ row.value }}</dd>
                </div>
              </dl>
            </div>
          </div>

          <!-- Dữ liệu kỹ thuật JSON thu gọn mặc định đóng -->
          <details class="rounded-xl border border-slate-200 bg-slate-50">
            <summary class="cursor-pointer select-none px-4 py-2.5 text-[11px] font-semibold text-slate-600 hover:text-slate-900">
              Xem dữ liệu kỹ thuật (JSON)
            </summary>
            <div class="p-3.5 pt-1 grid grid-cols-1 md:grid-cols-2 gap-3">
              <div>
                <div class="text-[10px] font-bold uppercase tracking-wider text-slate-500 mb-1">JSON Đầu vào / Trước</div>
                <pre class="bg-slate-900 text-slate-100 p-3 rounded-lg text-[11px] font-mono overflow-x-auto max-h-60 whitespace-pre-wrap">{{ prettyJson(selectedLog.beforeJson) }}</pre>
              </div>
              <div>
                <div class="text-[10px] font-bold uppercase tracking-wider text-emerald-700 mb-1">JSON Kết quả / Sau</div>
                <pre class="bg-slate-900 text-emerald-200 p-3 rounded-lg text-[11px] font-mono overflow-x-auto max-h-60 whitespace-pre-wrap">{{ prettyJson(selectedLog.afterJson) }}</pre>
              </div>
            </div>
          </details>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import auditLogService, {
  AUDIT_ENTITY_LABELS,
  auditActionBadge,
  auditActionLabel,
  auditEntityLabel,
  buildFriendlyAuditEntries,
  decodeMojibake,
  isAccessDeniedReason,
  parseJsonSafely,
  summarizeFriendlyAudit
} from '../services/auditLogService.js'
import { formatDateTime } from '../utils/shop.js'

const loading = ref(false)
const errorMsg = ref('')
const logs = ref([])
const selectedLog = ref(null)
const beforeEntries = computed(() => (selectedLog.value ? buildFriendlyAuditEntries(selectedLog.value.beforeJson) : []))
const afterEntries = computed(() => (selectedLog.value ? buildFriendlyAuditEntries(selectedLog.value.afterJson) : []))
const page = ref({ content: [], page: 0, size: 20, totalElements: 0, totalPages: 0, hasNext: false, hasPrevious: false })
const filters = reactive({
  actor: '',
  entityType: '',
  actionCode: '',
  from: '',
  to: '',
  page: 0,
  size: 20
})

async function fetchLogs() {
  loading.value = true
  errorMsg.value = ''
  try {
    const result = await auditLogService.search(filters)
    page.value = result
    logs.value = result.content || []
  } catch (err) {
    errorMsg.value = err?.message || 'Không thể tải nhật ký kiểm toán'
  } finally {
    loading.value = false
  }
}

function applyFilter() {
  filters.page = 0
  fetchLogs()
}

function resetFilters() {
  filters.actor = ''
  filters.entityType = ''
  filters.actionCode = ''
  filters.from = ''
  filters.to = ''
  filters.page = 0
  fetchLogs()
}

function goPage(nextPage) {
  if (nextPage < 0) return
  filters.page = nextPage
  fetchLogs()
}

function shortEntityId(id) {
  if (!id) return '—'
  const str = String(id)
  return str.length > 13 ? `${str.slice(0, 8)}...` : str
}

function prettyJson(raw) {
  if (!raw) return 'Không có dữ liệu'
  const parsed = parseJsonSafely(raw)
  if (parsed === null || parsed === undefined) return 'Không có dữ liệu'
  if (typeof parsed === 'string') return decodeMojibake(parsed)
  return decodeMojibake(JSON.stringify(parsed, null, 2))
}

onMounted(fetchLogs)
</script>
