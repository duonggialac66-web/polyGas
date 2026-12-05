<template>
  <ShopShell>
    <!-- ===== HERO ===== -->
    <section class="relative overflow-hidden border-b border-shop-line bg-gradient-to-b from-shop-surface to-white">
      <div class="mx-auto grid max-w-7xl items-center gap-10 px-4 py-12 sm:px-6 lg:grid-cols-2 lg:gap-16 lg:py-16 lg:px-8">
        <div>
          <span class="inline-flex items-center gap-2 rounded-full bg-white px-3 py-1.5 text-xs font-bold text-shop-primary ring-1 ring-shop-line-strong">
            <ShopIcon name="spark" size="sm" />
            Giao gas trong 2 giờ · Đổi vỏ tận nơi
          </span>

          <h1 class="mt-5 text-4xl font-extrabold leading-[1.1] tracking-tight text-shop-ink sm:text-5xl">
            Đặt gas online,
            <span class="text-shop-primary">giao tận bếp</span>
          </h1>
          <p class="mt-4 max-w-xl text-base leading-7 text-shop-muted">
            Bình gas chính hãng đã kiểm định, giá niêm yết rõ ràng, theo dõi đơn hàng theo thời gian thực.
            Đặt một lần, shipper liên hệ trước khi tới.
          </p>

          <div class="mt-7 flex flex-wrap items-center gap-3">
            <a
              href="#catalog"
              class="flex items-center gap-2 rounded-xl bg-shop-primary px-5 py-3 text-sm font-bold text-white shadow-sm transition hover:bg-shop-primary-dark"
            >
              Xem bảng giá gas
              <ShopIcon name="arrowRight" size="sm" />
            </a>
            <a
              href="tel:19006868"
              class="flex items-center gap-2 rounded-xl border border-shop-line bg-white px-5 py-3 text-sm font-bold text-shop-ink transition hover:border-shop-primary hover:text-shop-primary"
            >
              <ShopIcon name="phone" size="sm" />
              Gọi 1900 6868
            </a>
          </div>

          <dl class="mt-9 grid max-w-lg grid-cols-3 gap-4">
            <div v-for="stat in stats" :key="stat.label">
              <dt class="text-2xl font-extrabold tracking-tight text-shop-ink">{{ stat.value }}</dt>
              <dd class="mt-1 text-xs font-medium leading-5 text-shop-muted">{{ stat.label }}</dd>
            </div>
          </dl>
        </div>

        <!-- Ảnh sản phẩm nổi bật -->
        <div class="relative">
          <div class="absolute inset-x-6 bottom-4 h-32 rounded-full bg-shop-primary/10 blur-2xl"></div>
          <div class="relative rounded-3xl border border-shop-line bg-white p-5 shadow-sm">
            <div v-if="featured" class="flex items-center gap-5">
              <div class="h-40 w-40 shrink-0 overflow-hidden rounded-2xl bg-shop-surface">
                <img
                  :src="resolveImageUrl(featured.imageUrl)"
                  :alt="featured.containerType"
                  class="h-full w-full object-contain p-2"
                  @error="(e) => (e.target.src = FALLBACK_IMAGE)"
                />
              </div>
              <div class="min-w-0">
                <p class="text-[11px] font-bold uppercase tracking-wider text-shop-accent">Bán chạy nhất</p>
                <p class="mt-1 truncate text-lg font-extrabold text-shop-ink">{{ featured.containerType }}</p>
                <p class="mt-1 line-clamp-2 text-sm text-shop-muted">{{ featured.description }}</p>
                <p class="mt-3 text-2xl font-extrabold tracking-tight text-shop-primary">
                  {{ formatCurrency(featured.effectivePrice) }}
                </p>
                <button
                  type="button"
                  class="mt-3 inline-flex items-center gap-1.5 rounded-lg bg-shop-accent px-3.5 py-2 text-xs font-bold text-white transition hover:bg-shop-accent-dark"
                  @click="handleAdd(featured)"
                >
                  <ShopIcon name="plus" size="sm" />
                  Thêm vào giỏ
                </button>
              </div>
            </div>
            <div v-else class="flex h-[190px] items-center justify-center text-sm text-shop-muted">
              Đang tải sản phẩm nổi bật…
            </div>
          </div>
        </div>
      </div>
    </section>

    <!-- ===== CAM KẾT ===== -->
    <section class="border-b border-shop-line bg-white">
      <div class="mx-auto grid max-w-7xl gap-4 px-4 py-6 sm:grid-cols-2 sm:px-6 lg:grid-cols-4 lg:px-8">
        <div v-for="item in commitments" :key="item.title" class="flex items-start gap-3">
          <span class="grid h-10 w-10 shrink-0 place-items-center rounded-xl bg-shop-primary-soft text-shop-primary">
            <ShopIcon :name="item.icon" size="md" />
          </span>
          <div>
            <p class="text-sm font-bold text-shop-ink">{{ item.title }}</p>
            <p class="text-xs leading-5 text-shop-muted">{{ item.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- ===== CATALOG ===== -->
    <section id="catalog" class="mx-auto max-w-7xl px-4 py-12 sm:px-6 lg:px-8">
      <div class="flex flex-wrap items-end justify-between gap-4">
        <div>
          <h2 class="text-2xl font-extrabold tracking-tight text-shop-ink sm:text-3xl">Bảng giá gas hôm nay</h2>
          <p class="mt-2 text-sm text-shop-muted">
            {{ loading ? 'Đang tải sản phẩm…' : `${filteredProducts.length} sản phẩm · giá cập nhật từ hệ thống kho` }}
          </p>
        </div>

        <div class="flex flex-wrap items-center gap-2">
          <button
            v-for="category in categories"
            :key="category.value"
            type="button"
            class="rounded-full px-3.5 py-2 text-sm font-semibold ring-1 transition"
            :class="activeCategory === category.value
              ? 'bg-shop-primary text-white ring-shop-primary'
              : 'bg-white text-shop-muted ring-shop-line hover:text-shop-primary hover:ring-shop-primary'"
            @click="activeCategory = category.value"
          >
            {{ category.label }}
          </button>
        </div>
      </div>

      <!-- Tìm kiếm trên mobile -->
      <form class="mt-6 flex items-center gap-2 rounded-xl border border-shop-line bg-white px-3 py-2.5 focus-within:border-shop-primary md:hidden" @submit.prevent="applySearch">
        <ShopIcon name="search" size="sm" class="text-shop-muted" />
        <input
          v-model="searchInput"
          type="search"
          placeholder="Tìm bình gas, lon mini…"
          class="w-full bg-transparent text-sm focus:outline-none"
          aria-label="Tìm sản phẩm"
        />
        <button type="submit" class="text-sm font-bold text-shop-primary">Tìm</button>
      </form>

      <div v-if="searchKeyword" class="mt-4 flex items-center gap-2 text-sm text-shop-muted">
        <span>Kết quả cho “<strong class="text-shop-ink">{{ searchKeyword }}</strong>”</span>
        <button type="button" class="inline-flex items-center gap-1 rounded-full bg-white px-2.5 py-1 text-xs font-semibold text-shop-primary ring-1 ring-shop-line" @click="clearSearch">
          <ShopIcon name="close" size="sm" /> Xóa lọc
        </button>
      </div>

      <div v-if="error" class="mt-6 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm text-rose-700">
        {{ error }}
      </div>

      <!-- Skeleton -->
      <div v-if="loading" class="mt-6 grid gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        <div v-for="n in 4" :key="n" class="h-[390px] animate-pulse rounded-2xl border border-shop-line bg-white"></div>
      </div>

      <!-- Grid sản phẩm -->
      <div v-else-if="filteredProducts.length" class="mt-6 grid gap-5 sm:grid-cols-2 lg:grid-cols-3 xl:grid-cols-4">
        <ProductCard v-for="product in filteredProducts" :key="product.inventoryId" :product="product" @add="handleAdd" />
      </div>

      <div v-else class="mt-6 rounded-2xl border border-dashed border-shop-line bg-white px-6 py-16 text-center">
        <p class="text-base font-bold text-shop-ink">Không tìm thấy sản phẩm phù hợp</p>
        <p class="mt-2 text-sm text-shop-muted">Thử từ khóa khác hoặc gọi 1900 6868 để được tư vấn.</p>
      </div>
    </section>

    <!-- ===== HƯỚNG DẪN ĐẶT HÀNG ===== -->
    <section class="border-t border-shop-line bg-white">
      <div class="mx-auto max-w-7xl px-4 py-14 sm:px-6 lg:px-8">
        <h2 class="text-2xl font-extrabold tracking-tight text-shop-ink">Đặt gas chỉ 3 bước</h2>
        <div class="mt-8 grid gap-6 md:grid-cols-3">
          <div v-for="(step, index) in steps" :key="step.title" class="relative rounded-2xl border border-shop-line bg-shop-canvas p-6">
            <span class="grid h-9 w-9 place-items-center rounded-full bg-shop-primary text-sm font-extrabold text-white">
              {{ index + 1 }}
            </span>
            <p class="mt-4 text-base font-bold text-shop-ink">{{ step.title }}</p>
            <p class="mt-2 text-sm leading-6 text-shop-muted">{{ step.desc }}</p>
          </div>
        </div>
      </div>
    </section>

    <!-- Toast -->
    <transition name="toast">
      <div
        v-if="toastMessage"
        class="fixed bottom-6 left-1/2 z-50 -translate-x-1/2 rounded-xl bg-shop-ink px-5 py-3 text-sm font-semibold text-white shadow-lg"
        role="status"
      >
        <span class="flex items-center gap-2">
          <ShopIcon name="check" size="sm" class="text-shop-success" />
          {{ toastMessage }}
        </span>
      </div>
    </transition>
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

const products = ref([])
const loading = ref(true)
const error = ref('')
const activeCategory = ref('all')
const searchInput = ref(route.query.q || '')
const searchKeyword = ref(route.query.q || '')
const toastMessage = ref('')
let toastTimer = null

const categories = [
  { value: 'all', label: 'Tất cả' },
  { value: 'household', label: 'Dân dụng 12kg' },
  { value: 'industrial', label: 'Công nghiệp 45kg' },
  { value: 'mini', label: 'Lon mini' }
]

const stats = [
  { value: '2h', label: 'Giao trong nội thành' },
  { value: '100%', label: 'Bình đã kiểm định' },
  { value: '24/7', label: 'Đặt hàng online' }
]

const commitments = [
  { icon: 'truck', title: 'Giao nhanh 2 giờ', desc: 'Shipper gọi trước khi giao, đúng hẹn' },
  { icon: 'shield', title: 'An toàn tuyệt đối', desc: 'Bình gas có tem kiểm định định kỳ' },
  { icon: 'clock', title: 'Đặt hàng 24/7', desc: 'Đặt online, xác nhận qua điện thoại' },
  { icon: 'check', title: 'Giá minh bạch', desc: 'Giá niêm yết, không phụ phí ẩn' }
]

const steps = [
  { title: 'Chọn bình gas', desc: 'Xem giá và tồn kho theo thời gian thực cho từng loại bình.' },
  { title: 'Đặt hàng', desc: 'Nhập địa chỉ giao, ghi chú và xác nhận đơn trong 30 giây.' },
  { title: 'Nhận gas tại nhà', desc: 'Shipper giao gas, thu vỏ rỗng và thu tiền tận nơi.' }
]

const featured = computed(() => products.value.find((item) => item.inStock) || products.value[0] || null)

const filteredProducts = computed(() => {
  const keyword = searchKeyword.value.trim().toLowerCase()
  return products.value.filter((product) => {
    const name = (product.containerType || '').toLowerCase()
    const matchesCategory =
      activeCategory.value === 'all'
        ? true
        : activeCategory.value === 'household'
          ? name.includes('12kg')
          : activeCategory.value === 'industrial'
            ? name.includes('45kg')
            : name.includes('mini') || name.includes('lon')
    const matchesKeyword = !keyword || name.includes(keyword) || (product.description || '').toLowerCase().includes(keyword)
    return matchesCategory && matchesKeyword
  })
})

async function loadProducts() {
  loading.value = true
  error.value = ''
  try {
    products.value = await shopService.getCatalog()
  } catch (err) {
    error.value = err.message || 'Không tải được danh sách sản phẩm. Vui lòng thử lại.'
  } finally {
    loading.value = false
  }
}

function applySearch() {
  searchKeyword.value = searchInput.value
  router.replace({ path: '/shop', query: searchInput.value ? { q: searchInput.value } : {} })
}

function clearSearch() {
  searchInput.value = ''
  searchKeyword.value = ''
  router.replace({ path: '/shop' })
}

function handleAdd(product) {
  addToCart(product, 1)
  toastMessage.value = `Đã thêm ${product.containerType} vào giỏ`
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => {
    toastMessage.value = ''
  }, 2400)
}

watch(
  () => route.query.q,
  (value) => {
    searchKeyword.value = value || ''
    searchInput.value = value || ''
  }
)

onMounted(loadProducts)
</script>

<style scoped>
.toast-enter-active,
.toast-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.toast-enter-from,
.toast-leave-to {
  opacity: 0;
  transform: translate(-50%, 8px);
}
</style>
