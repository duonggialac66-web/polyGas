<template>
  <EmployeeLayout :wide="true" @refresh="fetchSuppliers">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Nhà Cung Cấp Gas</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Mua Hàng</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Hồ sơ nhà cung cấp, đầu mối liên hệ và số vỏ bình đang nợ đối tác</p>
      </div>

      <button
        v-if="canCreate"
        @click="openCreateModal"
        class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors self-start sm:self-auto"
      >
        <ShopIcon name="plus" size="sm" />
        <span>Thêm Nhà Cung Cấp</span>
      </button>
    </div>

    <!-- Toast -->
    <div
      v-if="toast.message"
      class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-4 py-2.5 text-xs"
      :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'"
    >
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Nhà Cung Cấp</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ suppliers.length }} <span class="text-xs font-normal text-slate-500">đối tác</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Toàn bộ hồ sơ trong hệ thống</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Đang Hợp Tác</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">
          {{ stats.activeCount }} <span class="text-xs font-normal text-slate-500">NCC</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Có thể lập phiếu đặt hàng</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Ngừng Hoạt Động</div>
        <div class="text-2xl font-bold font-mono text-slate-700">
          {{ stats.inactiveCount }} <span class="text-xs font-normal text-slate-500">NCC</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đã khoá, giữ lại lịch sử mua hàng</div>
      </div>

      <div class="bg-white border p-4 rounded-xl shadow-2xs" :class="stats.totalOwed > 0 ? 'border-amber-300 bg-amber-50/20' : 'border-slate-200'">
        <div class="text-[11px] font-semibold tracking-wider uppercase mb-1" :class="stats.totalOwed > 0 ? 'text-amber-700' : 'text-slate-500'">
          Vỏ Bình Đang Nợ NCC
        </div>
        <div class="text-2xl font-bold font-mono" :class="stats.totalOwed > 0 ? 'text-amber-700' : 'text-slate-900'">
          {{ stats.totalOwed }} <span class="text-xs font-normal text-slate-500">vỏ</span>
        </div>
        <div class="text-[10px] mt-1" :class="stats.totalOwed > 0 ? 'text-amber-700' : 'text-slate-400'">
          {{ stats.totalOwed > 0 ? 'Cần thu hồi vỏ để trả đối tác' : 'Không còn nợ vỏ đối tác' }}
        </div>
      </div>
    </div>

    <!-- Filter -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col sm:flex-row sm:items-center gap-2">
      <input
        v-model="filters.keyword"
        @input="scheduleSearch"
        type="text"
        placeholder="Tìm theo tên NCC, số điện thoại, mã số thuế hoặc người liên hệ..."
        class="flex-1 px-3 py-1.5 text-xs text-slate-900 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white transition-colors placeholder:text-slate-400 font-medium"
      />
      <label class="inline-flex items-center gap-2 px-2 py-1 text-xs font-semibold text-slate-600 select-none">
        <input v-model="filters.activeOnly" @change="fetchSuppliers" type="checkbox" class="h-3.5 w-3.5 rounded border-slate-300 text-slate-900 focus:ring-slate-800" />
        Chỉ đang hợp tác
      </label>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải danh sách nhà cung cấp...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="suppliers.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa có nhà cung cấp nào phù hợp</p>
      <p class="text-xs text-slate-500 mt-1">Xoá bộ lọc hoặc thêm nhà cung cấp mới để bắt đầu lập phiếu đặt hàng.</p>
    </div>

    <!-- Table -->
    <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Nhà Cung Cấp</th>
              <th class="py-2.5 px-4">Đầu Mối Liên Hệ</th>
              <th class="py-2.5 px-4">Địa Chỉ</th>
              <th class="py-2.5 px-4 text-center">Vỏ Nợ NCC</th>
              <th class="py-2.5 px-4 text-center">Trạng Thái</th>
              <th class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <template v-for="item in suppliers" :key="item.id">
            <tr class="hover:bg-slate-50/70 transition-colors cursor-pointer" @click="toggleExpand(item.id)">
              <td class="py-3 px-4">
                <div class="flex items-center gap-2">
                  <span class="text-slate-400 text-[10px]" :class="expandedId === item.id ? 'rotate-90' : ''">▶</span>
                  <div>
                    <div class="font-bold text-slate-900">{{ item.name }}</div>
                    <div class="text-[11px] text-slate-500 font-mono">MST: {{ item.taxCode || '—' }}</div>
                  </div>
                </div>
              </td>

              <td class="py-3 px-4">
                <div class="font-semibold text-slate-800">{{ item.contactPerson || '—' }}</div>
                <div class="text-[11px] text-slate-500 font-mono">{{ item.phone || 'Chưa có SĐT' }}</div>
              </td>

              <td class="py-3 px-4 text-slate-600 max-w-xs">
                <span class="line-clamp-2">{{ item.address || 'Chưa cập nhật địa chỉ' }}</span>
              </td>

              <td class="py-3 px-4 text-center">
                <span
                  class="inline-flex min-w-8 items-center justify-center rounded px-2 py-0.5 font-mono text-sm font-bold"
                  :class="item.owedEmptyQty > 0 ? 'bg-amber-50 text-amber-700 border border-amber-200' : 'text-slate-400'"
                >
                  {{ item.owedEmptyQty || 0 }}
                </span>
              </td>

              <td class="py-3 px-4 text-center">
                <span
                  v-if="item.isActive"
                  class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200"
                >
                  Đang hợp tác
                </span>
                <span
                  v-else
                  class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-semibold bg-slate-100 text-slate-600 border border-slate-200"
                >
                  Ngừng hoạt động
                </span>
              </td>

              <td class="py-3 px-4 text-right whitespace-nowrap" @click.stop>
                <button
                  @click="toggleExpand(item.id)"
                  class="px-2 py-1 text-[11px] font-semibold text-sky-700 hover:bg-sky-50 border border-sky-200 rounded transition-colors mr-1.5"
                >
                  {{ expandedId === item.id ? 'Ẩn' : 'Loại hàng' }}
                </button>
                <button
                  v-if="canUpdate"
                  @click="openEditModal(item)"
                  class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors mr-1.5"
                >
                  Sửa
                </button>
                <button
                  v-if="canUpdate"
                  @click="confirmDelete(item)"
                  class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors"
                >
                  Xoá
                </button>
              </td>
            </tr>
            <!-- Expanded panel for supplier items -->
            <tr v-if="expandedId === item.id">
              <td colspan="6" class="p-0 bg-slate-50/50">
                <div class="px-6 py-4 border-t border-slate-200">
                  <div class="flex items-center justify-between mb-3">
                    <h4 class="text-xs font-bold text-slate-700 uppercase tracking-wider">Loại Hàng Cung Cấp</h4>
                    <button
                      v-if="canUpdate"
                      @click="openItemModal(expandedId)"
                      class="inline-flex items-center gap-1 px-2.5 py-1 bg-slate-900 hover:bg-slate-800 text-white text-[10px] font-semibold rounded transition-colors"
                    >
                      <ShopIcon name="plus" size="sm" />
                      <span>Thêm loại hàng</span>
                    </button>
                  </div>
                  <div v-if="expandedLoading" class="text-center py-4">
                    <div class="w-4 h-4 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto"></div>
                  </div>
                  <div v-else-if="expandedItems.length === 0" class="text-center py-4 text-xs text-slate-500">
                    Chưa cấu hình loại hàng. Bấm "Thêm loại hàng" để bắt đầu.
                  </div>
                  <table v-else class="w-full text-left border-collapse text-xs">
                    <thead>
                      <tr class="text-[10px] font-semibold text-slate-500 uppercase tracking-wider border-b border-slate-200">
                        <th class="py-2 px-3">Loại bình</th>
                        <th class="py-2 px-3 text-right">Đơn giá</th>
                        <th class="py-2 px-3 text-center">Ưu tiên</th>
                        <th class="py-2 px-3 text-center">Trạng thái</th>
                        <th class="py-2 px-3 text-right">Thao tác</th>
                      </tr>
                    </thead>
                    <tbody class="divide-y divide-slate-100">
                      <tr v-for="si in expandedItems" :key="si.id" class="hover:bg-white/50">
                        <td class="py-2 px-3 font-semibold text-slate-800">{{ si.gasTypeName || '—' }}</td>
                        <td class="py-2 px-3 text-right font-mono">{{ formatCurrency(si.unitPrice) }}</td>
                        <td class="py-2 px-3 text-center">
                          <span v-if="si.isPreferred" class="px-1.5 py-0.5 rounded text-[9px] font-bold bg-amber-50 text-amber-700 border border-amber-200">ƯU TIÊN</span>
                          <span v-else class="text-slate-400">—</span>
                        </td>
                        <td class="py-2 px-3 text-center">
                          <span :class="si.isActive ? 'text-emerald-600' : 'text-slate-400'" class="font-semibold">
                            {{ si.isActive ? 'Active' : 'Inactive' }}
                          </span>
                        </td>
                        <td class="py-2 px-3 text-right whitespace-nowrap">
                          <button v-if="canUpdate" @click="openEditItemModal(si)" class="px-2 py-0.5 text-[10px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors mr-1">Sửa</button>
                          <button v-if="canUpdate" @click="confirmDeleteItem(si)" class="px-2 py-0.5 text-[10px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors">Xoá</button>
                        </td>
                      </tr>
                    </tbody>
                  </table>
                </div>
              </td>
            </tr>
            </template>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Modal -->
    <div
      v-if="modal.isOpen && (modal.isEdit ? canUpdate : canCreate)"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeModal"
    >
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200 overflow-hidden">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ modal.isEdit ? 'Cập Nhật Nhà Cung Cấp' : 'Thêm Nhà Cung Cấp Mới' }}
          </h3>
          <button @click="closeModal" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitForm" class="p-5 space-y-3.5 text-xs">
          <div v-if="errors.general" class="p-2.5 bg-rose-50 border border-rose-200 text-rose-700 rounded-lg">
            {{ errors.general }}
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Tên Nhà Cung Cấp <span class="text-rose-500">*</span></label>
            <input
              v-model="form.name"
              type="text"
              placeholder="VD: Tổng Công Ty Gas Petrolimex"
              :class="[
                'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                errors.name ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
              ]"
            />
            <p v-if="errors.name" class="text-rose-600 mt-1 font-medium">{{ errors.name }}</p>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Người Liên Hệ</label>
              <input
                v-model="form.contactPerson"
                type="text"
                placeholder="VD: Ông Trần Minh Tuấn"
                class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
              />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số Điện Thoại</label>
              <input
                v-model="form.phone"
                type="tel"
                placeholder="VD: 02838291234"
                :class="[
                  'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-mono',
                  errors.phone ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
                ]"
              />
              <p v-if="errors.phone" class="text-rose-600 mt-1 font-medium">{{ errors.phone }}</p>
            </div>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Mã Số Thuế</label>
            <input
              v-model="form.taxCode"
              type="text"
              placeholder="VD: 0101234567"
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
            />
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Địa Chỉ</label>
            <input
              v-model="form.address"
              type="text"
              placeholder="VD: Số 1 Khâm Thiên, Đống Đa, Hà Nội"
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            />
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 items-end">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số Vỏ Đang Nợ NCC</label>
              <input
                v-model.number="form.owedEmptyQty"
                type="number"
                min="0"
                :class="[
                  'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-mono',
                  errors.owedEmptyQty ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
                ]"
              />
              <p v-if="errors.owedEmptyQty" class="text-rose-600 mt-1 font-medium">{{ errors.owedEmptyQty }}</p>
            </div>

            <label class="inline-flex items-center gap-2 px-3 py-2 rounded-lg border border-slate-200 bg-slate-50 font-semibold text-slate-700 select-none">
              <input v-model="form.isActive" type="checkbox" class="h-3.5 w-3.5 rounded border-slate-300 text-slate-900 focus:ring-slate-800" />
              Đang hợp tác (cho phép đặt hàng)
            </label>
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
              :disabled="submitting"
              class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold shadow-2xs transition-colors"
            >
              {{ submitting ? 'Đang lưu...' : (modal.isEdit ? 'Lưu Thay Đổi' : 'Thêm Nhà Cung Cấp') }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Modal for supplier items -->
    <div
      v-if="itemModal.isOpen && canUpdate"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeItemModal"
    >
      <div class="bg-white w-full max-w-md rounded-xl shadow-lg border border-slate-200 overflow-hidden">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ itemModal.isEdit ? 'Cập Nhật Loại Hàng' : 'Thêm Loại Hàng Cung Cấp' }}
          </h3>
          <button @click="closeItemModal" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitItemForm" class="p-5 space-y-3.5 text-xs">
          <div v-if="itemErrors.general" class="p-2.5 bg-rose-50 border border-rose-200 text-rose-700 rounded-lg">
            {{ itemErrors.general }}
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Tên Loại Gas <span class="text-rose-500">*</span></label>
            <input
              v-model="itemForm.gasTypeName"
              :disabled="itemModal.isEdit"
              type="text"
              placeholder="VD: H-Gas 12kg, Gas công nghiệp 45kg"
              :class="[
                'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                itemErrors.gasTypeName ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800',
                itemModal.isEdit ? 'bg-slate-100 cursor-not-allowed' : ''
              ]"
            />
            <p v-if="itemErrors.gasTypeName" class="text-rose-600 mt-1 font-medium">{{ itemErrors.gasTypeName }}</p>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Đơn Giá Nhập <span class="text-rose-500">*</span></label>
              <input
                v-model.number="itemForm.unitPrice"
                type="number"
                min="0"
                step="1000"
                :class="[
                  'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-mono',
                  itemErrors.unitPrice ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
                ]"
              />
              <p v-if="itemErrors.unitPrice" class="text-rose-600 mt-1 font-medium">{{ itemErrors.unitPrice }}</p>
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <label class="inline-flex items-center gap-2 px-3 py-2 rounded-lg border border-slate-200 bg-slate-50 font-semibold text-slate-700 select-none">
              <input v-model="itemForm.isPreferred" type="checkbox" class="h-3.5 w-3.5 rounded border-slate-300 text-slate-900 focus:ring-slate-800" />
              Ưu tiên (NCC chính cho loại này)
            </label>
            <label class="inline-flex items-center gap-2 px-3 py-2 rounded-lg border border-slate-200 bg-slate-50 font-semibold text-slate-700 select-none">
              <input v-model="itemForm.isActive" type="checkbox" class="h-3.5 w-3.5 rounded border-slate-300 text-slate-900 focus:ring-slate-800" />
              Đang áp dụng
            </label>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ghi Chú</label>
            <input
              v-model="itemForm.notes"
              type="text"
              placeholder="VD: Giá áp dụng từ tháng 12/2026"
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            />
          </div>

          <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <button
              type="button"
              @click="closeItemModal"
              class="px-3.5 py-1.5 text-slate-600 hover:text-slate-800 hover:bg-slate-100 rounded-lg font-semibold transition-colors"
            >
              Hủy
            </button>
            <button
              type="submit"
              :disabled="itemSubmitting"
              class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold shadow-2xs transition-colors"
            >
              {{ itemSubmitting ? 'Đang lưu...' : (itemModal.isEdit ? 'Lưu Thay Đổi' : 'Thêm Loại Hàng') }}
            </button>
          </div>
        </form>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import supplierService from '../services/supplierService.js'
