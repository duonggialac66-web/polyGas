<template>
  <ShopShell>
    <div class="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <h1 class="text-2xl font-extrabold tracking-tight text-shop-ink sm:text-3xl">Hồ sơ & địa chỉ giao gas</h1>
      <p class="mt-2 text-sm text-shop-muted">
        Thông tin này được dùng để điền sẵn khi đặt gas và giúp shipper tìm đúng địa chỉ.
      </p>

      <!-- Chưa đăng nhập -->
      <div v-if="!isLoggedIn" class="mt-8 rounded-2xl border border-dashed border-shop-line bg-white px-6 py-16 text-center">
        <span class="mx-auto grid h-14 w-14 place-items-center rounded-full bg-shop-surface text-shop-primary">
          <ShopIcon name="user" size="lg" />
        </span>
        <p class="mt-4 text-base font-bold text-shop-ink">Bạn chưa đăng nhập</p>
        <p class="mt-1 text-sm text-shop-muted">Đăng nhập bằng tài khoản khách hàng để xem và cập nhật hồ sơ.</p>
        <RouterLink to="/login" class="mt-5 inline-flex rounded-xl bg-shop-primary px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-primary-dark">
          Đăng nhập ngay
        </RouterLink>
      </div>

      <!-- Đang tải -->
      <div v-else-if="loading" class="mt-8 grid gap-6 lg:grid-cols-[1.6fr_1fr]">
        <div class="h-96 animate-pulse rounded-2xl border border-shop-line bg-white"></div>
        <div class="h-72 animate-pulse rounded-2xl border border-shop-line bg-white"></div>
      </div>

      <div v-else-if="loadError" class="mt-8 rounded-2xl border border-rose-200 bg-rose-50 px-5 py-4 text-sm text-rose-700">
        {{ loadError }}
        <button type="button" class="ml-2 font-bold underline" @click="loadProfile">Thử lại</button>
      </div>

      <div v-else class="mt-8 grid gap-6 lg:grid-cols-[1.6fr_1fr]">
        <!-- Form hồ sơ -->
        <form class="rounded-2xl border border-shop-line bg-white" @submit.prevent="submitProfile">
          <header class="flex items-center justify-between border-b border-shop-line px-5 py-4">
            <h2 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Thông tin khách hàng</h2>
            <span class="rounded-full bg-shop-surface px-2.5 py-1 text-[11px] font-bold text-shop-primary">
              {{ tierLabel }}
            </span>
          </header>

          <div class="space-y-5 px-5 py-5">
            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label for="name" class="block text-xs font-bold text-shop-ink">
                  Tên khách hàng / Tên quán <span class="text-shop-danger">*</span>
                </label>
                <input
                  id="name"
                  v-model.trim="form.name"
                  type="text"
                  maxlength="255"
                  placeholder="Ví dụ: Quán Ăn Bình Dân Cô Ba"
                  class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
                />
                <p v-if="fieldErrors.name" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.name }}</p>
              </div>

              <div>
                <label for="phone" class="block text-xs font-bold text-shop-ink">Số điện thoại</label>
                <input
                  id="phone"
                  v-model.trim="form.phone"
                  type="tel"
                  maxlength="20"
                  placeholder="09xx xxx xxx"
                  class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
                />
                <p v-if="fieldErrors.phone" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.phone }}</p>
              </div>
            </div>

            <div>
              <label for="address" class="block text-xs font-bold text-shop-ink">Địa chỉ giao gas mặc định</label>
              <textarea
                id="address"
                v-model.trim="form.address"
                rows="3"
                maxlength="500"
                placeholder="Số nhà, đường, phường/xã, quận/huyện…"
                class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
              ></textarea>
              <p v-if="fieldErrors.address" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.address }}</p>

              <div class="mt-2 flex flex-wrap items-center gap-3">
                <button type="button" class="inline-flex items-center gap-1.5 text-xs font-semibold text-shop-primary hover:underline" @click="useCurrentLocation">
                  <ShopIcon name="mapPin" size="sm" />
                  {{ gpsStatus || 'Lấy GPS để shipper dẫn đường' }}
                </button>
                <span v-if="hasCoordinates" class="text-[11px] font-medium text-shop-muted">
                  Toạ độ: {{ form.latitude.toFixed(5) }}, {{ form.longitude.toFixed(5) }}
                </span>
              </div>
            </div>

            <div>
              <label for="notes" class="block text-xs font-bold text-shop-ink">Ghi chú thường dùng</label>
              <textarea
                id="notes"
                v-model.trim="form.notes"
                rows="2"
                maxlength="1000"
                placeholder="Ví dụ: giao giờ hành chính, gọi trước 10 phút…"
                class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
              ></textarea>
              <p v-if="fieldErrors.notes" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.notes }}</p>
            </div>

            <div v-if="saveError" class="rounded-xl border border-rose-200 bg-rose-50 px-3 py-2 text-xs font-medium text-rose-700">
              {{ saveError }}
            </div>
            <div v-if="savedMessage" class="flex items-center gap-1.5 rounded-xl border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs font-semibold text-shop-success">
              <ShopIcon name="check" size="sm" />
              {{ savedMessage }}
            </div>

            <div class="flex flex-col gap-2.5 border-t border-shop-line pt-4 sm:flex-row sm:justify-end">
              <button
                type="button"
                class="rounded-xl border border-shop-line px-5 py-2.5 text-sm font-bold text-shop-ink transition hover:border-shop-primary hover:text-shop-primary disabled:opacity-60"
                :disabled="saving"
                @click="resetForm"
              >
                Hoàn tác
              </button>
              <button
                type="submit"
                class="flex items-center justify-center gap-2 rounded-xl bg-shop-primary px-5 py-2.5 text-sm font-bold text-white transition hover:bg-shop-primary-dark disabled:cursor-not-allowed disabled:bg-slate-300"
                :disabled="saving"
              >
                <ShopIcon name="check" size="sm" />
                {{ saving ? 'Đang lưu…' : 'Lưu thay đổi' }}
              </button>
            </div>
          </div>
        </form>

        <!-- Tóm tắt tài khoản -->
        <aside class="space-y-5">
          <div class="rounded-2xl border border-shop-line bg-white p-5">
            <div class="flex items-center gap-3">
              <span class="grid h-12 w-12 place-items-center rounded-full bg-shop-primary-soft text-sm font-extrabold text-shop-primary">
                {{ initials }}
              </span>
              <div class="min-w-0">
                <p class="truncate text-sm font-extrabold text-shop-ink">{{ profile?.name || 'Khách hàng' }}</p>
                <p class="truncate text-xs text-shop-muted">@{{ username }}</p>
              </div>
            </div>

            <dl class="mt-4 space-y-2.5 border-t border-shop-line pt-4 text-sm">
              <div class="flex justify-between gap-3">
                <dt class="text-shop-muted">Phân hạng</dt>
                <dd class="font-semibold text-shop-ink">{{ tierLabel }}</dd>
              </div>
              <div class="flex justify-between gap-3">
                <dt class="text-shop-muted">Vỏ rỗng đang nợ</dt>
                <dd class="font-semibold" :class="Number(profile?.owedEmptyQty) > 0 ? 'text-shop-danger' : 'text-shop-ink'">
                  {{ profile?.owedEmptyQty || 0 }} vỏ
                </dd>
              </div>
              <div class="flex justify-between gap-3">
                <dt class="text-shop-muted">Chu kỳ đổi gas</dt>
                <dd class="font-semibold text-shop-ink">
                  {{ profile?.avgRefillDays ? profile.avgRefillDays + ' ngày' : '—' }}
                </dd>
              </div>
              <div class="flex justify-between gap-3">
                <dt class="text-shop-muted">Đơn gần nhất</dt>
                <dd class="font-semibold text-shop-ink">{{ formatDate(profile?.lastOrderDate) }}</dd>
              </div>
              <div class="flex justify-between gap-3">
                <dt class="text-shop-muted">Thành viên từ</dt>
                <dd class="font-semibold text-shop-ink">{{ formatDate(profile?.createdAt) }}</dd>
              </div>
            </dl>
          </div>

          <div class="rounded-2xl border border-shop-line bg-white p-5">
            <h2 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Lối tắt</h2>
            <div class="mt-3 space-y-2">
              <RouterLink to="/shop/orders" class="flex items-center justify-between rounded-xl border border-shop-line px-4 py-2.5 text-sm font-semibold text-shop-ink transition hover:border-shop-primary hover:text-shop-primary">
                <span class="flex items-center gap-2"><ShopIcon name="receipt" size="sm" /> Đơn gas của tôi</span>
                <ShopIcon name="arrowRight" size="sm" />
              </RouterLink>
              <RouterLink to="/shop/cart" class="flex items-center justify-between rounded-xl border border-shop-line px-4 py-2.5 text-sm font-semibold text-shop-ink transition hover:border-shop-primary hover:text-shop-primary">
                <span class="flex items-center gap-2"><ShopIcon name="cart" size="sm" /> Giỏ hàng hiện tại</span>
                <ShopIcon name="arrowRight" size="sm" />
              </RouterLink>
            </div>
            <p class="mt-4 flex items-start gap-2 rounded-xl bg-shop-canvas px-3 py-2.5 text-[11px] leading-4 text-shop-muted">
              <ShopIcon name="phone" size="sm" class="mt-0.5 shrink-0 text-shop-primary" />
              Cần hỗ trợ gấp? Gọi tổng đài 1900 6868 để được điều phối giao gas ngay.
            </p>
          </div>
        </aside>
      </div>
    </div>
  </ShopShell>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import ShopIcon from '../../components/shop/ShopIcon.vue'
