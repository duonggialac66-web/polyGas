<template>
  <EmployeeLayout :wide="true">
    <!-- Header Section (Corporate Enterprise) -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Quản Lý Nhân Sự &amp; Bổ Nhiệm Quản Lý</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Nhân Sự</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          Admin tạo tài khoản nhân viên, bổ nhiệm nhân viên làm Quản lý kèm giới hạn quyền hạn trong hệ thống
        </p>
      </div>

      <div v-if="isAdmin" class="flex items-center gap-2">
        <button
          @click="openCreateModal"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2.5">
            <path stroke-linecap="round" stroke-linejoin="round" d="M12 4v16m8-8H4" />
          </svg>
          <span>Tạo Tài Khoản Nhân Viên</span>
        </button>
      </div>
    </div>

    <!-- 4 KPI Summary Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Nhân Sự Nội Bộ</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ internalStaffCount }} <span class="text-xs font-normal text-slate-400">người</span></div>
        <div class="text-[10px] text-slate-400 mt-1">Admin, Quản lý &amp; Nhân viên giao gas</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Quản Lý Được Bổ Nhiệm</div>
        <div class="text-2xl font-bold font-mono text-amber-700">
          {{ managerCount }} <span class="text-xs font-normal text-slate-400">quản lý</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Nhân viên được phân quyền giới hạn</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Nhân Viên / Shipper</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ shipperCount }} <span class="text-xs font-normal text-slate-400">nhân sự</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đội ngũ tác nghiệp ngoài tuyến</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs" :class="inactiveCount > 0 ? 'border-rose-300 bg-rose-50/15' : ''">
        <div class="text-[11px] font-semibold tracking-wider uppercase mb-1" :class="inactiveCount > 0 ? 'text-rose-700' : 'text-emerald-700'">
          {{ inactiveCount > 0 ? 'Tài Khoản Tạm Khóa' : 'Đang Hoạt Động' }}
        </div>
        <div class="text-2xl font-bold font-mono" :class="inactiveCount > 0 ? 'text-rose-700' : 'text-emerald-700'">
          {{ inactiveCount > 0 ? inactiveCount : activeCount }} <span class="text-xs font-normal text-slate-400">tài khoản</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">
          {{ inactiveCount > 0 ? 'Ngừng quyền truy cập hệ thống' : 'Tài khoản ACTIVE trong hệ thống' }}
        </div>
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
          <option value="MANAGER">Quản Lý (MANAGER)</option>
          <option value="EMPLOYEE">Nhân Viên (EMPLOYEE)</option>
          <option value="CUSTOMER">Khách Hàng (CUSTOMER)</option>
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
      <div v-if="loading" class="p-8 text-center text-xs text-slate-500">
        Đang tải danh sách nhân sự...
      </div>

      <div v-else-if="users.length === 0" class="p-8 text-center text-xs text-slate-500">
        Không tìm thấy tài khoản nào phù hợp.
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Họ Tên</th>
              <th class="py-2.5 px-4">Tên Đăng Nhập</th>
              <th class="py-2.5 px-4">Số Điện Thoại</th>
              <th class="py-2.5 px-4">Vai Trò &amp; Quyền Giới Hạn</th>
              <th class="py-2.5 px-4 text-right">Lương Cơ Bản</th>
              <th class="py-2.5 px-4 text-center">Trạng Thái</th>
              <th v-if="isAdmin" class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="u in users" :key="u.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-4">
                <div class="font-bold text-slate-900">{{ u.name }}</div>
                <div class="text-[10px] text-slate-400">Vào làm: {{ u.startDate || '—' }}</div>
              </td>
              <td class="py-3 px-4 font-mono font-semibold text-slate-700">
                {{ u.username }}
              </td>
              <td class="py-3 px-4 font-mono text-slate-600">
                {{ u.phone || '—' }}
              </td>
              <td class="py-3 px-4">
                <div class="flex flex-col gap-1">
                  <span
                    class="inline-flex w-fit items-center px-2 py-0.5 rounded text-[10px] font-bold border"
                    :class="roleBadgeClass(u.role)"
                  >
                    {{ roleBadgeLabel(u.role) }}
                  </span>
                  <div v-if="u.role === 'MANAGER' && u.permissions && u.permissions.length > 0" class="flex flex-wrap gap-1 mt-0.5">
                    <span
                      v-for="perm in u.permissions"
                      :key="perm"
                      class="px-1.5 py-0.5 rounded bg-amber-50 text-amber-800 border border-amber-200 text-[10px] font-medium"
                    >
                      {{ permissionLabel(perm) }}
                    </span>
                  </div>
                </div>
              </td>
              <td class="py-3 px-4 text-right font-mono font-semibold text-slate-800">
                {{ u.role === 'CUSTOMER' ? '—' : formatCurrency(u.baseSalary) }}
              </td>
              <td class="py-3 px-4 text-center">
                <button
                  v-if="isAdmin && u.role !== 'ADMIN'"
                  @click="handleToggleStatus(u)"
                  class="px-2 py-0.5 rounded text-[10px] font-bold border transition-colors"
                  :class="u.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700 border-emerald-200 hover:bg-emerald-100' : 'bg-rose-50 text-rose-700 border-rose-200 hover:bg-rose-100'"
                  title="Nhấn để đổi trạng thái khóa/mở"
                >
                  {{ u.status === 'ACTIVE' ? 'HOẠT ĐỘNG' : 'TẠM KHÓA' }}
                </button>
                <span
                  v-else
                  class="px-2 py-0.5 rounded text-[10px] font-bold border inline-block"
                  :class="u.status === 'ACTIVE' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-rose-50 text-rose-700 border-rose-200'"
                >
                  {{ u.status === 'ACTIVE' ? 'HOẠT ĐỘNG' : 'TẠM KHÓA' }}
                </span>
              </td>
              <td v-if="isAdmin" class="py-3 px-4 text-right whitespace-nowrap">
                <button
                  v-if="u.role === 'EMPLOYEE' || u.role === 'MANAGER'"
                  @click="openAppointModal(u)"
                  class="text-amber-700 hover:text-amber-900 bg-amber-50 hover:bg-amber-100 border border-amber-200 font-semibold px-2 py-1 rounded transition-colors mr-1.5"
                >
                  {{ u.role === 'MANAGER' ? 'Phân quyền QL' : 'Bổ nhiệm QL' }}
                </button>
                <button
                  v-if="u.role !== 'CUSTOMER'"
                  @click="openEditModal(u)"
                  class="text-slate-600 hover:text-slate-900 font-semibold px-2 py-1 rounded hover:bg-slate-100 transition-colors"
                >
                  Sửa
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal Thêm / Sửa Nhân Viên (Admin) -->
    <div
      v-if="modal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
    >
      <div class="bg-white rounded-xl shadow-xl border border-slate-200 max-w-lg w-full p-6 max-h-[90vh] overflow-y-auto">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ modal.isEdit ? 'Cập Nhật Hồ Sơ Nhân Sự' : 'Tạo Tài Khoản Nhân Viên Mới' }}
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
                placeholder="VD: shipper03"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors disabled:opacity-60"
              />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">{{ modal.isEdit ? 'Mật khẩu mới (bỏ trống nếu giữ)' : 'Mật Khẩu *' }}</label>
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
                placeholder="VD: 7500000"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              />
            </div>
          </div>

          <div v-if="!modal.isEdit || (form.role === 'EMPLOYEE' || form.role === 'MANAGER')">
            <label class="block font-semibold text-slate-700 mb-1">Chức Vụ Nhân Sự *</label>
            <select
              v-model="form.role"
              required
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors font-medium"
            >
              <option value="EMPLOYEE">Nhân Viên Giao Gas (EMPLOYEE)</option>
              <option value="MANAGER">Bổ Nhiệm Làm Quản Lý (MANAGER — Quyền giới hạn)</option>
            </select>
          </div>

          <!-- Checklist quyền giới hạn khi chọn MANAGER -->
          <div v-if="form.role === 'MANAGER'" class="p-3 bg-amber-50/60 border border-amber-200 rounded-lg space-y-2">
            <div class="font-semibold text-amber-900">Phân quyền trong giới hạn hệ thống cho Quản lý *</div>
            <div class="space-y-1.5">
              <label
                v-for="perm in permissionCatalog"
                :key="perm.code"
                class="flex items-start gap-2 p-2 bg-white border border-amber-100 rounded-md cursor-pointer hover:border-amber-300"
              >
                <input
                  type="checkbox"
                  :value="perm.code"
                  v-model="form.permissions"
                  class="mt-0.5 rounded border-slate-300 text-slate-900"
                />
                <div>
                  <div class="font-semibold text-slate-800">{{ perm.label }}</div>
                  <div class="text-[11px] text-slate-500">{{ perm.description }}</div>
                </div>
              </label>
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

    <!-- Modal Bổ Nhiệm Quản Lý & Phân Quyền Giới Hạn -->
    <div
      v-if="appointModal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
    >
      <div class="bg-white rounded-xl shadow-xl border border-slate-200 max-w-lg w-full p-6 max-h-[90vh] overflow-y-auto">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <div>
            <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Bổ Nhiệm Quản Lý &amp; Giới Hạn Quyền</h3>
            <p class="text-[11px] text-slate-500 mt-0.5">
              Nhân sự: <span class="font-semibold text-slate-800">{{ appointModal.userName }}</span> ({{ appointModal.username }})
            </p>
          </div>
          <button @click="closeAppointModal" class="text-slate-400 hover:text-slate-600 text-lg leading-none">
            ✕
          </button>
        </div>

        <div v-if="appointModal.error" class="mb-4 p-2.5 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-lg">
          {{ appointModal.error }}
        </div>

        <form @submit.prevent="submitAppoint" class="space-y-3.5 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1.5">Chức vụ áp dụng</label>
            <div class="grid grid-cols-2 gap-2">
              <button
                type="button"
                @click="appointModal.role = 'MANAGER'"
                class="py-2 px-3 rounded-lg border font-semibold transition-colors"
                :class="appointModal.role === 'MANAGER'
                  ? 'border-amber-600 bg-amber-600 text-white'
                  : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'"
              >
                Quản Lý (MANAGER)
              </button>
              <button
                type="button"
                @click="appointModal.role = 'EMPLOYEE'"
                class="py-2 px-3 rounded-lg border font-semibold transition-colors"
                :class="appointModal.role === 'EMPLOYEE'
                  ? 'border-slate-900 bg-slate-900 text-white'
                  : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'"
              >
                Nhân Viên (Miễn nhiệm)
              </button>
            </div>
          </div>

          <div v-if="appointModal.role === 'MANAGER'" class="p-3 bg-amber-50/60 border border-amber-200 rounded-lg space-y-2">
            <div class="flex items-center justify-between">
              <span class="font-semibold text-amber-900">Chọn quyền trong giới hạn hệ thống *</span>
              <span class="text-[10px] text-amber-700">Đã chọn: {{ appointModal.permissions.length }}</span>
            </div>
            <p class="text-[11px] text-amber-800">
              Lưu ý: Quản lý chỉ thao tác được các phân hệ được tick chọn dưới đây; không có quyền tạo/xóa Admin hay tự cấp quyền.
            </p>
            <div class="space-y-1.5">
              <label
                v-for="perm in permissionCatalog"
                :key="perm.code"
                class="flex items-start gap-2 p-2 bg-white border border-amber-100 rounded-md cursor-pointer hover:border-amber-300"
              >
                <input
                  type="checkbox"
                  :value="perm.code"
                  v-model="appointModal.permissions"
                  class="mt-0.5 rounded border-slate-300 text-amber-600"
                />
                <div>
                  <div class="font-semibold text-slate-800">{{ perm.label }}</div>
                  <div class="text-[11px] text-slate-500">{{ perm.description }}</div>
                </div>
              </label>
            </div>
          </div>

          <div v-else class="p-3 bg-slate-50 border border-slate-200 rounded-lg text-slate-600">
            Khi chuyển về vai trò <strong>Nhân Viên (EMPLOYEE)</strong>, toàn bộ quyền Quản lý trước đó sẽ tự động bị thu hồi.
          </div>

          <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <button
              type="button"
              @click="closeAppointModal"
              class="px-3.5 py-1.5 text-slate-600 hover:text-slate-800 hover:bg-slate-100 rounded-lg font-semibold transition-colors"
            >
              Hủy
            </button>
            <button
              type="submit"
              :disabled="appointModal.submitting"
              class="px-4 py-1.5 bg-amber-600 hover:bg-amber-700 disabled:opacity-50 text-white rounded-lg font-semibold shadow-2xs transition-colors"
            >
              {{ appointModal.submitting ? 'Đang cập nhật...' : 'Xác Nhận Phân Quyền' }}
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
import apiClient, { isAdminRole } from '../services/api.js'
import userService from '../services/userService.js'

