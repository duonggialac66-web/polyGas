<template>
  <EmployeeLayout :wide="true" @refresh="loadProfile">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Hồ Sơ Cá Nhân</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">
            Tài Khoản Nội Bộ
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          Xem thông tin tài khoản, cập nhật họ tên / số điện thoại và đổi mật khẩu đăng nhập
        </p>
      </div>
      <div v-if="profile" class="flex items-center gap-2">
        <span class="px-2.5 py-1 rounded-md text-[11px] font-semibold border" :class="roleMeta(profile.role).badge">
          {{ roleMeta(profile.role).label }}
        </span>
        <span class="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-md text-[11px] font-semibold border" :class="statusMeta(profile.status).badge">
          <span class="w-1.5 h-1.5 rounded-full" :class="statusMeta(profile.status).dot"></span>
          {{ statusMeta(profile.status).label }}
        </span>
      </div>
    </div>

    <!-- Loading / Error -->
    <div v-if="loading" class="bg-white border border-slate-200 rounded-xl p-10 text-center shadow-2xs">
      <div class="inline-block w-5 h-5 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin"></div>
      <p class="text-xs text-slate-500 mt-3">Đang tải hồ sơ...</p>
    </div>
    <div v-else-if="loadError" class="bg-white border border-rose-200 rounded-xl p-6 shadow-2xs">
      <p class="text-sm font-semibold text-rose-700">{{ loadError }}</p>
      <button @click="loadProfile" class="mt-3 px-3 py-1.5 rounded-md bg-slate-900 text-white text-xs font-semibold hover:bg-slate-800">
        Thử lại
      </button>
    </div>

    <div v-else class="grid gap-5 lg:grid-cols-3">
      <!-- ===== Thông tin cá nhân ===== -->
      <section class="lg:col-span-2 bg-white border border-slate-200 rounded-xl shadow-2xs overflow-hidden">
        <div class="px-5 py-3 border-b border-slate-200 flex items-center justify-between">
          <h3 class="text-sm font-bold text-slate-900">Thông Tin Cá Nhân</h3>
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-400">Cập nhật bởi chính bạn</span>
        </div>

        <div class="p-5">
          <!-- Identity -->
          <div class="flex items-center gap-4 pb-5 mb-5 border-b border-slate-100">
            <div class="w-14 h-14 rounded-xl bg-slate-900 text-white flex items-center justify-center font-bold text-lg overflow-hidden shrink-0">
              <img v-if="profile.avatarUrl" :src="resolveImageUrl(profile.avatarUrl)" alt="Ảnh đại diện" class="w-full h-full object-cover" />
              <span v-else>{{ initial }}</span>
            </div>
            <div class="min-w-0">
              <div class="text-base font-bold text-slate-900 truncate">{{ profile.name || '—' }}</div>
              <div class="text-xs text-slate-500 font-mono">{{ profile.username }}</div>
              <div class="text-[11px] text-slate-400 mt-0.5">
                Tham gia từ {{ formatDate(profile.startDate || profile.createdAt) }}
              </div>
            </div>
          </div>

          <!-- Read-only grid -->
          <dl class="grid grid-cols-2 sm:grid-cols-4 gap-3 mb-6">
            <div class="rounded-lg border border-slate-200 bg-slate-50/60 px-3 py-2">
              <dt class="text-[10px] uppercase tracking-wider font-semibold text-slate-400">Tên đăng nhập</dt>
              <dd class="text-xs font-semibold text-slate-800 font-mono truncate">{{ profile.username }}</dd>
            </div>
            <div class="rounded-lg border border-slate-200 bg-slate-50/60 px-3 py-2">
              <dt class="text-[10px] uppercase tracking-wider font-semibold text-slate-400">Vai trò</dt>
              <dd class="text-xs font-semibold text-slate-800">{{ roleMeta(profile.role).label }}</dd>
            </div>
            <div class="rounded-lg border border-slate-200 bg-slate-50/60 px-3 py-2">
              <dt class="text-[10px] uppercase tracking-wider font-semibold text-slate-400">Ngày vào làm</dt>
              <dd class="text-xs font-semibold text-slate-800">{{ formatDate(profile.startDate) }}</dd>
            </div>
            <div class="rounded-lg border border-slate-200 bg-slate-50/60 px-3 py-2">
              <dt class="text-[10px] uppercase tracking-wider font-semibold text-slate-400">Cập nhật lần cuối</dt>
              <dd class="text-xs font-semibold text-slate-800">{{ formatDateTime(profile.updatedAt) }}</dd>
            </div>
          </dl>

          <!-- Editable form -->
          <form @submit.prevent="saveProfile" class="space-y-4">
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Họ và tên</label>
              <input
                v-model="form.name"
                type="text"
                maxlength="255"
                placeholder="Nguyễn Văn A"
                class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-slate-800/20 focus:border-slate-500"
              />
            </div>
            <div>
              <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Số điện thoại</label>
              <input
                v-model="form.phone"
                type="tel"
                maxlength="20"
                placeholder="0901 234 567"
                class="w-full px-3 py-2 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-slate-800/20 focus:border-slate-500"
              />
              <p class="text-[10px] text-slate-400 mt-1">Dùng để liên hệ điều phối đơn hàng và nhận thông báo nội bộ.</p>
            </div>

            <p v-if="saveError" class="text-xs font-medium text-rose-600">{{ saveError }}</p>
            <p v-if="saveSuccess" class="text-xs font-medium text-emerald-600">{{ saveSuccess }}</p>

            <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
              <button
                type="button"
                @click="resetForm"
                :disabled="!isDirty || saving"
                class="px-3 py-1.5 rounded-md text-xs font-semibold border border-slate-300 text-slate-600 hover:bg-slate-100 disabled:opacity-40 disabled:cursor-not-allowed"
              >
                Huỷ thay đổi
              </button>
              <button
                type="submit"
                :disabled="!canSaveProfile"
                class="px-4 py-1.5 rounded-md text-xs font-bold bg-slate-900 text-white hover:bg-slate-800 disabled:opacity-40 disabled:cursor-not-allowed inline-flex items-center gap-1.5"
              >
                <svg v-if="saving" class="w-3.5 h-3.5 animate-spin" fill="none" viewBox="0 0 24 24">
                  <circle class="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" stroke-width="4"></circle>
                  <path class="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v4a4 4 0 00-4 4H4z"></path>
                </svg>
                {{ saving ? 'Đang lưu...' : 'Lưu Thay Đổi' }}
              </button>
            </div>
          </form>
        </div>
      </section>

      <!-- ===== Bảo mật: đổi mật khẩu ===== -->
      <section class="bg-white border border-slate-200 rounded-xl shadow-2xs overflow-hidden h-fit">
        <div class="px-5 py-3 border-b border-slate-200">
          <h3 class="text-sm font-bold text-slate-900">Bảo Mật Đăng Nhập</h3>
        </div>

        <form @submit.prevent="changePassword" class="p-5 space-y-3">
          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Mật khẩu hiện tại</label>
            <div class="relative">
              <input
                v-model="pwd.currentPassword"
                :type="showPwd.current ? 'text' : 'password'"
                autocomplete="current-password"
                placeholder="••••••"
                class="w-full px-3 py-2 pr-9 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-slate-800/20 focus:border-slate-500"
              />
              <button type="button" @click="showPwd.current = !showPwd.current" class="absolute inset-y-0 right-0 px-2.5 text-slate-400 hover:text-slate-700" tabindex="-1">
                <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M2.04 12.32a1 1 0 010-.64C3.42 7.51 7.36 4.5 12 4.5s8.58 3.01 9.96 7.18a1 1 0 010 .64C20.58 16.49 16.64 19.5 12 19.5s-8.58-3.01-9.96-7.18z" />
                  <path stroke-linecap="round" stroke-linejoin="round" d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
                </svg>
              </button>
            </div>
          </div>

          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Mật khẩu mới</label>
            <div class="relative">
              <input
                v-model="pwd.newPassword"
                :type="showPwd.next ? 'text' : 'password'"
                autocomplete="new-password"
                placeholder="Tối thiểu 6 ký tự"
                class="w-full px-3 py-2 pr-9 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-slate-800/20 focus:border-slate-500"
              />
              <button type="button" @click="showPwd.next = !showPwd.next" class="absolute inset-y-0 right-0 px-2.5 text-slate-400 hover:text-slate-700" tabindex="-1">
                <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M2.04 12.32a1 1 0 010-.64C3.42 7.51 7.36 4.5 12 4.5s8.58 3.01 9.96 7.18a1 1 0 010 .64C20.58 16.49 16.64 19.5 12 19.5s-8.58-3.01-9.96-7.18z" />
                  <path stroke-linecap="round" stroke-linejoin="round" d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
                </svg>
              </button>
            </div>
            <ul class="mt-2 space-y-0.5">
              <li v-for="check in checks" :key="check.label" class="flex items-center gap-1.5 text-[10px]" :class="check.ok ? 'text-emerald-600' : 'text-slate-400'">
                <svg class="w-3 h-3" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="3">
                  <path v-if="check.ok" stroke-linecap="round" stroke-linejoin="round" d="M5 13l4 4L19 7" />
                  <path v-else stroke-linecap="round" stroke-linejoin="round" d="M6 18L18 6M6 6l12 12" />
                </svg>
                {{ check.label }}
              </li>
            </ul>
          </div>

          <div>
            <label class="block text-[11px] font-semibold uppercase tracking-wider text-slate-500 mb-1">Xác nhận mật khẩu mới</label>
            <div class="relative">
              <input
                v-model="pwd.confirmPassword"
                :type="showPwd.confirm ? 'text' : 'password'"
                autocomplete="new-password"
                placeholder="Nhập lại mật khẩu mới"
                class="w-full px-3 py-2 pr-9 text-sm border border-slate-300 rounded-lg focus:outline-none focus:ring-2 focus:ring-slate-800/20 focus:border-slate-500"
              />
              <button type="button" @click="showPwd.confirm = !showPwd.confirm" class="absolute inset-y-0 right-0 px-2.5 text-slate-400 hover:text-slate-700" tabindex="-1">
                <svg class="w-4 h-4" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
                  <path stroke-linecap="round" stroke-linejoin="round" d="M2.04 12.32a1 1 0 010-.64C3.42 7.51 7.36 4.5 12 4.5s8.58 3.01 9.96 7.18a1 1 0 010 .64C20.58 16.49 16.64 19.5 12 19.5s-8.58-3.01-9.96-7.18z" />
                  <path stroke-linecap="round" stroke-linejoin="round" d="M15 12a3 3 0 11-6 0 3 3 0 016 0z" />
                </svg>
              </button>
            </div>
            <p v-if="pwd.confirmPassword && pwd.confirmPassword !== pwd.newPassword" class="text-[10px] text-rose-600 mt-1">
              Xác nhận mật khẩu không khớp.
            </p>
          </div>

          <p v-if="pwdError" class="text-xs font-medium text-rose-600">{{ pwdError }}</p>
          <p v-if="pwdSuccess" class="text-xs font-medium text-emerald-600">{{ pwdSuccess }}</p>

          <div class="rounded-lg bg-amber-50 border border-amber-200 px-3 py-2">
            <p class="text-[10px] text-amber-800 leading-relaxed">
              Sau khi đổi mật khẩu, mọi phiên đăng nhập cũ (kể cả trên thiết bị khác) sẽ bị từ chối. Hệ thống tự đăng xuất để bạn đăng nhập lại bằng mật khẩu mới.
            </p>
          </div>

          <button
            type="submit"
            :disabled="changing"
            class="w-full px-4 py-2 rounded-lg text-xs font-bold bg-slate-900 text-white hover:bg-slate-800 disabled:opacity-50 disabled:cursor-not-allowed inline-flex items-center justify-center gap-1.5"
          >
            <svg v-if="changing" class="w-3.5 h-3.5 animate-spin" fill="none" viewBox="0 0 24 24">
              <circle class="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" stroke-width="4"></circle>
              <path class="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8v4a4 4 0 00-4 4H4z"></path>
            </svg>
            {{ changing ? 'Đang xử lý...' : 'Đổi Mật Khẩu' }}
          </button>

          <!-- Session info -->
          <div class="pt-3 border-t border-slate-100">
            <div class="flex items-center justify-between text-[10px] text-slate-500">
              <span class="uppercase tracking-wider font-semibold">Phiên hiện tại</span>
              <span class="font-mono">{{ sessionLabel }}</span>
            </div>
          </div>
        </form>
      </section>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import profileService, { passwordChecks, roleMeta, statusMeta } from '../services/profileService.js'
