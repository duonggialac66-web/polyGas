<template>
  <EmployeeLayout :wide="true" @refresh="fetchStocktakes">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Phiếu Kiểm Kê Kho</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Đối Chiếu Tồn</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Đếm thực tế bình đầy và vỏ rỗng, chốt số liệu để cân bằng tồn kho hệ thống</p>
      </div>

      <button
        v-if="canCreate"
        @click="openCreateModal"
        class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors self-start sm:self-auto"
      >
        <ShopIcon name="plus" size="sm" />
        <span>Lập Phiếu Kiểm Kê</span>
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
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Phiếu</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ stocktakes.length }} <span class="text-xs font-normal text-slate-500">phiếu</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Theo bộ lọc hiện tại</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Đang Kiểm Kê</div>
        <div class="text-2xl font-bold font-mono text-amber-700">
          {{ stats.openCount }} <span class="text-xs font-normal text-slate-500">phiếu</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Bản nháp + đang đếm, còn sửa được</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Đã Hoàn Thành</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">
          {{ stats.completedCount }} <span class="text-xs font-normal text-slate-500">phiếu</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đã cân bằng tồn kho theo số đếm</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Tổng Lệch Phát Hiện</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ stats.totalAbsDiff }} <span class="text-xs font-normal text-slate-500">đơn vị</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Cộng dồn |lệch bình đầy| + |lệch vỏ|</div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col lg:flex-row lg:items-center gap-2">
      <div class="flex flex-wrap items-center gap-1">
        <button
          v-for="tab in statusTabs"
          :key="tab.value"
          @click="filters.status = tab.value; fetchStocktakes()"
          class="px-2.5 py-1 rounded-md text-[11px] font-semibold border transition-colors"
          :class="filters.status === tab.value
            ? 'bg-slate-900 text-white border-slate-900'
            : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
        >
          {{ tab.label }}
        </button>
      </div>

      <div class="flex flex-1 flex-col sm:flex-row gap-2">
        <input
          v-model="filters.keyword"
          @input="scheduleSearch"
          type="text"
          placeholder="Tìm theo mã phiếu, người lập hoặc ghi chú..."
          class="flex-1 px-3 py-1.5 text-xs text-slate-900 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white transition-colors placeholder:text-slate-400 font-medium"
        />
        <div class="flex items-center gap-1.5">
          <span class="text-[11px] font-semibold text-slate-500 uppercase tracking-wider">Từ</span>
          <input
            v-model="filters.fromDate"
            @change="fetchStocktakes"
            type="date"
            class="px-2 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white font-mono text-slate-700"
          />
          <span class="text-[11px] font-semibold text-slate-500 uppercase tracking-wider">đến</span>
          <input
            v-model="filters.toDate"
            @change="fetchStocktakes"
            type="date"
            class="px-2 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white font-mono text-slate-700"
          />
          <button
            v-if="filters.fromDate || filters.toDate"
            @click="clearDates"
            class="text-[11px] font-semibold text-slate-500 hover:text-slate-800 underline decoration-dotted"
          >
            Xoá lọc
          </button>
        </div>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải danh sách phiếu kiểm kê...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="stocktakes.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa có phiếu kiểm kê nào</p>
      <p class="text-xs text-slate-500 mt-1">Bấm "Lập Phiếu Kiểm Kê" để bắt đầu đối chiếu tồn kho thực tế.</p>
    </div>

    <!-- Table -->
    <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Mã Phiếu</th>
              <th class="py-2.5 px-4">Người Lập</th>
              <th class="py-2.5 px-4 text-center">Loại Bình</th>
              <th class="py-2.5 px-4 text-center">Lệch Bình Đầy</th>
              <th class="py-2.5 px-4 text-center">Lệch Vỏ Rỗng</th>
              <th class="py-2.5 px-4 text-center">Trạng Thái</th>
              <th class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="st in stocktakes" :key="st.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-4">
                <button class="font-mono font-bold text-slate-900 hover:text-sky-700 hover:underline" @click="openDetail(st)">
                  {{ st.stocktakeCode }}
                </button>
                <div class="text-[11px] text-slate-500">Ngày: {{ formatDate(st.stocktakeDate) }}</div>
              </td>

              <td class="py-3 px-4">
                <div class="font-semibold text-slate-800">{{ st.createdByName || '—' }}</div>
                <div class="text-[11px] text-slate-500 font-mono">{{ st.createdByUsername || '' }}</div>
              </td>

              <td class="py-3 px-4 text-center font-mono font-bold text-slate-800">
                {{ (st.items || []).length }}
              </td>

              <td class="py-3 px-4 text-center">
                <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-bold font-mono" :class="diffClasses(st.totalDiffFull)">
                  {{ diffText(st.totalDiffFull) }}
                </span>
              </td>

              <td class="py-3 px-4 text-center">
                <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-bold font-mono" :class="diffClasses(st.totalDiffEmpty)">
                  {{ diffText(st.totalDiffEmpty) }}
                </span>
              </td>

              <td class="py-3 px-4 text-center">
                <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-semibold" :class="stocktakeStatusMeta(st.status).classes">
                  {{ stocktakeStatusMeta(st.status).label }}
                </span>
              </td>

              <td class="py-3 px-4 text-right">
                <div class="flex flex-wrap items-center justify-end gap-1">
                  <button
                    v-if="isEditable(st) && canCount"
                    @click="openEditModal(st)"
                    class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
                  >
                    Sửa
                  </button>
                  <button
                    v-if="isEditable(st) && canComplete"
                    @click="openActionModal('complete', st)"
                    class="px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded transition-colors"
                  >
                    Hoàn thành
                  </button>
                  <button
                    v-if="isEditable(st) && canCreate"
                    @click="openActionModal('cancel', st)"
                    class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors"
                  >
                    Hủy
                  </button>
                  <button
                    v-if="st.status !== 'COMPLETED' && canCreate"
                    @click="deleteStocktake(st)"
                    class="px-2 py-1 text-[11px] font-semibold text-slate-600 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
                  >
                    Xoá
                  </button>
                  <button
                    @click="openDetail(st)"
                    class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-300 rounded transition-colors"
                  >
                    Chi tiết
                  </button>
                </div>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- ===== Form Modal ===== -->
    <div
      v-if="modal.isOpen && (modal.isEdit ? canCount : canCreate)"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeModal"
    >
      <div class="bg-white w-full max-w-4xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ modal.isEdit ? 'Cập Nhật Phiếu Kiểm Kê' : 'Lập Phiếu Kiểm Kê Kho' }}
          </h3>
          <button @click="closeModal" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitForm" class="p-5 space-y-4 text-xs">
          <div v-if="errors.general" class="p-2.5 bg-rose-50 border border-rose-200 text-rose-700 rounded-lg">
            {{ errors.general }}
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Mã Phiếu (trống sẽ tự sinh)</label>
              <input
                v-model="form.stocktakeCode"
                type="text"
                placeholder="VD: STK-20261204-A1B2C3"
                class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
              />
            </div>

            <div>
              <label class="block font-semibold text-slate-700 mb-1">Ngày Kiểm Kê</label>
              <input
                v-model="form.stocktakeDate"
                type="date"
                class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
              />
            </div>

            <div>
              <label class="block font-semibold text-slate-700 mb-1">Trạng Thái</label>
              <select
                v-model="form.status"
                class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
              >
                <option value="DRAFT">Bản nháp (chưa đếm)</option>
                <option value="IN_PROGRESS">Đang kiểm kê (đang đếm)</option>
              </select>
            </div>
          </div>

          <!-- Items -->
          <div class="rounded-xl border border-slate-200 overflow-hidden">
            <div class="flex flex-wrap items-center justify-between gap-2 px-3 py-2 bg-slate-50 border-b border-slate-200">
              <span class="text-[11px] font-bold uppercase tracking-wider text-slate-600">
                Đối Chiếu Tồn Kho ({{ form.items.length }} loại)
              </span>
              <div class="flex items-center gap-1.5">
                <button
                  type="button"
                  @click="fillAllInventories"
                  class="inline-flex items-center gap-1 px-2 py-1 text-[11px] font-semibold text-slate-700 bg-white hover:bg-slate-100 border border-slate-300 rounded transition-colors"
                >
                  Điền toàn bộ loại bình
                </button>
                <button
                  type="button"
                  @click="addItemRow"
                  class="inline-flex items-center gap-1 px-2 py-1 text-[11px] font-semibold text-slate-700 bg-white hover:bg-slate-100 border border-slate-300 rounded transition-colors"
                >
                  <ShopIcon name="plus" size="sm" />
                  Thêm dòng
                </button>
              </div>
            </div>

            <div v-if="errors.items" class="px-3 py-2 text-rose-600 border-b border-rose-100 bg-rose-50 font-medium">
              {{ errors.items }}
            </div>

            <div class="overflow-x-auto">
              <table class="w-full text-left border-collapse text-xs">
                <thead>
                  <tr class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 border-b border-slate-200">
                    <th class="py-2 px-3">Loại Bình Gas</th>
                    <th class="py-2 px-2 w-20 text-center">Tồn Đầy (HT)</th>
                    <th class="py-2 px-2 w-24 text-center">Đếm Đầy</th>
                    <th class="py-2 px-2 w-16 text-center">Lệch</th>
                    <th class="py-2 px-2 w-20 text-center">Vỏ (HT)</th>
                    <th class="py-2 px-2 w-24 text-center">Đếm Vỏ</th>
                    <th class="py-2 px-2 w-16 text-center">Lệch</th>
                    <th class="py-2 px-2 w-10"></th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="(item, index) in form.items" :key="index">
                    <td class="py-1.5 px-3">
                      <select
                        v-model="item.inventoryId"
                        @change="onInventoryChange(item)"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded focus:outline-none focus:border-slate-800 font-medium"
                      >
                        <option value="">— Chọn loại bình —</option>
                        <option v-for="inv in availableInventories(item)" :key="inv.id" :value="inv.id">
                          {{ inv.containerType }}
                        </option>
                      </select>
                    </td>

                    <td class="py-1.5 px-2 text-center font-mono text-slate-500">
                      {{ item.systemFullQty ?? '—' }}
                    </td>
                    <td class="py-1.5 px-2">
                      <input
                        v-model.number="item.actualFullQty"
                        type="number"
                        min="0"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-slate-800"
                      />
                    </td>
                    <td class="py-1.5 px-2 text-center">
                      <span class="font-mono font-bold" :class="diffTextClasses(diffFull(item))">{{ diffText(diffFull(item)) }}</span>
                    </td>

                    <td class="py-1.5 px-2 text-center font-mono text-slate-500">
                      {{ item.systemEmptyQty ?? '—' }}
                    </td>
                    <td class="py-1.5 px-2">
                      <input
                        v-model.number="item.actualEmptyQty"
                        type="number"
                        min="0"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-slate-800"
                      />
                    </td>
                    <td class="py-1.5 px-2 text-center">
                      <span class="font-mono font-bold" :class="diffTextClasses(diffEmpty(item))">{{ diffText(diffEmpty(item)) }}</span>
                    </td>

                    <td class="py-1.5 px-2 text-center">
                      <button
                        type="button"
                        @click="removeItemRow(index)"
                        :disabled="form.items.length === 1"
                        class="p-1 text-slate-400 hover:text-rose-600 disabled:opacity-30 transition-colors"
                        title="Xoá dòng"
                      >
                        <ShopIcon name="trash" size="sm" />
                      </button>
                    </td>
                  </tr>
                </tbody>
                <tfoot>
                  <tr class="border-t border-slate-200 bg-slate-50">
                    <td colspan="2" class="py-2 px-3 text-right text-[11px] font-bold uppercase tracking-wider text-slate-600">
                      Tổng lệch
                    </td>
                    <td class="py-2 px-2 text-center font-mono font-bold" :class="diffTextClasses(totals.diffFull)">
                      {{ diffText(totals.diffFull) }}
                    </td>
                    <td></td>
                    <td class="py-2 px-2 text-center font-mono font-bold" :class="diffTextClasses(totals.diffEmpty)">
                      {{ diffText(totals.diffEmpty) }}
                    </td>
                    <td></td>
                    <td></td>
                  </tr>
                </tfoot>
              </table>
            </div>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ghi Chú Phiếu</label>
            <textarea
              v-model="form.notes"
              rows="2"
              placeholder="VD: Kiểm kê định kỳ cuối tháng, đếm cùng thủ kho..."
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            ></textarea>
          </div>

          <div v-if="modal.isEdit">
            <label class="block font-semibold text-slate-700 mb-1">Lý Do Chỉnh Sửa (ghi nhật ký)</label>
            <input
              v-model="form.reason"
              type="text"
              placeholder="VD: Đếm lại khu vực B, bổ sung 2 bình..."
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            />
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
              {{ submitting ? 'Đang lưu...' : (modal.isEdit ? 'Lưu Thay Đổi' : 'Tạo Phiếu Kiểm Kê') }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Action Modal (complete / cancel) ===== -->
    <div
      v-if="action.isOpen && (action.type === 'complete' ? canComplete : canCreate)"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeActionModal"
    >
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ action.type === 'complete' ? 'Chốt Hoàn Thành Phiếu Kiểm Kê' : 'Hủy Phiếu Kiểm Kê' }}
          </h3>
          <p class="text-[11px] text-slate-500 font-mono mt-0.5">{{ action.target?.stocktakeCode }}</p>
        </div>

        <form @submit.prevent="submitAction" class="p-5 space-y-4 text-xs">
          <div
            v-if="action.type === 'complete'"
            class="rounded-lg border border-amber-200 bg-amber-50 p-3 text-amber-800 space-y-1"
          >
            <p class="font-semibold">Sau khi chốt, tồn kho sẽ được ghi đè bằng số đếm thực tế:</p>
            <p class="font-mono">
              Lệch bình đầy: {{ diffText(action.target?.totalDiffFull) }} · Lệch vỏ rỗng: {{ diffText(action.target?.totalDiffEmpty) }}
            </p>
            <p class="text-[11px]">Thao tác này không thể hoàn tác và phiếu sẽ không sửa được nữa.</p>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">
              Lý Do {{ action.type === 'cancel' ? '' : '(không bắt buộc)' }}
              <span v-if="action.type === 'cancel'" class="text-rose-500">*</span>
            </label>
            <textarea
              v-model="action.reason"
              rows="3"
              :placeholder="action.type === 'complete' ? 'VD: Đã đối chiếu cùng thủ kho, chênh lệch do hư vỏ...' : 'VD: Lập nhầm ngày kiểm kê, sẽ tạo phiếu khác'"
              class="w-full px-3 py-2 bg-white border rounded-lg focus:outline-none font-medium"
              :class="actionError ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'"
            ></textarea>
            <p v-if="actionError" class="text-rose-600 mt-1 font-medium">{{ actionError }}</p>
          </div>

          <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <button
              type="button"
              @click="closeActionModal"
              class="px-3.5 py-1.5 text-slate-600 hover:text-slate-800 hover:bg-slate-100 rounded-lg font-semibold transition-colors"
            >
              Đóng
            </button>
            <button
              type="submit"
              :disabled="actionSubmitting"
              class="px-4 py-1.5 text-white rounded-lg font-semibold shadow-2xs transition-colors disabled:opacity-50"
              :class="action.type === 'complete' ? 'bg-emerald-600 hover:bg-emerald-700' : 'bg-rose-600 hover:bg-rose-700'"
            >
              {{ actionSubmitting ? 'Đang xử lý...' : (action.type === 'complete' ? 'Chốt & Cân Bằng Kho' : 'Xác Nhận Hủy') }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Detail Modal ===== -->
    <div
      v-if="detail.isOpen"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeDetail"
    >
      <div class="bg-white w-full max-w-3xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div>
            <h3 class="text-sm font-bold text-slate-900 font-mono">{{ detail.data?.stocktakeCode || '—' }}</h3>
            <p class="text-[11px] text-slate-500">
              Ngày kiểm kê {{ formatDate(detail.data?.stocktakeDate) }} · {{ detail.data?.createdByName || '—' }}
            </p>
          </div>
          <button @click="closeDetail" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <div v-if="detail.loading" class="py-14 text-center">
          <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto"></div>
        </div>

        <div v-else-if="detail.data" class="p-5 space-y-4 text-xs">
          <div class="flex flex-wrap items-center gap-2">
            <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-semibold" :class="stocktakeStatusMeta(detail.data.status).classes">
              {{ stocktakeStatusMeta(detail.data.status).label }}
            </span>
            <span class="inline-flex items-center rounded border border-slate-200 bg-slate-50 px-2 py-0.5 text-[10px] font-semibold text-slate-600">
              {{ (detail.data.items || []).length }} loại bình
            </span>
            <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-bold font-mono" :class="diffClasses(detail.data.totalDiffFull)">
              Lệch đầy {{ diffText(detail.data.totalDiffFull) }}
            </span>
            <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-bold font-mono" :class="diffClasses(detail.data.totalDiffEmpty)">
              Lệch vỏ {{ diffText(detail.data.totalDiffEmpty) }}
            </span>
          </div>

          <div class="rounded-xl border border-slate-200 overflow-hidden">
            <div class="overflow-x-auto">
              <table class="w-full text-left border-collapse text-xs">
                <thead>
                  <tr class="bg-slate-50 text-[10px] font-semibold uppercase tracking-wider text-slate-500 border-b border-slate-200">
                    <th class="py-2 px-3">Loại Bình</th>
                    <th class="py-2 px-2 text-center">Hệ Thống (Đầy)</th>
                    <th class="py-2 px-2 text-center">Thực Tế (Đầy)</th>
                    <th class="py-2 px-2 text-center">Lệch</th>
                    <th class="py-2 px-2 text-center">Hệ Thống (Vỏ)</th>
                    <th class="py-2 px-2 text-center">Thực Tế (Vỏ)</th>
                    <th class="py-2 px-2 text-center">Lệch</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="item in detail.data.items" :key="item.id">
                    <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType || '—' }}</td>
                    <td class="py-2 px-2 text-center font-mono text-slate-600">{{ item.systemFullQty ?? 0 }}</td>
                    <td class="py-2 px-2 text-center font-mono font-bold text-slate-800">{{ item.actualFullQty ?? 0 }}</td>
                    <td class="py-2 px-2 text-center font-mono font-bold" :class="diffTextClasses(item.diffFull)">{{ diffText(item.diffFull) }}</td>
                    <td class="py-2 px-2 text-center font-mono text-slate-600">{{ item.systemEmptyQty ?? 0 }}</td>
                    <td class="py-2 px-2 text-center font-mono font-bold text-slate-800">{{ item.actualEmptyQty ?? 0 }}</td>
                    <td class="py-2 px-2 text-center font-mono font-bold" :class="diffTextClasses(item.diffEmpty)">{{ diffText(item.diffEmpty) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div v-if="detail.data.notes" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-slate-600 italic">
            "{{ detail.data.notes }}"
          </div>

          <p class="text-[11px] text-slate-400">
            Tạo lúc {{ formatDateTime(detail.data.createdAt) }} · Không sửa được sau khi hoàn thành.
          </p>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import stocktakeService, { stocktakeStatusMeta } from '../services/stocktakeService.js'
import { inventoryService } from '../services/inventoryService.js'
import { usePermissions } from '../composables/usePermissions.js'

const { hasPermission } = usePermissions()
const canViewInventory = computed(() => hasPermission('INVENTORY_VIEW'))
const canCreate = computed(() => hasPermission('STOCKTAKE_CREATE'))
const canCount = computed(() => hasPermission('STOCKTAKE_COUNT'))
const canComplete = computed(() => hasPermission('INVENTORY_ADJUST_APPROVE'))

const stocktakes = ref([])
const inventories = ref([])
const loading = ref(false)
const submitting = ref(false)
const actionSubmitting = ref(false)
const actionError = ref('')
const errors = ref({})
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({ status: '', keyword: '', fromDate: '', toDate: '' })

const statusTabs = [
  { value: '', label: 'Tất cả' },
  { value: 'DRAFT', label: 'Bản nháp' },
  { value: 'IN_PROGRESS', label: 'Đang kiểm kê' },
  { value: 'COMPLETED', label: 'Hoàn thành' },
  { value: 'CANCELLED', label: 'Đã huỷ' }
]

const modal = reactive({ isOpen: false, isEdit: false, editingId: null })
const action = reactive({ isOpen: false, type: 'complete', target: null, reason: '' })
const detail = reactive({ isOpen: false, loading: false, data: null })

const form = reactive({
  stocktakeCode: '',
  stocktakeDate: '',
  status: 'DRAFT',
  notes: '',
  reason: '',
  items: []
})

const stats = computed(() => {
  const list = stocktakes.value
  const open = list.filter(s => s.status === 'DRAFT' || s.status === 'IN_PROGRESS')
  return {
    openCount: open.length,
    completedCount: list.filter(s => s.status === 'COMPLETED').length,
    totalAbsDiff: list.reduce((sum, s) => sum + Math.abs(Number(s.totalDiffFull) || 0) + Math.abs(Number(s.totalDiffEmpty) || 0), 0)
  }
})

const totals = computed(() => {
  let diffFullTotal = 0
  let diffEmptyTotal = 0
  form.items.forEach(item => {
    diffFullTotal += diffFull(item)
    diffEmptyTotal += diffEmpty(item)
  })
  return { diffFull: diffFullTotal, diffEmpty: diffEmptyTotal }
})

function diffFull(item) {
  if (item.systemFullQty === null || item.systemFullQty === undefined || item.systemFullQty === '') return null
  const system = Number(item.systemFullQty)
  const actual = Number(item.actualFullQty)
  if (Number.isNaN(actual)) return null
  return actual - system
}

function diffEmpty(item) {
  if (item.systemEmptyQty === null || item.systemEmptyQty === undefined || item.systemEmptyQty === '') return null
  const system = Number(item.systemEmptyQty)
  const actual = Number(item.actualEmptyQty)
  if (Number.isNaN(actual)) return null
  return actual - system
}

function diffText(value) {
  if (value === null || value === undefined) return '—'
  const num = Number(value) || 0
  if (!num) return '0'
  return num > 0 ? `+${num}` : String(num)
}

function diffTextClasses(value) {
  const num = Number(value) || 0
  if (num > 0) return 'text-emerald-700'
  if (num < 0) return 'text-rose-600'
  return 'text-slate-400'
}

function diffClasses(value) {
  const num = Number(value) || 0
  if (num > 0) return 'bg-emerald-50 text-emerald-700 border-emerald-200'
  if (num < 0) return 'bg-rose-50 text-rose-700 border-rose-200'
  return 'bg-slate-50 text-slate-500 border-slate-200'
}

function isEditable(st) {
  return st.status === 'DRAFT' || st.status === 'IN_PROGRESS' || !st.status
}

function today() {
  return new Date().toISOString().slice(0, 10)
}

function formatDate(value) {
  if (!value) return '—'
  const [year, month, day] = String(value).split('-')
  if (!year || !month || !day) return value
  return `${day}/${month}/${year}`
}

function formatDateTime(value) {
  if (!value) return '—'
  const date = new Date(value)
  if (Number.isNaN(date.getTime())) return value
  return `${String(date.getDate()).padStart(2, '0')}/${String(date.getMonth() + 1).padStart(2, '0')}/${date.getFullYear()} ${String(date.getHours()).padStart(2, '0')}:${String(date.getMinutes()).padStart(2, '0')}`
}

let debounceTimer = null
let toastTimer = null

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => { toast.message = '' }, 4000)
}

