<template>
  <div class="permission-list">
    <!-- Ungrouped (simple list) -->
    <div v-if="!grouped" class="flex flex-wrap gap-2">
      <PermissionBadge
        v-for="permission in permissions"
        :key="permission"
        :permission-code="permission"
        :show-code="showCode"
        :show-code-inline="showCodeInline"
        :variant="variant"
      />
    </div>

    <!-- Grouped by module -->
    <div v-else class="space-y-3">
      <div
        v-for="(perms, module) in permissionsGrouped"
        :key="module"
        class="permission-module-group border border-slate-200 rounded-lg overflow-hidden"
      >
        <div class="module-header bg-slate-50 px-3 py-2 border-b border-slate-200">
          <h4 class="text-xs font-bold text-slate-700 uppercase tracking-wider">
            {{ module }}
            <span class="ml-2 text-[10px] font-normal text-slate-500 normal-case">
              ({{ perms.length }} quyền)
            </span>
          </h4>
        </div>
        <div class="module-permissions p-3 flex flex-wrap gap-1.5">
          <PermissionBadge
            v-for="perm in perms"
            :key="perm.code"
            :permission-code="perm.code"
            :show-code="showCode"
            :show-code-inline="showCodeInline"
            :variant="variant"
          />
        </div>
      </div>
    </div>

    <!-- Empty state -->
    <div v-if="!permissions || permissions.length === 0" class="text-center py-8 text-sm text-slate-400">
      <svg class="w-12 h-12 mx-auto mb-2 opacity-30" fill="none" viewBox="0 0 24 24" stroke="currentColor">
        <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M12 15v2m-6 4h12a2 2 0 002-2v-6a2 2 0 00-2-2H6a2 2 0 00-2 2v6a2 2 0 002 2zm10-10V7a4 4 0 00-8 0v4h8z" />
      </svg>
      <p>{{ emptyText }}</p>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import PermissionBadge from './PermissionBadge.vue'
import { groupPermissionsByModule } from '../utils/permissionTranslations.js'

const props = defineProps({
  permissions: {
    type: Array,
    default: () => []
  },
  grouped: {
    type: Boolean,
    default: true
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
    default: 'default'
  },
  emptyText: {
    type: String,
    default: 'Chưa có quyền nào'
  }
})

const permissionsGrouped = computed(() => {
  if (!props.grouped || !props.permissions || props.permissions.length === 0) {
    return {}
  }
  return groupPermissionsByModule(props.permissions)
})
</script>

<style scoped>
.permission-list {
  @apply w-full;
}

.module-permissions {
  max-height: 300px;
  overflow-y: auto;
}

.module-permissions::-webkit-scrollbar {
  width: 4px;
}

.module-permissions::-webkit-scrollbar-track {
  background: transparent;
}

.module-permissions::-webkit-scrollbar-thumb {
  background: rgba(0, 0, 0, 0.1);
  border-radius: 2px;
}

.module-permissions::-webkit-scrollbar-thumb:hover {
  background: rgba(0, 0, 0, 0.2);
}
</style>
