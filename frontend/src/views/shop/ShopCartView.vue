<template>
  <ShopShell>
    <div class="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <h1 class="text-2xl font-extrabold tracking-tight text-shop-ink sm:text-3xl">Giỏ hàng & đặt gas</h1>
      <p class="mt-2 text-sm text-shop-muted">Kiểm tra số lượng, nhập địa chỉ giao và xác nhận đơn.</p>

      <!-- Đặt hàng thành công -->
      <div v-if="successOrder" class="mt-8 rounded-2xl border border-emerald-200 bg-emerald-50 p-8 text-center">
        <span class="mx-auto grid h-14 w-14 place-items-center rounded-full bg-white text-shop-success ring-1 ring-emerald-200">
          <ShopIcon name="check" size="lg" />
        </span>
        <h2 class="mt-4 text-xl font-extrabold text-shop-ink">Đặt gas thành công</h2>
        <p class="mt-2 text-sm text-shop-muted">
          Mã đơn <strong class="font-bold text-shop-ink">{{ successOrder.orderCode }}</strong> ·
          Tổng tiền <strong class="font-bold text-shop-ink">{{ formatCurrency(successOrder.totalAmount) }}</strong>
        </p>
        <p class="mt-1 text-sm text-shop-muted">Bộ phận điều phối sẽ gọi xác nhận và phân công shipper giao trong 2 giờ.</p>
        <div class="mt-6 flex flex-col justify-center gap-3 sm:flex-row">
          <RouterLink to="/shop/orders" class="rounded-xl bg-shop-primary px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-primary-dark">
            Theo dõi đơn hàng
          </RouterLink>
          <RouterLink to="/shop" class="rounded-xl border border-shop-line bg-white px-5 py-3 text-sm font-bold text-shop-ink transition hover:border-shop-primary hover:text-shop-primary">
            Tiếp tục mua gas
          </RouterLink>
        </div>
      </div>

      <!-- Giỏ trống -->
      <div v-else-if="!items.length" class="mt-8 rounded-2xl border border-dashed border-shop-line bg-white px-6 py-16 text-center">
        <span class="mx-auto grid h-14 w-14 place-items-center rounded-full bg-shop-surface text-shop-primary">
          <ShopIcon name="cart" size="lg" />
        </span>
        <p class="mt-4 text-base font-bold text-shop-ink">Giỏ hàng đang trống</p>
        <p class="mt-1 text-sm text-shop-muted">Chọn loại bình gas bạn cần, chúng tôi giao trong 2 giờ.</p>
        <RouterLink to="/shop" class="mt-5 inline-flex items-center gap-2 rounded-xl bg-shop-primary px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-primary-dark">
          Xem bảng giá gas
          <ShopIcon name="arrowRight" size="sm" />
        </RouterLink>
      </div>

      <div v-else class="mt-8 grid gap-6 lg:grid-cols-[1.6fr_1fr]">
        <!-- Danh sách sản phẩm -->
        <section class="rounded-2xl border border-shop-line bg-white">
          <header class="flex items-center justify-between border-b border-shop-line px-5 py-4">
            <h2 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Sản phẩm ({{ totalQuantity }})</h2>
            <button type="button" class="text-xs font-semibold text-shop-muted hover:text-shop-danger" @click="clearAll">
              Xóa tất cả
            </button>
          </header>

          <ul class="divide-y divide-shop-line">
            <li v-for="item in items" :key="item.inventoryId" class="flex gap-4 px-5 py-4">
              <RouterLink :to="`/shop/product/${item.inventoryId}`" class="h-20 w-20 shrink-0 overflow-hidden rounded-xl bg-shop-surface">
                <img :src="resolveImageUrl(item.imageUrl)" :alt="item.containerType" class="h-full w-full object-contain p-1.5" @error="(e) => (e.target.src = FALLBACK_IMAGE)" />
              </RouterLink>

              <div class="min-w-0 flex-1">
                <div class="flex items-start justify-between gap-3">
                  <div class="min-w-0">
                    <RouterLink :to="`/shop/product/${item.inventoryId}`" class="block truncate text-sm font-bold text-shop-ink hover:text-shop-primary">
                      {{ item.containerType }}
                    </RouterLink>
                    <p class="mt-0.5 text-xs text-shop-muted">{{ formatCurrency(item.unitPrice) }} / bình</p>
                  </div>
                  <button type="button" class="shrink-0 text-shop-muted transition hover:text-shop-danger" aria-label="Xóa sản phẩm" @click="removeItem(item.inventoryId)">
                    <ShopIcon name="trash" size="sm" />
                  </button>
                </div>

                <div class="mt-3 flex items-center justify-between gap-3">
                  <div class="flex items-center rounded-lg border border-shop-line">
                    <button type="button" class="grid h-8 w-8 place-items-center text-shop-ink transition hover:text-shop-primary" aria-label="Giảm" @click="changeQuantity(item, item.quantity - 1)">
                      <ShopIcon name="minus" size="sm" />
                    </button>
                    <span class="w-9 text-center text-sm font-bold text-shop-ink">{{ item.quantity }}</span>
                    <button type="button" class="grid h-8 w-8 place-items-center text-shop-ink transition hover:text-shop-primary" aria-label="Tăng" @click="changeQuantity(item, item.quantity + 1)">
                      <ShopIcon name="plus" size="sm" />
                    </button>
                  </div>
                  <p class="text-sm font-extrabold text-shop-ink">{{ formatCurrency(item.quantity * item.unitPrice) }}</p>
                </div>
              </div>
            </li>
          </ul>
        </section>

        <!-- Thông tin giao hàng -->
        <section class="space-y-5">
          <div class="rounded-2xl border border-shop-line bg-white p-5">
            <h2 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Thông tin giao gas</h2>

            <div v-if="!isLoggedIn" class="mt-4 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-sm text-amber-800">
              Vui lòng đăng nhập bằng tài khoản khách hàng để đặt gas.
              <RouterLink to="/login" class="ml-1 font-bold underline">Đăng nhập ngay</RouterLink>
            </div>

            <div class="mt-4 space-y-4">
              <div>
                <label for="address" class="block text-xs font-bold text-shop-ink">Địa chỉ giao gas <span class="text-shop-danger">*</span></label>
                <textarea
                  id="address"
                  v-model.trim="form.deliveryAddress"
                  rows="3"
                  placeholder="Số nhà, đường, phường/xã, quận/huyện…"
                  class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
                ></textarea>
                <p v-if="fieldErrors.deliveryAddress" class="mt-1 text-xs font-medium text-shop-danger">{{ fieldErrors.deliveryAddress }}</p>
                <button type="button" class="mt-2 inline-flex items-center gap-1.5 text-xs font-semibold text-shop-primary hover:underline" @click="useCurrentLocation">
                  <ShopIcon name="mapPin" size="sm" />
                  {{ gpsStatus || 'Lấy vị trí hiện tại để shipper dẫn đường' }}
                </button>
              </div>

              <div>
                <label for="notes" class="block text-xs font-bold text-shop-ink">Ghi chú cho shipper</label>
                <textarea
                  id="notes"
                  v-model.trim="form.notes"
                  rows="2"
                  placeholder="Ví dụ: gọi trước khi tới, giao qua cổng phụ…"
                  class="mt-1.5 w-full rounded-xl border border-shop-line px-3 py-2.5 text-sm text-shop-ink placeholder:text-shop-muted focus:border-shop-primary focus:outline-none focus:ring-2 focus:ring-shop-primary/15"
                ></textarea>
              </div>
            </div>
          </div>

          <!-- Tóm tắt thanh toán -->
          <div class="rounded-2xl border border-shop-line bg-white p-5">
            <h2 class="text-sm font-bold uppercase tracking-wider text-shop-ink">Tóm tắt đơn</h2>
            <dl class="mt-4 space-y-2.5 text-sm">
              <div class="flex justify-between text-shop-muted">
                <dt>Số lượng bình</dt>
                <dd class="font-semibold text-shop-ink">{{ totalQuantity }} bình</dd>
              </div>
              <div class="flex justify-between text-shop-muted">
                <dt>Phí giao hàng</dt>
                <dd class="font-semibold text-shop-success">Miễn phí</dd>
              </div>
              <div class="flex justify-between border-t border-shop-line pt-3">
                <dt class="font-bold text-shop-ink">Tổng thanh toán</dt>
                <dd class="text-lg font-extrabold text-shop-primary">{{ formatCurrency(totalAmount) }}</dd>
              </div>
            </dl>
            <p class="mt-2 text-[11px] leading-4 text-shop-muted">
              Thanh toán trực tiếp cho shipper khi nhận gas. Giá có thể thay đổi nếu kho cập nhật trước lúc giao.
            </p>

            <div v-if="errorMessage" class="mt-3 rounded-xl border border-rose-200 bg-rose-50 px-3 py-2 text-xs font-medium text-rose-700">
              {{ errorMessage }}
            </div>

            <button
              type="button"
              class="mt-4 flex w-full items-center justify-center gap-2 rounded-xl bg-shop-accent px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-accent-dark disabled:cursor-not-allowed disabled:bg-slate-300"
              :disabled="submitting || !isLoggedIn"
              @click="submitOrder"
            >
              <ShopIcon name="check" size="sm" />
              {{ submitting ? 'Đang gửi đơn…' : 'Xác nhận đặt gas' }}
            </button>
          </div>
        </section>
      </div>
    </div>
  </ShopShell>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import ShopIcon from '../../components/shop/ShopIcon.vue'