function scheduleSearch() {
  clearTimeout(debounceTimer)
  debounceTimer = setTimeout(fetchStocktakes, 300)
}

function clearDates() {
  filters.fromDate = ''
  filters.toDate = ''
  fetchStocktakes()
}

async function fetchStocktakes() {
  if (!canViewInventory.value) {
    stocktakes.value = []
    return
  }
  loading.value = true
  try {
    stocktakes.value = await stocktakeService.getStocktakes({
      status: filters.status,
      keyword: filters.keyword,
      fromDate: filters.fromDate,
      toDate: filters.toDate
    })
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách phiếu kiểm kê', 'error')
  } finally {
    loading.value = false
  }
}

async function fetchInventories() {
  if (!canViewInventory.value) {
    inventories.value = []
    return
  }
  try {
    const res = await inventoryService.getInventories()
    inventories.value = res.data || []
  } catch (err) {
    console.warn('Không tải được danh mục tồn kho:', err)
  }
}

function availableInventories(currentItem) {
  const usedIds = form.items
    .filter(item => item !== currentItem && item.inventoryId)
    .map(item => item.inventoryId)
  return inventories.value.filter(inv => !usedIds.includes(inv.id))
}

function blankItem(inventory = null) {
  return {
    inventoryId: inventory ? inventory.id : '',
    systemFullQty: inventory ? Number(inventory.fullQuantity) || 0 : null,
    systemEmptyQty: inventory ? Number(inventory.emptyQuantity) || 0 : null,
    actualFullQty: inventory ? Number(inventory.fullQuantity) || 0 : 0,
    actualEmptyQty: inventory ? Number(inventory.emptyQuantity) || 0 : 0,
    notes: ''
  }
}

