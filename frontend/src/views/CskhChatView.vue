<template>
  <EmployeeLayout :wide="true" @refresh="refreshAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-5 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-orange-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Hộp Thư CSKH &amp; Hỗ Trợ Khách Hàng</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-orange-100 text-orange-800 border border-orange-200">
            Hybrid Bot + Real-time
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          Ưu tiên hội thoại đang chờ chuyên viên. Khi CSKH trả lời, Bot tự động im lặng cho đến khi bạn trả về Bot hoặc đóng hội thoại.
        </p>
      </div>
      <div class="flex flex-wrap items-center gap-2 self-start sm:self-auto">
        <button
          type="button"
          @click="openTemplatesModal"
          class="px-3 py-1.5 rounded-lg border border-slate-300 bg-white hover:bg-slate-50 text-slate-800 text-xs font-semibold transition-colors shadow-2xs"
        >
          Mẫu trả lời Bot
        </button>
        <span class="px-3 py-1.5 rounded-lg border border-amber-200 bg-amber-50 text-amber-800 text-[11px] font-semibold">
          Đang chờ CSKH: <strong class="font-mono">{{ waitingCount }}</strong>
        </span>
        <span class="px-3 py-1.5 rounded-lg border border-rose-200 bg-rose-50 text-rose-700 text-[11px] font-semibold">
          Chưa đọc: <strong class="font-mono">{{ totalUnreadCount }}</strong>
        </span>
      </div>
    </div>

    <div v-if="errorMsg" class="mb-4 flex items-center justify-between rounded-lg border border-rose-200 bg-rose-50 px-4 py-2.5 text-xs text-rose-700">
      <span>{{ errorMsg }}</span>
      <button type="button" class="font-bold" @click="errorMsg = ''">Đóng</button>
    </div>

    <!-- Messenger / Zalo OA 2-column workspace -->
    <div class="w-full bg-white border border-slate-200 rounded-xl shadow-2xs overflow-hidden grid grid-cols-1 lg:grid-cols-12 min-h-[580px] lg:h-[calc(100vh-210px)]">
      <!-- Cột trái: Danh sách hội thoại -->
      <aside class="lg:col-span-4 border-b lg:border-b-0 lg:border-r border-slate-200 flex flex-col min-h-[260px] lg:min-h-0 bg-slate-50/40">
        <!-- Bộ lọc + Tìm kiếm -->
        <div class="p-3 border-b border-slate-200 bg-white space-y-2.5 shrink-0">
          <input
            v-model="searchKeyword"
            type="text"
            placeholder="Tìm tên khách, SĐT hoặc username..."
            class="w-full px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white"
          />
          <div class="flex flex-wrap gap-1.5">
            <button
              v-for="tab in filterTabs"
              :key="tab.value"
              type="button"
              @click="modeFilter = tab.value"
              class="px-2.5 py-1 rounded-md text-[11px] font-semibold border transition-colors"
              :class="modeFilter === tab.value
                ? 'bg-slate-900 text-white border-slate-900'
                : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
            >
              {{ tab.label }}
            </button>
          </div>
        </div>

        <!-- Danh sách -->
        <div class="flex-1 overflow-y-auto divide-y divide-slate-100">
          <div v-if="loadingList && conversations.length === 0" class="p-6 text-center text-xs text-slate-500">
            Đang tải hộp thư...
          </div>
          <div v-else-if="filteredConversations.length === 0" class="p-8 text-center text-xs text-slate-400">
            Chưa có cuộc trò chuyện nào khớp bộ lọc.
          </div>

          <button
            v-for="conv in filteredConversations"
            :key="conv.id"
            type="button"
            @click="selectConversation(conv.id)"
            class="w-full text-left p-3.5 transition-colors hover:bg-white flex items-start justify-between gap-2"
            :class="selectedId === conv.id ? 'bg-white border-l-4 border-l-orange-600' : ''"
          >
            <div class="min-w-0 flex-1">
              <div class="flex items-center gap-1.5 flex-wrap">
                <span class="font-bold text-xs text-slate-900 truncate">{{ conv.customerName || 'Khách hàng' }}</span>
                <span
                  class="inline-flex items-center px-1.5 py-0.5 rounded text-[10px] font-bold border"
                  :class="convBadge(conv).classes"
                >
                  {{ convBadge(conv).label }}
                </span>
              </div>
              <div class="text-[10px] text-slate-500 font-mono mt-0.5 truncate">
                {{ conv.customerPhone || ('@' + (conv.customerUsername || 'customer')) }}
              </div>
              <p class="text-[11px] text-slate-600 mt-1 truncate">
                {{ conv.lastMessagePreview || 'Chưa có tin nhắn' }}
              </p>
            </div>

            <div class="flex flex-col items-end gap-1.5 shrink-0">
              <span class="text-[10px] text-slate-400 font-mono">{{ formatShortTime(conv.updatedAt) }}</span>
              <span
                v-if="conv.unreadCount > 0"
                class="min-w-[20px] h-5 px-1.5 grid place-items-center rounded-full bg-rose-600 text-white text-[10px] font-bold"
              >
                {{ conv.unreadCount > 99 ? '99+' : conv.unreadCount }}
              </span>
            </div>
          </button>
        </div>
      </aside>

      <!-- Cột phải: Khung hội thoại chi tiết -->
      <section class="lg:col-span-8 flex flex-col min-h-[420px] lg:min-h-0 bg-white">
        <div v-if="!selectedConversation" class="flex-1 flex flex-col items-center justify-center p-8 text-center text-slate-400">
          <div class="w-12 h-12 rounded-full bg-slate-100 grid place-items-center mb-3 text-slate-500">
            <svg class="w-6 h-6" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="1.8">
              <path stroke-linecap="round" stroke-linejoin="round" d="M8 10h.01M12 10h.01M16 10h.01M9 16H5a2 2 0 01-2-2V6a2 2 0 012-2h14a2 2 0 012 2v8a2 2 0 01-2 2h-5l-5 5v-5z" />
            </svg>
          </div>
          <p class="text-sm font-semibold text-slate-700">Chọn một cuộc trò chuyện ở cột bên trái</p>
          <p class="text-xs text-slate-500 mt-1">Tin nhắn mới từ khách hàng sẽ tự động cập nhật real-time.</p>
        </div>

        <template v-else>
          <!-- Header cuộc trò chuyện -->
          <div class="px-4 py-3 border-b border-slate-200 bg-white flex flex-wrap items-center justify-between gap-3 shrink-0">
            <div class="min-w-0">
              <div class="flex items-center gap-2 flex-wrap">
                <h3 class="text-sm font-bold text-slate-900 truncate">{{ selectedConversation.customerName }}</h3>
                <span
                  class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-bold border"
                  :class="convBadge(selectedConversation).classes"
                >
                  {{ convBadge(selectedConversation).label }}
                </span>
                <span v-if="selectedConversation.staffName" class="text-[11px] text-slate-500">
                  · Phụ trách: <strong class="text-slate-700">{{ selectedConversation.staffName }}</strong>
                </span>
              </div>
              <p class="text-[11px] text-slate-500 font-mono mt-0.5">
                {{ selectedConversation.customerPhone || 'Chưa có SĐT' }}
                <span v-if="selectedConversation.customerUsername"> · @{{ selectedConversation.customerUsername }}</span>
              </p>
            </div>

            <div class="flex items-center gap-2 shrink-0">
              <button
                v-if="selectedConversation.mode !== 'BOT' || selectedConversation.status === 'CLOSED'"
                type="button"
                @click="returnToBot"
                :disabled="updatingMode"
                class="px-3 py-1.5 rounded-lg border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-xs font-semibold transition-colors disabled:opacity-50"
              >
                Trả về Bot
              </button>
              <button
                v-if="selectedConversation.status !== 'CLOSED'"
                type="button"
                @click="closeConversation"
                :disabled="updatingMode"
                class="px-3 py-1.5 rounded-lg border border-rose-200 bg-rose-50 hover:bg-rose-100 text-rose-700 text-xs font-semibold transition-colors disabled:opacity-50"
              >
                Đóng hội thoại
              </button>
            </div>
          </div>

          <!-- Luồng tin nhắn -->
          <div ref="threadContainer" class="flex-1 overflow-y-auto p-4 space-y-3 bg-slate-50">
            <div v-if="loadingThread" class="text-center py-8 text-xs text-slate-500">
              Đang tải lịch sử tin nhắn...
            </div>

            <div
              v-for="msg in selectedMessages"
              :key="msg.id"
              class="flex flex-col"
              :class="msg.senderType === 'CUSTOMER' ? 'items-start' : 'items-end'"
            >
              <div class="flex items-center gap-1.5 mb-0.5 px-1 text-[10px]">
                <span
                  v-if="msg.senderType === 'CUSTOMER'"
                  class="px-1.5 py-0.2 rounded bg-orange-100 text-orange-800 font-bold"
                >
                  {{ msg.senderName || selectedConversation.customerName }}
                </span>
                <span
                  v-else-if="msg.senderType === 'BOT'"
                  class="px-1.5 py-0.2 rounded bg-slate-200 text-slate-700 font-bold"
                >
                  Bot tự động
                </span>
                <span
                  v-else
                  class="px-1.5 py-0.2 rounded bg-emerald-100 text-emerald-800 font-bold"
                >
                  CSKH · {{ msg.senderName || 'Nhân viên' }}
                </span>
                <span class="text-slate-400 font-mono">{{ formatTime(msg.sentAt) }}</span>
              </div>

              <div
                class="max-w-[78%] rounded-2xl px-3.5 py-2 text-xs leading-relaxed whitespace-pre-wrap break-words shadow-2xs"
                :class="msg.senderType === 'CUSTOMER'
                  ? 'bg-white border border-slate-200 text-slate-900 rounded-bl-xs'
                  : (msg.senderType === 'BOT'
                    ? 'bg-slate-200/80 text-slate-800 rounded-br-xs'
                    : 'bg-slate-900 text-white rounded-br-xs')"
              >
                {{ msg.content }}
              </div>
            </div>

            <!-- Bong bóng khách đang nhập tin -->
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

          <!-- Thanh chip câu trả lời mẫu để chèn nhanh -->
          <div v-if="insertTemplates.length > 0" class="px-3.5 py-2 border-t border-slate-200 bg-slate-50/70 shrink-0">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">
              Chèn nhanh câu trả lời mẫu
            </div>
            <div class="flex flex-wrap gap-1.5">
              <button
                v-for="tpl in insertTemplates"
                :key="tpl.id"
                type="button"
                @click="insertTemplate(tpl)"
                class="px-2.5 py-1 rounded-full text-[11px] font-medium bg-white border border-slate-300 text-slate-700 hover:border-slate-900 hover:text-slate-900 transition-colors"
                :title="tpl.content"
              >
                + {{ tpl.title }}
              </button>
            </div>
          </div>

          <!-- Ô nhập trả lời CSKH -->
          <form @submit.prevent="sendReply" class="p-3 border-t border-slate-200 bg-white flex items-end gap-2.5 shrink-0">
            <textarea
              v-model="replyDraft"
              @input="handleTypingInput"
              @keydown.enter.exact.prevent="sendReply"
              rows="2"
              maxlength="2000"
              placeholder="Nhập phản hồi cho khách hàng (Enter để gửi, Shift+Enter xuống dòng)..."
              class="flex-1 px-3 py-2 text-xs bg-slate-50 border border-slate-300 rounded-lg focus:outline-none focus:border-slate-900 focus:bg-white resize-none"
            ></textarea>
            <button
              type="submit"
              :disabled="sendingReply || !replyDraft.trim()"
              class="px-4 py-2.5 rounded-lg bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white text-xs font-bold transition-colors shrink-0"
            >
              {{ sendingReply ? 'Đang gửi...' : 'Gửi phản hồi' }}
            </button>
          </form>
        </template>
      </section>
    </div>

    <!-- Modal Quản Lý Mẫu Trả Lời Bot & Báo Giá -->
    <div
      v-if="tplModal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/45 backdrop-blur-xs"
      @click.self="closeTemplatesModal"
    >
      <div class="bg-white rounded-xl border border-slate-200 shadow-2xl w-full max-w-5xl max-h-[90vh] flex flex-col overflow-hidden">
        <div class="px-5 py-3.5 border-b border-slate-200 bg-slate-50 flex items-center justify-between gap-2 shrink-0">
          <div>
            <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
              Mẫu Trả Lời Bot &amp; Báo Giá Gas
            </h3>
            <p class="text-[11px] text-slate-500 mt-0.5">
              Chỉnh sửa giá gas, giờ giao hoặc thêm câu trả lời tự động. Các mẫu chứa từ khóa báo giá sẽ tự gắn giờ cập nhật khi Bot trả lời khách.
            </p>
          </div>
          <button type="button" @click="closeTemplatesModal" class="px-2.5 py-1 rounded text-xs font-semibold text-slate-600 hover:bg-slate-200">
            Đóng
          </button>
        </div>

        <div class="flex-1 overflow-y-auto grid grid-cols-1 lg:grid-cols-12 divide-y lg:divide-y-0 lg:divide-x divide-slate-200">
          <!-- Danh sách mẫu -->
          <div class="lg:col-span-7 p-4 space-y-2.5 bg-slate-50/40">
            <div class="flex items-center justify-between mb-1">
              <span class="text-xs font-bold text-slate-700 uppercase tracking-wider">
                Danh sách mẫu ({{ allTemplates.length }})
              </span>
              <button
                type="button"
                @click="startCreateTemplate"
                class="px-3 py-1 rounded-lg bg-slate-900 hover:bg-slate-800 text-white text-[11px] font-semibold"
              >
                + Thêm mẫu mới
              </button>
            </div>

            <div v-if="tplModal.loading" class="py-10 text-center text-xs text-slate-500">
              Đang tải mẫu trả lời...
            </div>
            <div v-else-if="allTemplates.length === 0" class="py-10 text-center text-xs text-slate-400">
              Chưa có mẫu trả lời nào.
            </div>

            <div
              v-for="tpl in allTemplates"
              :key="tpl.id"
              class="p-3 rounded-xl border bg-white transition-colors"
              :class="tplModal.editingId === tpl.id ? 'border-orange-500 ring-1 ring-orange-200' : 'border-slate-200'"
            >
              <div class="flex items-start justify-between gap-2">
                <div class="min-w-0">
                  <div class="flex flex-wrap items-center gap-1.5">
                    <span class="font-bold text-xs text-slate-900">{{ tpl.title }}</span>
                    <span
                      class="px-1.5 py-0.5 rounded text-[10px] font-bold border"
                      :class="tpl.active !== false
                        ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                        : 'bg-slate-100 text-slate-500 border-slate-200'"
                    >
                      {{ tpl.active !== false ? 'Hoạt động' : 'Đang tắt' }}
                    </span>
                    <span
                      v-if="tpl.quickReply"
                      class="px-1.5 py-0.5 rounded text-[10px] font-semibold bg-sky-50 text-sky-700 border border-sky-200"
                    >
                      Nút nhanh
                    </span>
                  </div>
                  <div v-if="tpl.updatedAt" class="text-[10px] text-slate-400 font-mono mt-0.5">
                    Cập nhật lúc {{ formatDateTimeFull(tpl.updatedAt) }}
                  </div>
                </div>

                <div class="flex items-center gap-1 shrink-0">
                  <button
                    type="button"
                    @click="startEditTemplate(tpl)"
                    class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded"
                  >
                    Sửa
                  </button>
                  <button
                    type="button"
                    @click="toggleTemplateActive(tpl)"
                    class="px-2 py-1 text-[11px] font-semibold border rounded"
                    :class="tpl.active !== false
                      ? 'text-amber-700 border-amber-200 hover:bg-amber-50'
                      : 'text-emerald-700 border-emerald-200 hover:bg-emerald-50'"
                  >
                    {{ tpl.active !== false ? 'Tắt' : 'Bật' }}
                  </button>
                  <button
                    type="button"
                    @click="removeTemplate(tpl)"
                    class="px-2 py-1 text-[11px] font-semibold text-rose-700 border border-rose-200 hover:bg-rose-50 rounded"
                  >
                    Xóa
                  </button>
                </div>
              </div>

              <div v-if="tpl.keywords" class="mt-1.5 text-[11px] text-slate-500">
                <span class="font-semibold text-slate-600">Từ khóa:</span> {{ tpl.keywords }}
              </div>
              <p class="mt-1 text-xs text-slate-700 whitespace-pre-wrap leading-relaxed">{{ tpl.content }}</p>
            </div>
          </div>

          <!-- Form Thêm / Sửa mẫu -->
          <div class="lg:col-span-5 p-4 bg-white">
            <h4 class="text-xs font-bold text-slate-900 uppercase tracking-wider mb-3">
              {{ tplModal.editingId ? 'Cập Nhật Mẫu Trả Lời' : 'Thêm Mẫu Trả Lời Mới' }}
            </h4>

            <div v-if="tplModal.error" class="mb-3 rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-xs text-rose-700">
              {{ tplModal.error }}
            </div>

            <form @submit.prevent="submitTemplateForm" class="space-y-3 text-xs">
              <div>
                <label class="block font-semibold text-slate-700 mb-1">Tiêu đề nút <span class="text-rose-500">*</span></label>
                <input
                  v-model="tplForm.title"
                  type="text"
                  required
                  maxlength="150"
                  placeholder="VD: Xem giá gas"
                  class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white"
                />
              </div>

              <div>
                <label class="block font-semibold text-slate-700 mb-1">Từ khóa Bot nhận diện (ngăn cách dấu phẩy)</label>
                <input
                  v-model="tplForm.keywords"
                  type="text"
                  maxlength="500"
                  placeholder="VD: giá gas, báo giá, bình 12kg, bảng giá"
                  class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white"
                />
              </div>

              <div>
                <label class="block font-semibold text-slate-700 mb-1">Nội dung Bot trả lời / Báo giá <span class="text-rose-500">*</span></label>
                <textarea
                  v-model="tplForm.content"
                  rows="5"
                  required
                  placeholder="Nhập nội dung báo giá hoặc hướng dẫn cho khách hàng..."
                  class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white resize-y"
                ></textarea>
              </div>

              <div class="grid grid-cols-2 gap-3 items-center">
                <div>
                  <label class="block font-semibold text-slate-700 mb-1">Thứ tự</label>
                  <input
                    v-model.number="tplForm.displayOrder"
                    type="number"
                    min="0"
                    class="w-full px-3 py-1.5 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white"
                  />
                </div>
                <div class="space-y-1.5 pt-4">
                  <label class="flex items-center gap-2 cursor-pointer">
                    <input type="checkbox" v-model="tplForm.quickReply" class="accent-slate-900" />
                    <span class="text-xs text-slate-700">Hiện nút chọn nhanh</span>
                  </label>
                  <label class="flex items-center gap-2 cursor-pointer">
                    <input type="checkbox" v-model="tplForm.active" class="accent-slate-900" />
                    <span class="text-xs text-slate-700">Đang hoạt động</span>
                  </label>
                </div>
              </div>

              <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
                <button
                  v-if="tplModal.editingId"
                  type="button"
                  @click="startCreateTemplate"
                  class="px-3 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold"
                >
                  Hủy sửa
                </button>
                <button
                  type="submit"
                  :disabled="tplModal.saving"
                  class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold"
                >
                  {{ tplModal.saving ? 'Đang lưu...' : (tplModal.editingId ? 'Lưu Cập Nhật' : 'Thêm Mẫu') }}
                </button>
              </div>
            </form>
          </div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import chatService from '../services/chatService.js'
