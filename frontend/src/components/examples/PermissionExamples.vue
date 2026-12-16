<template>
  <div class="permission-examples p-6 space-y-8 bg-slate-50">
    <div class="max-w-4xl mx-auto">
      <h1 class="text-2xl font-bold text-slate-900 mb-2">Ví Dụ Sử Dụng Hệ Thống Dịch Quyền</h1>
      <p class="text-sm text-slate-600 mb-6">
        Component demo các tính năng của hệ thống dịch quyền PolyGas
      </p>

      <!-- Example 1: Basic Permission Translation -->
      <section class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-3">1. Dịch Permission Đơn Giản</h2>
        
        <div class="space-y-2 text-sm">
          <div class="flex items-center gap-3">
            <code class="px-2 py-1 bg-slate-100 rounded font-mono text-xs">USER_CREATE</code>
            <span class="text-slate-400">→</span>
            <span class="font-semibold text-slate-700">{{ translatePermission('USER_CREATE') }}</span>
          </div>
          
          <div class="flex items-center gap-3">
            <code class="px-2 py-1 bg-slate-100 rounded font-mono text-xs">INVENTORY_ADJUST_APPROVE</code>
            <span class="text-slate-400">→</span>
            <span class="font-semibold text-slate-700">{{ translatePermission('INVENTORY_ADJUST_APPROVE') }}</span>
          </div>
          
          <div class="flex items-center gap-3">
            <code class="px-2 py-1 bg-slate-100 rounded font-mono text-xs">CUSTOMER_CREDIT_UPDATE</code>
            <span class="text-slate-400">→</span>
            <span class="font-semibold text-slate-700">{{ translatePermission('CUSTOMER_CREDIT_UPDATE') }}</span>
          </div>
        </div>
      </section>

      <!-- Example 2: Permission Badge Component -->
      <section class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-3">2. PermissionBadge Component</h2>
        
        <div class="space-y-3">
          <div>
            <p class="text-xs font-semibold text-slate-600 mb-2">Default variant:</p>
            <div class="flex flex-wrap gap-2">
              <PermissionBadge permission-code="USER_VIEW" />
              <PermissionBadge permission-code="USER_CREATE" />
              <PermissionBadge permission-code="USER_UPDATE" />
            </div>
          </div>
          
          <div>
            <p class="text-xs font-semibold text-slate-600 mb-2">With code inline:</p>
            <div class="flex flex-wrap gap-2">
              <PermissionBadge permission-code="INVENTORY_VIEW" show-code show-code-inline />
              <PermissionBadge permission-code="INVENTORY_ADJUST_APPROVE" show-code show-code-inline />
            </div>
          </div>
          
          <div>
            <p class="text-xs font-semibold text-slate-600 mb-2">Different variants:</p>
            <div class="flex flex-wrap gap-2">
              <PermissionBadge permission-code="DASHBOARD_VIEW" variant="primary" />
              <PermissionBadge permission-code="APPROVAL_DECISION_SUBMIT" variant="success" />
              <PermissionBadge permission-code="USER_DISABLE" variant="danger" />
              <PermissionBadge permission-code="PRICE_EXCEPTION_REQUEST" variant="warning" />
            </div>
          </div>
        </div>
      </section>

      <!-- Example 3: Grouped Permission List -->
      <section class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-3">3. PermissionList Component (Grouped)</h2>
        
        <PermissionList :permissions="samplePermissions" :grouped="true" />
      </section>

      <!-- Example 4: Ungrouped Permission List -->
      <section class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-3">4. PermissionList Component (Ungrouped)</h2>
        
        <PermissionList :permissions="samplePermissions" :grouped="false" />
      </section>

      <!-- Example 5: v-permission Directive -->
      <section class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-3">5. v-permission Directive</h2>
        
        <div class="space-y-3 text-sm">
          <div class="border border-slate-200 rounded-lg p-3">
            <p class="text-xs font-semibold text-slate-600 mb-2">Single permission:</p>
            <button 
              v-permission="'USER_CREATE'"
              class="px-3 py-1.5 bg-slate-900 text-white rounded-lg text-xs font-semibold"
            >
              Tạo người dùng (chỉ hiện nếu có quyền USER_CREATE)
            </button>
            <p class="text-xs text-slate-500 mt-2">
              Nút này chỉ hiển thị nếu user có quyền USER_CREATE
            </p>
          </div>
          
          <div class="border border-slate-200 rounded-lg p-3">
            <p class="text-xs font-semibold text-slate-600 mb-2">Multiple permissions (ANY):</p>
            <div 
              v-permission="['INVENTORY_VIEW', 'INVENTORY_ADJUST_APPROVE']"
              class="text-xs text-slate-700"
            >
              Nội dung này hiển thị nếu có ít nhất 1 trong 2 quyền: INVENTORY_VIEW hoặc INVENTORY_ADJUST_APPROVE
            </div>
          </div>
          
          <div class="border border-slate-200 rounded-lg p-3">
            <p class="text-xs font-semibold text-slate-600 mb-2">Multiple permissions (ALL - với modifier .all):</p>
            <div 
              v-permission.all="['USER_CREATE', 'USER_UPDATE']"
              class="text-xs text-slate-700"
            >
              Nội dung này chỉ hiển thị nếu có ĐỦ 2 quyền: USER_CREATE VÀ USER_UPDATE
            </div>
          </div>
        </div>
      </section>

      <!-- Example 6: usePermissions Composable -->
      <section class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-3">6. usePermissions() Composable</h2>
        
        <div class="space-y-2 text-sm">
          <div class="flex items-center gap-3">
            <span class="text-slate-600">Is Admin:</span>
            <span class="px-2 py-0.5 rounded text-xs font-bold" :class="isAdmin ? 'bg-emerald-100 text-emerald-700' : 'bg-slate-100 text-slate-700'">
              {{ isAdmin ? 'Yes' : 'No' }}
            </span>
          </div>
          
          <div class="flex items-center gap-3">
            <span class="text-slate-600">Current Role:</span>
            <code class="px-2 py-1 bg-slate-100 rounded font-mono text-xs">{{ currentRole || 'N/A' }}</code>
          </div>
          
          <div class="flex items-center gap-3">
            <span class="text-slate-600">Can create users:</span>
            <span class="px-2 py-0.5 rounded text-xs font-bold" :class="canCreateUser ? 'bg-emerald-100 text-emerald-700' : 'bg-rose-100 text-rose-700'">
              {{ canCreateUser ? 'Yes' : 'No' }}
            </span>
          </div>
          
          <div class="flex items-center gap-3">
            <span class="text-slate-600">Has any inventory permission:</span>
            <span class="px-2 py-0.5 rounded text-xs font-bold" :class="hasInventoryPermission ? 'bg-emerald-100 text-emerald-700' : 'bg-rose-100 text-rose-700'">
              {{ hasInventoryPermission ? 'Yes' : 'No' }}
            </span>
          </div>
        </div>
      </section>

      <!-- Example 7: Module Translation -->
      <section class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-3">7. Dịch Tên Module</h2>
        
        <div class="grid grid-cols-2 md:grid-cols-3 gap-2 text-sm">
          <div v-for="(vi, en) in MODULE_TRANSLATIONS" :key="en" class="border border-slate-200 rounded-lg p-2">
            <code class="text-xs font-mono text-slate-500 block mb-1">{{ en }}</code>
            <span class="text-sm font-semibold text-slate-700">{{ vi }}</span>
          </div>
        </div>
      </section>

      <!-- Example 8: Code Usage -->
      <section class="bg-white border border-slate-200 rounded-xl p-5 shadow-sm">
        <h2 class="text-lg font-bold text-slate-900 mb-3">8. Code Usage</h2>
        
        <div class="space-y-3">
          <div>
            <p class="text-xs font-semibold text-slate-600 mb-2">Import và sử dụng:</p>
            <pre class="bg-slate-900 text-slate-100 p-3 rounded-lg text-xs overflow-x-auto"><code>import { translatePermission } from '@/utils/permissionTranslations.js'