function onInventoryChange(item) {
  const inventory = inventories.value.find(inv => inv.id === item.inventoryId)
  if (!inventory) {
    item.systemFullQty = null
    item.systemEmptyQty = null
    return
  }
  item.systemFullQty = Number(inventory.fullQuantity) || 0
  item.systemEmptyQty = Number(inventory.emptyQuantity) || 0
  if (item.actualFullQty === null || item.actualFullQty === undefined || Number(item.actualFullQty) === 0) {
    item.actualFullQty = item.systemFullQty
  }
  if (item.actualEmptyQty === null || item.actualEmptyQty === undefined) {
    item.actualEmptyQty = item.systemEmptyQty
  }
}

function addItemRow() {
  form.items.push(blankItem())
}

function fillAllInventories() {
  const usedIds = form.items.map(item => item.inventoryId).filter(Boolean)
  const missing = inventories.value.filter(inv => !usedIds.includes(inv.id))
  if (missing.length === 0) {
    showToast('Tất cả loại bình đã có trong phiếu', 'error')
    return
  }
  missing.forEach(inv => form.items.push(blankItem(inv)))
  // Bỏ các dòng trống chưa chọn loại bình để phiếu gọn
  if (form.items.length > missing.length) {
    form.items = form.items.filter(item => item.inventoryId)
  }
  if (form.items.length === 0) form.items = [blankItem()]
}

