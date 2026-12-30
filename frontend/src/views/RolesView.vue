<template>
  <EmployeeLayout :wide="true" @refresh="refreshAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-violet-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Vai Trò &amp; Danh Mục Quyền</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-violet-100 text-violet-700 border border-violet-200">RBAC</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Quản lý vai trò theo mô hình RBAC, gán quyền chi tiết và cấp / thu hồi vai trò cho người dùng.</p>
      </div>
      <div class="flex items-center gap-2 self-start sm:self-auto">
        <router-link to="/users" class="px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-200 text-slate-700 text-xs font-semibold rounded-lg">&larr; Nhân sự</router-link>
        <button @click="openCreateRole" class="px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg">+ Tạo vai trò</button>
      </div>
    </div>

    <!-- Toast -->
    <div v-if="toast.message" class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-3.5 py-2 text-xs" :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'">
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- Tabs -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-wrap items-center gap-2">
      <button @click="activeTab = 'roles'" class="px-3 py-1.5 rounded-lg text-[11px] font-semibold border transition-colors" :class="activeTab === 'roles' ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'">Vai trò ({{ roles.length }})</button>
      <button @click="activeTab = 'assign'" class="px-3 py-1.5 rounded-lg text-[11px] font-semibold border transition-colors" :class="activeTab === 'assign' ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'">Gán / Thu hồi vai trò</button>
      <button @click="activeTab = 'catalog'" class="px-3 py-1.5 rounded-lg text-[11px] font-semibold border transition-colors" :class="activeTab === 'catalog' ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'">Danh mục quyền ({{ permissions.length }})</button>
    </div>

    <!-- ===== ROLES TAB ===== -->
    <template v-if="activeTab === 'roles'">
      <div v-if="loadingRoles" class="text-center py-14 bg-white rounded-xl border border-slate-200">
        <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin mx-auto mb-2"></div>
        <p class="text-xs text-slate-500">Đang tải vai trò...</p>
      </div>
      <div v-else-if="roles.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
        <p class="text-sm font-semibold text-slate-700">Chưa có vai trò nào</p>
      </div>
      <div v-else class="grid grid-cols-1 md:grid-cols-2 xl:grid-cols-3 gap-4">
        <div v-for="role in roles" :key="role.id" class="w-full h-full flex flex-col bg-white border border-slate-200 rounded-xl p-4 shadow-2xs">
          <div class="flex items-start justify-between gap-2">
            <div>
              <div class="flex items-center gap-2">
                <h3 class="text-sm font-bold text-slate-900">{{ role.name }}</h3>
                <span class="inline-flex rounded border px-1.5 py-0.5 text-[10px] font-bold font-mono bg-slate-100 text-slate-700 border-slate-200">{{ role.code }}</span>
                <span v-if="role.systemRole" class="inline-flex rounded border px-1.5 py-0.5 text-[10px] font-bold bg-violet-50 text-violet-700 border-violet-200">Hệ thống</span>
              </div>
              <p class="text-[11px] text-slate-500 mt-1">{{ role.description || 'Không có mô tả' }}</p>
            </div>
            <button @click="openEditRole(role)" class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-300 rounded shrink-0">Sửa quyền</button>
          </div>
          <div class="mt-3 pt-3 border-t border-slate-100 flex-1">
            <div class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 mb-1.5">Quyền được cấp ({{ (role.permissions || []).length }})</div>
            <div class="flex flex-wrap gap-1 max-h-32 overflow-y-auto">
              <span 
                v-for="p in role.permissions || []" 
                :key="p" 
                class="inline-flex rounded border px-1.5 py-0.5 text-[10px] bg-slate-50 text-slate-600 border-slate-200 hover:bg-white transition-colors"
                :title="p"
              >
                {{ translatePermission(p) }}
              </span>
              <span v-if="!(role.permissions || []).length" class="text-[11px] text-slate-400 italic">Chưa có quyền nào</span>
            </div>
          </div>
        </div>
      </div>
    </template>

    <!-- ===== ASSIGN TAB ===== -->
    <template v-else-if="activeTab === 'assign'">
      <div class="grid grid-cols-1 lg:grid-cols-2 gap-5">
        <!-- Assign role -->
        <div class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs">
          <h3 class="text-sm font-bold text-slate-900 mb-1">Gán Vai Trò Cho Người Dùng</h3>
          <p class="text-[11px] text-slate-500 mb-3">Người dùng sẽ được cấp vai trò kèm thời hạn hiệu lực (tùy chọn).</p>
          <form @submit.prevent="submitAssignRole" class="space-y-3 text-xs">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Người dùng <span class="text-rose-500">*</span></label>
              <select v-model="assignForm.userId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Chọn người dùng —</option>
                <option v-for="u in users" :key="u.id" :value="u.id">{{ u.name }} ({{ u.username }}) · {{ u.role }}</option>
              </select>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Vai trò <span class="text-rose-500">*</span></label>
              <select v-model="assignForm.roleId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Chọn vai trò —</option>
                <option v-for="r in roles" :key="r.id" :value="r.id">{{ r.name }} ({{ r.code }})</option>
              </select>
            </div>
            <div class="grid grid-cols-2 gap-3">
              <div>
                <label class="block font-semibold text-slate-700 mb-1">Hiệu lực từ</label>
                <input v-model="assignForm.validFrom" type="datetime-local" class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
              </div>
              <div>
                <label class="block font-semibold text-slate-700 mb-1">Hết hiệu lực đến</label>
                <input v-model="assignForm.validTo" type="datetime-local" class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
              </div>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Lý do</label>
              <input v-model="assignForm.reason" type="text" placeholder="VD: Bổ nhiệm kế toán kho..." class="w-full px-3 py-2 border border-slate-300 rounded-lg" />
            </div>
            <div class="flex justify-end pt-2 border-t border-slate-100">
              <button type="submit" :disabled="assignForm.submitting" class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold">{{ assignForm.submitting ? 'Đang gán...' : 'Gán Vai Trò' }}</button>
            </div>
          </form>
        </div>

        <!-- Revoke role -->
        <div class="bg-white border border-slate-200 rounded-xl p-4 shadow-2xs">
          <h3 class="text-sm font-bold text-slate-900 mb-1">Thu Hồi Vai Trò Khỏi Người Dùng</h3>
          <p class="text-[11px] text-slate-500 mb-3">Thu hồi liên kết vai trò đang hoạt động. Không thể thu hồi OWNER cuối cùng của hệ thống.</p>
          <form @submit.prevent="submitRevokeRole" class="space-y-3 text-xs">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Người dùng <span class="text-rose-500">*</span></label>
              <select v-model="revokeForm.userId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Chọn người dùng —</option>
                <option v-for="u in users" :key="u.id" :value="u.id">{{ u.name }} ({{ u.username }}) · {{ u.role }}</option>
              </select>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Vai trò cần thu hồi <span class="text-rose-500">*</span></label>
              <select v-model="revokeForm.roleId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Chọn vai trò —</option>
                <option v-for="r in roles" :key="r.id" :value="r.id">{{ r.name }} ({{ r.code }})</option>
              </select>
            </div>
            <div class="rounded-lg border border-amber-200 bg-amber-50 p-3 text-[11px] text-amber-800">
              Lưu ý: API thu hồi yêu cầu người dùng phải đang sở hữu vai trò này. Thao tác sẽ vô hiệu hóa phiên đăng nhập của người dùng đó.
            </div>
            <div class="flex justify-end pt-2 border-t border-slate-100">
              <button type="submit" :disabled="revokeForm.submitting" class="px-4 py-1.5 bg-rose-600 hover:bg-rose-700 disabled:opacity-50 text-white rounded-lg font-semibold">{{ revokeForm.submitting ? 'Đang thu hồi...' : 'Thu Hồi Vai Trò' }}</button>
            </div>
          </form>
        </div>
      </div>
    </template>

    <!-- ===== PERMISSION CATALOG TAB ===== -->
    <template v-else>
      <div class="bg-white border border-slate-200 rounded-xl p-5 shadow-2xs">
        <div class="mb-4 flex items-center justify-between">
          <h3 class="text-sm font-bold text-slate-900">Danh Mục Quyền Hệ Thống</h3>
          <span class="text-xs text-slate-500">{{ permissions.length }} quyền</span>
        </div>
        
        <div v-if="!permissions.length" class="text-xs text-slate-400 py-4 text-center">
          Chưa tải được danh mục quyền (có thể bạn không có quyền xem danh mục).
        </div>
        
        <!-- Group by module -->
        <div v-else class="space-y-4">
          <div v-for="(perms, module) in permissionsGrouped" :key="module" class="border border-slate-200 rounded-lg overflow-hidden">
            <div class="bg-slate-50 px-3 py-2 border-b border-slate-200">
              <h4 class="text-xs font-bold text-slate-700 uppercase tracking-wider">{{ module }}</h4>
            </div>
            <div class="p-3 flex flex-wrap gap-1.5">
              <span 
                v-for="perm in perms" 
                :key="perm.code" 
                class="inline-flex items-center gap-1.5 rounded border px-2 py-1 text-[11px] bg-white border-slate-200 hover:border-slate-300 transition-colors group"
                :title="perm.code"
              >
                <span class="font-semibold text-slate-700">{{ perm.name }}</span>
                <span class="font-mono text-[9px] text-slate-400 group-hover:text-slate-500">{{ perm.code }}</span>
              </span>
            </div>
          </div>
        </div>
      </div>
    </template>

    <!-- ===== Role Form Modal ===== -->
    <div v-if="roleModal.isOpen" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="roleModal.isOpen = false">
      <div class="bg-white w-full max-w-2xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">{{ roleModal.isEdit ? 'Cập Nhật Vai Trò & Quyền' : 'Tạo Vai Trò Mới' }}</h3>
          <button @click="roleModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitRole" class="p-5 space-y-3.5 text-xs">
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Mã vai trò <span class="text-rose-500">*</span></label>
              <input v-model="roleModal.form.code" type="text" required :disabled="roleModal.isEdit && roleModal.systemRole" placeholder="VD: ACCOUNTANT" class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono uppercase disabled:bg-slate-100" />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Tên hiển thị <span class="text-rose-500">*</span></label>
              <input v-model="roleModal.form.name" type="text" required placeholder="VD: Kế toán kho" class="w-full px-3 py-2 border border-slate-300 rounded-lg" />
            </div>
          </div>
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Mô tả</label>
            <input v-model="roleModal.form.description" type="text" class="w-full px-3 py-2 border border-slate-300 rounded-lg" />
          </div>
          <div>
            <div class="flex items-center justify-between mb-1.5">
              <span class="font-semibold text-slate-700">Phân quyền chi tiết ({{ roleModal.form.permissions.length }} quyền được chọn)</span>
              <div class="flex items-center gap-2">
                <button type="button" @click="selectAllPermissions" class="text-[11px] font-semibold text-sky-700 hover:underline">Chọn tất cả</button>
                <button type="button" @click="roleModal.form.permissions = []" class="text-[11px] font-semibold text-rose-700 hover:underline">Bỏ chọn hết</button>
              </div>
            </div>
            
            <div class="rounded-xl border border-slate-200 bg-slate-50 p-3 max-h-96 overflow-y-auto space-y-3">
              <!-- Group permissions by module -->
              <div v-for="(perms, module) in permissionsGrouped" :key="module" class="bg-white rounded-lg border border-slate-200 overflow-hidden">
                <div class="bg-slate-100 px-2.5 py-1.5 border-b border-slate-200 flex items-center justify-between gap-2">
                  <label class="flex items-center gap-2 cursor-pointer select-none">
                    <input
                      type="checkbox"
                      :checked="isModuleAllSelected(perms)"
                      :indeterminate.prop="isModuleSomeSelected(perms)"
                      @change="toggleModulePermissions(perms, $event.target.checked)"
                      class="h-3.5 w-3.5 rounded border-slate-300 text-slate-900"
                    />
                    <span class="text-[10px] font-bold text-slate-700 uppercase tracking-wider">{{ module }}</span>
                    <span class="text-[10px] font-mono text-slate-500">({{ countSelectedInModule(perms) }}/{{ perms.length }})</span>
                  </label>
                  <button
                    type="button"
                    @click="toggleModulePermissions(perms, !isModuleAllSelected(perms))"
                    class="text-[10px] font-semibold text-sky-700 hover:underline shrink-0"
                  >
                    {{ isModuleAllSelected(perms) ? 'Bỏ chọn cụm' : 'Chọn tất cả' }}
                  </button>
                </div>
                <div class="p-2 grid grid-cols-1 sm:grid-cols-2 gap-1">
                  <label v-for="perm in perms" :key="perm.code" class="flex items-start gap-2 px-2 py-1.5 rounded-md hover:bg-slate-50 cursor-pointer">
                    <input type="checkbox" :value="perm.code" v-model="roleModal.form.permissions" class="mt-0.5 h-3.5 w-3.5 rounded border-slate-300 text-slate-900" />
                    <div class="flex-1 min-w-0">
                      <div class="text-[11px] text-slate-700 leading-tight break-words">{{ perm.name }}</div>
                      <div class="text-[9px] font-mono text-slate-400 leading-tight">{{ perm.code }}</div>
                    </div>
                  </label>
                </div>
              </div>
              
              <p v-if="!permissions.length" class="col-span-full text-center text-[11px] text-slate-400 py-2">Không tải được danh mục quyền</p>
            </div>
          </div>
          <div v-if="roleModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ roleModal.error }}</div>
          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="roleModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Hủy</button>
            <button type="submit" :disabled="roleModal.submitting" class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold">{{ roleModal.submitting ? 'Đang lưu...' : (roleModal.isEdit ? 'Lưu Thay Đổi' : 'Tạo Vai Trò') }}</button>
          </div>
        </form>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { onMounted, reactive, ref, computed } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import roleService from '../services/roleService.js'
