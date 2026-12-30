<template>
  <EmployeeLayout :wide="true">
    <!-- Header Section (Corporate Enterprise) -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Quản Lý Nhân Sự Nội Bộ</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">
            {{ filterRoleOptions.length ? `RBAC · ${filterRoleOptions.length} Vai Trò` : 'RBAC · Phân Quyền Động' }}
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Phân quyền nhân sự nội bộ theo vai trò động RBAC (bao gồm các vai trò hệ thống và vai trò tùy chỉnh). Tài khoản Khách hàng được quản lý riêng tại mục Khách Hàng.</p>
      </div>

      <div class="flex items-center gap-2">
        <button 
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
    <div class="w-full grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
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
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Nhân Viên Nghiệp Vụ</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ employmentCount }} <span class="text-xs font-normal text-slate-400">nhân sự</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">CSKH, Giao hàng &amp; Kế toán</div>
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
    <div class="w-full bg-white p-3 border border-slate-200 rounded-xl mb-4 flex flex-col sm:flex-row gap-3 items-stretch sm:items-center justify-between">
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
          <option v-for="r in filterRoleOptions" :key="r.code" :value="r.code">
            {{ r.label }} ({{ r.code }})
          </option>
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
    <div class="w-full bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs mb-6">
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
              <th class="py-2.5 px-3 xl:px-4 whitespace-nowrap">Nhân Viên</th>
              <th class="py-2.5 px-3 xl:px-4 whitespace-nowrap">Tên Đăng Nhập</th>
              <th class="py-2.5 px-3 xl:px-4 whitespace-nowrap">Số Điện Thoại</th>
              <th class="py-2.5 px-3 xl:px-4 text-center whitespace-nowrap">Vai Trò</th>
              <th class="py-2.5 px-3 xl:px-4 text-right whitespace-nowrap">Lương Cơ Bản</th>
              <th class="py-2.5 px-3 xl:px-4 text-center whitespace-nowrap">Trạng Thái</th>
              <th class="py-2.5 px-3 xl:px-4 text-right whitespace-nowrap w-[1%]">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="u in users" :key="u.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-3 xl:px-4">
                <div class="flex items-center gap-1.5">
                  <span class="font-bold text-slate-900">{{ u.name }}</span>
                  <span
                    v-if="u.username === currentUsername"
                    class="px-1.5 py-0.5 rounded text-[9px] font-bold bg-amber-50 text-amber-700 border border-amber-200"
                  >Bạn</span>
                </div>
                <div class="text-[10px] text-slate-400">Vào làm: {{ formatStartDate(u.startDate) }}</div>
              </td>
              <td class="py-3 px-3 xl:px-4 font-mono font-semibold text-slate-700 whitespace-nowrap">
                {{ u.username }}
              </td>
              <td class="py-3 px-3 xl:px-4 font-mono text-slate-600 whitespace-nowrap">
                {{ u.phone || '—' }}
              </td>
              <td class="py-3 px-3 xl:px-4 text-center">
                <div class="flex flex-wrap items-center justify-center gap-1">
                  <span
                    v-for="badge in userRoleBadges(u)"
                    :key="badge.code"
                    class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-bold"
                    :class="badge.badgeClass"
                  >
                    {{ badge.label }}
                  </span>
                </div>
              </td>
              <td class="py-3 px-3 xl:px-4 text-right font-mono font-semibold text-slate-800 whitespace-nowrap">
                {{ formatCurrency(u.baseSalary) }}
              </td>
              <td class="py-3 px-3 xl:px-4 text-center">
                <button 
                  @click="handleToggleStatus(u)"
                  :disabled="u.username === currentUsername"
                  class="px-2 py-0.5 rounded text-[10px] font-bold border transition-colors disabled:opacity-60 disabled:cursor-not-allowed whitespace-nowrap"
                  :class="u.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700 border-emerald-200 hover:bg-emerald-100' : 'bg-rose-50 text-rose-700 border-rose-200 hover:bg-rose-100'"
                  :title="u.username === currentUsername ? 'Không thể tự khóa tài khoản đang đăng nhập' : 'Nhấn để đổi trạng thái khóa/mở'"
                >
                  {{ u.status === 'ACTIVE' ? 'HOẠT ĐỘNG' : 'TẠM KHÓA' }}
                </button>
                <div
                  v-if="u.status === 'INACTIVE' && u.lockReason"
                  class="mt-1 max-w-[200px] mx-auto text-[10px] text-rose-600 leading-snug break-words"
                  :title="u.lockReason"
                >
                  Lý do: {{ u.lockReason }}
                </div>
              </td>
              <td class="py-3 px-3 xl:px-4 text-right whitespace-nowrap">
                <span v-if="isCustomerUser(u.role)" class="text-[11px] text-slate-400 italic">Quản lý ở Danh bạ KH</span>
                <button 
                  v-else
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
      v-if="modal.isOpen" 
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
    >
      <div class="bg-white rounded-xl shadow-xl border border-slate-200 max-w-lg w-full max-h-[90vh] overflow-y-auto p-6">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ modal.isEdit ? 'Cập Nhật Hồ Sơ Nhân Viên' : 'Thêm Nhân Viên Mới' }}
          </h3>
          <button type="button" @click="closeModal" class="text-slate-400 hover:text-slate-600 text-lg leading-none">
            ✕
          </button>
        </div>

        <div v-if="modal.error" class="mb-4 p-2.5 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-lg">
          {{ modal.error }}
        </div>

        <form @submit.prevent="submitForm" novalidate class="space-y-3.5 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Họ và Tên <span class="text-rose-500">*</span></label>
            <input 
              type="text" 
              v-model="form.name" 
              @input="clearFieldError('name')"
              placeholder="VD: Nguyễn Thị An"
              :class="fieldErrors.name
                ? 'border-rose-500 bg-rose-50/40 focus:border-rose-600'
                : 'border-slate-200 bg-slate-50 focus:bg-white focus:border-slate-800'"
              class="w-full px-3 py-2 border rounded-lg focus:outline-none transition-colors"
            />
            <p v-if="fieldErrors.name" class="mt-1 text-[11px] font-medium text-rose-600">{{ fieldErrors.name }}</p>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Tên Đăng Nhập <span class="text-rose-500">*</span></label>
              <input 
                type="text" 
                v-model="form.username" 
                @input="clearFieldError('username')"
                :disabled="modal.isEdit"
                placeholder="VD: shipper02"
                :class="fieldErrors.username
                  ? 'border-rose-500 bg-rose-50/40 focus:border-rose-600'
                  : 'border-slate-200 bg-slate-50 focus:bg-white focus:border-slate-800'"
                class="w-full px-3 py-2 border rounded-lg focus:outline-none transition-colors disabled:opacity-60"
              />
              <p v-if="fieldErrors.username" class="mt-1 text-[11px] font-medium text-rose-600">{{ fieldErrors.username }}</p>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">
                {{ modal.isEdit ? 'Mật khẩu mới (bỏ trống nếu giữ nguyên)' : 'Mật Khẩu' }}
                <span v-if="!modal.isEdit" class="text-rose-500">*</span>
              </label>
              <input 
                type="password" 
                v-model="form.password" 
                @input="clearFieldError('password')"
                placeholder="Tối thiểu 6 ký tự"
                :class="fieldErrors.password
                  ? 'border-rose-500 bg-rose-50/40 focus:border-rose-600'
                  : 'border-slate-200 bg-slate-50 focus:bg-white focus:border-slate-800'"
                class="w-full px-3 py-2 border rounded-lg focus:outline-none transition-colors"
              />
              <p v-if="fieldErrors.password" class="mt-1 text-[11px] font-medium text-rose-600">{{ fieldErrors.password }}</p>
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số Điện Thoại</label>
              <input 
                type="text" 
                v-model="form.phone" 
                @input="clearFieldError('phone')"
                placeholder="VD: 0901234567"
                :class="fieldErrors.phone
                  ? 'border-rose-500 bg-rose-50/40 focus:border-rose-600'
                  : 'border-slate-200 bg-slate-50 focus:bg-white focus:border-slate-800'"
                class="w-full px-3 py-2 border rounded-lg focus:outline-none transition-colors"
              />
              <p v-if="fieldErrors.phone" class="mt-1 text-[11px] font-medium text-rose-600">{{ fieldErrors.phone }}</p>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Lương Cơ Bản (VNĐ/Tháng)</label>
              <input 
                type="number" 
                v-model="form.baseSalary" 
                @input="clearFieldError('baseSalary')"
                min="0"
                step="500000"
                placeholder="VD: 8000000"
                :class="fieldErrors.baseSalary
                  ? 'border-rose-500 bg-rose-50/40 focus:border-rose-600'
                  : 'border-slate-200 bg-slate-50 focus:bg-white focus:border-slate-800'"
                class="w-full px-3 py-2 border rounded-lg focus:outline-none transition-colors"
              />
              <p v-if="fieldErrors.baseSalary" class="mt-1 text-[11px] font-medium text-rose-600">{{ fieldErrors.baseSalary }}</p>
            </div>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">
              Ngày vào làm <span v-if="!modal.isEdit" class="text-rose-500">*</span>
            </label>
            <input 
              type="date" 
              v-model="form.startDate" 
              @input="clearFieldError('startDate')"
              @change="clearFieldError('startDate')"
              :class="fieldErrors.startDate
                ? 'border-rose-500 bg-rose-50/40 focus:border-rose-600'
                : 'border-slate-200 bg-slate-50 focus:bg-white focus:border-slate-800'"
              class="w-full px-3 py-2 border rounded-lg focus:outline-none transition-colors font-mono"
            />
            <p v-if="fieldErrors.startDate" class="mt-1 text-[11px] font-medium text-rose-600">{{ fieldErrors.startDate }}</p>
          </div>

          <!-- Account Status (chỉ hiện khi Cập nhật nhân viên khác, không phải chính mình hoặc OWNER) -->
          <div v-if="modal.isEdit && !modal.isSelf && !modal.isOwner">
            <label class="block font-semibold text-slate-700 mb-1.5">Trạng thái tài khoản</label>
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-2">
              <label
                class="flex items-start gap-2.5 p-2.5 rounded-lg border cursor-pointer transition-colors"
                :class="form.status === 'ACTIVE'
                  ? 'border-emerald-500 bg-emerald-50/60 text-emerald-900'
                  : 'border-slate-200 bg-slate-50 text-slate-700 hover:bg-white'"
              >
                <input
                  type="radio"
                  value="ACTIVE"
                  v-model="form.status"
                  @change="clearFieldError('lockReason')"
                  class="mt-0.5 shrink-0 accent-emerald-600"
                />
                <div class="min-w-0">
                  <div class="font-bold text-xs">Đang hoạt động</div>
                  <div class="text-[10px] opacity-80">Cho phép đăng nhập hệ thống</div>
                </div>
              </label>

              <label
                class="flex items-start gap-2.5 p-2.5 rounded-lg border cursor-pointer transition-colors"
                :class="form.status === 'INACTIVE'
                  ? 'border-rose-500 bg-rose-50/70 text-rose-900'
                  : 'border-slate-200 bg-slate-50 text-slate-700 hover:bg-white'"
              >
                <input
                  type="radio"
                  value="INACTIVE"
                  v-model="form.status"
                  class="mt-0.5 shrink-0 accent-rose-600"
                />
                <div class="min-w-0">
                  <div class="font-bold text-xs">Tạm khóa / Nghỉ việc</div>
                  <div class="text-[10px] opacity-80">Chặn đăng nhập, giữ lịch sử</div>
                </div>
              </label>
            </div>

            <div
              v-if="form.status === 'INACTIVE'"
              class="mt-2 space-y-2"
            >
              <div class="rounded-lg border border-amber-300 bg-amber-50 px-3 py-2 text-[11px] font-medium text-amber-800">
                Tài khoản sẽ bị đăng xuất ngay và không thể đăng nhập lại; toàn bộ lịch sử làm việc vẫn được giữ nguyên.
              </div>
              <div>
                <label class="block font-semibold text-slate-700 mb-1">
                  Lý do tạm khóa <span class="text-rose-500">*</span>
                </label>
                <textarea
                  v-model="form.lockReason"
                  @input="clearFieldError('lockReason')"
                  rows="2"
                  maxlength="500"
                  placeholder="VD: Nghỉ việc từ 23/12/2026, tạm khóa để kiểm tra đối soát..."
                  :class="fieldErrors.lockReason
                    ? 'border-rose-500 bg-rose-50/40 focus:border-rose-600'
                    : 'border-slate-200 bg-slate-50 focus:bg-white focus:border-slate-800'"
                  class="w-full px-3 py-2 border rounded-lg focus:outline-none transition-colors resize-none"
                ></textarea>
                <p v-if="fieldErrors.lockReason" class="mt-1 text-[11px] font-medium text-rose-600">
                  {{ fieldErrors.lockReason }}
                </p>
              </div>
            </div>
          </div>

          <!-- Role Selection with Checkboxes -->
          <div>
            <label class="block font-semibold text-slate-700 mb-2">Phân quyền <span class="text-rose-500">*</span></label>
            <div
              :class="fieldErrors.selectedRoles ? 'border-rose-500 bg-rose-50/30' : 'border-slate-200 bg-slate-50'"
              class="border rounded-lg p-3 max-h-64 overflow-y-auto transition-colors"
            >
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
                    @change="clearFieldError('selectedRoles')"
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
            <p v-if="fieldErrors.selectedRoles" class="mt-1 text-[11px] font-medium text-rose-600">{{ fieldErrors.selectedRoles }}</p>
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

