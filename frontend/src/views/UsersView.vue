<template>
  <EmployeeLayout :wide="true">
    <!-- Header Section (Corporate Enterprise) -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Quản Lý Nhân Sự Nội Bộ</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Admin &amp; Nhân Viên</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Phân quyền tài khoản Quản trị (ADMIN) và Nhân viên giao vận (EMPLOYEE). Tài khoản Khách hàng được quản lý riêng tại mục Khách Hàng.</p>
      </div>

      <div class="flex items-center gap-2">
        <button 
          v-if="canCreate"
          @click="openCreateModal"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2.5">
            <path stroke-linecap="round" stroke-linejoin="round" d="M12 4v16m8-8H4" />
          </svg>
          <span>Thêm Nhân Viên</span>
        </button>
      </div>
    </div>

    <!-- 4 KPI Summary Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Nhân Sự</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ users.length }} <span class="text-xs font-normal text-slate-400">người</span></div>
        <div class="text-[10px] text-slate-400 mt-1">Toàn bộ nhân sự trong hệ thống</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Đang Hoạt Động</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">
          {{ activeCount }} <span class="text-xs font-normal text-slate-400">người</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Tài khoản ACTIVE được phép đăng nhập</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Tài Xế / Nhân Viên</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ employmentCount }} <span class="text-xs font-normal text-slate-400">nhân sự</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Nhân viên nội bộ (không phải admin)</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="inactiveCount > 0 ? 'border-amber-300 bg-amber-50/15' : ''">
        <div class="text-[11px] font-semibold tracking-wider uppercase mb-1" :class="inactiveCount > 0 ? 'text-amber-700' : 'text-slate-500'">
          Tài Khoản Tạm Khóa
        </div>
        <div class="text-2xl font-bold font-mono" :class="inactiveCount > 0 ? 'text-amber-700' : 'text-slate-900'">
          {{ inactiveCount }} <span class="text-xs font-normal text-slate-400">tài khoản</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Ngừng quyền truy cập hệ thống</div>
      </div>
    </div>

    <!-- Filter & Search Bar -->
    <div class="bg-white p-3 border border-slate-200 rounded-xl mb-4 flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
      <div class="relative flex-1">
        <input 
          type="text" 
          v-model="keyword" 
          @input="fetchUsers"
          placeholder="Tìm theo họ tên, username, số điện thoại..." 
          class="w-full pl-9 pr-3 py-1.5 text-xs text-slate-800 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
        />
        <svg class="w-4 h-4 text-slate-400 absolute left-2.5 top-1/2 -translate-y-1/2" fill="none" viewBox="0 0 24 24" stroke="currentColor">
          <path stroke-linecap="round" stroke-linejoin="round" stroke-width="2" d="M21 21l-6-6m2-5a7 7 0 11-14 0 7 7 0 0114 0z" />
        </svg>
      </div>

      <div class="flex items-center gap-2">
        <select 
          v-model="selectedRole" 
          @change="fetchUsers"
          class="px-2.5 py-1.5 text-xs text-slate-800 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
        >
          <option value="">Tất cả vai trò</option>
          <option value="ADMIN">Quản Trị Viên (ADMIN)</option>
          <option value="EMPLOYEE">Nhân Viên (EMPLOYEE)</option>
        </select>

        <select 
          v-model="selectedStatus" 
          @change="fetchUsers"
          class="px-2.5 py-1.5 text-xs text-slate-800 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
        >
          <option value="">Tất cả trạng thái</option>
          <option value="ACTIVE">Hoạt động (ACTIVE)</option>
          <option value="INACTIVE">Tạm khóa (INACTIVE)</option>
        </select>
      </div>
    </div>

    <!-- Data Table -->
    <div class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs mb-6">
      <div v-if="loadError" class="p-4 m-4 rounded-lg bg-rose-50 border border-rose-200 text-xs text-rose-700">
        {{ loadError }}
      </div>

      <div v-else-if="loading" class="p-8 text-center text-xs text-slate-500">
        Đang tải danh sách nhân sự...
      </div>

      <div v-else-if="users.length === 0" class="p-8 text-center text-xs text-slate-500">
        Không tìm thấy nhân viên nào phù hợp.
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Nhân Viên</th>
              <th class="py-2.5 px-4">Tên Đăng Nhập</th>
              <th class="py-2.5 px-4">Số Điện Thoại</th>
              <th class="py-2.5 px-4 text-center">Vai Trò</th>
              <th class="py-2.5 px-4 text-right">Lương Cơ Bản</th>
              <th class="py-2.5 px-4 text-center">Trạng Thái</th>
              <th class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="u in users" :key="u.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-4">
                <div class="flex items-center gap-1.5">
                  <span class="font-bold text-slate-900">{{ u.name }}</span>
                  <span
                    v-if="u.username === currentUsername"
                    class="px-1.5 py-0.5 rounded text-[9px] font-bold bg-amber-50 text-amber-700 border border-amber-200"
                  >Bạn</span>
                </div>
                <div class="text-[10px] text-slate-400">Vào làm: {{ u.startDate || '—' }}</div>
              </td>
              <td class="py-3 px-4 font-mono font-semibold text-slate-700">
                {{ u.username }}
              </td>
              <td class="py-3 px-4 font-mono text-slate-600">
                {{ u.phone || '—' }}
              </td>
              <td class="py-3 px-4 text-center">
                <span 
                  class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-bold"
                  :class="roleBadgeClass(u.role)"
                >
                  {{ roleLabel(u) }}
                </span>
              </td>
              <td class="py-3 px-4 text-right font-mono font-semibold text-slate-800">
                {{ formatCurrency(u.baseSalary) }}
              </td>
              <td class="py-3 px-4 text-center">
                <button 
                  v-if="canDisable"
                  @click="handleToggleStatus(u)"
                  :disabled="u.username === currentUsername"
                  class="px-2 py-0.5 rounded text-[10px] font-bold border transition-colors disabled:opacity-60 disabled:cursor-not-allowed"
                  :class="u.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700 border-emerald-200 hover:bg-emerald-100' : 'bg-rose-50 text-rose-700 border-rose-200 hover:bg-rose-100'"
                  :title="u.username === currentUsername ? 'Không thể tự khóa tài khoản đang đăng nhập' : 'Nhấn để đổi trạng thái khóa/mở'"
                >
                  {{ u.status === 'ACTIVE' ? 'HOẠT ĐỘNG' : 'TẠM KHÓA' }}
                </button>
                <span 
                  v-else
                  class="px-2 py-0.5 rounded text-[10px] font-bold border"
                  :class="u.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-rose-50 text-rose-700 border-rose-200'"
                >
                  {{ u.status === 'ACTIVE' ? 'HOẠT ĐỘNG' : 'TẠM KHÓA' }}
                </span>
              </td>
              <td class="py-3 px-4 text-right whitespace-nowrap">
                <span v-if="isCustomerUser(u.role)" class="text-[11px] text-slate-400 italic">Quản lý ở Danh bạ KH</span>
                <button 
                  v-else-if="canUpdate"
                  @click="openEditModal(u)"
                  class="text-slate-600 hover:text-slate-900 font-semibold px-2 py-1 rounded hover:bg-slate-100 transition-colors mr-1"
                >
                  Sửa
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal Thêm / Sửa Nhân Viên -->
    <div 
      v-if="modal.isOpen && (modal.isEdit ? canUpdate : canCreate)" 
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
    >
      <div class="bg-white rounded-xl shadow-xl border border-slate-200 max-w-md w-full p-6 overflow-hidden">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ modal.isEdit ? 'Cập Nhật Hồ Sơ Nhân Viên' : 'Thêm Nhân Viên Mới' }}
          </h3>
          <button @click="closeModal" class="text-slate-400 hover:text-slate-600 text-lg leading-none">
            ✕
          </button>
        </div>

        <div v-if="modal.error" class="mb-4 p-2.5 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-lg">
          {{ modal.error }}
        </div>

        <form @submit.prevent="submitForm" class="space-y-3 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Họ và Tên *</label>
            <input 
              type="text" 
              v-model="form.name" 
              required
              placeholder="VD: Nguyễn Văn Giao"
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
            />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Tên Đăng Nhập *</label>
              <input 
                type="text" 
                v-model="form.username" 
                required
                :disabled="modal.isEdit"
                placeholder="VD: shipper02"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors disabled:opacity-60"
              />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">{{ modal.isEdit ? 'Mật khẩu mới (bỏ trống nếu giữ nguyên)' : 'Mật Khẩu *' }}</label>
              <input 
                type="password" 
                v-model="form.password" 
                :required="!modal.isEdit"
                placeholder="Tối thiểu 6 ký tự"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số Điện Thoại</label>
              <input 
                type="text" 
                v-model="form.phone" 
                placeholder="VD: 0901234567"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Lương Cơ Bản (VNĐ/Tháng)</label>
              <input 
                type="number" 
                v-model.number="form.baseSalary" 
                min="0"
                step="500000"
                placeholder="VD: 8000000"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              />
            </div>
          </div>

          <!-- Role Selection with Checkboxes -->
          <div v-if="canAssignRole">
            <label class="block font-semibold text-slate-700 mb-2">Phân quyền *</label>
            <div class="bg-slate-50 border border-slate-200 rounded-lg p-3 max-h-64 overflow-y-auto">
              <div v-if="roles.length === 0" class="text-xs text-slate-400 italic">
                Đang tải vai trò...
              </div>
              <div v-else class="space-y-2">
                <label 
                  v-for="role in roles" 
                  :key="role.id" 
                  class="flex items-start gap-2 p-2 rounded hover:bg-white transition-colors cursor-pointer"
                >
                  <input 
                    type="checkbox" 
                    :value="role.id" 
                    v-model="form.selectedRoles"
                    class="mt-0.5 shrink-0"
                  />
                  <div class="flex-1 min-w-0">
                    <div class="flex items-center gap-2">
                      <span class="font-semibold text-slate-900 text-xs">{{ role.name }}</span>
                      <span class="inline-flex px-1.5 py-0.5 rounded text-[10px] font-mono font-bold bg-slate-100 text-slate-600 border border-slate-200">
                        {{ role.code }}
                      </span>
                      <span v-if="role.systemRole" class="inline-flex px-1.5 py-0.5 rounded text-[9px] font-bold bg-violet-50 text-violet-600 border border-violet-200">
                        Hệ thống
                      </span>
                    </div>
                    <div v-if="role.description" class="text-[10px] text-slate-500 mt-0.5">
                      {{ role.description }}
                    </div>
                    <div class="flex flex-wrap gap-1 mt-1">
                      <span 
                        v-for="perm in (role.permissions || []).slice(0, 5)" 
                        :key="perm"
                        class="inline-flex px-1 py-0.5 rounded text-[9px] bg-white text-slate-500 border border-slate-200"
                      >
                        {{ perm }}
                      </span>
                      <span v-if="(role.permissions || []).length > 5" class="text-[9px] text-slate-400">
                        +{{ (role.permissions || []).length - 5 }} quyền
                      </span>
                    </div>
                  </div>
                </label>
              </div>
            </div>
            <div class="text-[10px] text-slate-500 mt-1">
              ℹ️ Chọn 1 hoặc nhiều vai trò. Nhân viên sẽ có tất cả quyền của các vai trò được chọn.
            </div>
          </div>

          <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <button 
              type="button" 
              @click="closeModal"
              class="px-3.5 py-1.5 text-slate-600 hover:text-slate-800 hover:bg-slate-100 rounded-lg font-semibold transition-colors"
            >
              Hủy
            </button>
            <button 
              type="submit" 
              :disabled="modal.submitting"
              class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold shadow-2xs transition-colors"
            >
              {{ modal.submitting ? 'Đang lưu...' : (modal.isEdit ? 'Lưu Thay Đổi' : 'Tạo Tài Khoản') }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import apiClient from '../services/api.js'
import { getUsername } from '../stores/auth.js'
import { usePermissions } from '../composables/usePermissions.js'

const { hasPermission } = usePermissions()
const canCreate = computed(() => hasPermission('USER_CREATE'))
const canUpdate = computed(() => hasPermission('USER_UPDATE'))
const canDisable = computed(() => hasPermission('USER_DISABLE'))
const canViewRoles = computed(() => hasPermission('ROLE_VIEW'))
const canAssignRole = computed(() => hasPermission('ROLE_ASSIGN'))

const users = ref([])
const roles = ref([]) // All available roles from backend
const loading = ref(false)
const loadError = ref('')
const keyword = ref('')
const selectedRole = ref('')
const selectedStatus = ref('')
const currentUsername = computed(() => getUsername())

const modal = reactive({
  isOpen: false,
  isEdit: false,
  editId: null,
  submitting: false,
  error: ''
})

const form = reactive({
  name: '',
  username: '',
  password: '',
  phone: '',
  role: 'EMPLOYEE', // Keep as EMPLOYEE (backend enum)
  baseSalary: 7000000,
  selectedRoles: [] // Array of role IDs
})

function normalizeRole(role) {
  return String(role || '').trim().toUpperCase().replace(/^ROLE_/, '')
}

function isCustomerUser(role) {
  const r = normalizeRole(role)
  return r === 'CUSTOMER'
}

function isInternalUser(role) {
  const r = normalizeRole(role)
  return r === 'ADMIN' || r === 'EMPLOYMENT' || r === 'EMPLOYEE' || r === 'OWNER'
}

// Get role label from user's actual role names (from backend response)
function roleLabel(user) {
  // New RBAC system: use roleNames from backend
  if (user.roleNames && user.roleNames.length > 0) {
    return user.roleNames.join(', ')
  }
  
  // Fallback to legacy role enum
  const role = user.role
  if (Array.isArray(role)) {
    return role.map(r => r.name || r.code || r).join(', ')
  }
  
  const r = normalizeRole(role)
  if (r === 'ADMIN') return 'ADMIN'
  if (r === 'EMPLOYEE') return 'NHÂN VIÊN' // Changed label (not "SHIPPER")
  if (r === 'CUSTOMER') return 'KHÁCH HÀNG'
  if (r === 'OWNER') return 'OWNER'
  return r || 'KHÔNG RÕ'
}

function roleBadgeClass(role) {
  const r = normalizeRole(role)
  if (r === 'ADMIN') return 'bg-indigo-50 text-indigo-700 border border-indigo-200'
  if (r === 'OWNER') return 'bg-purple-50 text-purple-700 border border-purple-200'
  if (r === 'CUSTOMER') return 'bg-amber-50 text-amber-700 border border-amber-200'
  return 'bg-slate-100 text-slate-700 border border-slate-200'
}

const activeCount = computed(() => users.value.filter(u => u.status === 'ACTIVE' && isInternalUser(u.role)).length)
const inactiveCount = computed(() => users.value.filter(u => u.status === 'INACTIVE' && isInternalUser(u.role)).length)
const employmentCount = computed(() => {
  return users.value.filter(u => {
    const r = normalizeRole(u.role)
    return r === 'EMPLOYEE' && isInternalUser(u.role)
  }).length
})

function formatCurrency(amount) {
  if (amount === undefined || amount === null) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount)
}