import { supplierItemService } from '../services/supplierItemService.js'
import { inventoryService } from '../services/inventoryService.js'
import { usePermissions } from '../composables/usePermissions.js'
import { formatCurrency } from '../utils/shop.js'

const { hasPermission } = usePermissions()
const canCreate = computed(() => hasPermission('SUPPLIER_CREATE'))
const canUpdate = computed(() => hasPermission('SUPPLIER_UPDATE'))
const canViewInventory = computed(() => hasPermission('INVENTORY_VIEW'))

const suppliers = ref([])
const inventories = ref([])
const loading = ref(false)
const submitting = ref(false)
const errors = ref({})
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({ keyword: '', activeOnly: false })

const modal = reactive({ isOpen: false, isEdit: false, editingId: null })

// Expanded supplier items state
const expandedId = ref(null)
const expandedItems = ref([])
const expandedLoading = ref(false)

// Supplier item modal state
const itemModal = reactive({ isOpen: false, isEdit: false, editingId: null, supplierId: null })
const itemForm = reactive({ gasTypeName: '', unitPrice: 0, isPreferred: false, isActive: true, notes: '' })
const itemErrors = ref({})
const itemSubmitting = ref(false)

const form = reactive({
  name: '',
  phone: '',
  address: '',
  taxCode: '',
  contactPerson: '',
  owedEmptyQty: 0,
  isActive: true
})