const DEFAULT_PERMISSION_CATALOG = [
  { code: 'VIEW_DASHBOARD', label: 'Xem Tổng Quan & Thống Kê', description: 'Xem biểu đồ doanh thu, sản lượng và số liệu tổng hợp Dashboard' },
  { code: 'MANAGE_INVENTORY', label: 'Quản Lý Kho Gas', description: 'Xem kho, nhập/xuất bình đầy, vỏ rỗng và cập nhật ngưỡng cảnh báo' },
  { code: 'VIEW_REPORTS', label: 'Đối Soát Thu Chi & Báo Cáo', description: 'Xem báo cáo giao gas, đối soát thu chi và sổ nợ toàn hệ thống' },
  { code: 'MANAGE_CUSTOMERS', label: 'Quản Lý Khách Hàng & Giá Riêng', description: 'Quản lý danh bạ khách hàng, nợ vỏ và thiết lập giá bán riêng' },
  { code: 'MANAGE_ORDERS', label: 'Điều Phối Đơn Đặt Gas', description: 'Xác nhận đơn đặt gas online, phân công shipper và cập nhật trạng thái đơn' },
  { code: 'MANAGE_EMPLOYEES', label: 'Theo Dõi Nhân Sự (Chỉ Xem)', description: 'Xem danh sách và theo dõi trạng thái nhân viên (không được tạo/xóa/bổ nhiệm)' }
]

