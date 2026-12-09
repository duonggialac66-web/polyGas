<template>
  <ShopShell>
    <div class="mx-auto max-w-[1400px] px-4 py-8 sm:px-8 sm:py-10">
      <!-- Breadcrumb -->
      <nav class="shop-eyebrow flex items-center gap-2 text-slate-500" aria-label="Breadcrumb">
        <RouterLink to="/shop" class="transition hover:text-[#c2410c]">Trang chủ</RouterLink>
        <span>/</span>
        <span class="text-[#0b0f17]">{{ product?.containerType || 'Chi tiết sản phẩm' }}</span>
      </nav>

      <div v-if="loading" class="mt-8 grid gap-8 lg:grid-cols-2">
        <div class="aspect-square animate-pulse rounded-[4px] border-2 border-[#0b0f17] bg-white"></div>
        <div class="space-y-4">
          <div class="h-10 w-2/3 animate-pulse rounded bg-slate-200"></div>
          <div class="h-8 w-1/3 animate-pulse rounded bg-slate-200"></div>
          <div class="h-28 animate-pulse rounded bg-slate-200"></div>
        </div>
      </div>

      <div v-else-if="error" class="mt-8 rounded-[4px] border-2 border-red-300 bg-red-50 px-5 py-4 text-sm font-bold text-[#b91c1c]">
        {{ error }}
        <RouterLink to="/shop" class="ml-2 underline">Về trang chủ</RouterLink>
      </div>

      <template v-else-if="product">
        <div class="mt-8 space-y-10">
          <!-- Bộ chuyển chế độ Sân khấu 3D / Ảnh thực tế -->
          <div class="flex flex-wrap items-center justify-between gap-4 border-b-2 border-[#0b0f17] pb-4">
            <div class="flex gap-2">
              <button
                type="button"
                class="rounded-[3px] border-2 px-4 py-2 font-studio text-xs font-bold uppercase tracking-wider transition"
                :class="viewMode === '3d' ? 'border-[#0b0f17] bg-[#0b0f17] text-[#f37021]' : 'border-slate-300 bg-white text-[#0b0f17]'"
                @click="viewMode = '3d'"
              >
                Mô hình 3D xoay 360°
              </button>
              <button
                type="button"
                class="rounded-[3px] border-2 px-4 py-2 font-studio text-xs font-bold uppercase tracking-wider transition"
                :class="viewMode === 'photo' ? 'border-[#0b0f17] bg-[#0b0f17] text-[#f37021]' : 'border-slate-300 bg-white text-[#0b0f17]'"
                @click="viewMode = 'photo'"
              >
                Ảnh chụp thực tế
              </button>
            </div>
            <span class="shop-eyebrow text-slate-600">
              Mã kho: {{ String(product.inventoryId).slice(0, 8) }}
            </span>
          </div>

          <div v-if="viewMode === '3d'">
            <ProductCarousel3D
              :products="[product]"
              :single-mode="true"
              @add="addAndStay"
            />
          </div>

          <div v-else class="grid gap-8 lg:grid-cols-2 lg:gap-12">
            <!-- Sân khấu ảnh chụp -->
            <div class="relative overflow-hidden rounded-[6px] border-2 border-[#0b0f17] bg-white shadow-[var(--shop-shade)]">
              <div class="relative aspect-square bg-[radial-gradient(circle_at_50%_42%,rgba(243,112,33,0.18),transparent_64%)]">
                <img
                  :src="imageSrc"
                  :alt="`Bình gas ${product.containerType}`"
                  class="h-full w-full object-contain p-8 drop-shadow-[0_24px_36px_rgba(11,15,23,0.28)]"
                  @error="imageSrc = FALLBACK_IMAGE_DARK"
                />
                <span
                  class="shop-eyebrow absolute right-5 top-5 flex items-center gap-2 rounded-[2px] border border-[#0b0f17] bg-[#0b0f17] px-3 py-1"
                  :class="product.inStock ? 'text-emerald-300' : 'text-red-300'"
                >
                  <span class="h-1.5 w-1.5 bg-current"></span>
                  {{ product.inStock ? 'Sẵn kho' : 'Hết hàng' }}
                </span>
              </div>

              <div class="grid gap-px border-t-2 border-[#0b0f17] bg-slate-200 sm:grid-cols-3">
                <div v-for="badge in badges" :key="badge.label" class="bg-white px-4 py-4 text-center">
                  <ShopIcon :name="badge.icon" size="md" class="mx-auto text-[#c2410c]" />
                  <p class="shop-eyebrow mt-2.5 leading-4 text-slate-700">{{ badge.label }}</p>
                </div>
              </div>
            </div>

            <!-- Thông tin & đặt hàng -->
            <div>
              <div class="flex flex-wrap items-center gap-2">
                <span
                  class="shop-eyebrow rounded-[2px] border-2 px-3 py-1"
                  :class="product.inStock ? 'border-[#0b0f17] bg-emerald-50 text-emerald-800' : 'border-red-300 bg-red-50 text-[#b91c1c]'"
                >
                  {{ product.inStock ? `Còn ${product.availableFullQuantity} bình sẵn kho` : 'Tạm hết hàng' }}
                </span>
                <span v-if="hasCustomerPrice" class="shop-eyebrow rounded-[2px] bg-[#0056a8] px-3 py-1 text-white">
                  Giá riêng tài khoản của bạn
                </span>
              </div>

              <h1 v-reveal="{ variant: 'mask', delay: 60 }" class="shop-display mt-5 text-[clamp(2rem,4.5vw,3.2rem)] text-[#0b0f17]">
                {{ product.containerType }}
              </h1>
              <p class="mt-4 max-w-xl text-sm leading-7 text-slate-600">
                {{ product.description || 'Bình gas chính hãng, đã kiểm định an toàn, giao tận nơi trong 2 giờ.' }}
              </p>
            </div>
          </div>

          <!-- Bảng đặt số lượng + thông số kỹ thuật -->
          <div class="grid gap-8 lg:grid-cols-2">
            <div class="rounded-[6px] border-2 border-[#0b0f17] bg-white p-6 shadow-[4px_4px_0_#f37021]">
              <p class="shop-eyebrow text-[#c2410c]">Đặt mua nhanh</p>
              <div class="mt-2 flex flex-wrap items-baseline gap-3">
                <p class="font-studio text-3xl font-bold tabular-nums text-[#c2410c]">
                  {{ formatCurrency(product.effectivePrice) }}
                </p>
                <p v-if="hasCustomerPrice" class="font-studio text-sm text-slate-500 line-through">
                  {{ formatCurrency(product.defaultMinPrice) }}
                </p>
              </div>
              <p class="shop-eyebrow mt-1.5 text-slate-600">Giá đã gồm VAT • Đổi vỏ tại cửa hàng hoặc tận bếp</p>

              <div class="mt-5 flex flex-wrap items-center gap-4">
                <span class="shop-label">Số lượng</span>
                <div class="flex items-center rounded-[4px] border-2 border-[#0b0f17] bg-[#f8fafc]">
                  <button
                    type="button"
                    class="grid h-10 w-10 place-items-center text-[#0b0f17] transition hover:bg-[#f37021] disabled:opacity-40"
                    :disabled="quantity <= 1"
                    aria-label="Giảm số lượng"
                    @click="quantity = Math.max(1, quantity - 1)"
                  >
                    <ShopIcon name="minus" size="sm" />
                  </button>
                  <input
                    v-model.number="quantity"
                    type="number"
                    min="1"
                    :max="maxQuantity"
                    class="h-10 w-14 border-x-2 border-[#0b0f17] bg-white text-center font-studio text-sm font-bold text-[#0b0f17] focus:outline-none"
                    aria-label="Số lượng bình"
                    @blur="normalizeQuantity"
                  />
                  <button
                    type="button"
                    class="grid h-10 w-10 place-items-center text-[#0b0f17] transition hover:bg-[#f37021] disabled:opacity-40"
                    :disabled="quantity >= maxQuantity"
                    aria-label="Tăng số lượng"
                    @click="quantity = Math.min(maxQuantity, quantity + 1)"
                  >
                    <ShopIcon name="plus" size="sm" />
                  </button>
                </div>
                <p class="text-sm text-slate-700">
                  Tạm tính:
                  <strong class="ml-1 font-studio font-bold text-[#0b0f17]">{{ formatCurrency(quantity * Number(product.effectivePrice || 0)) }}</strong>
                </p>
              </div>

              <div class="mt-6 flex flex-col gap-3 sm:flex-row">
                <button
                  type="button"
                  class="shop-pill shop-pill--orange flex-1 text-xs"
                  :disabled="!product.inStock"
                  @click="addAndStay"
                >
                  <span>Thêm vào giỏ</span>
                  <span class="shop-pill-chip"><ShopIcon name="cart" size="sm" /></span>
                </button>
                <button
                  type="button"
                  class="shop-pill flex-1 text-xs"
                  :disabled="!product.inStock"
                  @click="addAndCheckout"
                >
                  <span>Đặt ngay</span>
                  <span class="shop-pill-chip"><ShopIcon name="arrowRight" size="sm" /></span>
                </button>
              </div>

              <p v-if="addedMessage" class="mt-3 flex items-center gap-1.5 text-xs font-bold text-emerald-700">
                <ShopIcon name="check" size="sm" />
                {{ addedMessage }}
              </p>
            </div>

            <div class="rounded-[6px] border-2 border-[#0b0f17] bg-white p-6">
              <p class="shop-eyebrow text-[#c2410c]">Thông số kỹ thuật</p>
              <dl class="mt-4 divide-y divide-slate-200 border-t border-slate-200">
                <div v-for="row in specs" :key="row.label" class="flex items-start justify-between gap-4 py-3.5">
                  <dt class="shop-eyebrow text-slate-500">{{ row.label }}</dt>
                  <dd class="text-right text-[13px] font-bold text-[#0b0f17]">{{ row.value }}</dd>
                </div>
              </dl>
            </div>
          </div>
        </div>

        <!-- Sản phẩm khác -->
        <section v-if="relatedProducts.length" class="mt-16 border-t-2 border-[#0b0f17] pt-10">
          <p class="shop-eyebrow text-[#c2410c]">CÙNG HỆ THỐNG KHO</p>
          <h2 class="shop-display mt-2 text-[clamp(1.6rem,3vw,2.4rem)] text-[#0b0f17]">Các loại bình gas khác</h2>
          <div v-reveal class="mt-6 grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
            <ProductCard v-for="item in relatedProducts" :key="item.inventoryId" :product="item" @add="handleAddRelated" />
          </div>
        </section>
      </template>
    </div>
  </ShopShell>