import { clearAuthStorage } from '../services/api.js'

const API_ORIGIN = (import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api/v1').replace(/\/api\/v1\/?$/, '')

const router = useRouter()

const loading = ref(true)
const loadError = ref('')
const profile = ref(null)

const form = reactive({ name: '', phone: '' })
const saving = ref(false)
const saveError = ref('')
const saveSuccess = ref('')

const pwd = reactive({ currentPassword: '', newPassword: '', confirmPassword: '' })
const showPwd = reactive({ current: false, next: false, confirm: false })
const changing = ref(false)
const pwdError = ref('')
const pwdSuccess = ref('')

const checks = computed(() => passwordChecks(pwd.newPassword))

const isDirty = computed(() => {
  if (!profile.value) return false
  return form.name.trim() !== (profile.value.name || '').trim()
    || form.phone.trim() !== (profile.value.phone || '').trim()
})

const canSaveProfile = computed(() => !saving.value && isDirty.value && form.name.trim().length > 0)

const initial = computed(() => {
  const name = (profile.value?.name || '').trim()
  if (!name) return 'NV'
  const parts = name.split(' ')
  return parts.length > 1
    ? parts[parts.length - 1].substring(0, 2).toUpperCase()
    : name.substring(0, 2).toUpperCase()
})

const sessionLabel = computed(() => {
  const raw = localStorage.getItem('tokenExpiresAt')
  if (!raw) return 'Không xác định'
  const expiresAt = parseInt(raw, 10)
  if (Number.isNaN(expiresAt)) return 'Không xác định'
  const remainMinutes = Math.max(0, Math.round((expiresAt - Date.now()) / 60000))
  return remainMinutes >= 60
    ? `Còn ${Math.floor(remainMinutes / 60)} giờ ${remainMinutes % 60} phút`
    : `Còn ${remainMinutes} phút`
})

function formatDate(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleDateString('vi-VN')
}

function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleString('vi-VN', { hour12: false })
}