async function fetchUsers() {
  loading.value = true
  loadError.value = ''
  try {
    const params = {}
    if (keyword.value) params.keyword = keyword.value
    if (selectedRole.value) params.role = selectedRole.value
    if (selectedStatus.value) params.status = selectedStatus.value

    const res = await apiClient.get('/users', { params })
    users.value = res.data || res || []
  } catch (err) {
    console.error('Lỗi tải danh sách người dùng:', err)
    loadError.value = err?.message || 'Không thể tải danh sách nhân sự.'
  } finally {
    loading.value = false
  }
}

async function fetchRoles() {
  if (!canViewRoles.value) {
    roles.value = []
    return
  }
  try {
    const res = await apiClient.get('/roles')
    // Filter out CUSTOMER roles and system OWNER role
    roles.value = (res.data || res || []).filter(r => {
      // Exclude OWNER (system role)
      if (r.systemRole && r.code === 'OWNER') return false
      // Exclude CUSTOMER roles (managed separately)
      if (r.code === 'CUSTOMER') return false
      return true
    })
    console.log('✅ Loaded internal roles (ADMIN + EMPLOYMENT):', roles.value.length)
  } catch (err) {
    console.error('Lỗi tải danh sách vai trò:', err)
  }
}

function openCreateModal() {
  if (!canCreate.value) return
  modal.isOpen = true
  modal.isEdit = false
  modal.editId = null
  modal.error = ''
  form.name = ''
  form.username = ''
  form.password = ''
  form.phone = ''
  form.role = 'EMPLOYEE' // Backend enum value
  form.baseSalary = 7500000
  form.selectedRoles = []
}