const users = ref([])
const roles = ref([]) // Assignable roles for modal
const allActiveRoles = ref([]) // All active internal roles (including OWNER & custom roles) for filter/labels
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
  isSelf: false,
  isOwner: false,
  submitting: false,
  error: ''
})

const form = reactive({
  name: '',
  username: '',
  password: '',
  phone: '',
  role: 'EMPLOYEE', // Keep as EMPLOYEE (backend enum)
  status: 'ACTIVE',
  lockReason: '',
  baseSalary: 7000000,
  startDate: '',
  selectedRoles: [] // Array of role IDs
})

const fieldErrors = reactive({
  name: '',
  username: '',
  password: '',
  phone: '',
  baseSalary: '',
  startDate: '',
  lockReason: '',
  selectedRoles: ''
})

function getTodayVietnamDate() {
  return new Date().toLocaleDateString('en-CA', { timeZone: 'Asia/Ho_Chi_Minh' })
}

function normalizeDateInput(val) {
  if (!val) return ''
  if (Array.isArray(val) && val.length >= 3) {
    const y = String(val[0]).padStart(4, '0')
    const m = String(val[1]).padStart(2, '0')
    const d = String(val[2]).padStart(2, '0')
    return `${y}-${m}-${d}`
  }
  const str = String(val).trim()
  const match = str.match(/^(\d{4})-(\d{2})-(\d{2})/)
  return match ? `${match[1]}-${match[2]}-${match[3]}` : ''
}

