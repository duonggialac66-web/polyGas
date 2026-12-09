<template>
  <footer class="relative overflow-hidden border-t-4 border-[#f37021] bg-[#0b0f17] text-slate-200">
    <!-- Băng chuyền thông số kỹ thuật -->
    <div class="overflow-hidden border-b border-white/10 bg-[#111827] py-3.5">
      <div class="shop-tape">
        <div v-for="copy in 2" :key="copy" class="flex shrink-0 items-center">
          <span v-for="(word, index) in tape" :key="`${copy}-${index}`" class="flex items-center">
            <span class="shop-cond flex items-center gap-2.5 px-5 text-lg text-white">
              <span class="h-2 w-2" :style="{ backgroundColor: word.color }"></span>
              {{ word.label }}
            </span>
            <span class="shop-eyebrow whitespace-nowrap pr-5 text-slate-400">{{ word.note }}</span>
            <span class="h-4 w-px bg-white/15"></span>
          </span>
        </div>
      </div>
    </div>

    <div class="mx-auto grid max-w-[1400px] gap-10 px-5 py-14 sm:px-8 lg:grid-cols-[1.4fr_0.9fr_1fr_1.1fr]">
      <div>
        <div class="flex items-center gap-3">
          <span class="grid h-10 w-10 place-items-center rounded-[4px] bg-[#f37021] text-[#0b0f17]">
            <ShopIcon name="flame" size="sm" />
          </span>
          <div class="leading-none">
            <p class="shop-cond text-[1.45rem] uppercase text-white">{{ text('brand.name') }}</p>
            <p class="mt-1 shop-eyebrow text-[#ff8a3d]">{{ text('brand.tagline') }}</p>
          </div>
        </div>
        <p class="mt-5 max-w-sm text-[13px] leading-6 text-slate-300">
          {{ text('footer.note') }} — bình chính hãng, tem kiểm định QR, cân đủ ký tại cửa trước khi thanh toán.
        </p>
        <a :href="hotlineHref" class="shop-pill shop-pill--orange mt-6 text-[12px]">
          <span>Gọi tổng đài {{ text('contact.hotline') }}</span>
          <span class="shop-pill-chip"><ShopIcon name="phone" size="sm" /></span>
        </a>
      </div>

      <div>
        <h3 class="shop-eyebrow text-[#ff8a3d]">Điều hướng</h3>
        <ul class="mt-5 space-y-3 text-[13px] font-medium text-slate-300">
          <li><RouterLink to="/shop" class="transition hover:text-white hover:underline">Mặt hàng &amp; 3D Carousel</RouterLink></li>
          <li><RouterLink to="/shop/cart" class="transition hover:text-white hover:underline">Giỏ hàng &amp; Đặt đơn</RouterLink></li>
          <li><RouterLink to="/shop/orders" class="transition hover:text-white hover:underline">Theo dõi đơn gas</RouterLink></li>
          <li><RouterLink to="/shop/profile" class="transition hover:text-white hover:underline">Hồ sơ giao nhận</RouterLink></li>
        </ul>
      </div>

      <div>
        <h3 class="shop-eyebrow text-[#ff8a3d]">Tổng đài &amp; Kho</h3>
        <ul class="mt-5 space-y-3 text-[13px] text-slate-300">
          <li class="flex items-center gap-2"><ShopIcon name="phone" size="sm" class="text-[#f37021]" /> {{ text('contact.hotline') }}</li>
          <li class="flex items-center gap-2"><ShopIcon name="clock" size="sm" class="text-[#f37021]" /> {{ text('contact.hours') }}</li>
          <li class="flex items-start gap-2"><ShopIcon name="mapPin" size="sm" class="mt-0.5 shrink-0 text-[#f37021]" /> {{ text('contact.address') }}</li>
        </ul>
      </div>

      <!-- Tem chứng nhận phong cách nắp hộp Frostwhistle bản Thép Công Nghiệp -->
      <div class="flex items-center justify-start lg:justify-end">
        <div class="w-full max-w-xs -rotate-2 rounded-[4px] border-2 border-[#f37021] bg-[#111827] p-5 shadow-[6px_6px_0_#f37021]">
          <div class="flex items-center justify-between border-b border-white/15 pb-2.5">
            <span class="font-studio text-[10px] font-bold uppercase tracking-widest text-[#f37021]">CHỨNG NHẬN CHẤT LƯỢNG</span>
            <ShopIcon name="shield" size="sm" class="text-emerald-400" />
          </div>
          <p class="shop-display mt-3 text-2xl text-white">POLYGAS TCVN</p>
          <p class="mt-1 text-xs leading-5 text-slate-300">
            03 bước kiểm định bắt buộc • Đủ trọng lượng • Thanh toán sau lắp đặt
          </p>
          <div class="mt-3 flex items-center justify-between border-t border-white/15 pt-2 font-studio text-[10px] text-slate-400">
            <span>TIÊU CHUẨN AN TOÀN</span>
            <span class="text-emerald-400">100% PASS</span>
          </div>
        </div>
      </div>
    </div>

    <!-- Chữ nền kiến trúc khổng lồ -->
    <div class="pointer-events-none select-none overflow-hidden" aria-hidden="true">
      <p class="shop-display -mb-[2.4vw] whitespace-nowrap text-center text-[18vw] leading-[0.82] text-white/[0.05]">
        {{ text('brand.name') }}
      </p>
    </div>

    <div class="relative border-t border-white/10">
      <div class="mx-auto flex max-w-[1400px] flex-col gap-3 px-5 py-5 text-xs text-slate-400 sm:flex-row sm:items-center sm:justify-between sm:px-8">
        <p>© 2026 {{ text('brand.name') }} — Hệ thống giao gas chính hãng.</p>
        <div class="flex items-center gap-3">
          <span class="shop-eyebrow text-slate-300">Hotline {{ text('contact.hotline') }}</span>
          <span class="shop-eyebrow rounded-[2px] bg-[#f37021] px-2.5 py-1 text-[#0b0f17]">polygas.vn</span>
        </div>
      </div>
    </div>
  </footer>
</template>

<script setup>
import { computed } from 'vue'
import ShopIcon from './ShopIcon.vue'
import { storefrontState } from '../../services/storefrontService.js'

function text(key) {
  const value = storefrontState.data[key]
  return typeof value === 'string' && value.trim() ? value : ''
}

const hotlineHref = computed(() => `tel:${text('contact.hotline').replace(/[^\d+]/g, '')}`)

const tape = [
  { label: 'Bình 12kg Xám', note: 'Hộ gia đình', color: '#f37021' },
  { label: 'Bình 45kg Công Nghiệp', note: 'Quán ăn • Bếp sỉ', color: '#38bdf8' },
  { label: 'Bình 12kg Đỏ', note: 'Áp suất chuẩn', color: '#ef4444' },
  { label: 'Giao lắp 15–30 phút', note: '0đ trả trước', color: '#10b981' }
]
</script>