import ShopShell from '../../components/shop/ShopShell.vue'
import { isLoggedIn as checkLoggedIn } from '../../services/api.js'
import shopService from '../../services/shopService.js'

const TIER_LABELS = {
  LE: 'Khách lẻ',
  SI: 'Khách sỉ / Đại lý'
}

const isLoggedIn = ref(checkLoggedIn())
const username = ref(localStorage.getItem('username') || '')
const profile = ref(null)
const loading = ref(true)
const loadError = ref('')
const saving = ref(false)
const saveError = ref('')
const savedMessage = ref('')
const fieldErrors = ref({})
const gpsStatus = ref('')

const form = reactive({
  name: '',
  phone: '',
  address: '',
  latitude: null,
  longitude: null,
  notes: ''
})

const tierLabel = computed(() => TIER_LABELS[profile.value?.customerTier] || profile.value?.customerTier || 'Khách lẻ')

const hasCoordinates = computed(
  () => typeof form.latitude === 'number' && typeof form.longitude === 'number'
)

const initials = computed(() => {
  const source = (profile.value?.name || username.value || '').trim()
  if (!source) return 'KH'
  const parts = source.split(/\s+/)
  const letters = parts.length > 1 ? parts[0][0] + parts[parts.length - 1][0] : source.slice(0, 2)
  return letters.toUpperCase()
})

