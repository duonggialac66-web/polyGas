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
            <div class="flex items-center gap-1.5 shrink-0">
              <button
                v-if="isCurrentUserOwner || !isOwnerOrAdminCard(role)"
                @click="openEditRole(role)"
                class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-300 rounded shrink-0"
              >
                Sửa quyền
              </button>
              <button
                v-if="isCurrentUserOwner && !isSystemRoleCard(role)"
                @click="openDeleteRoleModal(role)"
                class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded shrink-0"
              >
                Xóa / Ngừng
              </button>
            </div>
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
                <option v-for="u in assignableUsers" :key="u.id" :value="u.id">{{ u.name }} ({{ u.username }}) · {{ formatUserRolesLabel(u) }}</option>
              </select>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Vai trò <span class="text-rose-500">*</span></label>
              <select v-model="assignForm.roleId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Chọn vai trò —</option>
                <option v-for="r in assignableRoles" :key="r.id" :value="r.id">{{ r.name }} ({{ r.code }})</option>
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
                <option v-for="u in assignableUsers" :key="u.id" :value="u.id">{{ u.name }} ({{ u.username }}) · {{ formatUserRolesLabel(u) }}</option>
              </select>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Vai trò cần thu hồi <span class="text-rose-500">*</span></label>
              <select v-model="revokeForm.roleId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Chọn vai trò —</option>
                <option v-for="r in assignableRoles" :key="r.id" :value="r.id">{{ r.name }} ({{ r.code }})</option>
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
          <div v-if="!roleModal.isEdit" class="rounded-lg border border-slate-200 bg-slate-50 p-3">
            <div class="flex items-center justify-between gap-2 mb-1">
              <label class="block font-semibold text-slate-700">
                Sao chép quyền từ vai trò mẫu (tùy chọn)
              </label>
              <button
                v-if="roleModal.templateRoleCode || roleModal.form.permissions.length"
                type="button"
                @click="resetPermissionsFromScratch"
                class="text-[11px] font-semibold text-rose-700 hover:underline"
              >
                Xóa trắng chọn từ đầu
              </button>
            </div>
            <select
              v-model="roleModal.templateRoleCode"
              @change="applyTemplateRole"
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg text-xs text-slate-800 focus:outline-none focus:border-slate-800"
            >
              <option value="">-- Tự chọn từ đầu --</option>
              <option v-for="r in templateRoleOptions" :key="r.id || r.code" :value="r.code">
                {{ r.name }} ({{ r.code }}) · {{ (r.permissions || []).length }} quyền
              </option>
            </select>
            <p class="text-[11px] text-slate-500 mt-1">
              Chọn vai trò mẫu để tự động tick toàn bộ quyền của vai trò đó, sau đó có thể thêm hoặc bớt vài quyền lẻ bên dưới.
            </p>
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
              <!-- Group permissions by module (ẩn các quyền chỉ OWNER và cụm rỗng khi non-OWNER) -->
              <div v-for="(perms, module) in modalPermissionsGrouped" :key="module" class="bg-white rounded-lg border border-slate-200 overflow-hidden">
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
                  <label
                    v-for="perm in perms"
                    :key="perm.code"
                    class="flex items-start gap-2 px-2 py-1.5 rounded-md hover:bg-slate-50 cursor-pointer transition-colors"
                  >
                    <input
                      type="checkbox"
                      :value="perm.code"
                      v-model="roleModal.form.permissions"
                      class="mt-0.5 h-3.5 w-3.5 rounded border-slate-300 text-slate-900"
                    />
                    <div class="flex-1 min-w-0">
                      <div class="text-[11px] text-slate-700 leading-tight break-words">{{ perm.name }}</div>
                      <div class="text-[9px] font-mono text-slate-400 leading-tight">{{ perm.code }}</div>
                    </div>
                  </label>
                </div>
              </div>
              
              <p v-if="!Object.keys(modalPermissionsGrouped).length" class="col-span-full text-center text-[11px] text-slate-400 py-2">Không tải được danh mục quyền</p>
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

    <!-- ===== Confirm Delete / Deactivate Custom Role Modal ===== -->
    <div v-if="deleteModal.isOpen" class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="closeDeleteRoleModal">
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 overflow-hidden">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-rose-50/70">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Xóa / Ngừng Hoạt Động Vai Trò</h3>
            <p class="text-[11px] text-slate-600 mt-0.5">
              {{ deleteModal.role?.name }} · <span class="font-mono font-bold text-slate-800">{{ deleteModal.role?.code }}</span>
            </p>
          </div>
          <button type="button" @click="closeDeleteRoleModal" :disabled="deleteModal.submitting" class="text-slate-400 hover:text-slate-600 disabled:opacity-50">✕</button>
        </div>

        <div class="p-5 space-y-3 text-xs">
          <div v-if="deleteModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700 font-medium">
            {{ deleteModal.error }}
          </div>

          <p class="text-slate-700 leading-relaxed">
            Bạn có chắc muốn xóa hoặc ngừng hoạt động vai trò tùy chỉnh <strong class="text-slate-900">{{ deleteModal.role?.name }}</strong>?
          </p>

          <div class="rounded-lg border border-amber-200 bg-amber-50 p-3 text-[11px] text-amber-800 leading-relaxed">
            • Nếu vai trò đang có nhân sự hoạt động, hệ thống sẽ chặn thao tác.<br />
            • Nếu vai trò đã có lịch sử gán/audit trước đây, hệ thống sẽ chuyển sang trạng thái <strong>Ngừng hoạt động (INACTIVE)</strong> để giữ nguyên lịch sử; ngược lại sẽ xóa vĩnh viễn.
          </div>

          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button
              type="button"
              @click="closeDeleteRoleModal"
              :disabled="deleteModal.submitting"
              class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold disabled:opacity-50"
            >
              Hủy
            </button>
            <button
              type="button"
              @click="confirmDeleteRole"
              :disabled="deleteModal.submitting"
              class="px-4 py-1.5 bg-rose-600 hover:bg-rose-700 disabled:opacity-50 text-white rounded-lg font-semibold"
            >
              {{ deleteModal.submitting ? 'Đang xử lý...' : 'Xác nhận xóa / ngừng' }}
            </button>
          </div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { onMounted, reactive, ref, computed, watch } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import roleService from '../services/roleService.js'
