<template>
  <div class="shop-root flex min-h-screen flex-col">
    <ShopHeader />
    <main class="shop-page-enter flex-1">
      <slot />
    </main>
    <ShopFooter />
    <CustomerChatWidget />
  </div>
</template>

<script setup>
import CustomerChatWidget from './CustomerChatWidget.vue'
import ShopFooter from './ShopFooter.vue'
import ShopHeader from './ShopHeader.vue'
</script>
