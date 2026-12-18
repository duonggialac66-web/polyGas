<template>
  <EmployeeLayout :wide="true" @refresh="fetchApprovals">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-violet-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Yêu Cầu Phê Duyệt Vượt Ngưỡng</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-violet-100 text-violet-700 border border-violet-200">Phê duyệt</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Tra cứu và xử lý các yêu cầu phê duyệt theo hạn mức: đơn đặt hàng NCC, điều chỉnh kho, báo giá ngoại lệ, chênh lệch COD, thanh toán NCC.</p>
      </div>
      <button @click="fetchApprovals" class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg self-start sm:self-auto">Làm mới</button>
    </div>

    <!-- Toast -->
    <div v-if="toast.message" class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-3.5 py-2 text-xs" :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'">
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Yêu Cầu</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ approvals.length }}</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Chờ Duyệt</div>
        <div class="text-2xl font-bold font-mono text-amber-700">{{ countStatus('PENDING') }}</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Đã Duyệt</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">{{ countStatus('APPROVED') }}</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-rose-700 uppercase mb-1">Đã Từ Chối</div>
        <div class="text-2xl font-bold font-mono text-rose-700">{{ countStatus('REJECTED') }}</div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col sm:flex-row gap-2">
      <select v-model="filters.status" @change="fetchApprovals" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg">
        <option value="">Tất cả trạng thái</option>
        <option v-for="(meta, key) in APPROVAL_STATUS_META" :key="key" :value="key">{{ meta.label }}</option>
      </select>
      <select v-model="filters.type" @change="fetchApprovals" class="flex-1 px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg">
        <option value="">Tất cả loại yêu cầu</option>
        <option v-for="(label, key) in APPROVAL_TYPE_LABELS" :key="key" :value="key">{{ label }}</option>
      </select>
      <button @click="resetFilters" class="px-3 py-1.5 text-[11px] font-semibold text-slate-600 border border-slate-200 rounded-lg hover:bg-slate-50">Xoá lọc</button>
    </div>

    <div v-if="loading" class="text-center py-14 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải yêu cầu phê duyệt...</p>
    </div>
    <div v-else-if="approvals.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Không có yêu cầu phê duyệt nào</p>
      <p class="text-xs text-slate-500 mt-1">Yêu cầu vượt ngưỡng sẽ hiển thị tại đây để quản lý duyệt hoặc từ chối.</p>
    </div>
    <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Loại Yêu Cầu</th>
              <th class="py-2.5 px-4">Chứng Từ</th>
              <th class="py-2.5 px-4 text-right">Giá Trị</th>
              <th class="py-2.5 px-4">Người Yêu Cầu</th>
              <th class="py-2.5 px-4">Thời Gian</th>
              <th class="py-2.5 px-4 text-center">Trạng Thái</th>
              <th class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="a in approvals" :key="a.id" class="hover:bg-slate-50/70 align-top">
              <td class="py-3 px-4">
                <div class="font-semibold text-slate-800">{{ a.approvalTypeLabel || APPROVAL_TYPE_LABELS[a.approvalType] || a.approvalType }}</div>
                <div class="text-[10px] text-slate-400 font-mono">{{ a.approvalType }}</div>
              </td>
              <td class="py-3 px-4">
                <div class="font-semibold text-slate-700">{{ a.entityType || '—' }}</div>
                <div class="text-[10px] text-slate-400 font-mono break-all">{{ a.entityId || '—' }}</div>
                <div v-if="a.requestReason" class="mt-1 text-[11px] text-slate-500 italic">"{{ a.requestReason }}"</div>
              </td>
              <td class="py-3 px-4 text-right font-mono font-bold text-slate-900">{{ formatCurrency(a.amount) }}</td>
              <td class="py-3 px-4 text-slate-700">
                <div>{{ a.requesterName || '—' }}</div>
                <div class="text-[10px] text-slate-400 font-mono">{{ formatDateTime(a.requestedAt) }}</div>
              </td>
              <td class="py-3 px-4 text-slate-600">
                <template v-if="a.resolvedAt">
                  <div class="text-[11px]">{{ a.approverName || '—' }}</div>
                  <div class="text-[10px] text-slate-400 font-mono">{{ formatDateTime(a.resolvedAt) }}</div>
                  <div v-if="a.approvalComment" class="mt-1 text-[11px] italic">"{{ a.approvalComment }}"</div>
                </template>
                <span v-else class="text-slate-400">—</span>
              </td>
              <td class="py-3 px-4 text-center">
                <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="approvalStatusMeta(a.status).classes">{{ a.statusLabel || approvalStatusMeta(a.status).label }}</span>
              </td>
              <td class="py-3 px-4 text-right">
                <div v-if="a.status === 'PENDING' && canDecide" class="flex flex-col items-end gap-1">
                  <button @click="openDecision(a, 'approve')" class="w-24 px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded">Phê duyệt</button>
                  <button @click="openDecision(a, 'reject')" class="w-24 px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded">Từ chối</button>
                </div>
                <span v-else-if="a.status === 'PENDING'" class="text-[11px] text-slate-400">Chờ xử lý</span>
                <span v-else class="text-[11px] text-slate-400">Đã xử lý</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Decision Modal -->
    <div v-if="decisionModal.isOpen && decisionModal.request && canDecide" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="decisionModal.isOpen = false">
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">{{ decisionModal.mode === 'approve' ? 'Phê Duyệt Yêu Cầu' : 'Từ Chối Yêu Cầu' }}</h3>
          <button @click="decisionModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitDecision" class="p-5 space-y-3.5 text-xs">
          <div class="rounded-lg border border-slate-200 bg-slate-50 p-3 space-y-1">
            <div class="font-semibold text-slate-800">{{ decisionModal.request.approvalTypeLabel || APPROVAL_TYPE_LABELS[decisionModal.request.approvalType] }}</div>
            <div class="text-slate-600">Giá trị: <strong class="font-mono">{{ formatCurrency(decisionModal.request.amount) }}</strong></div>
            <div class="text-slate-600">Người yêu cầu: {{ decisionModal.request.requesterName || '—' }}</div>
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ý kiến / Phản hồi <span class="text-rose-500">*</span></label>
            <textarea v-model="decisionModal.comment" rows="3" required placeholder="Nhập ý kiến phê duyệt hoặc lý do từ chối..." class="w-full px-3 py-2 border border-slate-300 rounded-lg"></textarea>
          </div>
          <div v-if="decisionModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ decisionModal.error }}</div>
          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="decisionModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Hủy</button>
            <button type="submit" :disabled="decisionModal.submitting" class="px-4 py-1.5 disabled:opacity-50 text-white rounded-lg font-semibold" :class="decisionModal.mode === 'approve' ? 'bg-emerald-600 hover:bg-emerald-700' : 'bg-rose-600 hover:bg-rose-700'">
              {{ decisionModal.submitting ? 'Đang xử lý...' : (decisionModal.mode === 'approve' ? 'Phê Duyệt' : 'Từ Chối') }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import approvalService, {
  APPROVAL_STATUS_META,
  APPROVAL_TYPE_LABELS,
  approvalStatusMeta
} from '../services/approvalService.js'
import { usePermissions } from '../composables/usePermissions.js'
import { formatCurrency, formatDateTime } from '../utils/shop.js'

const { hasPermission } = usePermissions()
const canDecide = computed(() => hasPermission('APPROVAL_DECISION_SUBMIT'))

const loading = ref(false)
const approvals = ref([])
const toast = reactive({ message: '', type: 'success' })
const filters = reactive({ status: '', type: '' })
const decisionModal = reactive({ isOpen: false, mode: 'approve', request: null, comment: '', submitting: false, error: '' })

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
}