async function openEditModal(u) {
  if (!canUpdate.value) return
  if (isCustomerUser(u.role)) {
    alert('Tài khoản khách hàng được quản lý riêng tại mục Khách Hàng, không sửa vai trò tại màn Nhân sự.')
    return
  }
  modal.isOpen = true
  modal.isEdit = true
  modal.editId = u.id
  modal.error = ''
  form.name = u.name
  form.username = u.username
  form.password = ''
  form.phone = u.phone || ''
  const normalized = normalizeRole(u.role)
  form.role = normalized === 'ADMIN' ? 'ADMIN' : 'EMPLOYEE' // Keep EMPLOYEE
  const salaryNum = Number(u.baseSalary)
  form.baseSalary = Number.isFinite(salaryNum) ? salaryNum : 0
  
  // Load user's current roles
  if (canAssignRole.value) {
    try {
      const res = await apiClient.get(`/users/${u.id}/roles`)
      const userRoles = res.data || res || []
      form.selectedRoles = userRoles.map(r => r.id || r.roleId)
      console.log('✅ Loaded user roles:', form.selectedRoles)
    } catch (err) {
      console.error('Lỗi tải vai trò của user:', err)
      form.selectedRoles = []
    }
  } else {
    form.selectedRoles = []
  }
}

function closeModal() {
  modal.isOpen = false
  modal.error = ''
}