function removeItemRow(index) {
  if (form.items.length === 1) return
  form.items.splice(index, 1)
}

function resetForm() {
  form.stocktakeCode = ''
  form.stocktakeDate = today()
  form.status = 'DRAFT'
  form.notes = ''
  form.reason = ''
  form.items = [blankItem()]
  errors.value = {}
}

function openCreateModal() {
  if (!canCreate.value) return
  resetForm()
  modal.isEdit = false
  modal.editingId = null
  modal.isOpen = true
}

async function openEditModal(st) {
  if (!canCount.value) return
  resetForm()
  modal.isEdit = true
  modal.editingId = st.id
  modal.isOpen = true

  try {
    const full = st.items && st.items.length ? st : await stocktakeService.getStocktakeById(st.id)
    form.stocktakeCode = full.stocktakeCode || ''
    form.stocktakeDate = full.stocktakeDate || today()
    form.status = full.status === 'IN_PROGRESS' ? 'IN_PROGRESS' : 'DRAFT'
    form.notes = full.notes || ''
    form.items = (full.items || []).map(item => ({
      inventoryId: item.inventoryId,
      systemFullQty: Number(item.systemFullQty) || 0,
      systemEmptyQty: Number(item.systemEmptyQty) || 0,
      actualFullQty: Number(item.actualFullQty) || 0,
      actualEmptyQty: Number(item.actualEmptyQty) || 0,
      notes: item.notes || ''
    }))
    if (form.items.length === 0) form.items = [blankItem()]
  } catch (err) {
    errors.value = { general: err.message || 'Không tải được chi tiết phiếu kiểm kê' }
  }
}