function countStatus(status) {
  return approvals.value.filter(a => a.status === status).length
}

async function fetchApprovals() {
  loading.value = true
  try {
    approvals.value = await approvalService.search({ status: filters.status, type: filters.type })
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách yêu cầu phê duyệt', 'error')
    approvals.value = []
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.status = ''
  filters.type = ''
  fetchApprovals()
}

function openDecision(request, mode) {
  if (!canDecide.value) return
  decisionModal.mode = mode
  decisionModal.request = request
  decisionModal.comment = ''
  decisionModal.error = ''
  decisionModal.isOpen = true
}

async function submitDecision() {
  if (!canDecide.value) return
  if (!decisionModal.request) return
  const comment = decisionModal.comment.trim()
  if (!comment) {
    decisionModal.error = 'Vui lòng nhập ý kiến/phản hồi khi duyệt hoặc từ chối'
    return
  }
  decisionModal.error = ''
  decisionModal.submitting = true
  try {
    if (decisionModal.mode === 'approve') {
      await approvalService.approve(decisionModal.request.id, comment)
      showToast('Đã phê duyệt yêu cầu')
    } else {
      await approvalService.reject(decisionModal.request.id, comment)
      showToast('Đã từ chối yêu cầu')
    }
    decisionModal.isOpen = false
    await fetchApprovals()
  } catch (err) {
    decisionModal.error = err.message || 'Xử lý yêu cầu thất bại'
  } finally {
    decisionModal.submitting = false
  }
}

onMounted(fetchApprovals)
</script>