</template>

<script setup>
import { computed, defineAsyncComponent, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ProductCard from '../../components/shop/ProductCard.vue'
const ProductCarousel3D = defineAsyncComponent(() => import('../../components/shop/ProductCarousel3D.vue'))
import ShopIcon from '../../components/shop/ShopIcon.vue'
import ShopShell from '../../components/shop/ShopShell.vue'
import shopService from '../../services/shopService.js'
import { addToCart, FALLBACK_IMAGE_DARK, formatCurrency, resolveImageUrl } from '../../utils/shop.js'

const route = useRoute()
const router = useRouter()

const product = ref(null)
const relatedProducts = ref([])
const loading = ref(true)
const error = ref('')
const quantity = ref(1)
const imageSrc = ref(FALLBACK_IMAGE_DARK)
const addedMessage = ref('')
const viewMode = ref('3d')

const badges = [
  { icon: 'shield', label: 'Kiểm định an toàn' },
  { icon: 'truck', label: 'Giao 15–30 phút' },
  { icon: 'check', label: 'Đổi vỏ tận nơi' }
]

const maxQuantity = computed(() => Math.max(1, Number(product.value?.availableFullQuantity) || 1))

const hasCustomerPrice = computed(
  () =>
    Number(product.value?.customerPrice || 0) > 0 &&
    Number(product.value?.customerPrice) !== Number(product.value?.defaultMinPrice)
)

const specs = computed(() => [
  { label: 'Loại sản phẩm', value: product.value?.containerType || '—' },
  { label: 'Tồn kho hiện tại', value: `${product.value?.availableFullQuantity || 0} bình` },
  { label: 'Giá niêm yết', value: formatCurrency(product.value?.defaultMinPrice) },
  { label: 'Giá áp dụng cho bạn', value: formatCurrency(product.value?.effectivePrice) },
  { label: 'Cập nhật gần nhất', value: formatDateTimeSafe(product.value?.updatedAt) }
])

function formatDateTimeSafe(value) {
  if (!value) return '—'
  const date = new Date(value)
  return Number.isNaN(date.getTime()) ? '—' : date.toLocaleString('vi-VN')
}

async function loadProduct() {
  loading.value = true
  error.value = ''
  try {
    product.value = await shopService.getCatalogItem(route.params.id)
    imageSrc.value = resolveImageUrl(product.value?.imageUrl)
    quantity.value = 1

    const catalog = await shopService.getCatalog()
    relatedProducts.value = catalog
      .filter((item) => item.inventoryId !== product.value.inventoryId)
      .slice(0, 4)
  } catch (err) {
    error.value = err.message || 'Không tải được thông tin sản phẩm.'
  } finally {
    loading.value = false
  }
}

function normalizeQuantity() {
  const value = Number(quantity.value) || 1
  quantity.value = Math.min(Math.max(1, value), maxQuantity.value)
}

function addAndStay() {
  if (!product.value) return
  addToCart(product.value, quantity.value)
  addedMessage.value = `Đã thêm ${quantity.value} bình vào giỏ hàng`
  setTimeout(() => {
    addedMessage.value = ''
  }, 2400)
}

function addAndCheckout() {
  if (!product.value) return
  addToCart(product.value, quantity.value)
  router.push('/shop/cart')
}

function handleAddRelated(item) {
  addToCart(item, 1)
  addedMessage.value = `Đã thêm ${item.containerType} vào giỏ`
  setTimeout(() => {
    addedMessage.value = ''
  }, 2400)
}

watch(
  () => route.params.id,
  () => {
    if (route.name === 'ShopProduct') loadProduct()
  }
)

onMounted(loadProduct)
</script>
