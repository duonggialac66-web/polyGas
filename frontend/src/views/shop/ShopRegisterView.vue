<template>
  <ShopShell>
    <div class="mx-auto max-w-[1400px] px-5 py-10 sm:px-8 sm:py-14">
      <div class="grid gap-6 lg:grid-cols-[1fr_1.1fr] lg:items-start lg:gap-8">
        <!-- Giới thiệu quyền lợi -->
        <section class="relative overflow-hidden rounded-2xl border border-shop-line bg-shop-panel p-7 sm:p-10">
          <div class="pointer-events-none absolute -right-16 -top-16 h-56 w-56 rounded-full bg-shop-primary/20 blur-[70px]"></div>

          <div class="relative">
            <span class="grid h-11 w-11 place-items-center rounded-full border border-shop-primary/50 text-shop-primary">
              <ShopIcon name="flame" size="lg" />
            </span>
            <p class="shop-eyebrow mt-6 text-shop-primary">Khách hàng mới</p>
            <h1 v-reveal="{ variant: 'mask', delay: 60 }" class="shop-display mt-3 text-[clamp(2rem,4.4vw,3.1rem)] text-shop-ink">
              Mở tài khoản<span class="text-shop-primary">.</span>
            </h1>
            <p class="mt-4 text-[13px] leading-6 text-shop-muted">
              Dành cho hộ gia đình, quán ăn và đại lý. Đặt gas 24/7, theo dõi đơn và quản lý vỏ bình đang nợ.
            </p>

            <ul class="mt-8 divide-y divide-shop-line border-y border-shop-line">
              <li v-for="benefit in benefits" :key="benefit.title" class="flex items-start gap-3.5 py-4">
                <span class="mt-0.5 text-shop-primary">
                  <ShopIcon :name="benefit.icon" size="md" />
                </span>
                <div>
                  <p class="shop-cond text-lg text-shop-ink">{{ benefit.title }}</p>
                  <p class="mt-1 text-xs leading-5 text-shop-muted">{{ benefit.description }}</p>
                </div>
              </li>
            </ul>

            <p class="mt-6 text-xs leading-5 text-shop-muted">
              Đã có tài khoản?
              <RouterLink to="/login" class="font-bold text-shop-primary underline decoration-shop-primary/40 underline-offset-4">Đăng nhập tại đây</RouterLink>
            </p>
          </div>
        </section>

        <!-- Form đăng ký -->
        <form class="rounded-2xl border border-shop-line bg-shop-panel" @submit.prevent="submitRegister">
          <header class="border-b border-shop-line px-5 py-4 sm:px-6">
            <h2 class="shop-eyebrow text-shop-muted">Thông tin đăng ký</h2>
            <p class="mt-2 text-xs text-shop-faint">Các trường có dấu * là bắt buộc.</p>
          </header>

          <div class="space-y-5 px-5 py-6 sm:px-6">
            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label for="name" class="shop-label">
                  Tên khách hàng / Tên quán <span class="text-shop-accent">*</span>
                </label>
                <input
                  id="name"
                  v-model.trim="form.name"
                  type="text"
                  maxlength="255"
                  placeholder="Quán Ăn Bình Dân Cô Ba"
                  class="shop-input mt-2"
                />
                <p v-if="fieldErrors.name" class="mt-1.5 text-xs font-medium text-shop-danger">{{ fieldErrors.name }}</p>
              </div>

              <div>
                <label for="phone" class="shop-label">
                  Số điện thoại <span class="text-shop-accent">*</span>
                </label>
                <input
                  id="phone"
                  v-model.trim="form.phone"
                  type="tel"
                  maxlength="10"
                  placeholder="0908123456"
                  class="shop-input mt-2"
                />
                <p v-if="fieldErrors.phone" class="mt-1.5 text-xs font-medium text-shop-danger">{{ fieldErrors.phone }}</p>
              </div>
            </div>

            <div>
              <label for="address" class="shop-label">
                Địa chỉ giao gas <span class="text-shop-accent">*</span>
              </label>
              <textarea
                id="address"
                v-model.trim="form.address"
                rows="2"
                maxlength="500"
                placeholder="Số nhà, đường, phường/xã, quận/huyện…"
                class="shop-input mt-2"
              ></textarea>
              <p v-if="fieldErrors.address" class="mt-1.5 text-xs font-medium text-shop-danger">{{ fieldErrors.address }}</p>
              <button
                type="button"
                class="mt-2.5 inline-flex items-center gap-1.5 text-xs font-semibold text-shop-primary transition hover:opacity-80"
                @click="useCurrentLocation"
              >
                <ShopIcon name="mapPin" size="sm" />
                {{ gpsStatus || 'Lấy GPS để shipper dẫn đường' }}
              </button>
            </div>

            <div>
              <span class="shop-label">Loại khách hàng</span>
              <div class="mt-2 grid grid-cols-2 gap-2">
                <button
                  v-for="tier in tiers"
                  :key="tier.value"
                  type="button"
                  class="rounded-xl border px-3.5 py-3 text-left transition"
                  :class="form.customerTier === tier.value
                    ? 'border-shop-primary bg-shop-primary-soft'
                    : 'border-shop-line bg-shop-surface hover:border-shop-line-strong'"
                  @click="form.customerTier = tier.value"
                >
                  <span class="shop-cond block text-base" :class="form.customerTier === tier.value ? 'text-shop-primary' : 'text-shop-ink'">
                    {{ tier.label }}
                  </span>
                  <span class="mt-1 block text-[11px] leading-4 text-shop-muted">{{ tier.hint }}</span>
                </button>
              </div>
            </div>

            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label for="username" class="shop-label">
                  Tên đăng nhập <span class="text-shop-accent">*</span>
                </label>
                <input
                  id="username"
                  v-model.trim="form.username"
                  type="text"
                  maxlength="100"
                  autocomplete="username"
                  placeholder="quanba_co3"
                  class="shop-input mt-2"
                />
                <p v-if="fieldErrors.username" class="mt-1.5 text-xs font-medium text-shop-danger">{{ fieldErrors.username }}</p>
              </div>

              <div>
                <label for="password" class="shop-label">
                  Mật khẩu <span class="text-shop-accent">*</span>
                </label>
                <input
                  id="password"
                  v-model="form.password"
                  type="password"
                  maxlength="100"
                  autocomplete="new-password"
                  placeholder="Tối thiểu 6 ký tự"
                  class="shop-input mt-2"
                />
                <p v-if="fieldErrors.password" class="mt-1.5 text-xs font-medium text-shop-danger">{{ fieldErrors.password }}</p>
              </div>
            </div>

            <div>
              <label for="confirm" class="shop-label">
                Nhập lại mật khẩu <span class="text-shop-accent">*</span>
              </label>
              <input
                id="confirm"
                v-model="form.confirmPassword"
                type="password"
                maxlength="100"
                autocomplete="new-password"
                placeholder="Nhập lại mật khẩu"
                class="shop-input mt-2"
              />
              <p v-if="confirmError" class="mt-1.5 text-xs font-medium text-shop-danger">{{ confirmError }}</p>
            </div>

            <div v-if="errorMessage" class="rounded-xl border border-shop-danger/40 bg-shop-accent-soft px-3 py-2 text-xs font-medium text-shop-danger">
              {{ errorMessage }}
            </div>

            <button type="submit" class="shop-pill w-full text-sm" :disabled="submitting">
              {{ submitting ? 'Đang tạo tài khoản…' : 'Tạo tài khoản & bắt đầu đặt gas' }}
              <span class="shop-pill-chip"><ShopIcon name="check" size="sm" /></span>
            </button>

            <p class="text-center text-[11px] leading-4 text-shop-faint">
              Bằng việc đăng ký, bạn đồng ý nhận cuộc gọi xác nhận đơn từ tổng đài PolyGas.
            </p>
          </div>
        </form>
      </div>
    </div>
  </ShopShell>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import ShopIcon from '../../components/shop/ShopIcon.vue'