import { isWebSocketConnected, subscribeTopic } from '../services/websocketService.js'
import { getUserId } from '../stores/auth.js'

const conversations = ref([])
const templates = ref([])
const allTemplates = ref([])
const selectedId = ref(null)
const selectedConversation = ref(null)
const searchKeyword = ref('')
const modeFilter = ref('ALL')
const replyDraft = ref('')
const loadingList = ref(false)
const loadingThread = ref(false)
const sendingReply = ref(false)
const updatingMode = ref(false)
const errorMsg = ref('')
const threadContainer = ref(null)
const remoteTyping = ref(false)
const remoteTypingLabel = ref('Khách đang nhập...')

const tplModal = reactive({
  isOpen: false,
  loading: false,
  saving: false,
  editingId: null,
  error: ''
})

const tplForm = reactive({
  title: '',
  keywords: '',
  content: '',
  quickReply: true,
  displayOrder: 0,
  active: true
})

let unsubStaff = null
let unsubConversation = null
let unsubTyping = null
let pollTimer = null
let remoteTypingHideTimer = null
let idleTypingTimer = null
let lastTypingSentAt = 0
let typingActive = false

const filterTabs = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'WAITING_STAFF', label: 'Chờ nhân viên' },
  { value: 'HUMAN', label: 'Đang chat' },
  { value: 'BOT', label: 'Bot' },
  { value: 'CLOSED', label: 'Đã đóng' }
]

