<template>
  <div class="fixed bottom-5 right-5 z-40 font-sans">
    <!-- Cửa sổ chat mở -->
    <div
      v-if="isOpen"
      class="mb-3 w-[340px] sm:w-[380px] h-[520px] max-h-[80vh] bg-white border-2 border-[#0b0f17] rounded-xl shadow-[6px_6px_0_#f37021] flex flex-col overflow-hidden"
    >
      <!-- Header -->
      <div class="px-4 py-3 bg-[#0b0f17] text-white flex items-center justify-between gap-2 shrink-0">
        <div class="min-w-0">
          <div class="flex items-center gap-2">
            <span class="w-2 h-2 rounded-full bg-emerald-400 shrink-0"></span>
            <h3 class="text-xs font-bold uppercase tracking-wider truncate">Hỗ Trợ Trực Tuyến PolyGas</h3>
          </div>
          <p class="text-[11px] text-slate-300 mt-0.5 truncate">
            {{ statusSubtitle }}
          </p>
        </div>
        <button
          type="button"
          @click="isOpen = false"
          class="p-1 rounded text-slate-300 hover:text-white hover:bg-white/10 transition-colors"
          aria-label="Thu gọn hộp chat"
        >
          ✕
        </button>
      </div>

      <!-- Chưa đăng nhập -->
      <div v-if="!loggedIn" class="flex-1 p-5 flex flex-col items-center justify-center text-center bg-slate-50">
        <div class="w-12 h-12 rounded-full bg-[#f37021]/15 text-[#f37021] grid place-items-center mb-3">
          <svg class="w-6 h-6" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
            <path stroke-linecap="round" stroke-linejoin="round" d="M8 10h.01M12 10h.01M16 10h.01M9 16H5a2 2 0 01-2-2V6a2 2 0 012-2h14a2 2 0 012 2v8a2 2 0 01-2 2h-5l-5 5v-5z" />
          </svg>
        </div>
        <h4 class="text-sm font-bold text-slate-900">Đăng nhập để chat với PolyGas</h4>
        <p class="text-xs text-slate-600 mt-1.5 leading-relaxed">
          Tra cứu bảng giá gas, đổi vỏ bình hoặc trò chuyện trực tiếp cùng nhân viên CSKH.
        </p>
        <div class="mt-4 flex items-center gap-2">
          <router-link
            to="/login"
            class="px-4 py-2 rounded-lg bg-[#0b0f17] text-white text-xs font-bold hover:bg-slate-800 transition-colors"
          >
            Đăng nhập
          </router-link>
          <router-link
            to="/shop/register"
            class="px-4 py-2 rounded-lg border border-slate-300 bg-white text-slate-800 text-xs font-bold hover:bg-slate-100 transition-colors"
          >
            Đăng ký
          </router-link>
        </div>
      </div>

      <!-- Tài khoản nhân sự nội bộ xem /shop -->
      <div v-else-if="!isCustomer" class="flex-1 p-5 flex flex-col items-center justify-center text-center bg-slate-50">
        <p class="text-xs font-semibold text-slate-700">
          Bạn đang đăng nhập bằng tài khoản nội bộ ({{ roleLabel }}).
        </p>
        <p class="text-[11px] text-slate-500 mt-1">
          Vui lòng vào khu quản trị để xử lý hộp thư CSKH.
        </p>
        <router-link
          to="/cskh-chat"
          class="mt-3 px-4 py-2 rounded-lg bg-[#0b0f17] text-white text-xs font-bold hover:bg-slate-800"
        >
          Mở Hộp Thư CSKH →
        </router-link>
      </div>

      <!-- Giao diện chat của Khách hàng -->
      <template v-else>
        <!-- Thanh trạng thái chế độ -->
        <div class="px-3.5 py-2 bg-slate-100 border-b border-slate-200 flex items-center justify-between gap-2 text-[11px] shrink-0">
          <span
            class="inline-flex items-center gap-1.5 font-semibold px-2 py-0.5 rounded-full border"
            :class="modeBadge.classes"
          >
            <span class="w-1.5 h-1.5 rounded-full" :class="modeBadge.dot"></span>
            {{ modeBadge.label }}
          </span>
          <button
            v-if="conversation?.mode === 'BOT'"
            type="button"
            @click="requestStaff"
            :disabled="sending"
            class="text-[11px] font-bold text-[#c2410c] hover:underline disabled:opacity-50"
          >
            Gặp nhân viên CSKH →
          </button>
        </div>

        <!-- Danh sách tin nhắn -->
        <div ref="messagesContainer" class="flex-1 overflow-y-auto p-3.5 space-y-3 bg-slate-50">
          <div v-if="loading" class="text-center py-8 text-xs text-slate-500">
            Đang tải hội thoại...
          </div>

          <div
            v-for="msg in messages"
            :key="msg.id"
            class="flex flex-col"
            :class="msg.senderType === 'CUSTOMER' ? 'items-end' : 'items-start'"
          >
            <div class="flex items-center gap-1.5 mb-0.5 px-1 text-[10px]">
              <span
                v-if="msg.senderType === 'BOT'"
                class="px-1.5 py-0.2 rounded bg-slate-200 text-slate-700 font-bold"
              >
                Tự động
              </span>
              <span
                v-else-if="msg.senderType === 'STAFF'"
                class="px-1.5 py-0.2 rounded bg-emerald-100 text-emerald-800 font-bold"
              >
                CSKH · {{ msg.senderName || 'Nhân viên' }}
              </span>
              <span class="text-slate-400 font-mono">{{ formatTime(msg.sentAt) }}</span>
            </div>

            <div
              class="max-w-[85%] rounded-2xl px-3.5 py-2 text-xs leading-relaxed whitespace-pre-wrap break-words shadow-2xs"
              :class="msg.senderType === 'CUSTOMER'
                ? 'bg-[#0b0f17] text-white rounded-br-xs'
                : (msg.senderType === 'STAFF'
                  ? 'bg-emerald-50 border border-emerald-200 text-slate-900 rounded-bl-xs'
                  : 'bg-white border border-slate-200 text-slate-800 rounded-bl-xs')"
            >
              {{ msg.content }}
            </div>
          </div>

          <!-- Bong bóng đang nhập tin từ CSKH -->
          <div v-if="remoteTyping" class="flex flex-col items-start">
            <div class="text-[10px] text-slate-500 mb-0.5 px-1 font-medium">
              {{ remoteTypingLabel }}
            </div>
            <div class="inline-flex items-center gap-1 rounded-2xl rounded-bl-xs bg-white border border-slate-200 px-3.5 py-2.5 shadow-2xs">
              <span class="typing-dot w-1.5 h-1.5 rounded-full bg-slate-500"></span>
              <span class="typing-dot typing-dot-2 w-1.5 h-1.5 rounded-full bg-slate-500"></span>
              <span class="typing-dot typing-dot-3 w-1.5 h-1.5 rounded-full bg-slate-500"></span>
            </div>
          </div>
        </div>

        <!-- Quick Replies -->
        <div
          v-if="quickReplies.length > 0 && conversation?.mode !== 'HUMAN'"
          class="px-3 py-2 border-t border-slate-200 bg-white flex flex-wrap gap-1.5 shrink-0"
        >
          <button
            v-for="tpl in quickReplies"
            :key="tpl.id"
            type="button"
            :disabled="sending"
            @click="sendQuickReply(tpl)"
            class="px-2.5 py-1 rounded-full text-[11px] font-semibold border transition-colors disabled:opacity-50"
            :class="isStaffHandoverTemplate(tpl)
              ? 'border-[#f37021] bg-orange-50 text-[#c2410c] hover:bg-orange-100'
              : 'border-slate-300 bg-slate-50 text-slate-700 hover:bg-slate-100'"
          >
            {{ tpl.title }}
          </button>
        </div>

        <!-- Lỗi gửi tin -->
        <div v-if="errorMsg" class="px-3 py-1.5 bg-rose-50 text-rose-700 text-[11px] border-t border-rose-200 shrink-0">
          {{ errorMsg }}
        </div>

        <!-- Ô nhập tin nhắn -->
        <form @submit.prevent="sendTextMessage" class="p-2.5 border-t border-slate-200 bg-white flex items-center gap-2 shrink-0">
          <input
            v-model="draft"
            @input="handleTypingInput"
            type="text"
            maxlength="2000"
            placeholder="Nhập câu hỏi về giá gas, giao hàng..."
            class="flex-1 px-3 py-2 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:outline-none focus:border-[#0b0f17] focus:bg-white"
          />
          <button
            type="submit"
            :disabled="sending || !draft.trim()"
            class="px-3.5 py-2 rounded-lg bg-[#f37021] hover:bg-[#ff8538] disabled:opacity-50 text-[#0b0f17] text-xs font-bold transition-colors shrink-0"
          >
            {{ sending ? '...' : 'Gửi' }}
          </button>
        </form>
      </template>
    </div>

    <!-- Nút bong bóng mở chat -->
    <button
      type="button"
      @click="toggleWidget"
      class="ml-auto flex items-center gap-2 px-4 py-3 rounded-full bg-[#0b0f17] text-white border-2 border-[#f37021] shadow-[4px_4px_0_#f37021] hover:-translate-y-0.5 transition-transform"
    >
      <svg class="w-5 h-5 text-[#f37021]" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
        <path stroke-linecap="round" stroke-linejoin="round" d="M8 10h.01M12 10h.01M16 10h.01M9 16H5a2 2 0 01-2-2V6a2 2 0 012-2h14a2 2 0 012 2v8a2 2 0 01-2 2h-5l-5 5v-5z" />
      </svg>
      <span class="text-xs font-bold tracking-wide">Chat hỗ trợ</span>
    </button>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, ref, watch } from 'vue'