function formatStartDate(val) {
  const iso = normalizeDateInput(val)
  if (!iso) return '—'
  const [y, m, d] = iso.split('-')
  return `${d}/${m}/${y}`
}

function clearFieldError(field) {
  if (field && field in fieldErrors) {
    fieldErrors[field] = ''
  }
  modal.error = ''
}

function resetFieldErrors() {
  Object.keys(fieldErrors).forEach((k) => {
    fieldErrors[k] = ''
  })
}

function isValidIsoDate(value) {
  if (!/^\d{4}-\d{2}-\d{2}$/.test(value)) return false
  const [y, m, d] = value.split('-').map(Number)
  const dt = new Date(Date.UTC(y, m - 1, d))
  return dt.getUTCFullYear() === y && dt.getUTCMonth() === m - 1 && dt.getUTCDate() === d
}

function validateForm() {
  resetFieldErrors()
  let valid = true

  const trimmedName = String(form.name || '').trim()
  if (!trimmedName) {
    fieldErrors.name = 'Vui lòng nhập họ và tên nhân viên.'
    valid = false
  } else if (trimmedName.length < 2) {
    fieldErrors.name = 'Họ và tên phải có ít nhất 2 ký tự.'
    valid = false
  }

  if (!modal.isEdit) {
    const rawUsername = String(form.username || '')
    const trimmedUsername = rawUsername.trim()
    if (!trimmedUsername) {
      fieldErrors.username = 'Vui lòng nhập tên đăng nhập.'
      valid = false
    } else if (/\s/.test(rawUsername)) {
      fieldErrors.username = 'Tên đăng nhập không được chứa khoảng trắng.'
      valid = false
    } else if (trimmedUsername.length < 4) {
      fieldErrors.username = 'Tên đăng nhập phải có ít nhất 4 ký tự.'
      valid = false
    }

    const rawPassword = String(form.password || '')
    if (!rawPassword.trim()) {
      fieldErrors.password = 'Vui lòng nhập mật khẩu.'
      valid = false
    } else if (rawPassword.length < 6) {
      fieldErrors.password = 'Mật khẩu phải có ít nhất 6 ký tự.'
      valid = false
    }
  } else if (form.password && String(form.password).length < 6) {
    fieldErrors.password = 'Mật khẩu mới phải có ít nhất 6 ký tự.'
    valid = false
  }

  const trimmedPhone = String(form.phone || '').trim()
  if (trimmedPhone && !/^0[35789]\d{8}$/.test(trimmedPhone)) {
    fieldErrors.phone = 'Số điện thoại không hợp lệ (10 chữ số, đầu 03/05/07/08/09).'
    valid = false
  }

  const salaryStr = form.baseSalary === null || form.baseSalary === undefined ? '' : String(form.baseSalary).trim()
  const salaryNum = Number(salaryStr)
  if (!salaryStr || !Number.isFinite(salaryNum)) {
    fieldErrors.baseSalary = 'Lương cơ bản phải là số hợp lệ.'
    valid = false
  } else if (salaryNum < 0) {
    fieldErrors.baseSalary = 'Lương cơ bản không được âm.'
    valid = false
  }

  const dateVal = String(form.startDate || '').trim()
  if (!modal.isEdit) {
    if (!dateVal) {
      fieldErrors.startDate = 'Vui lòng chọn ngày vào làm.'
      valid = false
    } else if (!isValidIsoDate(dateVal)) {
      fieldErrors.startDate = 'Ngày vào làm không hợp lệ.'
      valid = false
    }
  } else if (dateVal && !isValidIsoDate(dateVal)) {
    fieldErrors.startDate = 'Ngày vào làm không hợp lệ.'
    valid = false
  }

  if (modal.isEdit && form.status === 'INACTIVE') {
    const trimmedReason = String(form.lockReason || '').trim()
    if (!trimmedReason) {
      fieldErrors.lockReason = 'Vui lòng nhập lý do tạm khóa tài khoản.'
      valid = false
    } else if (trimmedReason.length < 3) {
      fieldErrors.lockReason = 'Lý do tạm khóa phải có ít nhất 3 ký tự.'
      valid = false
    }
  }

  if (!Array.isArray(form.selectedRoles) || form.selectedRoles.length === 0) {
    fieldErrors.selectedRoles = 'Vui lòng chọn ít nhất 1 vai trò.'
    valid = false
  }

  return valid
}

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

