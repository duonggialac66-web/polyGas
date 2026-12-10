<template>
  <header
    class="sticky top-0 z-40 transition-[transform,box-shadow] duration-500 ease-shop will-change-transform"
    :class="[
      hidden ? '-translate-y-[110%]' : 'translate-y-0',
      scrolled ? 'shadow-[0_12px_28px_-14px_rgba(11,15,23,0.45)]' : ''
    ]"
  >
    <!-- Dải băng chuyền kỹ thuật trên cùng: Thép đen + điểm nhấn Cam FPT -->
    <div
      class="overflow-hidden border-b border-[#f37021]/40 bg-[#0b0f17] text-slate-100"
      :class="animateIn ? 'shop-in' : ''"
      :style="{ '--in-delay': '40ms' }"
    >
      <div class="shop-tape shop-tape--fast">
        <div v-for="copy in 2" :key="`tape-${copy}`" class="flex shrink-0 items-center">
          <span
            v-for="(item, index) in stripItems"
            :key="`tape-${copy}-${index}`"
            class="shop-eyebrow flex items-center gap-2 py-2 pl-6 text-slate-200"
          >
            <ShopIcon :name="item.icon" size="sm" class="text-[#f37021]" />
            {{ item.text }}
            <span class="ml-4 h-1.5 w-1.5 bg-[#f37021]"></span>
          </span>
        </div>
      </div>
    </div>

    <div
      class="border-b-2 border-[#0b0f17] bg-white/95 backdrop-blur-md"
      :class="animateIn ? 'shop-in' : ''"
      :style="{ '--in-delay': '120ms' }"
    >
      <div class="mx-auto max-w-[1400px] px-4 sm:px-8">
        <div class="flex items-center gap-3 transition-[height] duration-300" :class="scrolled ? 'h-[58px]' : 'h-[70px]'">
          <!-- Thương hiệu plate cứng cáp -->
          <RouterLink to="/shop" class="group flex shrink-0 items-center gap-3">
            <span
              class="grid h-10 w-10 place-items-center rounded-[4px] border-2 border-[#0b0f17] bg-[#f37021] text-[#0b0f17] shadow-[3px_3px_0_#0b0f17] transition duration-200 group-hover:-translate-x-0.5 group-hover:-translate-y-0.5"
              :class="animateIn ? 'shop-in shop-in--scale' : ''"
              :style="{ '--in-delay': '80ms' }"
            >
              <ShopIcon name="flame" size="sm" />
            </span>
            <span class="leading-none">
              <span
                class="block shop-cond text-[1.35rem] uppercase tracking-[0.02em] text-[#0b0f17] transition-transform duration-300"
                :class="[scrolled ? 'scale-95' : 'scale-100', animateIn ? 'shop-in shop-in--mask' : '']"
                :style="{ '--in-delay': '150ms' }"
              >{{ brandName }}</span>
              <span
                class="block overflow-hidden shop-eyebrow text-[#c2410c] transition-all duration-300"
                :class="scrolled ? 'mt-0 max-h-0 opacity-0' : 'mt-1 max-h-4 opacity-100'"
              >{{ brandTagline }}</span>
            </span>
          </RouterLink>

          <!-- Điều hướng chính: gạch Cam FPT trượt theo route đang mở -->
          <nav ref="navEl" class="relative ml-8 hidden items-center gap-7 lg:flex">
            <RouterLink
              v-for="link in navLinks"
              :key="link.to"
              :to="link.to"
              class="shop-eyebrow text-slate-600 transition-colors duration-200 hover:text-[#0b0f17]"
              active-class="!text-[#c2410c]"
            >
              {{ link.label }}
            </RouterLink>
            <span
              class="pointer-events-none absolute -bottom-2 h-[3px] bg-[#f37021] transition-all duration-300 ease-shop"
              :style="{ left: indicator.left + 'px', width: indicator.width + 'px', opacity: indicator.opacity }"
            ></span>
          </nav>

          <div class="ml-auto flex items-center gap-2.5">
            <!-- Ô tìm kiếm vuông vức -->
            <form
              class="hidden items-center gap-2 rounded-[4px] border-2 border-slate-300 bg-[#f8fafc] px-3 py-1.5 transition-all duration-300 focus-within:border-[#0b0f17] focus-within:bg-white md:flex"
              :class="searchOpen ? 'w-72' : 'w-[14.5rem]'"
              @submit.prevent="submitSearch"
            >
              <ShopIcon name="search" size="sm" class="shrink-0 text-slate-500" />
              <input
                v-model="keyword"
                type="search"
                placeholder="Tìm bình 12kg, 45kg…"
                class="w-full bg-transparent text-[13px] font-medium text-[#0b0f17] placeholder:text-slate-500 focus:outline-none"
                aria-label="Tìm sản phẩm"
                @focus="searchOpen = true"
                @blur="searchOpen = false"
              />
            </form>

            <!-- Nút giỏ hàng cứng cáp -->
            <RouterLink
              to="/shop/cart"
              class="relative grid h-10 w-10 shrink-0 place-items-center rounded-[4px] border-2 border-[#0b0f17] bg-white text-[#0b0f17] shadow-[2px_2px_0_#0b0f17] transition duration-150 hover:bg-[#f37021]"
              aria-label="Giỏ hàng"
            >
              <span :key="cartCount" class="shop-bump"><ShopIcon name="cart" /></span>
              <span
                v-if="cartCount > 0"
                :key="`badge-${cartCount}`"
                class="shop-pop shop-num absolute -right-1.5 -top-1.5 grid h-5 min-w-[1.25rem] place-items-center rounded-[2px] border border-[#0b0f17] bg-[#f37021] px-1 text-[10px] font-bold text-[#0b0f17]"
              >
                {{ cartCount > 99 ? '99+' : cartCount }}
              </span>
            </RouterLink>

            <!-- Tài khoản -->
            <div class="relative shrink-0">
              <template v-if="isLoggedIn">
                <button
                  type="button"
                  class="flex items-center gap-2 rounded-[4px] border-2 border-[#0b0f17] bg-white py-1 pl-1 pr-3 transition duration-150 hover:border-[#f37021]"
                  @click="menuOpen = !menuOpen"
                >
                  <span class="grid h-7 w-7 place-items-center rounded-[2px] bg-[#0b0f17] font-studio text-[11px] font-bold text-[#f37021]">
                    {{ initials }}
                  </span>
                  <span class="hidden max-w-[7rem] truncate text-[13px] font-bold text-[#0b0f17] sm:block">{{ displayName }}</span>
                </button>

                <Transition name="drop">
                  <div v-if="menuOpen" class="absolute right-0 top-12 w-56 overflow-hidden rounded-[4px] border-2 border-[#0b0f17] bg-white shadow-[5px_5px_0_#f37021]">
                    <template v-if="isCustomer">
                      <RouterLink to="/shop/orders" class="flex items-center gap-2.5 px-4 py-3 text-[13px] font-bold text-[#0b0f17] transition hover:bg-slate-100" @click="menuOpen = false">
                        <ShopIcon name="receipt" size="sm" class="text-[#c2410c]" /> Đơn của tôi
                      </RouterLink>
                      <RouterLink to="/shop/profile" class="flex items-center gap-2.5 px-4 py-3 text-[13px] font-bold text-[#0b0f17] transition hover:bg-slate-100" @click="menuOpen = false">
                        <ShopIcon name="user" size="sm" class="text-[#c2410c]" /> Hồ sơ &amp; địa chỉ
                      </RouterLink>
                    </template>
                    <RouterLink v-else :to="staffHomePath" class="flex items-center gap-2.5 px-4 py-3 text-[13px] font-bold text-[#0b0f17] transition hover:bg-slate-100" @click="menuOpen = false">
                      <ShopIcon name="user" size="sm" class="text-[#c2410c]" /> Về trang Nội bộ
                    </RouterLink>
                    <button type="button" class="flex w-full items-center gap-2.5 border-t border-slate-200 px-4 py-3 text-[13px] font-bold text-[#b91c1c] transition hover:bg-red-50" @click="logout">
                      <ShopIcon name="logout" size="sm" /> Đăng xuất
                    </button>
                  </div>
                </Transition>
              </template>

              <div v-else class="flex items-center gap-2">
                <RouterLink to="/login" class="shop-eyebrow hidden px-2.5 py-2 text-slate-700 transition hover:text-[#c2410c] sm:block">
                  Đăng nhập
                </RouterLink>
                <RouterLink to="/shop/register" class="shop-pill shop-pill--orange min-h-[2.5rem] px-3.5 text-[12px]">
                  Đăng ký
                </RouterLink>
              </div>
            </div>
          </div>
        </div>
      </div>

      <!-- Điều hướng mobile -->
      <div
        class="overflow-hidden transition-all duration-300 ease-shop lg:hidden"
        :class="scrolled ? 'max-h-0 border-t-0 opacity-0' : 'max-h-16 border-t border-slate-200 opacity-100'"
      >
        <div class="mx-auto flex max-w-[1400px] items-center gap-6 overflow-x-auto px-4 py-2.5 sm:px-8">
          <RouterLink
            v-for="link in navLinks"
            :key="`m-${link.to}`"
            :to="link.to"
            class="shop-eyebrow shrink-0 text-slate-600 transition hover:text-[#0b0f17]"
            active-class="!text-[#c2410c]"
          >
            {{ link.label }}
          </RouterLink>
          <RouterLink to="/shop/cart" class="shop-eyebrow shrink-0 text-slate-600 transition hover:text-[#0b0f17]">
            Giỏ hàng
          </RouterLink>
        </div>
      </div>
    </div>
  </header>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ShopIcon from './ShopIcon.vue'