const isAdmin = computed(() => isAdminRole())
const users = ref([])
const permissionCatalog = ref(DEFAULT_PERMISSION_CATALOG)
const loading = ref(false)
const keyword = ref('')
const selectedRole = ref('')
const selectedStatus = ref('')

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
  role: 'EMPLOYEE',
  permissions: [],
  baseSalary: 7500000
})

const appointModal = reactive({
  isOpen: false,
  userId: null,
  userName: '',
  username: '',
  role: 'MANAGER',
  permissions: [],
  submitting: false,
  error: ''
})

const internalStaffCount = computed(() => users.value.filter(u => u.role !== 'CUSTOMER').length)
const managerCount = computed(() => users.value.filter(u => u.role === 'MANAGER').length)
const shipperCount = computed(() => users.value.filter(u => u.role === 'EMPLOYEE').length)
const activeCount = computed(() => users.value.filter(u => u.status === 'ACTIVE').length)
const inactiveCount = computed(() => users.value.filter(u => u.status === 'INACTIVE').length)

function formatCurrency(amount) {
  if (amount === undefined || amount === null) return '0 ₫'
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount)
}

function roleBadgeClass(role) {
  if (role === 'ADMIN' || role === 'ROLE_ADMIN') return 'bg-indigo-50 text-indigo-700 border-indigo-200'
  if (role === 'MANAGER') return 'bg-amber-50 text-amber-800 border-amber-200'
  if (role === 'CUSTOMER') return 'bg-emerald-50 text-emerald-700 border-emerald-200'
  return 'bg-slate-100 text-slate-700 border-slate-200'
}

