<template>
  <div class="mt-4 first:mt-2">
    <button
      type="button"
      class="flex min-h-[44px] w-full items-center justify-between px-2.5 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-stone-500 hover:text-stone-400 transition-colors lg:min-h-0"
      @click="open = !open"
    >
      <span>{{ title }}</span>
      <svg
        class="w-3 h-3 transition-transform duration-150"
        :class="open ? 'rotate-0' : '-rotate-90'"
        fill="none"
        viewBox="0 0 24 24"
        stroke="currentColor"
        stroke-width="2.5"
      >
        <path stroke-linecap="round" stroke-linejoin="round" d="M19 9l-7 7-7-7" />
      </svg>
    </button>
    <div v-show="open" class="mt-0.5 space-y-0.5">
      <slot />
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'

const props = defineProps({
  title: { type: String, required: true }
})

const route = useRoute()
const open = ref(true)

// Auto-open if a child link is active (on mount)
onMounted(() => {
  // Groups are always open by default; user can collapse them
})
</script>
