<template>
  <header class="sticky top-0 z-40 border-b border-shop-line bg-white/95 backdrop-blur">
    <!-- Ưu đãi chạy trên cùng -->
    <div class="bg-shop-ink text-white">
      <div class="mx-auto flex max-w-7xl items-center justify-between gap-3 px-4 py-2 text-xs sm:px-6 lg:px-8">
        <p class="flex items-center gap-2 font-medium">
          <ShopIcon name="truck" size="sm" class="text-shop-accent" />
          Miễn phí giao trong 2 giờ nội thành · Đổi vỏ rỗng tận nơi
        </p>
        <a href="tel:19006868" class="hidden items-center gap-1.5 font-semibold hover:text-shop-accent sm:flex">
          <ShopIcon name="phone" size="sm" />
          1900 6868
        </a>
      </div>
    </div>

    <div class="mx-auto max-w-7xl px-4 sm:px-6 lg:px-8">
      <div class="flex h-16 items-center gap-4">
        <!-- Logo -->
        <RouterLink to="/shop" class="flex shrink-0 items-center gap-2.5">
          <span class="grid h-10 w-10 place-items-center rounded-xl bg-shop-primary text-white shadow-sm">
            <ShopIcon name="flame" />
          </span>
          <span class="hidden sm:block">
            <span class="block text-lg font-extrabold leading-tight tracking-tight text-shop-ink">PolyGas</span>
            <span class="block text-[11px] font-medium text-shop-muted">Đặt gas online</span>
          </span>
        </RouterLink>

        <!-- Điều hướng chính -->
        <nav class="hidden items-center gap-1 lg:flex">
          <RouterLink
            v-for="link in navLinks"
            :key="link.to"
            :to="link.to"
            class="rounded-lg px-3 py-2 text-sm font-semibold text-shop-muted transition hover:bg-shop-surface hover:text-shop-primary"
            active-class="bg-shop-primary-soft text-shop-primary"
          >
            {{ link.label }}
          </RouterLink>
        </nav>

        <!-- Tìm kiếm -->
        <form class="ml-auto hidden w-full max-w-sm items-center gap-2 rounded-xl border border-shop-line bg-shop-canvas px-3 py-2 focus-within:border-shop-primary focus-within:ring-2 focus-within:ring-shop-primary/15 md:flex" @submit.prevent="submitSearch">
          <ShopIcon name="search" size="sm" class="text-shop-muted" />
          <input
            v-model="keyword"
            type="search"
            placeholder="Tìm bình gas, lon mini…"
            class="w-full bg-transparent text-sm text-shop-ink placeholder:text-shop-muted focus:outline-none"
            aria-label="Tìm sản phẩm"
          />
        </form>

        <!-- Giỏ hàng -->
        <RouterLink
          to="/shop/cart"
          class="relative grid h-10 w-10 shrink-0 place-items-center rounded-xl border border-shop-line text-shop-ink transition hover:border-shop-primary hover:text-shop-primary"
          aria-label="Giỏ hàng"
        >
          <ShopIcon name="cart" />
          <span
            v-if="cartCount > 0"
            class="absolute -right-1.5 -top-1.5 grid h-5 min-w-[1.25rem] place-items-center rounded-full bg-shop-accent px-1 text-[11px] font-bold text-white"
          >
            {{ cartCount > 99 ? '99+' : cartCount }}
          </span>
        </RouterLink>

        <!-- Tài khoản -->
        <div class="relative shrink-0">
          <template v-if="isLoggedIn">
            <button
              type="button"
              class="flex items-center gap-2 rounded-xl border border-shop-line px-2.5 py-2 text-sm font-semibold text-shop-ink transition hover:border-shop-primary hover:text-shop-primary"
              @click="menuOpen = !menuOpen"
            >
              <span class="grid h-6 w-6 place-items-center rounded-full bg-shop-primary-soft text-[11px] font-bold text-shop-primary">
                {{ initials }}
              </span>
              <span class="hidden max-w-[8rem] truncate sm:block">{{ displayName }}</span>
            </button>

            <div
              v-if="menuOpen"
              class="absolute right-0 top-12 w-52 overflow-hidden rounded-xl border border-shop-line bg-white shadow-lg"
            >
              <RouterLink to="/shop/orders" class="flex items-center gap-2 px-4 py-2.5 text-sm font-medium text-shop-ink hover:bg-shop-canvas" @click="menuOpen = false">
                <ShopIcon name="receipt" size="sm" /> Đơn của tôi
              </RouterLink>
              <RouterLink to="/shop/profile" class="flex items-center gap-2 px-4 py-2.5 text-sm font-medium text-shop-ink hover:bg-shop-canvas" @click="menuOpen = false">
                <ShopIcon name="user" size="sm" /> Hồ sơ & địa chỉ
              </RouterLink>
              <button type="button" class="flex w-full items-center gap-2 border-t border-shop-line px-4 py-2.5 text-sm font-medium text-shop-danger hover:bg-rose-50" @click="logout">
                <ShopIcon name="logout" size="sm" /> Đăng xuất
              </button>
            </div>
          </template>

          <div v-else class="flex items-center gap-2">
            <RouterLink
              to="/shop/register"
              class="hidden rounded-xl border border-shop-line px-3.5 py-2.5 text-sm font-bold text-shop-ink transition hover:border-shop-primary hover:text-shop-primary sm:block"
            >
              Đăng ký
            </RouterLink>
            <RouterLink
              to="/login"
              class="flex items-center gap-2 rounded-xl bg-shop-primary px-3.5 py-2.5 text-sm font-bold text-white shadow-sm transition hover:bg-shop-primary-dark"
            >
              <ShopIcon name="user" size="sm" />
              Đăng nhập
            </RouterLink>
          </div>
        </div>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import ShopIcon from './ShopIcon.vue'
