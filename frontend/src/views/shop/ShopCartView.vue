<template>
  <ShopShell>
    <div class="mx-auto max-w-[1400px] px-5 py-10 sm:px-8 sm:py-14">
      <div class="flex flex-wrap items-end justify-between gap-4 border-b border-shop-line pb-8">
        <div>
          <p class="shop-eyebrow text-shop-primary">Giỏ hàng</p>
          <h1 v-reveal="{ variant: 'mask', delay: 60 }" class="shop-display mt-3 text-[clamp(2.2rem,5vw,3.6rem)] text-shop-ink">
            Đơn của bạn<span class="text-shop-primary">.</span>
          </h1>
          <p class="mt-3 text-[13px] text-shop-muted">Kiểm tra số lượng, nhập địa chỉ giao và xác nhận đơn.</p>
        </div>
        <p v-if="items.length" class="shop-num text-[13px] text-shop-faint">{{ String(totalQuantity).padStart(2, '0') }} bình trong giỏ</p>
      </div>

      <!-- Đặt hàng thành công -->
      <div v-if="successOrder" class="mt-10 overflow-hidden rounded-[2rem] bg-shop-primary p-8 text-shop-cream shadow-[var(--shop-shade)] sm:p-12">
        <span class="grid h-12 w-12 place-items-center rounded-full bg-shop-cream text-shop-primary">
          <ShopIcon name="check" size="lg" />
        </span>
        <h2 class="shop-display mt-6 text-[clamp(1.8rem,4vw,2.8rem)]">Đặt gas thành công</h2>
        <p class="mt-4 text-sm font-bold">
          Mã đơn {{ successOrder.orderCode }} · {{ formatCurrency(successOrder.totalAmount) }}
        </p>
        <p class="mt-2 max-w-xl text-[13px] leading-6 text-shop-cream/80">
          Bộ phận điều phối sẽ gọi xác nhận và phân công shipper giao trong 2 giờ.
        </p>
        <div class="mt-7 flex flex-col gap-3 sm:flex-row">
          <RouterLink
            to="/shop/orders"
            class="inline-flex items-center justify-between gap-3 rounded-full bg-shop-ink px-6 py-3 text-sm font-bold text-shop-cream transition hover:bg-[#6a2408]"
          >
            Theo dõi đơn hàng
            <span class="grid h-8 w-8 place-items-center rounded-full bg-shop-pop text-[#2b1206]">
              <ShopIcon name="arrowRight" size="sm" />
            </span>
          </RouterLink>
          <RouterLink
            to="/shop"
            class="inline-flex items-center justify-center rounded-full border border-shop-cream/40 px-6 py-3 text-sm font-bold transition hover:bg-shop-cream hover:text-shop-primary"
          >
            Tiếp tục mua gas
          </RouterLink>
        </div>
      </div>

      <!-- Giỏ trống -->
      <div v-else-if="!items.length" class="mt-10 rounded-2xl border border-dashed border-shop-line px-6 py-20 text-center">
        <span class="mx-auto grid h-14 w-14 place-items-center rounded-full border border-shop-line text-shop-primary">
          <ShopIcon name="cart" size="lg" />
        </span>
        <p class="shop-cond mt-5 text-2xl text-shop-ink">Giỏ hàng đang trống</p>
        <p class="mt-2 text-[13px] text-shop-muted">Chọn loại bình gas bạn cần, chúng tôi giao trong 2 giờ.</p>
        <RouterLink to="/shop" class="shop-pill mt-6 text-[13px]">
          Xem bảng giá gas
          <span class="shop-pill-chip"><ShopIcon name="arrowRight" size="sm" /></span>
        </RouterLink>
      </div>

      <div v-else class="mt-10 grid gap-6 lg:grid-cols-[1.55fr_1fr] lg:gap-8">
        <!-- Danh sách sản phẩm -->
        <section class="rounded-2xl border border-shop-line bg-shop-panel">
          <header class="flex items-center justify-between border-b border-shop-line px-5 py-4">
            <h2 class="shop-eyebrow text-shop-muted">Sản phẩm ({{ totalQuantity }})</h2>
            <button type="button" class="shop-eyebrow text-shop-faint transition hover:text-shop-danger" @click="clearAll">
              Xóa tất cả
            </button>
          </header>

          <ul class="divide-y divide-shop-line">
            <li v-for="item in items" :key="item.inventoryId" class="flex gap-4 p-5">
              <RouterLink
                :to="`/shop/product/${item.inventoryId}`"
                class="h-20 w-20 shrink-0 overflow-hidden rounded-xl border border-shop-line bg-shop-surface"
              >
                <img
                  :src="resolveImageUrl(item.imageUrl)"
                  :alt="item.containerType"
                  class="h-full w-full object-contain p-2"
                  @error="(e) => (e.target.src = FALLBACK_IMAGE_DARK)"
                />
              </RouterLink>

              <div class="min-w-0 flex-1">
                <div class="flex items-start justify-between gap-3">
                  <div class="min-w-0">
                    <RouterLink
                      :to="`/shop/product/${item.inventoryId}`"
                      class="shop-cond block truncate text-xl text-shop-ink transition hover:text-shop-primary"
                    >
                      {{ item.containerType }}
                    </RouterLink>
                    <p class="mt-1 text-[13px] text-shop-muted">{{ formatCurrency(item.unitPrice) }} / bình</p>
                  </div>
                  <button
                    type="button"
                    class="shrink-0 text-shop-faint transition hover:text-shop-danger"
                    aria-label="Xóa sản phẩm"
                    @click="removeItem(item.inventoryId)"
                  >
                    <ShopIcon name="trash" size="sm" />
                  </button>
                </div>

                <div class="mt-4 flex flex-wrap items-center justify-between gap-3">
                  <div class="flex items-center rounded-full border border-shop-line bg-shop-surface">
                    <button
                      type="button"
                      class="grid h-8 w-8 place-items-center rounded-full text-shop-ink transition hover:text-shop-primary"
                      aria-label="Giảm"
                      @click="changeQuantity(item, item.quantity - 1)"
                    >
                      <ShopIcon name="minus" size="sm" />
                    </button>
                    <span class="w-9 text-center text-sm font-bold text-shop-ink">{{ item.quantity }}</span>
                    <button
                      type="button"
                      class="grid h-8 w-8 place-items-center rounded-full text-shop-ink transition hover:text-shop-primary"
                      aria-label="Tăng"
                      @click="changeQuantity(item, item.quantity + 1)"
                    >
                      <ShopIcon name="plus" size="sm" />
                    </button>
                  </div>
                  <p class="shop-display text-xl text-shop-ink">{{ formatCurrency(item.quantity * item.unitPrice) }}</p>
                </div>
              </div>
            </li>
          </ul>
        </section>

        <!-- Thông tin giao gas + tóm tắt -->
        <section class="space-y-5 lg:sticky lg:top-28 lg:self-start">
          <div class="rounded-2xl border border-shop-line bg-shop-panel p-5 sm:p-6">
            <h2 class="shop-eyebrow text-shop-muted">Thông tin giao gas</h2>

            <div v-if="!isLoggedIn" class="mt-4 rounded-xl border border-shop-accent/40 bg-shop-accent-soft px-4 py-3 text-[13px] text-shop-accent">
              Vui lòng đăng nhập bằng tài khoản khách hàng để đặt gas.
              <RouterLink to="/login" class="ml-1 font-bold underline">Đăng nhập ngay</RouterLink>
            </div>

            <div class="mt-5 space-y-4">
              <div>
                <label for="address" class="shop-label">
                  Địa chỉ giao gas <span class="text-shop-accent">*</span>
                </label>
                <textarea
                  id="address"
                  v-model.trim="form.deliveryAddress"
                  rows="3"
                  placeholder="Số nhà, đường, phường/xã, quận/huyện…"
                  class="shop-input mt-2"
                ></textarea>
                <p v-if="fieldErrors.deliveryAddress" class="mt-1.5 text-xs font-medium text-shop-danger">{{ fieldErrors.deliveryAddress }}</p>
                <button
                  type="button"
                  class="mt-2.5 inline-flex items-center gap-1.5 text-xs font-semibold text-shop-primary transition hover:opacity-80"
                  @click="useCurrentLocation"
                >
                  <ShopIcon name="mapPin" size="sm" />
                  {{ gpsStatus || 'Lấy vị trí hiện tại để shipper dẫn đường' }}
                </button>
              </div>

              <div>
                <label for="notes" class="shop-label">Ghi chú cho shipper</label>
                <textarea
                  id="notes"
                  v-model.trim="form.notes"
                  rows="2"
                  placeholder="Ví dụ: gọi trước khi tới, giao qua cổng phụ…"
                  class="shop-input mt-2"
                ></textarea>
              </div>
            </div>
          </div>

          <!-- Tóm tắt thanh toán -->
          <div class="rounded-2xl border border-shop-line bg-shop-panel p-5 sm:p-6">
            <h2 class="shop-eyebrow text-shop-muted">Tóm tắt đơn</h2>
            <dl class="mt-5 space-y-3 text-[13px]">
              <div class="flex justify-between text-shop-muted">
                <dt>Số lượng bình</dt>
                <dd class="font-semibold text-shop-ink">{{ totalQuantity }} bình</dd>
              </div>
              <div class="flex justify-between text-shop-muted">
                <dt>Phí giao hàng</dt>
                <dd class="font-semibold text-shop-primary">Miễn phí</dd>
              </div>
              <div class="flex items-end justify-between gap-3 border-t border-shop-line pt-4">
                <dt class="shop-label">Tổng thanh toán</dt>
                <dd class="shop-display text-2xl text-shop-ink">{{ formatCurrency(totalAmount) }}</dd>
              </div>
            </dl>
            <p class="mt-3 text-[11px] leading-5 text-shop-faint">
              Thanh toán trực tiếp cho shipper khi nhận gas. Giá có thể thay đổi nếu kho cập nhật trước lúc giao.
            </p>

            <div v-if="errorMessage" class="mt-3 rounded-xl border border-shop-danger/40 bg-shop-accent-soft px-3 py-2 text-xs font-medium text-shop-danger">
              {{ errorMessage }}
            </div>

            <button
              type="button"
              class="shop-pill mt-5 w-full text-sm"
              :disabled="submitting || !isLoggedIn"
              @click="submitOrder"
            >
              {{ submitting ? 'Đang gửi đơn…' : 'Xác nhận đặt gas' }}
              <span class="shop-pill-chip"><ShopIcon name="check" size="sm" /></span>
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
  FALLBACK_IMAGE_DARK,
  formatCurrency,
  readCart,
  removeFromCart,
  resolveImageUrl,
  updateCartQuantity
} from '../../utils/shop.js'

const router = useRouter()

const items = ref(readCart())
const isLoggedIn = computed(() => checkLoggedIn())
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