import ShopShell from '../../components/shop/ShopShell.vue'
import { saveAuthData } from '../../services/api.js'
import shopService from '../../services/shopService.js'

const router = useRouter()

const benefits = [
  { icon: 'receipt', title: 'Theo dõi đơn realtime', description: 'Biết chính xác đơn đang chờ xác nhận, đang giao hay đã hoàn thành.' },
  { icon: 'spark', title: 'Giá riêng theo khách', description: 'Quán ăn, đại lý nhận bảng giá sỉ, tự động áp dụng khi đặt.' },
  { icon: 'package', title: 'Quản lý vỏ bình', description: 'Xem số vỏ đang nợ và chu kỳ đổi gas để không bị gián đoạn.' }
]

const tiers = [
  { value: 'LE', label: 'Khách lẻ', hint: 'Hộ gia đình dùng 1–2 bình/tháng' },
  { value: 'SI', label: 'Khách sỉ / Đại lý', hint: 'Quán ăn, nhà hàng, đại lý bán lại' }
]

const submitting = ref(false)
const errorMessage = ref('')
const confirmError = ref('')
const fieldErrors = ref({})
const gpsStatus = ref('')

const form = reactive({
  name: '',
  phone: '',
  address: '',
  username: '',
  password: '',
  confirmPassword: '',
  customerTier: 'LE',
  latitude: null,
  longitude: null
})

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

async function submitRegister() {
  errorMessage.value = ''
  confirmError.value = ''
  fieldErrors.value = {}

  if (!form.name || form.name.length < 2) {
    fieldErrors.value = { name: 'Tên khách hàng phải từ 2 ký tự' }
    return
  }
  if (!/^0[35789][0-9]{8}$/.test(form.phone)) {
    fieldErrors.value = { phone: 'Số điện thoại phải gồm 10 chữ số (VD: 0908123456)' }
    return
  }
  if (!form.address || form.address.length < 5) {
    fieldErrors.value = { address: 'Địa chỉ giao gas phải từ 5 ký tự' }
    return
  }
  if (!/^[a-zA-Z0-9._-]{3,100}$/.test(form.username)) {
    fieldErrors.value = { username: 'Tên đăng nhập 3–100 ký tự, chỉ gồm chữ, số và . _ -' }
    return
  }
  if (form.password.length < 6) {
    fieldErrors.value = { password: 'Mật khẩu phải có ít nhất 6 ký tự' }
    return
  }
  if (form.password !== form.confirmPassword) {
    confirmError.value = 'Mật khẩu nhập lại không khớp'
    return
  }

  submitting.value = true
  try {
    const result = await shopService.registerCustomer({
      username: form.username,
      password: form.password,
      name: form.name,
      phone: form.phone,
      address: form.address,
      latitude: form.latitude,
      longitude: form.longitude,
      customerTier: form.customerTier
    })

    if (result?.token) {
      saveAuthData({
        token: result.token,
        username: result.user?.username || form.username,
        name: result.user?.name || form.name,
        role: result.user?.role || 'CUSTOMER',
        expiresIn: result.expiresIn
      })
      await router.push('/shop')
      return
    }

    await router.push('/login')
  } catch (error) {
    fieldErrors.value = error.fieldErrors || {}
    errorMessage.value = error.message || 'Không tạo được tài khoản. Vui lòng thử lại.'
  } finally {
    submitting.value = false
  }
}
</script>