const stats = computed(() => {
  const list = suppliers.value
  return {
    activeCount: list.filter(s => s.isActive).length,
    inactiveCount: list.filter(s => !s.isActive).length,
    totalOwed: list.reduce((sum, s) => sum + (Number(s.owedEmptyQty) || 0), 0)
  }
})

let debounceTimer = null
let toastTimer = null

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => {
    toast.message = ''
  }, 3500)
}

async function fetchSuppliers() {
  loading.value = true
  try {
    suppliers.value = await supplierService.getSuppliers({
      activeOnly: filters.activeOnly,
      keyword: filters.keyword
    })
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách nhà cung cấp', 'error')
  } finally {
    loading.value = false
  }
}

function scheduleSearch() {
  clearTimeout(debounceTimer)
  debounceTimer = setTimeout(fetchSuppliers, 300)
}

function resetForm() {
  form.name = ''
  form.phone = ''
  form.address = ''
  form.taxCode = ''
  form.contactPerson = ''
  form.owedEmptyQty = 0
  form.isActive = true
  errors.value = {}
}

function openCreateModal() {
  if (!canCreate.value) return
  resetForm()
  modal.isEdit = false
  modal.editingId = null
  modal.isOpen = true
}

function openEditModal(item) {
  if (!canUpdate.value) return
  resetForm()
  modal.isEdit = true
  modal.editingId = item.id
  modal.isOpen = true
  form.name = item.name || ''
  form.phone = item.phone || ''
  form.address = item.address || ''
  form.taxCode = item.taxCode || ''
  form.contactPerson = item.contactPerson || ''
  form.owedEmptyQty = Number(item.owedEmptyQty) || 0
  form.isActive = item.isActive !== false
}

