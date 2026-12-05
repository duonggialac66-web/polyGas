<template>
  <div class="flex min-h-screen flex-col bg-shop-canvas">
    <ShopHeader />
    <main class="flex-1">
      <slot />
    </main>
    <ShopFooter />
  </div>
</template>

<script setup>
import ShopFooter from './ShopFooter.vue'
import ShopHeader from './ShopHeader.vue'
</script>