const waitingCount = computed(() =>
  conversations.value.filter((c) => c.status === 'OPEN' && c.mode === 'WAITING_STAFF').length
)

const totalUnreadCount = computed(() =>
  conversations.value.reduce((sum, c) => sum + (Number(c.unreadCount) || 0), 0)
)

const filteredConversations = computed(() => {
  const kw = searchKeyword.value.trim().toLowerCase()
  return conversations.value.filter((c) => {
    if (modeFilter.value === 'CLOSED') {
      if (c.status !== 'CLOSED') return false
    } else if (modeFilter.value !== 'ALL') {
      if (c.status !== 'OPEN' || c.mode !== modeFilter.value) return false
    }

    if (!kw) return true
    return (
      String(c.customerName || '').toLowerCase().includes(kw) ||
      String(c.customerPhone || '').toLowerCase().includes(kw) ||
      String(c.customerUsername || '').toLowerCase().includes(kw)
    )
  })
})

const selectedMessages = computed(() => selectedConversation.value?.messages || [])

const insertTemplates = computed(() =>
  templates.value.filter((t) => {
    const title = String(t.title || '').toLowerCase()
    return t.active !== false && !title.includes('gặp nhân viên')
  })
)

function convBadge(conv) {
  if (conv?.status === 'CLOSED') {
    return { label: 'Đã đóng', classes: 'bg-slate-100 text-slate-600 border-slate-200' }
  }
  if (conv?.mode === 'WAITING_STAFF') {
    return { label: 'Chờ nhân viên', classes: 'bg-orange-100 text-orange-800 border-orange-300' }
  }
  if (conv?.mode === 'HUMAN') {
    return { label: 'Đang chat', classes: 'bg-emerald-50 text-emerald-700 border-emerald-200' }
  }
  return { label: 'Bot', classes: 'bg-slate-100 text-slate-700 border-slate-200' }
}