const RBAC_ROLE_META = {
  OWNER: {
    label: 'Chủ cửa hàng',
    badgeClass: 'bg-purple-50 text-purple-700 border border-purple-200'
  },
  ADMIN: {
    label: 'Quản trị viên',
    badgeClass: 'bg-indigo-50 text-indigo-700 border border-indigo-200'
  },
  CSKH: {
    label: 'CSKH',
    badgeClass: 'bg-sky-50 text-sky-700 border border-sky-200'
  },
  SHIPPER: {
    label: 'Giao hàng',
    badgeClass: 'bg-emerald-50 text-emerald-700 border border-emerald-200'
  },
  ACCOUNTANT: {
    label: 'Kế toán',
    badgeClass: 'bg-amber-50 text-amber-700 border border-amber-200'
  },
  CUSTOMER: {
    label: 'Khách hàng',
    badgeClass: 'bg-rose-50 text-rose-700 border border-rose-200'
  },
  EMPLOYEE: {
    label: 'Nhân viên',
    badgeClass: 'bg-slate-100 text-slate-700 border border-slate-200'
  }
}

const roleMetaByCode = computed(() => {
  const map = { ...RBAC_ROLE_META }
  for (const r of allActiveRoles.value || []) {
    const code = normalizeRole(r?.code)
    if (!code || code === 'CUSTOMER') continue
    if (!map[code]) {
      map[code] = {
        label: (r?.name && String(r.name).trim()) || code,
        badgeClass: 'bg-teal-50 text-teal-700 border border-teal-200'
      }
    }
  }
  return map
})