function formatDate(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return '—'
  return date.toLocaleDateString('vi-VN')
}

function fillForm(data) {
  form.name = data?.name || ''
  form.phone = data?.phone || ''
  form.address = data?.address || ''
  form.latitude = typeof data?.latitude === 'number' ? data.latitude : null
  form.longitude = typeof data?.longitude === 'number' ? data.longitude : null
  form.notes = data?.notes || ''
}

async function loadProfile() {
  if (!isLoggedIn.value) {
    loading.value = false
    return
  }
  loading.value = true
  loadError.value = ''
  try {
    profile.value = await shopService.getMyProfile()
    fillForm(profile.value)
  } catch (error) {
    loadError.value = error.message || 'Không tải được hồ sơ khách hàng.'
  } finally {
    loading.value = false
  }
}

function resetForm() {
  fillForm(profile.value)
  fieldErrors.value = {}
  saveError.value = ''
  savedMessage.value = ''
  gpsStatus.value = ''
}

function useCurrentLocation() {
  if (!navigator.geolocation) {
    gpsStatus.value = 'Thiết bị không hỗ trợ định vị'
    return
  }
  gpsStatus.value = 'Đang lấy vị trí…'
  navigator.geolocation.getCurrentPosition(
    (position) => {
      form.latitude = position.coords.latitude
      form.longitude = position.coords.longitude
      gpsStatus.value = 'Đã ghi nhận GPS'
    },
    () => {
      gpsStatus.value = 'Không lấy được vị trí'
    },
    { enableHighAccuracy: true, timeout: 8000 }
  )
}

async function submitProfile() {
  saveError.value = ''
  savedMessage.value = ''
  fieldErrors.value = {}

  if (!form.name) {
    fieldErrors.value = { name: 'Tên khách hàng không được để trống' }
    return
  }

  saving.value = true
  try {
    const updated = await shopService.updateMyProfile({
      name: form.name,
      phone: form.phone || null,
      address: form.address || null,
      latitude: form.latitude,
      longitude: form.longitude,
      notes: form.notes || null
    })
    profile.value = updated
    fillForm(updated)
    savedMessage.value = 'Đã lưu hồ sơ và địa chỉ giao gas'
    localStorage.setItem('name', updated.name || '')
  } catch (error) {
    fieldErrors.value = error.fieldErrors || {}
    saveError.value = error.message || 'Không lưu được hồ sơ. Vui lòng thử lại.'
  } finally {
    saving.value = false
  }
}

onMounted(loadProfile)
</script>