function formatTime(val) {
  if (!val) return ''
  try {
    const dt = Array.isArray(val)
      ? new Date(val[0], (val[1] || 1) - 1, val[2] || 1, val[3] || 0, val[4] || 0)
      : new Date(val)
    return dt.toLocaleString('vi-VN', { hour: '2-digit', minute: '2-digit', day: '2-digit', month: '2-digit' })
  } catch {
    return ''
  }
}

function formatShortTime(val) {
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

function formatDateTimeFull(val) {
  if (!val) return ''
  try {
    const dt = Array.isArray(val)
      ? new Date(val[0], (val[1] || 1) - 1, val[2] || 1, val[3] || 0, val[4] || 0)
      : new Date(val)
    const hh = String(dt.getHours()).padStart(2, '0')
    const mm = String(dt.getMinutes()).padStart(2, '0')
    const dd = String(dt.getDate()).padStart(2, '0')
    const mo = String(dt.getMonth() + 1).padStart(2, '0')
    const yyyy = dt.getFullYear()
    return `${hh}:${mm} ${dd}/${mo}/${yyyy}`
  } catch {
    return ''
  }
}

async function fetchAllTemplates() {
  tplModal.loading = true
  try {
    allTemplates.value = await chatService.getTemplates(false)
  } catch (err) {
    tplModal.error = err?.message || 'Không tải được danh sách mẫu trả lời.'
  } finally {
    tplModal.loading = false
  }
}

function startCreateTemplate() {
  tplModal.editingId = null
  tplModal.error = ''
  tplForm.title = ''
  tplForm.keywords = ''
  tplForm.content = ''
  tplForm.quickReply = true
  tplForm.displayOrder = allTemplates.value.length + 1
  tplForm.active = true
}

function startEditTemplate(tpl) {
  tplModal.editingId = tpl.id
  tplModal.error = ''
  tplForm.title = tpl.title || ''
  tplForm.keywords = tpl.keywords || ''
  tplForm.content = tpl.content || ''
  tplForm.quickReply = tpl.quickReply !== false
  tplForm.displayOrder = Number.isFinite(Number(tpl.displayOrder)) ? Number(tpl.displayOrder) : 0
  tplForm.active = tpl.active !== false
}

async function openTemplatesModal() {
  tplModal.isOpen = true
  tplModal.error = ''
  await fetchAllTemplates()
  if (!tplModal.editingId && allTemplates.value.length > 0) {
    startCreateTemplate()
  }
}

function closeTemplatesModal() {
  tplModal.isOpen = false
  tplModal.error = ''
}

async function submitTemplateForm() {
  tplModal.error = ''
  if (!tplForm.title.trim() || !tplForm.content.trim()) {
    tplModal.error = 'Vui lòng nhập đầy đủ tiêu đề nút và nội dung trả lời.'
    return
  }
  tplModal.saving = true
  try {
    const payload = {
      title: tplForm.title.trim(),
      keywords: tplForm.keywords.trim(),
      content: tplForm.content.trim(),
      quickReply: Boolean(tplForm.quickReply),
      displayOrder: Number(tplForm.displayOrder) || 0,
      active: Boolean(tplForm.active)
    }
    if (tplModal.editingId) {
      await chatService.updateTemplate(tplModal.editingId, payload)
    } else {
      await chatService.createTemplate(payload)
    }
    await Promise.all([fetchAllTemplates(), fetchTemplates()])
    startCreateTemplate()
  } catch (err) {
    tplModal.error = err?.message || 'Không lưu được mẫu trả lời.'
  } finally {
    tplModal.saving = false
  }
}

async function toggleTemplateActive(tpl) {
  tplModal.error = ''
  try {
    await chatService.updateTemplate(tpl.id, {
      title: tpl.title,
      keywords: tpl.keywords || '',
      content: tpl.content,
      quickReply: tpl.quickReply !== false,
      displayOrder: tpl.displayOrder || 0,
      active: !(tpl.active !== false)
    })
    await Promise.all([fetchAllTemplates(), fetchTemplates()])
  } catch (err) {
    tplModal.error = err?.message || 'Không đổi được trạng thái mẫu.'
  }
}

async function removeTemplate(tpl) {
  if (!confirm(`Bạn có chắc chắn muốn xóa mẫu "${tpl.title}"?`)) return
  tplModal.error = ''
  try {
    await chatService.deleteTemplate(tpl.id)
    if (tplModal.editingId === tpl.id) {
      startCreateTemplate()
    }
    await Promise.all([fetchAllTemplates(), fetchTemplates()])
  } catch (err) {
    tplModal.error = err?.message || 'Không xóa được mẫu trả lời.'
  }
}

async function scrollToBottom() {
  await nextTick()
  if (threadContainer.value) {
    threadContainer.value.scrollTop = threadContainer.value.scrollHeight
  }
}

async function fetchConversations(silent = false) {
  if (!silent) loadingList.value = true
  try {
    conversations.value = await chatService.getStaffConversations()
  } catch (err) {
    if (!silent) errorMsg.value = err?.message || 'Không tải được hộp thư CSKH.'
  } finally {
    if (!silent) loadingList.value = false
  }
}

async function fetchTemplates() {
  try {
    templates.value = await chatService.getTemplates(true)
  } catch {
    templates.value = []
  }
}

function clearRemoteTyping() {
  remoteTyping.value = false
  if (remoteTypingHideTimer) {
    clearTimeout(remoteTypingHideTimer)
    remoteTypingHideTimer = null
  }
}

function sendTypingSignal(isTyping, targetConvId = selectedId.value) {
  if (!targetConvId) return
  typingActive = isTyping
  lastTypingSentAt = isTyping ? Date.now() : 0
  chatService.sendTypingStatus(targetConvId, isTyping).catch(() => {})
}

function stopLocalTypingSignal(notifyFalse = true, targetConvId = selectedId.value) {
  if (idleTypingTimer) {
    clearTimeout(idleTypingTimer)
    idleTypingTimer = null
  }
  if (notifyFalse && typingActive && targetConvId) {
    sendTypingSignal(false, targetConvId)
  } else {
    typingActive = false
    lastTypingSentAt = 0
  }
}

function handleTypingInput() {
  if (!selectedId.value) return
  if (!replyDraft.value.trim()) {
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

function subscribeSelectedConversation(convId) {
  if (unsubConversation) {
    unsubConversation()
    unsubConversation = null
  }
  if (unsubTyping) {
    unsubTyping()
    unsubTyping = null
  }
  clearRemoteTyping()
  if (!convId) return

  unsubConversation = subscribeTopic(
    `/topic/chat/conversation/${convId}`,
    async (payload) => {
      if (!payload || !selectedConversation.value || selectedConversation.value.id !== convId) return
      if (payload.mode) selectedConversation.value.mode = payload.mode
      if (payload.status) selectedConversation.value.status = payload.status
      if (payload.staffName !== undefined) selectedConversation.value.staffName = payload.staffName
      if (payload.message && payload.message.id) {
        if (payload.message.senderType === 'CUSTOMER') {
          clearRemoteTyping()
        }
        const exists = (selectedConversation.value.messages || []).some((m) => m.id === payload.message.id)
        if (!exists) {
          selectedConversation.value.messages = [...(selectedConversation.value.messages || []), payload.message]
          await scrollToBottom()
          if (payload.message.senderType === 'CUSTOMER') {
            // Đánh dấu đã đọc khi CSKH đang mở đúng hội thoại này
            await chatService.getConversationMessages(convId).then((fresh) => {
              selectedConversation.value = fresh
            }).catch(() => {})
          }
        }
      }
      fetchConversations(true)
    },
    getUserId()
  )

  unsubTyping = subscribeTopic(
    `/topic/chat/conversation/${convId}/typing`,
    (payload) => {
      if (!payload || payload.conversationId !== convId) return
      // Không hiển thị typing của chính mình
      if (payload.senderType === 'STAFF') return
      if (payload.typing) {
        remoteTypingLabel.value = 'Khách đang nhập...'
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
}

async function selectConversation(convId, silent = false) {
  if (!convId) return
  if (selectedId.value && selectedId.value !== convId) {
    stopLocalTypingSignal(true, selectedId.value)
  }
  selectedId.value = convId
  if (!silent) loadingThread.value = true
  errorMsg.value = ''
  try {
    selectedConversation.value = await chatService.getConversationMessages(convId)
    if (!silent || !unsubConversation) {
      subscribeSelectedConversation(convId)
    }
    await fetchConversations(true)
    await scrollToBottom()
  } catch (err) {
    errorMsg.value = err?.message || 'Không tải được lịch sử hội thoại.'
  } finally {
    if (!silent) loadingThread.value = false
  }
}

function insertTemplate(tpl) {
  const snippet = tpl?.content || ''
  if (!snippet) return
  replyDraft.value = replyDraft.value.trim()
    ? `${replyDraft.value.trim()}\n${snippet}`
    : snippet
}

async function sendReply() {
  const text = replyDraft.value.trim()
  if (!text || !selectedId.value || sendingReply.value) return
  stopLocalTypingSignal(true)
  sendingReply.value = true
  errorMsg.value = ''
  try {
    selectedConversation.value = await chatService.replyAsStaff(selectedId.value, text)
    replyDraft.value = ''
    await fetchConversations(true)
    await scrollToBottom()
  } catch (err) {
    errorMsg.value = err?.message || 'Không gửi được phản hồi.'
  } finally {
    sendingReply.value = false
  }
}

async function returnToBot() {
  if (!selectedId.value || updatingMode.value) return
  updatingMode.value = true
  errorMsg.value = ''
  try {
    selectedConversation.value = await chatService.updateConversationMode(selectedId.value, {
      mode: 'BOT',
      status: 'OPEN'
    })
    await fetchConversations(true)
    await scrollToBottom()
  } catch (err) {
    errorMsg.value = err?.message || 'Không chuyển được về Bot.'
  } finally {
    updatingMode.value = false
  }
}

async function closeConversation() {
  if (!selectedId.value || updatingMode.value) return
  updatingMode.value = true
  errorMsg.value = ''
  try {
    selectedConversation.value = await chatService.updateConversationMode(selectedId.value, {
      status: 'CLOSED'
    })
    await fetchConversations(true)
    await scrollToBottom()
  } catch (err) {
    errorMsg.value = err?.message || 'Không đóng được hội thoại.'
  } finally {
    updatingMode.value = false
  }
}

async function refreshAll() {
  await Promise.all([fetchConversations(), fetchTemplates()])
  if (selectedId.value) {
    await selectConversation(selectedId.value, true)
  }
}

onMounted(async () => {
  await Promise.all([fetchConversations(), fetchTemplates()])
  if (conversations.value.length > 0 && !selectedId.value) {
    await selectConversation(conversations.value[0].id)
  }

  unsubStaff = subscribeTopic(
    '/topic/chat/staff',
    () => {
      fetchConversations(true)
    },
    getUserId()
  )

  pollTimer = setInterval(() => {
    if (isWebSocketConnected()) return
    fetchConversations(true)
    if (selectedId.value) {
      selectConversation(selectedId.value, true)
    }
  }, 6000)
})

onBeforeUnmount(() => {
  stopLocalTypingSignal(true)
  clearRemoteTyping()
  if (unsubStaff) unsubStaff()
  if (unsubConversation) unsubConversation()
  if (unsubTyping) unsubTyping()
  if (pollTimer) clearInterval(pollTimer)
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