import userService from '../services/userService.js'
import { getRoleNames, getRole } from '../stores/auth.js'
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

const isCurrentUserOwner = computed(() => {
  const roleNames = (getRoleNames() || []).map(r => String(r || '').trim().toUpperCase().replace(/^ROLE_/, ''))
  if (roleNames.includes('OWNER')) return true
  return String(getRole() || '').trim().toUpperCase().replace(/^ROLE_/, '') === 'OWNER'
})

const RESTRICTED_OWNER_ONLY_PERMISSIONS = new Set([
  'ROLE_CREATE',
  'ROLE_UPDATE',
  'ROLE_DELETE',
  'ROLE_ASSIGN',
  'USER_DISABLE',
  'USER_DELETE'
])

function isPermissionRestricted(permCode) {
  if (isCurrentUserOwner.value) return false
  return RESTRICTED_OWNER_ONLY_PERMISSIONS.has(String(permCode || '').trim().toUpperCase())
}

const modalPermissionsGrouped = computed(() => {
  const grouped = permissionsGrouped.value || {}
  if (isCurrentUserOwner.value) return grouped
  const filtered = {}
  for (const [module, perms] of Object.entries(grouped)) {
    const visible = (perms || []).filter(p => !isPermissionRestricted(p.code))
    if (visible.length > 0) {
      filtered[module] = visible
    }
  }
  return filtered
})

function isTargetUserOwner(u) {
  if (!u) return false
  const normalize = (val) => String(val || '').trim().toUpperCase().replace(/^ROLE_/, '')
  if (normalize(u.role) === 'OWNER') return true
  const rbacCodes = [
    ...(Array.isArray(u.roleNames) ? u.roleNames : []),
    ...(Array.isArray(u.roleCodes) ? u.roleCodes : [])
  ].map(normalize)
  return rbacCodes.includes('OWNER')
}

function formatUserRolesLabel(u) {
  if (Array.isArray(u?.roleNames) && u.roleNames.length > 0) {
    return u.roleNames.join(', ')
  }
  if (Array.isArray(u?.roleCodes) && u.roleCodes.length > 0) {
    return u.roleCodes.join(', ')
  }
  return u?.role || ''
}

const assignableUsers = computed(() => {
  const list = users.value || []
  if (isCurrentUserOwner.value) return list
  return list.filter(u => !isTargetUserOwner(u))
})

const templateRoleOptions = computed(() =>
  (roles.value || []).filter(r => {
    if (r?.active === false) return false
    const code = String(r?.code || '').trim().toUpperCase()
    const perms = r?.permissions || []
    if (code === 'CUSTOMER' && perms.length === 0) return false
    if (code === 'OWNER') return false
    if (!isCurrentUserOwner.value && code === 'ADMIN') return false
    return true
  })
)

const assignableRoles = computed(() =>
  (roles.value || []).filter(r => {
    if (r?.active === false) return false
    const code = String(r?.code || '').trim().toUpperCase()
    return code !== 'OWNER' && code !== 'CUSTOMER'
  })
)