const filterRoleOptions = computed(() => {
  if (allActiveRoles.value.length > 0) {
    return allActiveRoles.value.map(r => {
      const code = normalizeRole(r.code)
      const meta = roleMetaByCode.value[code]
      return {
        code,
        label: (r.name && String(r.name).trim()) || meta?.label || code
      }
    })
  }
  return ['OWNER', 'ADMIN', 'CSKH', 'SHIPPER', 'ACCOUNTANT'].map(code => ({
    code,
    label: RBAC_ROLE_META[code]?.label || code
  }))
})

function userRoleBadges(user) {
  if (Array.isArray(user.roleNames) && user.roleNames.length > 0) {
    return user.roleNames.map((code, idx) => {
      const normalized = normalizeRole(code)
      const meta = roleMetaByCode.value[normalized]
      const backendDisplay = Array.isArray(user.roleDisplayNames) ? user.roleDisplayNames[idx] : null
      return {
        code: normalized,
        label: (backendDisplay && String(backendDisplay).trim()) || (meta ? meta.label : code),
        badgeClass: meta ? meta.badgeClass : 'bg-teal-50 text-teal-700 border border-teal-200'
      }
    })
  }

  const r = normalizeRole(user.role)
  const meta = roleMetaByCode.value[r]
  return [{
    code: r || 'UNKNOWN',
    label: meta ? meta.label : (r || 'KHÔNG RÕ'),
    badgeClass: meta ? meta.badgeClass : 'bg-slate-100 text-slate-700 border border-slate-200'
  }]
}