import chatService from '../../services/chatService.js'
import { subscribeTopic, isWebSocketConnected } from '../../services/websocketService.js'
import { getRole, getUserId, isLoggedIn } from '../../stores/auth.js'

const isOpen = ref(false)
const loading = ref(false)
const sending = ref(false)
const errorMsg = ref('')
const draft = ref('')
const conversation = ref(null)
const messagesContainer = ref(null)
const remoteTyping = ref(false)
const remoteTypingLabel = ref('Nhân viên CSKH đang nhập...')

let unsubscribeWs = null
let unsubscribeTypingWs = null
let pollTimer = null
let remoteTypingHideTimer = null
let idleTypingTimer = null
let lastTypingSentAt = 0
let typingActive = false

const loggedIn = computed(() => isLoggedIn())
const roleLabel = computed(() => getRole() || '')
const isCustomer = computed(() => {
  const r = String(getRole() || '').toUpperCase().replace(/^ROLE_/, '')
  return r === 'CUSTOMER'
})

const messages = computed(() => conversation.value?.messages || [])
const quickReplies = computed(() => conversation.value?.quickReplies || [])

const statusSubtitle = computed(() => {
  if (!loggedIn.value) return 'Giải đáp nhanh & kết nối CSKH'
  if (!isCustomer.value) return 'Kênh dành cho khách hàng'
  const m = conversation.value?.mode
  if (m === 'HUMAN') {
    return conversation.value?.staffName
      ? `Đang chat với ${conversation.value.staffName}`
      : 'Chuyên viên CSKH đang hỗ trợ'
  }
  if (m === 'WAITING_STAFF') return 'Đang kết nối chuyên viên CSKH...'
  return 'Trả lời tự động 24/7'
})