import userService from '../services/userService.js'
import { translatePermission, groupPermissionsByModule } from '../utils/permissionTranslations.js'

const activeTab = ref('roles')
const loadingRoles = ref(false)
const roles = ref([])
const permissions = ref([])
const users = ref([])
const toast = reactive({ message: '', type: 'success' })

// Computed: group permissions by module for better display
const permissionsGrouped = computed(() => {
  if (!permissions.value.length) return {}
  return groupPermissionsByModule(permissions.value)
})

const roleModal = reactive({
  isOpen: false, isEdit: false, editId: null, systemRole: false, submitting: false, error: '',
  form: { code: '', name: '', description: '', permissions: [] }
})

const assignForm = reactive({ userId: '', roleId: '', validFrom: '', validTo: '', reason: '', submitting: false })
const revokeForm = reactive({ userId: '', roleId: '', submitting: false })

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
}

function toIsoDateTime(value) {
  if (!value) return null
  return /^\d{4}-\d{2}-\d{2}T\d{2}:\d{2}$/.test(value) ? `${value}:00` : value
}

async function fetchRoles() {
  loadingRoles.value = true
  try {
    roles.value = await roleService.getRoles()
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách vai trò', 'error')
    roles.value = []
  } finally {
    loadingRoles.value = false
  }
}