function resolveImageUrl(url) {
  if (!url) return ''
  if (/^https?:\/\//i.test(url)) return url
  if (url.startsWith('/uploads')) return `${API_ORIGIN}${url}`
  return url
}

async function loadProfile() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await profileService.getProfile()
    profile.value = data
    form.name = data?.name || ''
    form.phone = data?.phone || ''
  } catch (err) {
    loadError.value = err.message || 'Không tải được hồ sơ cá nhân.'
  } finally {
    loading.value = false
  }
}

function resetForm() {
  if (!profile.value) return
  form.name = profile.value.name || ''
  form.phone = profile.value.phone || ''
  saveError.value = ''
  saveSuccess.value = ''
}

async function saveProfile() {
  saveError.value = ''
  saveSuccess.value = ''

  if (!form.name.trim()) {
    saveError.value = 'Họ tên không được để trống.'
    return
  }

  saving.value = true
  try {
    const updated = await profileService.updateProfile({
      name: form.name.trim(),
      phone: form.phone.trim()
    })
    profile.value = updated
    form.name = updated?.name || form.name
    form.phone = updated?.phone || ''
    localStorage.setItem('name', updated?.name || '')
    // Đồng bộ tên hiển thị trên header (EmployeeLayout lắng nghe sự kiện này)
    window.dispatchEvent(new CustomEvent('profile-updated'))
    saveSuccess.value = 'Đã lưu thông tin hồ sơ.'
    setTimeout(() => { saveSuccess.value = '' }, 3500)
  } catch (err) {
    saveError.value = err.message || 'Lưu hồ sơ thất bại.'
  } finally {
    saving.value = false
  }
}