import { clearAuthStorage, isLoggedIn as checkLoggedIn } from '../../services/api.js'
import { cartSummary, readCart } from '../../utils/shop.js'

const router = useRouter()

const keyword = ref('')
const menuOpen = ref(false)
const isLoggedIn = ref(checkLoggedIn())

// Chỉ hiện lối tắt cá nhân khi đã đăng nhập (tránh vòng lặp về trang login)
const navLinks = computed(() => {
  const links = [{ to: '/shop', label: 'Trang chủ' }]
  if (isLoggedIn.value) {
    links.push({ to: '/shop/orders', label: 'Đơn của tôi' }, { to: '/shop/profile', label: 'Hồ sơ' })
  }
  return links
})

const displayName = ref(localStorage.getItem('name') || localStorage.getItem('username') || 'Khách hàng')
const cartCount = ref(cartSummary(readCart()).totalQuantity)

const initials = computed(() => {
  const source = displayName.value.trim()
  if (!source) return 'KH'
  const parts = source.split(/\s+/)
  const letters = parts.length > 1 ? parts[0][0] + parts[parts.length - 1][0] : source.slice(0, 2)
  return letters.toUpperCase()
})

function submitSearch() {
  router.push({ path: '/shop', query: { q: keyword.value.trim() || undefined } })
}

function logout() {
  clearAuthStorage()
  menuOpen.value = false
  isLoggedIn.value = false
  router.push('/login')
}

function refreshCart() {
  cartCount.value = cartSummary(readCart()).totalQuantity
}

function handleDocumentClick(event) {
  if (!event.target.closest('.relative')) {
    menuOpen.value = false
  }
}

onMounted(() => {
  window.addEventListener('polygas-cart-changed', refreshCart)
  document.addEventListener('click', handleDocumentClick)
})

onBeforeUnmount(() => {
  window.removeEventListener('polygas-cart-changed', refreshCart)
  document.removeEventListener('click', handleDocumentClick)
})
</script>
