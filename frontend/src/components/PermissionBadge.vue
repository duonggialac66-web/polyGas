<template>
  <span 
    class="permission-badge inline-flex items-center gap-1 rounded border px-2 py-1 text-xs transition-colors"
    :class="badgeClass"
    :title="showCode ? permissionCode : vietnameseName"
  >
    <span class="font-semibold">{{ displayText }}</span>
    <span v-if="showCode && showCodeInline" class="font-mono text-[10px] opacity-60">
      {{ permissionCode }}
    </span>
  </span>
</template>

<script setup>
import { computed } from 'vue'
import { translatePermission } from '../utils/permissionTranslations.js'

const props = defineProps({
  permissionCode: {
    type: String,
    required: true
  },
  showCode: {
    type: Boolean,
    default: false
  },
  showCodeInline: {
    type: Boolean,
    default: false
  },
  variant: {
    type: String,
    default: 'default',
    validator: (value) => ['default', 'primary', 'success', 'warning', 'danger'].includes(value)
  }
})

const vietnameseName = computed(() => translatePermission(props.permissionCode))

const displayText = computed(() => {
  if (props.showCode && !props.showCodeInline) {
    return `${vietnameseName.value} (${props.permissionCode})`
  }
  return vietnameseName.value
})

const badgeClass = computed(() => {
  const variants = {
    default: 'bg-slate-50 text-slate-700 border-slate-200 hover:border-slate-300',
    primary: 'bg-blue-50 text-blue-700 border-blue-200 hover:bg-blue-100',
    success: 'bg-emerald-50 text-emerald-700 border-emerald-200 hover:bg-emerald-100',
    warning: 'bg-amber-50 text-amber-700 border-amber-200 hover:bg-amber-100',
    danger: 'bg-rose-50 text-rose-700 border-rose-200 hover:bg-rose-100'
  }
  return variants[props.variant] || variants.default
})
</script>

<style scoped>
.permission-badge {
  user-select: none;
}
</style>