const modeBadge = computed(() => {
  const m = conversation.value?.mode || 'BOT'
  if (m === 'HUMAN') {
    return {
      label: conversation.value?.staffName ? `CSKH: ${conversation.value.staffName}` : 'CSKH đang hỗ trợ',
      classes: 'bg-emerald-50 text-emerald-700 border-emerald-200',
      dot: 'bg-emerald-500'
    }
  }
  if (m === 'WAITING_STAFF') {
    return {
      label: 'Đang chờ nhân viên CSKH',
      classes: 'bg-amber-50 text-amber-800 border-amber-200',
      dot: 'bg-amber-500'
    }
  }
  return {
    label: 'Bot tự động PolyGas',
    classes: 'bg-slate-200/70 text-slate-700 border-slate-300',
    dot: 'bg-slate-500'
  }
})

function formatTime(val) {
  if (!val) return ''
  try {
    const dt = Array.isArray(val)
      ? new Date(val[0], (val[1] || 1) - 1, val[2] || 1, val[3] || 0, val[4] || 0)
      : new Date(val)
    return dt.toLocaleTimeString('vi-VN', { hour: '2-digit', minute: '2-digit' })
  } catch {
    return ''
  }
}

function isStaffHandoverTemplate(tpl) {
  const t = String(tpl?.title || '').toLowerCase()
  return t.includes('nhân viên') || t.includes('cskh')
}