async function fetchPermissions() {
  try { permissions.value = await roleService.getPermissions() } catch (err) { permissions.value = [] }
}

async function fetchUsers() {
  try {
    const res = await userService.getUsers()
    users.value = res?.data || []
  } catch (err) {
    users.value = []
  }
}

function selectAllPermissions() {
  roleModal.form.permissions = permissions.value
    .map(p => (typeof p === 'string' ? p : p?.code))
    .filter(Boolean)
}

function countSelectedInModule(perms) {
  const selected = new Set(roleModal.form.permissions)
  return (perms || []).filter(p => selected.has(p.code)).length
}

function isModuleAllSelected(perms) {
  return (perms || []).length > 0 && countSelectedInModule(perms) === perms.length
}

function isModuleSomeSelected(perms) {
  const count = countSelectedInModule(perms)
  return count > 0 && count < (perms || []).length
}

function toggleModulePermissions(perms, checked) {
  const moduleCodes = (perms || []).map(p => p.code)
  const current = new Set(roleModal.form.permissions)
  if (checked) {
    moduleCodes.forEach(code => current.add(code))
  } else {
    moduleCodes.forEach(code => current.delete(code))
  }
  roleModal.form.permissions = Array.from(current)
}

function openCreateRole() {
  roleModal.isEdit = false
  roleModal.editId = null
  roleModal.systemRole = false
  roleModal.error = ''
  roleModal.form = { code: '', name: '', description: '', permissions: [] }
  roleModal.isOpen = true
  if (!permissions.value.length) fetchPermissions()
}