function closeModal() {
  modal.isOpen = false
  errors.value = {}
}

function validateForm() {
  const errs = {}
  if (!form.name || form.name.trim().length < 2) {
    errs.name = 'Tên nhà cung cấp phải có ít nhất 2 ký tự'
  }
  if (form.phone && !/^[0-9+\-.\s()]{8,20}$/.test(form.phone.trim())) {
    errs.phone = 'Số điện thoại không hợp lệ (8-20 ký tự số)'
  }
  if (form.owedEmptyQty !== null && form.owedEmptyQty !== '' && Number(form.owedEmptyQty) < 0) {
    errs.owedEmptyQty = 'Số vỏ nợ NCC không được âm'
  }
  errors.value = errs
  return Object.keys(errs).length === 0
}

async function submitForm() {
  if (modal.isEdit ? !canUpdate.value : !canCreate.value) return
  if (!validateForm()) return

  submitting.value = true
  errors.value = {}
  try {
    const payload = {
      name: form.name.trim(),
      phone: form.phone ? form.phone.trim() : null,
      address: form.address ? form.address.trim() : null,
      taxCode: form.taxCode ? form.taxCode.trim() : null,
      contactPerson: form.contactPerson ? form.contactPerson.trim() : null,
      owedEmptyQty: Number(form.owedEmptyQty) || 0,
      isActive: Boolean(form.isActive)
    }

    if (modal.isEdit) {
      await supplierService.updateSupplier(modal.editingId, payload)
      showToast('Đã cập nhật nhà cung cấp')
    } else {
      await supplierService.createSupplier(payload)
      showToast('Đã thêm nhà cung cấp mới')
    }

    closeModal()
    await fetchSuppliers()
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      errors.value = err.fieldErrors
    } else {
      errors.value = { general: err.message || 'Lưu nhà cung cấp thất bại' }
    }
  } finally {
    submitting.value = false
  }
}