function closeModal() {
  modal.isOpen = false
  errors.value = {}
}

function validateForm() {
  const errs = {}
  const seen = new Set()
  let itemsValid = true

  form.items.forEach(item => {
    if (!item.inventoryId) itemsValid = false
    if (seen.has(item.inventoryId)) itemsValid = false
    seen.add(item.inventoryId)
    if (item.actualFullQty === null || item.actualFullQty === '' || Number(item.actualFullQty) < 0) itemsValid = false
    if (item.actualEmptyQty === null || item.actualEmptyQty === '' || Number(item.actualEmptyQty) < 0) itemsValid = false
  })

  if (form.items.length === 0) itemsValid = false
  if (!itemsValid) {
    errs.items = 'Kiểm tra lại: mỗi dòng cần chọn loại bình (không trùng nhau) và số đếm thực tế ≥ 0'
  }

  errors.value = errs
  return Object.keys(errs).length === 0
}

async function submitForm() {
  if (modal.isEdit ? !canCount.value : !canCreate.value) return
  if (!validateForm()) return

  submitting.value = true
  errors.value = {}
  try {
    const payload = {
      stocktakeCode: form.stocktakeCode ? form.stocktakeCode.trim() : null,
      stocktakeDate: form.stocktakeDate || today(),
      status: form.status,
      notes: form.notes ? form.notes.trim() : null,
      reason: form.reason ? form.reason.trim() : null,
      items: form.items.map(item => ({
        inventoryId: item.inventoryId,
        actualFullQty: Number(item.actualFullQty) || 0,
        actualEmptyQty: Number(item.actualEmptyQty) || 0,
        notes: item.notes ? item.notes.trim() : null
      }))
    }

    if (modal.isEdit) {
      await stocktakeService.updateStocktake(modal.editingId, payload)
      showToast('Đã cập nhật phiếu kiểm kê')
    } else {
      await stocktakeService.createStocktake(payload)
      showToast('Đã tạo phiếu kiểm kê')
    }

    closeModal()
    await fetchStocktakes()
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      errors.value = err.fieldErrors
    } else {
      errors.value = { general: err.message || 'Lưu phiếu kiểm kê thất bại' }
    }
  } finally {
    submitting.value = false
  }
}