const roleModal = reactive({
  isOpen: false, isEdit: false, editId: null, systemRole: false, templateRoleCode: '', submitting: false, error: '',
  form: { code: '', name: '', description: '', permissions: [] }
})

const deleteModal = reactive({
  isOpen: false,
  role: null,
  submitting: false,
  error: ''
})

const SYSTEM_ROLE_CODES = new Set([
  'OWNER', 'ADMIN', 'ACCOUNTANT', 'CSKH', 'SHIPPER', 'CUSTOMER', 'WAREHOUSE', 'EMPLOYEE'
])

function isSystemRoleCard(role) {
  if (!role) return true
  if (role.systemRole) return true
  return SYSTEM_ROLE_CODES.has(String(role.code || '').trim().toUpperCase())
}

function isOwnerOrAdminCard(role) {
  const code = String(role?.code || '').trim().toUpperCase()
  return code === 'OWNER' || code === 'ADMIN' || Boolean(role?.protectedRole)
}

const assignForm = reactive({ userId: '', roleId: '', validFrom: '', validTo: '', reason: '', submitting: false })
const revokeForm = reactive({ userId: '', roleId: '', submitting: false })

watch(assignableUsers, (allowedList) => {
  const allowedIds = new Set((allowedList || []).map(u => u.id))
  if (assignForm.userId && !allowedIds.has(assignForm.userId)) {
    assignForm.userId = ''
  }
  if (revokeForm.userId && !allowedIds.has(revokeForm.userId)) {
    revokeForm.userId = ''
  }
}, { immediate: true })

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
    .filter(code => Boolean(code) && !isPermissionRestricted(code))
}

function countSelectedInModule(perms) {
  const selected = new Set(roleModal.form.permissions)
  return (perms || []).filter(p => selected.has(p.code)).length
}

function isModuleAllSelected(perms) {
  const selectable = (perms || []).filter(p => !isPermissionRestricted(p.code))
  if (!selectable.length) return false
  const selected = new Set(roleModal.form.permissions)
  return selectable.every(p => selected.has(p.code))
}

function isModuleSomeSelected(perms) {
  const selectable = (perms || []).filter(p => !isPermissionRestricted(p.code))
  if (!selectable.length) return false
  const selected = new Set(roleModal.form.permissions)
  const count = selectable.filter(p => selected.has(p.code)).length
  return count > 0 && count < selectable.length
}

function toggleModulePermissions(perms, checked) {
  const moduleCodes = (perms || [])
    .map(p => p.code)
    .filter(code => !checked || !isPermissionRestricted(code))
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
  roleModal.templateRoleCode = ''
  roleModal.error = ''
  roleModal.form = { code: '', name: '', description: '', permissions: [] }
  roleModal.isOpen = true
  if (!permissions.value.length) fetchPermissions()
}

function applyTemplateRole() {
  const code = roleModal.templateRoleCode
  if (!code) {
    // Chọn lại "-- Tự chọn từ đầu --": giữ nguyên lựa chọn hiện tại (hoặc dùng nút Xóa trắng chọn từ đầu)
    return
  }
  const sourceRole = (roles.value || []).find(r => r.code === code)
  roleModal.form.permissions = sourceRole
    ? (sourceRole.permissions || []).filter(p => !isPermissionRestricted(p))
    : []
}

function resetPermissionsFromScratch() {
  roleModal.templateRoleCode = ''
  roleModal.form.permissions = []
}

function openEditRole(role) {
  roleModal.isEdit = true
  roleModal.editId = role.id
  roleModal.systemRole = Boolean(role.systemRole)
  roleModal.templateRoleCode = ''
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

function openDeleteRoleModal(role) {
  deleteModal.role = role
  deleteModal.error = ''
  deleteModal.submitting = false
  deleteModal.isOpen = true
}

function closeDeleteRoleModal() {
  if (deleteModal.submitting) return
  deleteModal.isOpen = false
  deleteModal.role = null
  deleteModal.error = ''
}

async function confirmDeleteRole() {
  if (!deleteModal.role?.id) return
  deleteModal.error = ''
  deleteModal.submitting = true
  try {
    const res = await roleService.deleteRole(deleteModal.role.id)
    showToast(res?.message || 'Đã xóa / ngừng hoạt động vai trò')
    deleteModal.submitting = false
    closeDeleteRoleModal()
    await fetchRoles()
  } catch (err) {
    deleteModal.error = err?.message || 'Không thể xóa vai trò'
  } finally {
    deleteModal.submitting = false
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