import { isLoggedIn as checkLoggedIn, logout as apiLogout } from '../../services/api.js'
import { getName, getRole, getUsername } from '../../stores/auth.js'
import { loadStorefrontContent, storefrontState } from '../../services/storefrontService.js'
import { cartSummary, readCart } from '../../utils/shop.js'

let entrancePlayed = false

const route = useRoute()
const router = useRouter()

const keyword = ref('')
const menuOpen = ref(false)
const searchOpen = ref(false)
const isLoggedIn = computed(() => checkLoggedIn())
const scrolled = ref(false)
const hidden = ref(false)
const animateIn = ref(!entrancePlayed)
entrancePlayed = true

const navEl = ref(null)
const indicator = ref({ left: 0, width: 0, opacity: 0 })
let lastScrollY = 0

const stripItems = [
  { icon: 'truck', text: 'Giao & lắp tận bếp 15–30 phút' },
  { icon: 'shield', text: 'Kiểm định van + Cân đủ ký tại cửa' },
  { icon: 'package', text: '0đ trả trước • Cash / VietQR' },
  { icon: 'phone', text: 'Tổng đài điều phối 1900 6868' }
]

const userRole = computed(() => getRole().replace(/^ROLE_/, ''))
const isCustomer = computed(() => userRole.value === 'CUSTOMER')
const staffHomePath = computed(() => userRole.value === 'ADMIN' ? '/dashboard' : '/employment')