import { usePermissions } from '@/composables/usePermissions.js'
import PermissionBadge from '@/components/PermissionBadge.vue'

const { hasPermission, isAdmin } = usePermissions()
const name = translatePermission('USER_CREATE') // "Tạo người dùng"</code></pre>
          </div>
          
          <div>
            <p class="text-xs font-semibold text-slate-600 mb-2">Template usage:</p>
            <pre class="bg-slate-900 text-slate-100 p-3 rounded-lg text-xs overflow-x-auto"><code>&lt;PermissionBadge permission-code="USER_CREATE" /&gt;

&lt;button v-permission="'USER_CREATE'"&gt;Tạo&lt;/button&gt;

&lt;div v-if="hasPermission('INVENTORY_VIEW')"&gt;...&lt;/div&gt;</code></pre>
          </div>
        </div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'
import PermissionBadge from '../PermissionBadge.vue'
import PermissionList from '../PermissionList.vue'
import { translatePermission, MODULE_TRANSLATIONS } from '../../utils/permissionTranslations.js'
import { usePermissions } from '../../composables/usePermissions.js'

const {
  hasPermission,
  hasAnyPermission,
  isAdmin,
  currentRole
} = usePermissions()

// Sample permissions for demonstration
const samplePermissions = [
  'USER_VIEW',
  'USER_CREATE',
  'USER_UPDATE',
  'USER_DISABLE',
  'INVENTORY_VIEW',
  'INVENTORY_ADJUST_APPROVE',
  'INVENTORY_TRANSFER_CREATE',
  'CUSTOMER_VIEW',
  'CUSTOMER_CREATE',
  'CUSTOMER_CREDIT_UPDATE',
  'PRODUCT_VIEW',
  'PRODUCT_CREATE',
  'DASHBOARD_VIEW',
  'FINANCIAL_DASHBOARD_VIEW'
]

const canCreateUser = computed(() => hasPermission('USER_CREATE'))
const hasInventoryPermission = computed(() => 
  hasAnyPermission(['INVENTORY_VIEW', 'INVENTORY_ADJUST_APPROVE'])
)
</script>

<style scoped>
/* Add any specific styles if needed */
</style>