import ShopShell from '../../components/shop/ShopShell.vue'
import { isLoggedIn as checkLoggedIn } from '../../services/api.js'
import shopService from '../../services/shopService.js'
import {
  addToCart,
  cartSummary,
  clearCart,
  FALLBACK_IMAGE,
  formatCurrency,
  readCart,
  removeFromCart,
  resolveImageUrl,
  updateCartQuantity
} from '../../utils/shop.js'

const router = useRouter()

const items = ref(readCart())
const isLoggedIn = ref(checkLoggedIn())
const submitting = ref(false)
const errorMessage = ref('')
const fieldErrors = ref({})
const successOrder = ref(null)
const gpsStatus = ref('')

const form = reactive({
  deliveryAddress: '',
  notes: '',
  latitude: null,
  longitude: null
})

const totalQuantity = computed(() => cartSummary(items.value).totalQuantity)
const totalAmount = computed(() => cartSummary(items.value).totalAmount)

function changeQuantity(item, quantity) {
  items.value = updateCartQuantity(item.inventoryId, quantity)
}

function removeItem(inventoryId) {
  items.value = removeFromCart(inventoryId)
}

function clearAll() {
  clearCart()
  items.value = []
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
      gpsStatus.value = 'Đã ghi nhận vị trí giao gas'
    },
    () => {
      gpsStatus.value = 'Không lấy được vị trí, vui lòng nhập địa chỉ'
    },
    { enableHighAccuracy: true, timeout: 8000 }
  )
}