const navLinks = computed(() => {
  const links = [{ to: '/shop', label: 'Trang chủ' }]
  if (isLoggedIn.value && isCustomer.value) {
    links.push({ to: '/shop/orders', label: 'Đơn của tôi' }, { to: '/shop/profile', label: 'Hồ sơ' })
  } else if (isLoggedIn.value) {
    links.push({ to: staffHomePath.value, label: 'Trang nội bộ' })
  }
  return links
})

const displayName = computed(() => getName() || getUsername() || 'Khách hàng')
const cartCount = ref(cartSummary(readCart()).totalQuantity)

const brandName = computed(() => storefrontState.data['brand.name'] || 'PolyGas')
const brandTagline = computed(() => storefrontState.data['brand.tagline'] || 'Gas Chính Hãng')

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

async function logout() {
  await apiLogout()
  menuOpen.value = false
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

function updateIndicator() {
  const container = navEl.value
  const index = navLinks.value.findIndex((link) => link.to === route.path)
  const links = container ? container.querySelectorAll('a') : []
  const active = index >= 0 ? links[index] : null

  if (!active) {
    indicator.value = { ...indicator.value, opacity: 0 }
    return
  }
  indicator.value = { left: active.offsetLeft, width: active.offsetWidth, opacity: 1 }
}

function handleScroll() {
  const y = window.scrollY
  const delta = y - lastScrollY
  scrolled.value = y > 24

  if (y < 140) {
    hidden.value = false
  } else if (delta > 8) {
    hidden.value = true
  } else if (delta < -6) {
    hidden.value = false
  }

  lastScrollY = y
}

function handleResize() {
  updateIndicator()
}

watch(
  () => [route.path, navLinks.value.length],
  () => nextTick(updateIndicator)
)

onMounted(() => {
  loadStorefrontContent()
  window.addEventListener('polygas-cart-changed', refreshCart)
  window.addEventListener('scroll', handleScroll, { passive: true })
  window.addEventListener('resize', handleResize)
  document.addEventListener('click', handleDocumentClick)
  handleScroll()
  lastScrollY = window.scrollY
  nextTick(updateIndicator)
  if (document.fonts?.ready) {
    document.fonts.ready.then(() => nextTick(updateIndicator))
  }
})

onBeforeUnmount(() => {
  window.removeEventListener('polygas-cart-changed', refreshCart)
  window.removeEventListener('scroll', handleScroll)
  window.removeEventListener('resize', handleResize)
  document.removeEventListener('click', handleDocumentClick)
})
</script>

<style scoped>
.drop-enter-active,
.drop-leave-active {
  transition: opacity 200ms var(--ease-text), transform 200ms var(--ease-text);
}
.drop-enter-from,
.drop-leave-to {
  opacity: 0;
  transform: translateY(-6px);
}
</style>