async function confirmDelete(item) {
  if (!canUpdate.value) return
  const accepted = window.confirm(
    `Xoá nhà cung cấp "${item.name}"?\n\nLưu ý: nhà cung cấp đã phát sinh phiếu đặt hàng sẽ chỉ được chuyển sang trạng thái "Ngừng hoạt động" để bảo toàn lịch sử.`
  )
  if (!accepted) return

  try {
    await supplierService.deleteSupplier(item.id)
    showToast(`Đã xử lý xoá "${item.name}"`)
    await fetchSuppliers()
  } catch (err) {
    showToast(err.message || 'Xoá nhà cung cấp thất bại', 'error')
  }
}

onMounted(() => {
  fetchSuppliers()
  fetchInventories()
})

onBeforeUnmount(() => {
  clearTimeout(debounceTimer)
  clearTimeout(toastTimer)
})

async function fetchInventories() {
  if (!canViewInventory.value) {
    inventories.value = []
    return
  }
  try {
    const res = await inventoryService.getInventories()
    inventories.value = res.data || res || []
  } catch (err) {
    console.warn('Không tải được danh sách kho:', err)
  }
}

// === Expanded supplier items ===
async function toggleExpand(supplierId) {
  if (expandedId.value === supplierId) {
    expandedId.value = null
    expandedItems.value = []
    return
  }
  expandedId.value = supplierId
  expandedLoading.value = true
  try {
    expandedItems.value = await supplierItemService.getBySupplier(supplierId)
  } catch (err) {
    showToast(err.message || 'Không tải được loại hàng', 'error')
    expandedItems.value = []
  } finally {
    expandedLoading.value = false
  }
}