function roleBadgeLabel(role) {
  if (role === 'ADMIN' || role === 'ROLE_ADMIN') return 'ADMIN'
  if (role === 'MANAGER') return 'QUẢN LÝ'
  if (role === 'CUSTOMER') return 'KHÁCH HÀNG'
  return 'NHÂN VIÊN'
}

function permissionLabel(code) {
  const found = permissionCatalog.value.find(p => p.code === code)
  return found ? found.label : code
}

async function fetchPermissionCatalog() {
  if (!isAdmin.value) return
  try {
    const list = await userService.getPermissionsCatalog()
    if (Array.isArray(list) && list.length > 0) {
      permissionCatalog.value = list
    }
  } catch (err) {
    console.warn('Dùng danh mục quyền mặc định:', err.message)
  }
}

async function fetchUsers() {
  loading.value = true
  try {
    const params = {}
    if (keyword.value) params.keyword = keyword.value
    if (selectedRole.value) params.role = selectedRole.value
    if (selectedStatus.value) params.status = selectedStatus.value

    const res = await apiClient.get('/users', { params })
    users.value = res.data || res || []
  } catch (err) {
    console.error('Lỗi tải danh sách nhân sự:', err)
  } finally {
    loading.value = false
  }
}

function openCreateModal() {
  modal.isOpen = true
  modal.isEdit = false
  modal.editId = null
  modal.error = ''
  form.name = ''
  form.username = ''
  form.password = ''
  form.phone = ''
  form.role = 'EMPLOYEE'
  form.permissions = []
  form.baseSalary = 7500000
}