const activeCount = computed(() => users.value.filter(u => u.status === 'ACTIVE' && isInternalUser(u.role)).length)
const inactiveCount = computed(() => users.value.filter(u => u.status === 'INACTIVE' && isInternalUser(u.role)).length)
const employmentCount = computed(() => {
  return users.value.filter(u => {
    if (!isInternalUser(u.role)) return false
    if (Array.isArray(u.roleNames) && u.roleNames.length > 0) {
      const normalized = u.roleNames.map(normalizeRole)
      return !normalized.includes('OWNER') && !normalized.includes('ADMIN')
    }
    return normalizeRole(u.role) === 'EMPLOYEE'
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
  try {
    const res = await apiClient.get('/roles')
    const rawList = Array.isArray(res?.data) ? res.data : (Array.isArray(res) ? res : [])
    allActiveRoles.value = rawList
      .filter(r => r && r.active !== false && normalizeRole(r.code) !== 'CUSTOMER')
      .sort((a, b) => {
        const rank = (code) => (code === 'OWNER' ? 0 : code === 'ADMIN' ? 1 : 2)
        const cA = normalizeRole(a.code)
        const cB = normalizeRole(b.code)
        return rank(cA) - rank(cB) || cA.localeCompare(cB)
      })
    // Filter out CUSTOMER roles and system OWNER role for create/edit assignment modal
    roles.value = rawList.filter(r => {
      if (r.active === false) return false
      if (r.systemRole && r.code === 'OWNER') return false
      if (r.code === 'CUSTOMER') return false
      return true
    })
    console.log('✅ Loaded internal roles:', allActiveRoles.value.length)
  } catch (err) {
    console.error('Lỗi tải danh sách vai trò:', err)
  }
}

function openCreateModal() {
  modal.isOpen = true
  modal.isEdit = false
  modal.editId = null
  modal.isSelf = false
  modal.isOwner = false
  modal.error = ''
  resetFieldErrors()
  form.name = ''
  form.username = ''
  form.password = ''
  form.phone = ''
  form.role = 'EMPLOYEE' // Backend enum value
  form.status = 'ACTIVE'
  form.lockReason = ''
  form.baseSalary = 7500000
  form.startDate = getTodayVietnamDate()
  form.selectedRoles = []
}

async function openEditModal(u) {
  if (isCustomerUser(u.role)) {
    alert('Tài khoản khách hàng được quản lý riêng tại mục Khách Hàng, không sửa vai trò tại màn Nhân sự.')
    return
  }
  modal.isOpen = true
  modal.isEdit = true
  modal.editId = u.id
  modal.isSelf = Boolean(currentUsername.value && u.username && String(u.username).toLowerCase() === String(currentUsername.value).toLowerCase())
  const hasOwnerRoleName = Array.isArray(u.roleNames) && u.roleNames.map(normalizeRole).includes('OWNER')
  modal.isOwner = normalizeRole(u.role) === 'OWNER' || hasOwnerRoleName
  modal.error = ''
  resetFieldErrors()
  form.name = u.name
  form.username = u.username
  form.password = ''
  form.phone = u.phone || ''
  const normalized = normalizeRole(u.role)
  form.role = normalized === 'ADMIN' ? 'ADMIN' : 'EMPLOYEE' // Keep EMPLOYEE
  form.status = u.status === 'INACTIVE' ? 'INACTIVE' : 'ACTIVE'
  form.lockReason = u.lockReason || ''
  const salaryNum = Number(u.baseSalary)
  form.baseSalary = Number.isFinite(salaryNum) ? salaryNum : 0
  form.startDate = normalizeDateInput(u.startDate)
  
  // Load user's current roles
  try {
    const res = await apiClient.get(`/users/${u.id}/roles`)
    const userRoles = res.data || res || []
    if (userRoles.some(r => normalizeRole(r.code) === 'OWNER')) {
      modal.isOwner = true
    }
    form.selectedRoles = userRoles.map(r => r.id || r.roleId)
    console.log('✅ Loaded user roles:', form.selectedRoles)
  } catch (err) {
    console.error('Lỗi tải vai trò của user:', err)
    form.selectedRoles = []
  }
}

function closeModal() {
  modal.isOpen = false
  modal.isSelf = false
  modal.isOwner = false
  modal.error = ''
  resetFieldErrors()
}

async function submitForm() {
  modal.error = ''
  if (!validateForm()) {
    return
  }

  modal.submitting = true
  try {
    const payload = {
      name: String(form.name).trim(),
      username: String(form.username).trim(),
      phone: String(form.phone || '').trim(),
      role: form.role,
      baseSalary: Number(form.baseSalary)
    }
    if (modal.isEdit) {
      payload.status = form.status
      payload.lockReason = form.status === 'INACTIVE' ? String(form.lockReason || '').trim() : null
    }
    if (form.startDate) {
      payload.startDate = form.startDate
    }
    if (form.password) {
      payload.password = form.password
    }

    if (modal.isEdit) {
      // Update user basic info
      await apiClient.put(`/users/${modal.editId}`, payload)
      
      // Update user roles (replace all)
      if (form.selectedRoles.length > 0) {
        await apiClient.put(`/users/${modal.editId}/roles`, {
          roleIds: form.selectedRoles
        })
      }
    } else {
      // Create user
      const res = await apiClient.post('/users', payload)
      const newUserId = res.data?.id || res.id
      
      // Assign roles to new user
      if (newUserId && form.selectedRoles.length > 0) {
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
    const msg = err?.message || 'Thao tác không thành công!'
    const lower = msg.toLowerCase()
    if (!modal.isEdit && (lower.includes('tên đăng nhập') || lower.includes('username') || lower.includes('tồn tại'))) {
      fieldErrors.username = msg
    } else {
      modal.error = msg
    }
  } finally {
    modal.submitting = false
  }
}

async function handleToggleStatus(u) {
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
