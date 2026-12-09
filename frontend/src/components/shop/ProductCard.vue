<template>
  <article class="group shop-lift relative flex h-full flex-col overflow-hidden rounded-[6px] border-2 border-[#0b0f17] bg-white">
    <RouterLink :to="`/shop/product/${product.inventoryId}`" class="relative block overflow-hidden border-b-2 border-[#0b0f17]">
      <div class="relative aspect-[4/5] bg-[radial-gradient(circle_at_50%_40%,rgba(243,112,33,0.18),rgba(241,245,249,0.8)_68%)]">
        <img
          :src="imageSrc"
          :alt="`Bình gas ${product.containerType}`"
          class="h-full w-full object-contain p-6 drop-shadow-[0_18px_24px_rgba(11,15,23,0.22)] transition duration-300 ease-shop group-hover:scale-[1.04]"
          loading="lazy"
          @error="onImageError"
        />
      </div>

      <span
        class="absolute left-3 top-3 flex items-center gap-1.5 rounded-[2px] border border-[#0b0f17] px-2.5 py-1 font-studio text-[10px] font-bold uppercase tracking-wider"
        :class="product.inStock ? 'bg-[#0b0f17] text-emerald-300' : 'bg-slate-200 text-slate-600'"
      >
        <span class="h-1.5 w-1.5 bg-current"></span>
        {{ product.inStock ? 'Sẵn kho' : 'Hết hàng' }}
      </span>

      <span
        v-if="hasCustomerPrice"
        class="absolute right-3 top-3 rounded-[2px] bg-[#0056a8] px-2.5 py-1 font-studio text-[10px] font-bold uppercase tracking-wider text-white"
      >
        Giá riêng
      </span>
    </RouterLink>

    <div class="flex flex-1 flex-col p-5">
      <RouterLink
        :to="`/shop/product/${product.inventoryId}`"
        class="shop-cond text-xl leading-tight text-[#0b0f17] transition duration-150 hover:text-[#c2410c]"
      >
        {{ product.containerType }}
      </RouterLink>
      <p class="mt-2 line-clamp-2 min-h-[2.5rem] text-[13px] leading-5 text-slate-600">
        {{ product.description || 'Bình gas chính hãng, kiểm định van và màng co QR an toàn.' }}
      </p>

      <div class="mt-4 flex flex-wrap items-baseline gap-2 border-t border-slate-200 pt-3">
        <p class="font-studio text-[1.55rem] font-bold tabular-nums text-[#c2410c]">
          {{ formatCurrency(product.effectivePrice) }}
        </p>
        <p v-if="hasCustomerPrice" class="font-studio text-xs text-slate-500 line-through">
          {{ formatCurrency(product.defaultMinPrice) }}
        </p>
      </div>
      <p class="shop-eyebrow mt-1 text-slate-600">
        {{ product.inStock ? `Còn ${product.availableFullQuantity} bình • VAT` : 'Gọi để đặt trước' }}
      </p>

      <button
        type="button"
        class="shop-pill shop-pill--orange mt-4 w-full text-[12px]"
        :disabled="!product.inStock"
        @click="emit('add', product)"
      >
        <span>{{ product.inStock ? 'Thêm vào giỏ' : 'Tạm hết hàng' }}</span>
        <span class="shop-pill-chip"><ShopIcon name="plus" size="sm" /></span>
      </button>
    </div>
  </article>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import ShopIcon from './ShopIcon.vue'
import { FALLBACK_IMAGE_DARK, formatCurrency, resolveImageUrl } from '../../utils/shop.js'

const props = defineProps({
  product: { type: Object, required: true }
})

const emit = defineEmits(['add'])

const imageSrc = ref(resolveImageUrl(props.product.imageUrl))

const hasCustomerPrice = computed(
  () =>
    Number(props.product.customerPrice || 0) > 0 &&
    Number(props.product.customerPrice) !== Number(props.product.defaultMinPrice)
)

function onImageError() {
  imageSrc.value = FALLBACK_IMAGE_DARK
}

watch(
  () => props.product.imageUrl,
  (value) => {
    imageSrc.value = resolveImageUrl(value)
  }
)
</script>