function openEditModal(u) {
  modal.isOpen = true
  modal.isEdit = true
  modal.editId = u.id
  modal.error = ''
  form.name = u.name
  form.username = u.username
  form.password = ''
  form.phone = u.phone || ''
  form.role = u.role || 'EMPLOYEE'
  form.permissions = Array.isArray(u.permissions) ? [...u.permissions] : []
  form.baseSalary = u.baseSalary || 7000000
}

function closeModal() {
  modal.isOpen = false
  modal.error = ''
}

async function submitForm() {
  modal.error = ''
  if (form.role === 'MANAGER' && form.permissions.length === 0) {
    modal.error = 'Vui lòng chọn ít nhất 1 quyền hạn trong giới hạn hệ thống cho Quản lý'
    return
  }

  modal.submitting = true
  try {
    const payload = {
      name: form.name,
      username: form.username,
      phone: form.phone,
      role: form.role,
      permissions: form.role === 'MANAGER' ? form.permissions : [],
      baseSalary: form.baseSalary
    }
    if (form.password) {
      payload.password = form.password
    }

    if (modal.isEdit) {
      await apiClient.put(`/users/${modal.editId}`, payload)
    } else {
      await apiClient.post('/users', payload)
    }

    closeModal()
    await fetchUsers()
  } catch (err) {
    modal.error = err.message || 'Thao tác không thành công!'
  } finally {
    modal.submitting = false
  }
}

function openAppointModal(u) {
  appointModal.isOpen = true
  appointModal.userId = u.id
  appointModal.userName = u.name
  appointModal.username = u.username
  appointModal.role = u.role === 'MANAGER' ? 'MANAGER' : 'MANAGER'
  appointModal.permissions = Array.isArray(u.permissions) ? [...u.permissions] : []
  appointModal.error = ''
}

function closeAppointModal() {
  appointModal.isOpen = false
  appointModal.error = ''
}

async function submitAppoint() {
  appointModal.error = ''
  if (appointModal.role === 'MANAGER' && appointModal.permissions.length === 0) {
    appointModal.error = 'Vui lòng chọn ít nhất 1 quyền hạn cho nhân viên được bổ nhiệm làm Quản lý'
    return
  }

  appointModal.submitting = true
  try {
    await userService.appointManager(appointModal.userId, {
      role: appointModal.role,
      permissions: appointModal.role === 'MANAGER' ? appointModal.permissions : []
    })
    closeAppointModal()
    await fetchUsers()
  } catch (err) {
    appointModal.error = err.message || 'Không thể bổ nhiệm/cập nhật quyền!'
  } finally {
    appointModal.submitting = false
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

onMounted(async () => {
  await fetchPermissionCatalog()
  await fetchUsers()
})
</script>
