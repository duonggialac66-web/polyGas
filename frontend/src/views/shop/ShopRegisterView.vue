<template>
  <ShopShell>
    <div class="mx-auto max-w-7xl px-4 py-10 sm:px-6 lg:px-8">
      <div class="grid gap-8 lg:grid-cols-[1fr_1.1fr] lg:items-start">
        <!-- Giới thiệu quyền lợi -->
        <section class="rounded-3xl bg-shop-ink p-8 text-white">
          <span class="grid h-12 w-12 place-items-center rounded-2xl bg-shop-primary text-white">
            <ShopIcon name="flame" size="lg" />
          </span>
          <h1 class="mt-5 text-2xl font-extrabold leading-tight tracking-tight sm:text-3xl">
            Mở tài khoản đặt gas online
          </h1>
          <p class="mt-3 text-sm leading-6 text-slate-300">
            Dành cho hộ gia đình, quán ăn và đại lý. Đặt gas 24/7, theo dõi đơn và quản lý vỏ bình đang nợ.
          </p>

          <ul class="mt-6 space-y-3.5">
            <li v-for="benefit in benefits" :key="benefit.title" class="flex items-start gap-3">
              <span class="mt-0.5 grid h-7 w-7 shrink-0 place-items-center rounded-full bg-white/10 text-shop-accent">
                <ShopIcon :name="benefit.icon" size="sm" />
              </span>
              <div>
                <p class="text-sm font-bold">{{ benefit.title }}</p>
                <p class="mt-0.5 text-xs leading-5 text-slate-400">{{ benefit.description }}</p>
              </div>
            </li>
          </ul>

          <p class="mt-8 rounded-xl bg-white/5 px-4 py-3 text-xs leading-5 text-slate-300">
            Đã có tài khoản?
            <RouterLink to="/login" class="font-bold text-white underline">Đăng nhập tại đây</RouterLink>
          </p>
        </section>

        <!-- Form đăng ký -->
        <form class="rounded-2xl border border-shop-line bg-white" @submit.prevent="submitRegister">
          <header class="border-b border-shop-line px-5 py-4">
            <h2 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Thông tin đăng ký</h2>
            <p class="mt-1 text-xs text-shop-muted">Các trường có dấu * là bắt buộc.</p>
          </header>

          <div class="space-y-4 px-5 py-5">
            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label for="name" class="block text-xs font-bold text-shop-ink">Tên khách hàng / Tên quán <span class="text-shop-danger">*</span></label>
                <input
                  id="name"
                  v-model.trim="form.name"
                  type="text"
                  maxlength="255"
                  placeholder="Quán Ăn Bình Dân Cô Ba"
                  class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
                />
                <p v-if="fieldErrors.name" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.name }}</p>
              </div>

              <div>
                <label for="phone" class="block text-xs font-bold text-shop-ink">Số điện thoại <span class="text-shop-danger">*</span></label>
                <input
                  id="phone"
                  v-model.trim="form.phone"
                  type="tel"
                  maxlength="10"
                  placeholder="0908123456"
                  class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
                />
                <p v-if="fieldErrors.phone" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.phone }}</p>
              </div>
            </div>

            <div>
              <label for="address" class="block text-xs font-bold text-shop-ink">Địa chỉ giao gas <span class="text-shop-danger">*</span></label>
              <textarea
                id="address"
                v-model.trim="form.address"
                rows="2"
                maxlength="500"
                placeholder="Số nhà, đường, phường/xã, quận/huyện…"
                class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
              ></textarea>
              <p v-if="fieldErrors.address" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.address }}</p>
              <button type="button" class="mt-2 inline-flex items-center gap-1.5 text-xs font-semibold text-shop-primary hover:underline" @click="useCurrentLocation">
                <ShopIcon name="mapPin" size="sm" />
                {{ gpsStatus || 'Lấy GPS để shipper dẫn đường' }}
              </button>
            </div>

            <div>
              <span class="block text-xs font-bold text-shop-ink">Loại khách hàng</span>
              <div class="mt-1.5 grid grid-cols-2 gap-2">
                <button
                  v-for="tier in tiers"
                  :key="tier.value"
                  type="button"
                  class="rounded-xl border px-3 py-2.5 text-left transition"
                  :class="form.customerTier === tier.value
                    ? 'border-shop-primary bg-shop-primary-soft'
                    : 'border-shop-line bg-white hover:border-shop-primary'"
                  @click="form.customerTier = tier.value"
                >
                  <span class="block text-xs font-bold text-shop-ink">{{ tier.label }}</span>
                  <span class="mt-0.5 block text-[11px] leading-4 text-shop-muted">{{ tier.hint }}</span>
                </button>
              </div>
            </div>

            <div class="grid gap-4 sm:grid-cols-2">
              <div>
                <label for="username" class="block text-xs font-bold text-shop-ink">Tên đăng nhập <span class="text-shop-danger">*</span></label>
                <input
                  id="username"
                  v-model.trim="form.username"
                  type="text"
                  maxlength="100"
                  autocomplete="username"
                  placeholder="quanba_co3"
                  class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
                />
                <p v-if="fieldErrors.username" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.username }}</p>
              </div>

              <div>
                <label for="password" class="block text-xs font-bold text-shop-ink">Mật khẩu <span class="text-shop-danger">*</span></label>
                <input
                  id="password"
                  v-model="form.password"
                  type="password"
                  maxlength="100"
                  autocomplete="new-password"
                  placeholder="Tối thiểu 6 ký tự"
                  class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
                />
                <p v-if="fieldErrors.password" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.password }}</p>
              </div>
            </div>

            <div>
              <label for="confirm" class="block text-xs font-bold text-shop-ink">Nhập lại mật khẩu <span class="text-shop-danger">*</span></label>
              <input
                id="confirm"
                v-model="form.confirmPassword"
                type="password"
                maxlength="100"
                autocomplete="new-password"
                placeholder="Nhập lại mật khẩu"
                class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
              />
              <p v-if="confirmError" class="mt-1 text-xs font-medium text-shop-danger">{{ confirmError }}</p>
            </div>

            <div v-if="errorMessage" class="rounded-xl border border-rose-200 bg-rose-50 px-3 py-2 text-xs font-medium text-rose-700">
              {{ errorMessage }}
            </div>

            <button
              type="submit"
              class="flex w-full items-center justify-center gap-2 rounded-xl bg-shop-accent px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-accent-dark disabled:cursor-not-allowed disabled:bg-slate-300"
              :disabled="submitting"
            >
              <ShopIcon name="check" size="sm" />
              {{ submitting ? 'Đang tạo tài khoản…' : 'Tạo tài khoản & bắt đầu đặt gas' }}
            </button>

            <p class="text-center text-[11px] leading-4 text-shop-muted">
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
