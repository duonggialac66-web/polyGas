<template>
  <EmployeeLayout :wide="true" @refresh="fetchInventories">
    <!-- Header Section (Corporate Enterprise) -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Quản Lý Kho Gas & Vỏ Rỗng</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Kho Bãi</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Kiểm soát xuất nhập bình gas đầy, luân chuyển vỏ rỗng và cảnh báo ngưỡng an toàn chống đứt hàng</p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <button 
          @click="openCreateModal"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-blue-700 hover:bg-blue-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2.5">
            <path stroke-linecap="round" stroke-linejoin="round" d="M12 4v16m8-8H4" />
          </svg>
          <span>Thêm Mặt Hàng</span>
        </button>

        <button 
          @click="openStockModalWithMode('IMPORT', null)"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-emerald-700 hover:bg-emerald-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2.5">
            <path stroke-linecap="round" stroke-linejoin="round" d="M19 14l-7 7m0 0l-7-7m7 7V3" />
          </svg>
          <span>Nhập Kho Gas</span>
        </button>

        <button 
          @click="openStockModalWithMode('EXPORT', null)"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          <svg class="w-3.5 h-3.5" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2.5">
            <path stroke-linecap="round" stroke-linejoin="round" d="M5 10l7-7m0 0l7 7m-7-7v18" />
          </svg>
          <span>Xuất Kho Gas</span>
        </button>
      </div>
    </div>

    <!-- Thông báo lỗi tải ảnh sản phẩm -->
    <div
      v-if="imageUpload.error"
      class="mb-4 flex items-start justify-between gap-3 rounded-lg border border-rose-200 bg-rose-50 px-4 py-2.5 text-xs text-rose-700"
    >
      <span>{{ imageUpload.error }}</span>
      <button class="font-bold text-rose-700 hover:text-rose-900" @click="imageUpload.error = ''">Đóng</button>
    </div>

    <!-- 4 KPI Summary Cards (Clean Corporate) -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <!-- 1. Bình Đầy Sẵn Có -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Bình Đầy Sẵn Sàng</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">
          {{ stats.totalFull }} <span class="text-xs font-normal text-slate-500">bình</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đã kiểm định, sẵn sàng xuất giao</div>
      </div>

      <!-- 2. Vỏ Rỗng Tồn Bãi -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Vỏ Bình Rỗng</div>
        <div class="text-2xl font-bold font-mono text-slate-800">
          {{ stats.totalEmpty }} <span class="text-xs font-normal text-slate-500">vỏ</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Chờ xe tải chở đi nạp lại tại trạm</div>
      </div>

      <!-- 3. Chủng Loại Mặt Hàng -->
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Chủng Loại Gas</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ inventories.length }} <span class="text-xs font-normal text-slate-500">loại</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Bình 12kg, 45kg & Gas lon mini</div>
      </div>

      <!-- 4. Cảnh Báo Nguy Cấp -->
      <div 
        class="bg-white border p-4 rounded-xl shadow-2xs"
        :class="stats.warningCount > 0 ? 'border-rose-300 bg-rose-50/15' : 'border-slate-200'"
      >
        <div class="text-[11px] font-semibold tracking-wider uppercase mb-1" :class="stats.warningCount > 0 ? 'text-rose-600' : 'text-slate-500'">
          Cảnh Báo Thiếu Hàng
        </div>
        <div class="text-2xl font-bold font-mono" :class="stats.warningCount > 0 ? 'text-rose-600' : 'text-slate-900'">
          {{ stats.warningCount }} <span class="text-xs font-normal text-slate-500">mặt hàng</span>
        </div>
        <div class="text-[10px] mt-1" :class="stats.warningCount > 0 ? 'text-rose-600' : 'text-slate-400'">
          {{ stats.warningCount > 0 ? 'Dưới ngưỡng tồn kho an toàn!' : 'Tất cả đạt định mức an toàn' }}
        </div>
      </div>
    </div>

    <!-- Inventory Table (Corporate Grid) -->
    <div class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs mb-6">
      <div class="p-4 border-b border-slate-100 flex items-center justify-between">
        <div>
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Chi Tiết Tồn Kho Từng Loại Bình</h3>
          <p class="text-xs text-slate-500 mt-0.5">Số lượng bình đầy, vỏ rỗng và định mức cảnh báo</p>
        </div>
        <div class="text-xs text-slate-500 font-medium">
          Tổng số loại: <strong class="text-slate-800">{{ inventories.length }}</strong>
        </div>
      </div>

      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Loại Bình Gas</th>
              <th class="py-2.5 px-4 text-center">Bình Đầy Sẵn Có</th>
              <th class="py-2.5 px-4 text-center">Vỏ Rỗng</th>
              <th class="py-2.5 px-4 text-center">Tổng Vỏ & Bình</th>
              <th class="py-2.5 px-4 text-center">Ngưỡng Báo Động</th>
              <th class="py-2.5 px-4 text-right">Giá Nhập Gần Nhất</th>
              <th class="py-2.5 px-4 text-center">Trạng Thái Kho</th>
              <th class="py-2.5 px-4 text-right">Thao Tác Kho</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="item in inventories" :key="item.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-2.5 px-4">
                <div class="flex items-center gap-3">
                  <span class="grid h-11 w-11 shrink-0 place-items-center overflow-hidden rounded-lg border border-slate-200 bg-slate-50">
                    <img
                      :src="resolveImageUrl(item.imageUrl)"
                      :alt="item.containerType"
                      class="h-full w-full object-contain p-1"
                      @error="(e) => (e.target.src = FALLBACK_IMAGE)"
                    />
                  </span>
                  <span class="font-bold text-slate-900">{{ item.containerType }}</span>
                </div>
              </td>

              <td class="py-3.5 px-4 text-center font-mono font-bold text-emerald-700 text-sm">
                {{ item.fullQuantity }} <span class="text-[10px] font-normal text-slate-400">bình</span>
              </td>

              <td class="py-3.5 px-4 text-center font-mono font-bold text-slate-700 text-sm">
                {{ item.emptyQuantity }} <span class="text-[10px] font-normal text-slate-400">vỏ</span>
              </td>

              <td class="py-3.5 px-4 text-center font-mono text-slate-500">
                {{ item.fullQuantity + item.emptyQuantity }}
              </td>

              <td class="py-3.5 px-4 text-center font-mono text-slate-500">
                &le; {{ item.warningThreshold }}
              </td>

              <td class="py-3.5 px-4 text-right whitespace-nowrap">
                <template v-if="priceOf(item.id)">
                  <div class="font-mono font-bold text-slate-800">{{ formatCurrency(priceOf(item.id).unitPrice) }}</div>
                  <div class="text-[10px] text-slate-400">
                    {{ priceOf(item.id).supplierName || '—' }} · {{ formatDate(priceOf(item.id).orderDate) }}
                  </div>
                </template>
                <span v-else class="text-[10px] text-slate-400">Chưa nhập lần nào</span>
              </td>

              <td class="py-3.5 px-4 text-center">
                <span 
                  v-if="item.fullQuantity <= item.warningThreshold"
                  class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-bold bg-rose-50 text-rose-700 border border-rose-200"
                >
                  Cảnh báo: Sắp hết
                </span>
                <span 
                  v-else
                  class="inline-flex items-center px-2 py-0.5 rounded text-[10px] font-semibold bg-emerald-50 text-emerald-700 border border-emerald-200"
                >
                  Đủ cung ứng
                </span>
              </td>

              <td class="py-3.5 px-4 text-right whitespace-nowrap">
                <button 
                  @click="triggerImagePick(item)"
                  :disabled="imageUpload.uploadingId === item.id"
                  class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors mr-1.5 disabled:opacity-50 disabled:cursor-not-allowed"
                >
                  {{ imageUpload.uploadingId === item.id ? 'Đang tải...' : 'Đổi ảnh' }}
                </button>
                <button 
                  @click="openEditModal(item)"
                  class="px-2 py-1 text-[11px] font-semibold text-blue-700 hover:bg-blue-50 border border-blue-200 rounded transition-colors mr-1.5"
                >
                  Sửa
                </button>
                <button 
                  @click="openDeleteConfirm(item)"
                  class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors mr-1.5"
                >
                  Xóa
                </button>
                <button 
                  @click="openStockModalWithMode('IMPORT', item)"
                  class="px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded transition-colors mr-1.5"
                >
                  + Nhập
                </button>
                <button 
                  @click="openStockModalWithMode('EXPORT', item)"
                  class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors"
                >
                  - Xuất
                </button>
              </td>
            </tr>

            <tr v-if="inventories.length === 0">
              <td colspan="8" class="py-8 text-center text-slate-400 text-xs">
                Đang tải danh sách kho...
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Stock Modal Dialog (Corporate Clean) -->
    <div 
      v-if="stockModal.isOpen" 
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
    >
      <div class="bg-white rounded-xl shadow-xl border border-slate-200 max-w-md w-full p-6 overflow-hidden">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ stockModal.mode === 'IMPORT' ? 'Phiếu Nhập Kho Gas' : 'Phiếu Xuất Kho Gas' }}
          </h3>
          <button @click="closeStockModal" class="text-slate-400 hover:text-slate-600 text-lg leading-none">
            ✕
          </button>
        </div>

        <div v-if="stockModal.error" class="mb-4 p-2.5 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-lg">
          {{ stockModal.error }}
        </div>

        <form @submit.prevent="submitStockAdjustment" class="space-y-3.5 text-xs">
          <!-- Chọn Mặt Hàng -->
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Loại Bình Gas *</label>
            <select 
              v-model="stockModal.inventoryId" 
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              required
            >
              <option v-for="inv in inventories" :key="inv.id" :value="inv.id">
                {{ inv.containerType }} (Đầy: {{ inv.fullQuantity }} | Vỏ: {{ inv.emptyQuantity }})
              </option>
            </select>
          </div>

          <!-- Hình Thức Nghiệp Vụ -->
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Hình Thức Thao Tác *</label>
            <select 
              v-model="stockModal.operationType" 
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors font-medium"
              required
            >
              <template v-if="stockModal.mode === 'IMPORT'">
                <option value="IMPORT_FULL">Nhập bình gas đầy (Từ nhà máy / trạm chiết về kho)</option>
                <option value="IMPORT_EMPTY">Nhập vỏ rỗng (Thu gom từ khách hàng / đại lý)</option>
              </template>
              <template v-else>
                <option value="EXPORT_FULL">Xuất bình đầy (Giao khách hàng / xuất cho tài xế)</option>
                <option value="EXPORT_EMPTY">Xuất vỏ rỗng (Chuyển xe tải đi nạp lại tại trạm chiết)</option>
              </template>
            </select>
          </div>

          <!-- Số Lượng -->
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Số Lượng (Bình/Vỏ) *</label>
            <input 
              type="number" 
              v-model.number="stockModal.quantity" 
              min="1" 
              required
              placeholder="VD: 10, 20..."
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
            />
          </div>

          <!-- Actions -->
          <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <button 
              type="button" 
              @click="closeStockModal"
              class="px-3.5 py-1.5 text-slate-600 hover:text-slate-800 hover:bg-slate-100 rounded-lg font-semibold transition-colors"
            >
              Hủy
            </button>
            <button 
              type="submit" 
              :disabled="stockModal.submitting"
              class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold shadow-2xs transition-colors"
            >
              {{ stockModal.submitting ? 'Đang thực hiện...' : 'Xác Nhận' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Create / Edit Modal -->
    <div
      v-if="itemModal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
    >
      <div class="bg-white rounded-xl shadow-xl border border-slate-200 max-w-lg w-full p-6 overflow-hidden">
        <div class="flex items-center justify-between pb-3 border-b border-slate-100 mb-4">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ itemModal.isEdit ? 'Sửa Thông Tin Mặt Hàng' : 'Thêm Mặt Hàng Mới' }}
          </h3>
          <button @click="closeItemModal" class="text-slate-400 hover:text-slate-600 text-lg leading-none">✕</button>
        </div>

        <div v-if="itemModal.error" class="mb-4 p-2.5 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-lg">
          {{ itemModal.error }}
        </div>

        <form @submit.prevent="submitItemForm" class="space-y-3.5 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Tên loại bình gas *</label>
            <input
              v-model.trim="itemModal.form.containerType"
              type="text"
              required
              placeholder="VD: Bình 12kg đỏ, Bình 45kg công nghiệp..."
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
            />
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số lượng bình đầy</label>
              <input
                v-model.number="itemModal.form.fullQuantity"
                type="number"
                min="0"
                placeholder="0"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số lượng vỏ rỗng</label>
              <input
                v-model.number="itemModal.form.emptyQuantity"
                type="number"
                min="0"
                placeholder="0"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              />
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Ngưỡng cảnh báo</label>
              <input
                v-model.number="itemModal.form.warningThreshold"
                type="number"
                min="0"
                placeholder="10"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Giá tham khảo (VNĐ)</label>
              <input
                v-model.number="itemModal.form.defaultMinPrice"
                type="number"
                min="0"
                placeholder="0"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors"
              />
            </div>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Mô tả</label>
            <textarea
              v-model="itemModal.form.description"
              rows="2"
              placeholder="Mô tả loại bình (không bắt buộc)..."
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 transition-colors resize-none"
            ></textarea>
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
              :disabled="itemModal.submitting"
              class="px-4 py-1.5 bg-blue-700 hover:bg-blue-800 disabled:opacity-50 text-white rounded-lg font-semibold shadow-2xs transition-colors"
            >
              {{ itemModal.submitting ? 'Đang lưu...' : (itemModal.isEdit ? 'Cập nhật' : 'Tạo mới') }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Delete Confirmation Modal -->
    <div
      v-if="deleteModal.isOpen"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs"
    >
      <div class="bg-white rounded-xl shadow-xl border border-slate-200 max-w-sm w-full p-6">
        <div class="flex items-center gap-3 mb-4">
          <div class="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-rose-100">
            <svg class="h-5 w-5 text-rose-600" fill="none" viewBox="0 0 24 24" stroke="currentColor" stroke-width="2">
              <path stroke-linecap="round" stroke-linejoin="round" d="M12 9v2m0 4h.01m-6.938 4h13.856c1.54 0 2.502-1.667 1.732-2.5L13.732 4c-.77-.833-2.694-.833-3.464 0L3.34 16.5c-.77.833.192 2.5 1.732 2.5z" />
            </svg>
          </div>
          <div>
            <h3 class="text-sm font-bold text-slate-900">Xác nhận xóa mặt hàng</h3>
            <p class="text-xs text-slate-500 mt-0.5">Thao tác này không thể hoàn tác.</p>
          </div>
        </div>

        <div v-if="deleteModal.error" class="mb-4 p-2.5 bg-rose-50 border border-rose-200 text-rose-700 text-xs rounded-lg">
          {{ deleteModal.error }}
        </div>

        <p class="text-xs text-slate-700 mb-4">
          Bạn có chắc chắn muốn xóa loại bình
          <strong class="text-slate-900">“{{ deleteModal.item?.containerType }}”</strong>?
        </p>

        <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
          <button
            type="button"
            @click="closeDeleteConfirm"
            class="px-3.5 py-1.5 text-slate-600 hover:text-slate-800 hover:bg-slate-100 rounded-lg font-semibold transition-colors"
          >
            Hủy
          </button>
          <button
            type="button"
            @click="confirmDelete"
            :disabled="deleteModal.submitting"
            class="px-4 py-1.5 bg-rose-600 hover:bg-rose-700 disabled:opacity-50 text-white rounded-lg font-semibold shadow-2xs transition-colors"
          >
            {{ deleteModal.submitting ? 'Đang xóa...' : 'Xóa' }}
          </button>
        </div>
      </div>
    </div>

    <input
      ref="imageInputRef"
      type="file"
      accept="image/jpeg,image/png,image/webp"
      class="hidden"
      @change="handleImageSelected"
    />
  </EmployeeLayout>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import { inventoryService } from '../services/inventoryService.js'
import { reportService } from '../services/reportService.js'
import { FALLBACK_IMAGE, formatCurrency, resolveImageUrl } from '../utils/shop.js'

const inventories = ref([])
const imageInputRef = ref(null)
// Giá nhập gần nhất theo inventoryId, lấy từ đơn NCC đã nhập kho mới nhất
const latestPrices = ref({})

// Trạng thái tải ảnh đại diện sản phẩm theo từng dòng kho
const imageUpload = reactive({
  targetId: '',
  uploadingId: '',
  error: ''
})

const stockModal = reactive({
  isOpen: false,
  mode: 'IMPORT', // 'IMPORT' hoặc 'EXPORT'
  inventoryId: '',
  operationType: 'IMPORT_FULL',
  quantity: 1,
  submitting: false,
  error: ''
})

const itemModal = reactive({
  isOpen: false,
  isEdit: false,
  editId: null,
  submitting: false,
  error: '',
  form: {
    containerType: '',
    fullQuantity: 0,
    emptyQuantity: 0,
    warningThreshold: 10,
    defaultMinPrice: 0,
    description: ''
  }
})

const deleteModal = reactive({
  isOpen: false,
  item: null,
  submitting: false,
  error: ''
})

const stats = computed(() => {
  const totalFull = inventories.value.reduce((sum, i) => sum + (Number(i.fullQuantity) || 0), 0)
  const totalEmpty = inventories.value.reduce((sum, i) => sum + (Number(i.emptyQuantity) || 0), 0)
  const warningCount = inventories.value.filter(i => i.fullQuantity <= i.warningThreshold).length
  return { totalFull, totalEmpty, warningCount }
})

async function fetchInventories() {
  try {
    const res = await inventoryService.getInventories()
    inventories.value = res.data || []
  } catch (err) {
    console.error('Lỗi nạp kho gas:', err)
  }
}

async function fetchLatestPrices() {
  try {
    latestPrices.value = await reportService.getLatestImportPriceMap()
  } catch (err) {
    console.warn('Lỗi nạp giá nhập gần nhất:', err)
  }
}

function priceOf(inventoryId) {
  return latestPrices.value[inventoryId] || null
}

function formatDate(value) {
  if (!value) return '—'
  const [year, month, day] = String(value).split('-')
  if (!year || !month || !day) return value
  return `${day}/${month}/${year}`
}

function openStockModalWithMode(mode, item) {
  stockModal.error = ''
  stockModal.mode = mode
  stockModal.isOpen = true
  stockModal.quantity = 1
  stockModal.inventoryId = item ? item.id : (inventories.value[0]?.id || '')
  stockModal.operationType = mode === 'IMPORT' ? 'IMPORT_FULL' : 'EXPORT_FULL'
}

function closeStockModal() {
  stockModal.isOpen = false
  stockModal.error = ''
}

async function submitStockAdjustment() {
  stockModal.error = ''
  stockModal.submitting = true
  try {
    await inventoryService.updateStock(stockModal.inventoryId, {
      quantity: stockModal.quantity,
      type: stockModal.operationType
    })
    closeStockModal()
    await fetchInventories()
  } catch (err) {
    stockModal.error = err.message || 'Thao tác kho thất bại!'
  } finally {
    stockModal.submitting = false
  }
}

function triggerImagePick(item) {
  imageUpload.error = ''
  imageUpload.targetId = item.id
  imageInputRef.value?.click()
}

async function handleImageSelected(event) {
  const file = event.target.files?.[0]
  event.target.value = ''
  if (!file) return

  const item = inventories.value.find(i => i.id === imageUpload.targetId)
  if (!item) return

  if (!['image/jpeg', 'image/png', 'image/webp'].includes(file.type)) {
    imageUpload.error = 'Chỉ hỗ trợ ảnh JPG, PNG hoặc WEBP'
    return
  }
  if (file.size > 2 * 1024 * 1024) {
    imageUpload.error = 'Ảnh tải lên không được vượt quá 2MB'
    return
  }

  imageUpload.uploadingId = item.id
  try {
    const uploaded = await inventoryService.uploadImage(file, 'products')
    await inventoryService.updateInventory(item.id, { ...item, imageUrl: uploaded.url })
    await fetchInventories()
  } catch (err) {
    imageUpload.error = err.message || 'Tải ảnh sản phẩm thất bại'
  } finally {
    imageUpload.uploadingId = ''
  }
}

onMounted(() => {
  fetchInventories()
  fetchLatestPrices()
})

// --- Create / Edit mặt hàng ---
function openCreateModal() {
  itemModal.error = ''
  itemModal.isEdit = false
  itemModal.editId = null
  itemModal.form = {
    containerType: '',
    fullQuantity: 0,
    emptyQuantity: 0,
    warningThreshold: 10,
    defaultMinPrice: 0,
    description: ''
  }
  itemModal.isOpen = true
}

function openEditModal(item) {
  itemModal.error = ''
  itemModal.isEdit = true
  itemModal.editId = item.id
  itemModal.form = {
    containerType: item.containerType || '',
    fullQuantity: item.fullQuantity || 0,
    emptyQuantity: item.emptyQuantity || 0,
    warningThreshold: item.warningThreshold || 10,
    defaultMinPrice: item.defaultMinPrice || 0,
    description: item.description || ''
  }
  itemModal.isOpen = true
}

function closeItemModal() {
  itemModal.isOpen = false
  itemModal.error = ''
}

async function submitItemForm() {
  itemModal.error = ''
  if (!itemModal.form.containerType) {
    itemModal.error = 'Tên loại bình gas không được để trống'
    return
  }
  itemModal.submitting = true
  try {
    if (itemModal.isEdit) {
      await inventoryService.updateInventory(itemModal.editId, itemModal.form)
    } else {
      await inventoryService.createInventory(itemModal.form)
    }
    closeItemModal()
    await fetchInventories()
  } catch (err) {
    itemModal.error = err.response?.data?.message || err.message || 'Lưu mặt hàng thất bại!'
  } finally {
    itemModal.submitting = false
  }
}

// --- Xóa mặt hàng ---
function openDeleteConfirm(item) {
  deleteModal.error = ''
  deleteModal.item = item
  deleteModal.isOpen = true
}

function closeDeleteConfirm() {
  deleteModal.isOpen = false
  deleteModal.error = ''
  deleteModal.item = null
}

async function confirmDelete() {
  if (!deleteModal.item) return
  deleteModal.error = ''
  deleteModal.submitting = true
  try {
    await inventoryService.deleteInventory(deleteModal.item.id)
    closeDeleteConfirm()
    await fetchInventories()
  } catch (err) {
    deleteModal.error = err.response?.data?.message || err.message || 'Xóa mặt hàng thất bại!'
  } finally {
    deleteModal.submitting = false
  }
}
</script>
