<template>
  <ShopShell>
    <div class="mx-auto max-w-7xl px-4 py-8 sm:px-6 lg:px-8">
      <!-- Breadcrumb -->
      <nav class="flex items-center gap-2 text-xs font-medium text-shop-muted" aria-label="Breadcrumb">
        <RouterLink to="/shop" class="hover:text-shop-primary">Trang chủ</RouterLink>
        <span>/</span>
        <span class="text-shop-ink">{{ product?.containerType || 'Chi tiết sản phẩm' }}</span>
      </nav>

      <div v-if="loading" class="mt-6 grid gap-8 lg:grid-cols-2">
        <div class="aspect-square animate-pulse rounded-3xl border border-shop-line bg-white"></div>
        <div class="space-y-4">
          <div class="h-8 w-2/3 animate-pulse rounded bg-white"></div>
          <div class="h-6 w-1/3 animate-pulse rounded bg-white"></div>
          <div class="h-24 animate-pulse rounded bg-white"></div>
        </div>
      </div>

      <div v-else-if="error" class="mt-8 rounded-2xl border border-rose-200 bg-rose-50 px-5 py-4 text-sm text-rose-700">
        {{ error }}
        <RouterLink to="/shop" class="ml-2 font-bold underline">Về trang chủ</RouterLink>
      </div>

      <template v-else-if="product">
        <div class="mt-6 grid gap-8 lg:grid-cols-2 lg:gap-12">
          <!-- Ảnh -->
          <div class="rounded-3xl border border-shop-line bg-white p-6">
            <div class="aspect-square overflow-hidden rounded-2xl bg-shop-surface">
              <img
                :src="imageSrc"
                :alt="`Bình gas ${product.containerType}`"
                class="h-full w-full object-contain p-6"
                @error="imageSrc = FALLBACK_IMAGE"
              />
            </div>

            <div class="mt-5 grid grid-cols-3 gap-3 text-center">
              <div v-for="badge in badges" :key="badge.label" class="rounded-xl bg-shop-canvas px-2 py-3">
                <ShopIcon :name="badge.icon" size="md" class="mx-auto text-shop-primary" />
                <p class="mt-1.5 text-[11px] font-semibold leading-4 text-shop-muted">{{ badge.label }}</p>
              </div>
            </div>
          </div>

          <!-- Thông tin -->
          <div>
            <div class="flex flex-wrap items-center gap-2">
              <span
                class="rounded-full px-2.5 py-1 text-[11px] font-bold ring-1"
                :class="product.inStock ? 'bg-emerald-50 text-shop-success ring-emerald-200' : 'bg-rose-50 text-shop-danger ring-rose-200'"
              >
                {{ product.inStock ? `Còn ${product.availableFullQuantity} bình sẵn kho` : 'Tạm hết hàng' }}
              </span>
              <span v-if="hasCustomerPrice" class="rounded-full bg-shop-accent-soft px-2.5 py-1 text-[11px] font-bold text-shop-accent-dark">
                Giá riêng cho tài khoản của bạn
              </span>
            </div>

            <h1 class="mt-3 text-3xl font-extrabold leading-tight tracking-tight text-shop-ink">
              {{ product.containerType }}
            </h1>
            <p class="mt-3 text-sm leading-6 text-shop-muted">
              {{ product.description || 'Bình gas chính hãng, đã kiểm định an toàn, giao tận nơi trong 2 giờ.' }}
            </p>

            <div class="mt-6 rounded-2xl border border-shop-line bg-white p-5">
              <div class="flex items-end gap-3">
                <p class="text-3xl font-extrabold tracking-tight text-shop-primary">{{ formatCurrency(product.effectivePrice) }}</p>
                <p v-if="hasCustomerPrice" class="pb-1 text-sm font-medium text-shop-muted line-through">
                  {{ formatCurrency(product.defaultMinPrice) }}
                </p>
              </div>
              <p class="mt-1 text-xs font-medium text-shop-muted">Giá đã bao gồm VAT · Cọc vỏ thu đổi khi giao gas</p>

              <!-- Số lượng -->
              <div class="mt-5 flex items-center gap-3">
                <span class="text-sm font-semibold text-shop-ink">Số lượng</span>
                <div class="flex items-center rounded-xl border border-shop-line">
                  <button
                    type="button"
                    class="grid h-10 w-10 place-items-center text-shop-ink transition hover:text-shop-primary disabled:text-slate-300"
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
                    class="h-10 w-14 border-x border-shop-line bg-white text-center text-sm font-bold text-shop-ink focus:outline-none"
                    aria-label="Số lượng bình"
                    @blur="normalizeQuantity"
                  />
                  <button
                    type="button"
                    class="grid h-10 w-10 place-items-center text-shop-ink transition hover:text-shop-primary disabled:text-slate-300"
                    :disabled="quantity >= maxQuantity"
                    aria-label="Tăng số lượng"
                    @click="quantity = Math.min(maxQuantity, quantity + 1)"
                  >
                    <ShopIcon name="plus" size="sm" />
                  </button>
                </div>
                <p class="text-sm text-shop-muted">
                  Tạm tính:
                  <strong class="font-bold text-shop-ink">{{ formatCurrency(quantity * Number(product.effectivePrice || 0)) }}</strong>
                </p>
              </div>

              <div class="mt-5 flex flex-col gap-2.5 sm:flex-row">
                <button
                  type="button"
                  class="flex flex-1 items-center justify-center gap-2 rounded-xl bg-shop-primary px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-primary-dark disabled:cursor-not-allowed disabled:bg-slate-300"
                  :disabled="!product.inStock"
                  @click="addAndStay"
                >
                  <ShopIcon name="cart" size="sm" />
                  Thêm vào giỏ
                </button>
                <button
                  type="button"
                  class="flex flex-1 items-center justify-center gap-2 rounded-xl bg-shop-accent px-5 py-3 text-sm font-bold text-white transition hover:bg-shop-accent-dark disabled:cursor-not-allowed disabled:bg-slate-300"
                  :disabled="!product.inStock"
                  @click="addAndCheckout"
                >
                  Đặt ngay
                  <ShopIcon name="arrowRight" size="sm" />
                </button>
              </div>

              <p v-if="addedMessage" class="mt-3 flex items-center gap-1.5 text-xs font-semibold text-shop-success">
                <ShopIcon name="check" size="sm" />
                {{ addedMessage }}
              </p>
            </div>

            <!-- Chi tiết kỹ thuật -->
            <dl class="mt-6 divide-y divide-shop-line rounded-2xl border border-shop-line bg-white">
              <div v-for="row in specs" :key="row.label" class="flex items-start justify-between gap-4 px-5 py-3.5">
                <dt class="text-sm text-shop-muted">{{ row.label }}</dt>
                <dd class="text-right text-sm font-semibold text-shop-ink">{{ row.value }}</dd>
              </div>
            </dl>
          </div>
        </div>

        <!-- Sản phẩm khác -->
        <section v-if="relatedProducts.length" class="mt-14">
          <h2 class="text-xl font-extrabold tracking-tight text-shop-ink">Các loại bình khác</h2>
          <div class="mt-5 grid gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
            <ProductCard v-for="item in relatedProducts" :key="item.inventoryId" :product="item" @add="handleAddRelated" />
          </div>
        </section>
      </template>
    </div>
  </ShopShell>
</template>

<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ProductCard from '../../components/shop/ProductCard.vue'
import ShopIcon from '../../components/shop/ShopIcon.vue'
import ShopShell from '../../components/shop/ShopShell.vue'
import shopService from '../../services/shopService.js'
import { addToCart, FALLBACK_IMAGE, formatCurrency, resolveImageUrl } from '../../utils/shop.js'

const route = useRoute()
const router = useRouter()

const product = ref(null)
const relatedProducts = ref([])
const loading = ref(true)
const error = ref('')
const quantity = ref(1)
const imageSrc = ref(FALLBACK_IMAGE)
const addedMessage = ref('')

const badges = [
  { icon: 'shield', label: 'Kiểm định an toàn' },
  { icon: 'truck', label: 'Giao trong 2 giờ' },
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
  addToCart(product.value, quantity.value)
  addedMessage.value = `Đã thêm ${quantity.value} bình vào giỏ hàng`
  setTimeout(() => {
    addedMessage.value = ''
  }, 2400)
}

function addAndCheckout() {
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