async function loadProfile() {
  if (!isLoggedIn.value) return
  try {
    const profile = await shopService.getMyProfile()
    if (profile?.address && !form.deliveryAddress) {
      form.deliveryAddress = profile.address
    }
    if (profile?.latitude) {
      form.latitude = profile.latitude
      form.longitude = profile.longitude
    }
  } catch (error) {
    // Không chặn luồng đặt hàng nếu hồ sơ chưa sẵn sàng
  }
}

async function submitOrder() {
  errorMessage.value = ''
  fieldErrors.value = {}

  if (!isLoggedIn.value) {
    router.push('/login')
    return
  }
  if (form.deliveryAddress.length < 5) {
    fieldErrors.value = { deliveryAddress: 'Địa chỉ giao gas phải từ 5 ký tự trở lên' }
    return
  }
  if (!items.value.length) {
    errorMessage.value = 'Giỏ hàng đang trống'
    return
  }

  submitting.value = true
  try {
    const payload = {
      deliveryAddress: form.deliveryAddress,
      notes: form.notes || null,
      latitude: form.latitude,
      longitude: form.longitude,
      items: items.value.map((item) => ({
        inventoryId: item.inventoryId,
        quantity: Number(item.quantity) || 1
      }))
    }
    successOrder.value = await shopService.createOrder(payload)
    clearCart()
    items.value = []
  } catch (error) {
    fieldErrors.value = error.fieldErrors || {}
    errorMessage.value = error.message || 'Không gửi được đơn hàng. Vui lòng thử lại.'
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  items.value = readCart()
  await loadProfile()
})
</script>