async function scrollToBottom() {
  await nextTick()
  if (messagesContainer.value) {
    messagesContainer.value.scrollTop = messagesContainer.value.scrollHeight
  }
}

function clearRemoteTyping() {
  remoteTyping.value = false
  if (remoteTypingHideTimer) {
    clearTimeout(remoteTypingHideTimer)
    remoteTypingHideTimer = null
  }
}

function sendTypingSignal(isTyping) {
  const convId = conversation.value?.id
  if (!convId) return
  typingActive = isTyping
  if (isTyping) {
    lastTypingSentAt = Date.now()
  } else {
    lastTypingSentAt = 0
  }
  chatService.sendTypingStatus(convId, isTyping).catch(() => {})
}

function stopLocalTypingSignal(notifyFalse = true) {
  if (idleTypingTimer) {
    clearTimeout(idleTypingTimer)
    idleTypingTimer = null
  }
  if (notifyFalse && typingActive) {
    sendTypingSignal(false)
  } else {
    typingActive = false
    lastTypingSentAt = 0
  }
}

function handleTypingInput() {
  if (!conversation.value?.id) return
  if (!draft.value.trim()) {
    stopLocalTypingSignal(true)
    return
  }

  const now = Date.now()
  if (!typingActive || now - lastTypingSentAt >= 1800) {
    sendTypingSignal(true)
  }

  if (idleTypingTimer) {
    clearTimeout(idleTypingTimer)
  }
  idleTypingTimer = setTimeout(() => {
    stopLocalTypingSignal(true)
  }, 3000)
}

function stopRealtime() {
  if (unsubscribeWs) {
    unsubscribeWs()
    unsubscribeWs = null
  }
  if (unsubscribeTypingWs) {
    unsubscribeTypingWs()
    unsubscribeTypingWs = null
  }
  if (pollTimer) {
    clearInterval(pollTimer)
    pollTimer = null
  }
  clearRemoteTyping()
  stopLocalTypingSignal(true)
}