async function changePassword() {
  pwdError.value = ''
  pwdSuccess.value = ''

  if (!pwd.currentPassword) {
    pwdError.value = 'Vui lòng nhập mật khẩu hiện tại.'
    return
  }
  if (pwd.newPassword.length < 6) {
    pwdError.value = 'Mật khẩu mới phải có ít nhất 6 ký tự.'
    return
  }
  if (pwd.newPassword !== pwd.confirmPassword) {
    pwdError.value = 'Xác nhận mật khẩu không khớp.'
    return
  }
  if (pwd.newPassword === pwd.currentPassword) {
    pwdError.value = 'Mật khẩu mới phải khác mật khẩu hiện tại.'
    return
  }

  changing.value = true
  try {
    await profileService.changePassword({
      currentPassword: pwd.currentPassword,
      newPassword: pwd.newPassword
    })
    pwd.currentPassword = ''
    pwd.newPassword = ''
    pwd.confirmPassword = ''
    pwdSuccess.value = 'Đổi mật khẩu thành công. Đang đăng xuất để đăng nhập lại...'
    setTimeout(() => {
      clearAuthStorage()
      router.replace('/login')
    }, 1600)
  } catch (err) {
    pwdError.value = err.message || 'Đổi mật khẩu thất bại.'
  } finally {
    changing.value = false
  }
}

onMounted(loadProfile)
</script>