async function submitForm() {
  if (modal.isEdit ? !canUpdate.value : !canCreate.value) return
  modal.error = ''
  modal.submitting = true
  try {
    const payload = {
      name: form.name,
      username: form.username,
      phone: form.phone,
      role: form.role,
      baseSalary: form.baseSalary
    }
    if (form.password) {
      payload.password = form.password
    }

    if (modal.isEdit) {
      // Update user basic info
      await apiClient.put(`/users/${modal.editId}`, payload)
      
      // Update user roles (replace all)
      if (canAssignRole.value && form.selectedRoles.length > 0) {
        await apiClient.put(`/users/${modal.editId}/roles`, {
          roleIds: form.selectedRoles
        })
      }
    } else {
      // Create user
      const res = await apiClient.post('/users', payload)
      const newUserId = res.data?.id || res.id
      
      // Assign roles to new user
      if (canAssignRole.value && newUserId && form.selectedRoles.length > 0) {
        for (const roleId of form.selectedRoles) {
          try {
            await apiClient.post(`/users/${newUserId}/roles`, {
              roleId: roleId,
              validFrom: new Date().toISOString()
            })
          } catch (err) {
            console.warn(`Failed to assign role ${roleId}:`, err)
          }
        }
      }
    }

    closeModal()
    await fetchUsers()
  } catch (err) {
    modal.error = err.message || 'Thao tác không thành công!'
  } finally {
    modal.submitting = false
  }
}

async function handleToggleStatus(u) {
  if (!canDisable.value) return
  const nextStatus = u.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
  const actionName = nextStatus === 'ACTIVE' ? 'MỞ KHÓA' : 'TẠM KHÓA'
  if (confirm(`Bạn có chắc chắn muốn ${actionName} tài khoản [${u.username}]?`)) {
    try {
      await apiClient.patch(`/users/${u.id}/toggle-status`)
      await fetchUsers()
    } catch (err) {
      alert('Lỗi đổi trạng thái: ' + err.message)
    }
  }
}

onMounted(() => {
  fetchUsers()
  fetchRoles()
})
</script>
>