function startRealtime(conversationId) {
  stopRealtime()
  if (!conversationId) return

  unsubscribeWs = subscribeTopic(
    `/topic/chat/conversation/${conversationId}`,
    (payload) => {
      if (!payload || !conversation.value) return
      if (payload.mode) conversation.value.mode = payload.mode
      if (payload.status) conversation.value.status = payload.status
      if (payload.staffName !== undefined) conversation.value.staffName = payload.staffName
      if (payload.message && payload.message.id) {
        if (payload.message.senderType !== 'CUSTOMER') {
          clearRemoteTyping()
        }
        const exists = (conversation.value.messages || []).some((m) => m.id === payload.message.id)
        if (!exists) {
          conversation.value.messages = [...(conversation.value.messages || []), payload.message]
          scrollToBottom()
        }
      }
    },
    getUserId()
  )

  unsubscribeTypingWs = subscribeTopic(
    `/topic/chat/conversation/${conversationId}/typing`,
    (payload) => {
      if (!payload || payload.conversationId !== conversationId) return
      // Không hiển thị typing của chính mình
      if (payload.senderType === 'CUSTOMER') return
      if (payload.typing) {
        remoteTypingLabel.value = payload.senderName
          ? `Nhân viên CSKH (${payload.senderName}) đang nhập...`
          : 'Nhân viên CSKH đang nhập...'
        remoteTyping.value = true
        scrollToBottom()
        if (remoteTypingHideTimer) clearTimeout(remoteTypingHideTimer)
        remoteTypingHideTimer = setTimeout(() => {
          remoteTyping.value = false
        }, 4000)
      } else {
        clearRemoteTyping()
      }
    },
    getUserId()
  )

  // Fallback polling an toàn khi WebSocket chưa sẵn sàng
  pollTimer = setInterval(async () => {
    if (!isOpen.value || !isCustomer.value) return
    if (isWebSocketConnected()) return
    try {
      const fresh = await chatService.getMyConversation()
      conversation.value = fresh
      scrollToBottom()
    } catch {
      // bỏ qua lỗi polling ngầm
    }
  }, 5000)
}

async function loadConversation() {
  if (!loggedIn.value || !isCustomer.value) return
  loading.value = true
  errorMsg.value = ''
  try {
    const data = await chatService.getMyConversation()
    conversation.value = data
    startRealtime(data?.id)
    await scrollToBottom()
  } catch (err) {
    errorMsg.value = err?.message || 'Không tải được hội thoại hỗ trợ.'
  } finally {
    loading.value = false
  }
}

async function toggleWidget() {
  isOpen.value = !isOpen.value
  if (isOpen.value && loggedIn.value && isCustomer.value) {
    await loadConversation()
  } else if (!isOpen.value) {
    stopRealtime()
  }
}

async function sendTextMessage() {
  const text = draft.value.trim()
  if (!text || sending.value) return
  stopLocalTypingSignal(true)
  sending.value = true
  errorMsg.value = ''
  try {
    const updated = await chatService.sendCustomerMessage({ content: text, requestHuman: false })
    conversation.value = updated
    draft.value = ''
    await scrollToBottom()
  } catch (err) {
    errorMsg.value = err?.message || 'Gửi tin nhắn thất bại.'
  } finally {
    sending.value = false
  }
}

async function sendQuickReply(tpl) {
  if (sending.value) return
  sending.value = true
  errorMsg.value = ''
  try {
    const handover = isStaffHandoverTemplate(tpl)
    const updated = await chatService.sendCustomerMessage({
      content: tpl.title,
      requestHuman: handover
    })
    conversation.value = updated
    await scrollToBottom()
  } catch (err) {
    errorMsg.value = err?.message || 'Không gửi được yêu cầu.'
  } finally {
    sending.value = false
  }
}

async function requestStaff() {
  if (sending.value) return
  sending.value = true
  errorMsg.value = ''
  try {
    const updated = await chatService.sendCustomerMessage({
      content: 'Tôi muốn gặp nhân viên CSKH',
      requestHuman: true
    })
    conversation.value = updated
    await scrollToBottom()
  } catch (err) {
    errorMsg.value = err?.message || 'Không kết nối được CSKH.'
  } finally {
    sending.value = false
  }
}

watch(isCustomer, (val) => {
  if (!val) {
    conversation.value = null
    stopRealtime()
  }
})

onBeforeUnmount(() => {
  stopRealtime()
})
</script>

<style scoped>
@keyframes polygasTypingBounce {
  0%, 60%, 100% {
    transform: translateY(0);
    opacity: 0.45;
  }
  30% {
    transform: translateY(-4px);
    opacity: 1;
  }
}

.typing-dot {
  animation: polygasTypingBounce 1.1s infinite ease-in-out;
}
.typing-dot-2 {
  animation-delay: 150ms;
}
.typing-dot-3 {
  animation-delay: 300ms;
}
</style>