function openActionModal(type, st) {
  if (type === 'complete' ? !canComplete.value : !canCreate.value) return
  action.isOpen = true
  action.type = type
  action.target = st
  action.reason = ''
  actionError.value = ''
}

function closeActionModal() {
  action.isOpen = false
  action.target = null
  action.reason = ''
  actionError.value = ''
}

async function submitAction() {
  if (action.type === 'complete' ? !canComplete.value : !canCreate.value) return
  const reason = action.reason.trim()
  if (action.type === 'cancel' && !reason) {
    actionError.value = 'Vui lòng nhập lý do hủy phiếu kiểm kê'
    return
  }

  actionSubmitting.value = true
  actionError.value = ''
  try {
    if (action.type === 'complete') {
      await stocktakeService.completeStocktake(action.target.id, reason)
      showToast(`Đã chốt phiếu ${action.target.stocktakeCode} và cân bằng tồn kho`)
    } else {
      await stocktakeService.cancelStocktake(action.target.id, reason)
      showToast(`Đã hủy phiếu ${action.target.stocktakeCode}`)
    }
    closeActionModal()
    await fetchStocktakes()
  } catch (err) {
    actionError.value = err.message || 'Thao tác thất bại'
  } finally {
    actionSubmitting.value = false
  }
}

async function deleteStocktake(st) {
  if (!canCreate.value) return
  if (!window.confirm(`Xoá vĩnh viễn phiếu ${st.stocktakeCode}? Phiếu đã hoàn thành không thể xoá.`)) return

  try {
    await stocktakeService.deleteStocktake(st.id)
    showToast(`Đã xoá phiếu ${st.stocktakeCode}`)
    await fetchStocktakes()
  } catch (err) {
    showToast(err.message || 'Xoá phiếu thất bại', 'error')
  }
}

async function openDetail(st) {
  if (!canViewInventory.value) return
  detail.isOpen = true
  detail.loading = true
  detail.data = null
  try {
    detail.data = await stocktakeService.getStocktakeById(st.id)
  } catch (err) {
    showToast(err.message || 'Không tải được chi tiết phiếu', 'error')
    detail.isOpen = false
  } finally {
    detail.loading = false
  }
}

function closeDetail() {
  detail.isOpen = false
  detail.data = null
}

onMounted(async () => {
  await Promise.all([fetchInventories(), fetchStocktakes()])
})

onBeforeUnmount(() => {
  clearTimeout(debounceTimer)
  clearTimeout(toastTimer)
})
</script>