function openItemModal(supplierId) {
  if (!canUpdate.value) return
  resetItemForm()
  itemModal.supplierId = supplierId
  itemModal.isEdit = false
  itemModal.editingId = null
  itemModal.isOpen = true
}

function openEditItemModal(si) {
  if (!canUpdate.value) return
  resetItemForm()
  itemModal.isEdit = true
  itemModal.editingId = si.id
  itemModal.supplierId = si.supplierId
  itemForm.gasTypeName = si.gasTypeName || ''
  itemForm.unitPrice = Number(si.unitPrice) || 0
  itemForm.isPreferred = Boolean(si.isPreferred)
  itemForm.isActive = si.isActive !== false
  itemForm.notes = si.notes || ''
  itemModal.isOpen = true
}

function closeItemModal() {
  itemModal.isOpen = false
  itemErrors.value = {}
}

function resetItemForm() {
  itemForm.inventoryId = ''
  itemForm.unitPrice = 0
  itemForm.isPreferred = false
  itemForm.isActive = true
  itemForm.notes = ''
  itemErrors.value = {}
}

function validateItemForm() {
  const errs = {}
  if (!itemForm.gasTypeName || !itemForm.gasTypeName.trim()) errs.gasTypeName = 'Vui lòng nhập tên loại gas'
  if (!itemForm.unitPrice || itemForm.unitPrice <= 0) errs.unitPrice = 'Đơn giá phải lớn hơn 0'
  itemErrors.value = errs
  return Object.keys(errs).length === 0
}

async function submitItemForm() {
  if (!canUpdate.value) return
  if (!validateItemForm()) return
  itemSubmitting.value = true
  itemErrors.value = {}
  try {
    const payload = {
      supplierId: itemModal.supplierId,
      gasTypeName: itemForm.gasTypeName.trim(),
      unitPrice: Number(itemForm.unitPrice) || 0,
      isPreferred: Boolean(itemForm.isPreferred),
      isActive: Boolean(itemForm.isActive),
      notes: itemForm.notes ? itemForm.notes.trim() : null
    }
    if (itemModal.isEdit) {
      await supplierItemService.update(itemModal.editingId, payload)
      showToast('Đã cập nhật loại hàng')
    } else {
      await supplierItemService.create(payload)
      showToast('Đã thêm loại hàng cung cấp')
    }
    closeItemModal()
    // Refresh expanded items
    if (expandedId.value) {
      expandedItems.value = await supplierItemService.getBySupplier(expandedId.value)
    }
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      itemErrors.value = err.fieldErrors
    } else {
      itemErrors.value = { general: err.message || 'Lưu loại hàng thất bại' }
    }
  } finally {
    itemSubmitting.value = false
  }
}

async function confirmDeleteItem(si) {
  if (!canUpdate.value) return
  const accepted = window.confirm(`Xoá loại hàng "${si.containerType || 'này'}" khỏi NCC?`)
  if (!accepted) return
  try {
    await supplierItemService.delete(si.id)
    showToast('Đã xoá loại hàng')
    if (expandedId.value) {
      expandedItems.value = await supplierItemService.getBySupplier(expandedId.value)
    }
  } catch (err) {
    showToast(err.message || 'Xoá loại hàng thất bại', 'error')
  }
}
</script>