function openEditRole(role) {
  roleModal.isEdit = true
  roleModal.editId = role.id
  roleModal.systemRole = Boolean(role.systemRole)
  roleModal.error = ''
  roleModal.form = {
    code: role.code || '',
    name: role.name || '',
    description: role.description || '',
    permissions: [...(role.permissions || [])]
  }
  roleModal.isOpen = true
  if (!permissions.value.length) fetchPermissions()
}

async function submitRole() {
  roleModal.error = ''
  roleModal.submitting = true
  try {
    const payload = {
      code: roleModal.form.code.trim().toUpperCase(),
      name: roleModal.form.name.trim(),
      description: roleModal.form.description?.trim() || null,
      permissions: roleModal.form.permissions
    }
    if (roleModal.isEdit) {
      await roleService.updateRole(roleModal.editId, payload)
      showToast('Đã cập nhật vai trò và phân quyền')
    } else {
      await roleService.createRole(payload)
      showToast('Đã tạo vai trò mới')
    }
    roleModal.isOpen = false
    await fetchRoles()
  } catch (err) {
    roleModal.error = err.message || 'Lưu vai trò thất bại'
  } finally {
    roleModal.submitting = false
  }
}

async function submitAssignRole() {
  assignForm.submitting = true
  try {
    await roleService.assignRole(assignForm.userId, {
      roleId: assignForm.roleId,
      validFrom: toIsoDateTime(assignForm.validFrom),
      validTo: toIsoDateTime(assignForm.validTo),
      reason: assignForm.reason?.trim() || null
    })
    showToast('Đã gán vai trò cho người dùng')
    const user = users.value.find(u => u.id === assignForm.userId)
    const role = roles.value.find(r => r.id === assignForm.roleId)
    assignForm.userId = ''
    assignForm.roleId = ''
    assignForm.validFrom = ''
    assignForm.validTo = ''
    assignForm.reason = ''
    if (user && role) showToast(`Đã gán vai trò ${role.code} cho ${user.username}`)
  } catch (err) {
    showToast(err.message || 'Gán vai trò thất bại', 'error')
  } finally {
    assignForm.submitting = false
  }
}

async function submitRevokeRole() {
  if (!window.confirm('Bạn chắc chắn muốn thu hồi vai trò này khỏi người dùng?')) return
  revokeForm.submitting = true
  try {
    await roleService.revokeRole(revokeForm.userId, revokeForm.roleId)
    showToast('Đã thu hồi vai trò')
    revokeForm.userId = ''
    revokeForm.roleId = ''
  } catch (err) {
    showToast(err.message || 'Thu hồi vai trò thất bại', 'error')
  } finally {
    revokeForm.submitting = false
  }
}

async function refreshAll() {
  await Promise.all([fetchRoles(), fetchPermissions(), fetchUsers()])
}

onMounted(refreshAll)
</script>
