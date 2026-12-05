<template>
  <article class="group flex h-full flex-col overflow-hidden rounded-2xl border border-shop-line bg-white transition hover:border-shop-line-strong hover:shadow-md">
    <RouterLink :to="`/shop/product/${product.inventoryId}`" class="relative block">
      <div class="aspect-square overflow-hidden bg-shop-surface">
        <img
          :src="imageSrc"
          :alt="`Bình gas ${product.containerType}`"
          class="h-full w-full object-contain p-4 transition duration-300 group-hover:scale-[1.03]"
          loading="lazy"
          @error="onImageError"
        />
      </div>

      <span
        class="absolute left-3 top-3 rounded-full px-2.5 py-1 text-[11px] font-bold ring-1"
        :class="product.inStock
          ? 'bg-white/95 text-shop-success ring-emerald-200'
          : 'bg-white/95 text-shop-danger ring-rose-200'"
      >
        {{ product.inStock ? `Còn ${product.availableFullQuantity} bình` : 'Tạm hết hàng' }}
      </span>

      <span
        v-if="hasCustomerPrice"
        class="absolute right-3 top-3 rounded-full bg-shop-accent px-2.5 py-1 text-[11px] font-bold text-white"
      >
        Giá riêng
      </span>
    </RouterLink>

    <div class="flex flex-1 flex-col p-4">
      <RouterLink :to="`/shop/product/${product.inventoryId}`" class="text-base font-bold leading-snug text-shop-ink transition hover:text-shop-primary">
        {{ product.containerType }}
      </RouterLink>
      <p class="mt-1 line-clamp-2 min-h-[2.5rem] text-sm leading-5 text-shop-muted">
        {{ product.description || 'Bình gas chính hãng, kiểm định an toàn.' }}
      </p>

      <div class="mt-3 flex items-end gap-2">
        <p class="text-lg font-extrabold tracking-tight text-shop-ink">{{ formatCurrency(product.effectivePrice) }}</p>
        <p v-if="hasCustomerPrice" class="pb-1 text-xs font-medium text-shop-muted line-through">
          {{ formatCurrency(product.defaultMinPrice) }}
        </p>
      </div>
      <p class="text-[11px] font-medium text-shop-muted">Giá đã gồm VAT · Cọc vỏ thu đổi khi giao</p>

      <div class="mt-4 flex items-center gap-2">
        <button
          type="button"
          class="flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-shop-primary px-3 py-2.5 text-sm font-bold text-white transition hover:bg-shop-primary-dark disabled:cursor-not-allowed disabled:bg-slate-300"
          :disabled="!product.inStock"
          @click="emit('add', product)"
        >
          <ShopIcon name="plus" size="sm" />
          Thêm vào giỏ
        </button>
        <RouterLink
          :to="`/shop/product/${product.inventoryId}`"
          class="grid h-[42px] w-[42px] place-items-center rounded-xl border border-shop-line text-shop-muted transition hover:border-shop-primary hover:text-shop-primary"
          :aria-label="`Xem chi tiết ${product.containerType}`"
        >
          <ShopIcon name="arrowRight" size="sm" />
        </RouterLink>
      </div>
    </div>
  </article>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import ShopIcon from './ShopIcon.vue'
import { FALLBACK_IMAGE, formatCurrency, resolveImageUrl } from '../../utils/shop.js'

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
  imageSrc.value = FALLBACK_IMAGE
}

watch(
  () => props.product.imageUrl,
  (value) => {
    imageSrc.value = resolveImageUrl(value)
  }
)
</script>
