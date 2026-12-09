<template>
  <EmployeeLayout :wide="true" @refresh="fetchOrders">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Đơn Đặt Hàng Nhà Cung Cấp</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-slate-100 text-slate-700 border border-slate-200">Nhập Hàng</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Lập phiếu đặt gas, theo dõi xác nhận của đối tác và nhập kho khi hàng về</p>
      </div>

      <button
        @click="openCreateModal"
        class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors self-start sm:self-auto"
      >
        <ShopIcon name="plus" size="sm" />
        <span>Lập Đơn Đặt Hàng</span>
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
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Đơn Đặt Hàng</div>
        <div class="text-2xl font-bold font-mono text-slate-900">
          {{ orders.length }} <span class="text-xs font-normal text-slate-500">phiếu</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Toàn bộ phiếu trong hệ thống</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-sky-700 uppercase mb-1">Chờ Nhận Hàng</div>
        <div class="text-2xl font-bold font-mono text-sky-700">
          {{ stats.confirmedCount }} <span class="text-xs font-normal text-slate-500">phiếu</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Đã xác nhận, chờ hàng về kho</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Bản Nháp</div>
        <div class="text-2xl font-bold font-mono text-slate-700">
          {{ stats.draftCount }} <span class="text-xs font-normal text-slate-500">phiếu</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Còn chỉnh sửa được trước khi gửi NCC</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Giá Trị Đã Nhập</div>
        <div class="text-xl font-bold font-mono text-emerald-700">
          {{ formatCurrency(stats.receivedValue) }}
        </div>
        <div class="text-[10px] text-slate-400 mt-1">{{ stats.receivedCount }} phiếu đã nhập kho</div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col lg:flex-row lg:items-center gap-2">
      <div class="flex flex-wrap items-center gap-1">
        <button
          v-for="tab in statusTabs"
          :key="tab.value"
          @click="filters.status = tab.value; fetchOrders()"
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
          placeholder="Tìm theo mã đơn, tên NCC hoặc ghi chú..."
          class="flex-1 px-3 py-1.5 text-xs text-slate-900 bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white transition-colors placeholder:text-slate-400 font-medium"
        />
        <select
          v-model="filters.supplierId"
          @change="fetchOrders"
          class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 focus:bg-white font-medium text-slate-700"
        >
          <option value="">Tất cả nhà cung cấp</option>
          <option v-for="s in suppliers" :key="s.id" :value="s.id">{{ s.name }}</option>
        </select>
      </div>
    </div>

    <!-- Loading -->
    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải danh sách đơn đặt hàng...</p>
    </div>

    <!-- Empty -->
    <div v-else-if="orders.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa có phiếu đặt hàng nào</p>
      <p class="text-xs text-slate-500 mt-1">Bấm "Lập Đơn Đặt Hàng" để tạo phiếu nhập gas từ nhà cung cấp.</p>
    </div>

    <!-- Table -->
    <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Mã Đơn</th>
              <th class="py-2.5 px-4">Nhà Cung Cấp</th>
              <th class="py-2.5 px-4 text-center">Mặt Hàng</th>
              <th class="py-2.5 px-4 text-center">Dự Kiến Nhận</th>
              <th class="py-2.5 px-4 text-right">Tổng Tiền</th>
              <th class="py-2.5 px-4 text-center">Trạng Thái</th>
              <th class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="po in orders" :key="po.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-4">
                <button class="font-mono font-bold text-slate-900 hover:text-sky-700 hover:underline" @click="openDetail(po)">
                  {{ po.orderCode }}
                </button>
                <div class="text-[11px] text-slate-500">Lập: {{ formatDate(po.orderDate) }}</div>
              </td>

              <td class="py-3 px-4">
                <div class="font-semibold text-slate-800">{{ po.supplierName || '—' }}</div>
                <div class="text-[11px] text-slate-500 font-mono">{{ po.supplierPhone || 'Chưa có SĐT' }}</div>
              </td>

              <td class="py-3 px-4 text-center">
                <div class="font-mono font-bold text-slate-800">{{ (po.items || []).length }} loại</div>
                <div class="text-[11px] text-slate-500">{{ totalBottles(po) }} bình</div>
              </td>

              <td class="py-3 px-4 text-center text-slate-600 font-mono">
                {{ formatDate(po.expectedDate) }}
              </td>

              <td class="py-3 px-4 text-right font-mono font-bold text-slate-900">
                {{ formatCurrency(po.totalAmount) }}
              </td>

              <td class="py-3 px-4 text-center">
                <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-semibold" :class="poStatusMeta(po.status).classes">
                  {{ poStatusMeta(po.status).label }}
                </span>
              </td>

              <td class="py-3 px-4 text-right">
                <div class="flex flex-wrap items-center justify-end gap-1">
                  <button
                    v-if="po.status === 'DRAFT'"
                    @click="openEditModal(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
                  >
                    Sửa
                  </button>
                  <button
                    v-if="po.status === 'DRAFT'"
                    @click="changeStatus(po, 'CONFIRMED')"
                    class="px-2 py-1 text-[11px] font-semibold text-sky-700 hover:bg-sky-50 border border-sky-200 rounded transition-colors"
                  >
                    Xác nhận
                  </button>
                  <button
                    v-if="po.status === 'CONFIRMED'"
                    @click="receiveOrder(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded transition-colors"
                  >
                    Nhập kho
                  </button>
                  <button
                    v-if="po.status === 'DRAFT' || po.status === 'CONFIRMED'"
                    @click="changeStatus(po, 'CANCELLED')"
                    class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors"
                  >
                    Huỷ
                  </button>
                  <button
                    v-if="po.status === 'DRAFT' || po.status === 'CANCELLED'"
                    @click="deleteOrder(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-slate-600 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
                  >
                    Xoá
                  </button>
                  <button
                    @click="openDetail(po)"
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
      v-if="modal.isOpen"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeModal"
    >
      <div class="bg-white w-full max-w-3xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">
            {{ modal.isEdit ? 'Cập Nhật Đơn Đặt Hàng' : 'Lập Đơn Đặt Hàng Nhà Cung Cấp' }}
          </h3>
          <button @click="closeModal" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitForm" class="p-5 space-y-4 text-xs">
          <div v-if="errors.general" class="p-2.5 bg-rose-50 border border-rose-200 text-rose-700 rounded-lg">
            {{ errors.general }}
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Nhà Cung Cấp <span class="text-rose-500">*</span></label>
              <select
                v-model="form.supplierId"
                :class="[
                  'w-full px-3 py-2 bg-white border rounded-lg focus:outline-none transition-colors font-medium',
                  errors.supplierId ? 'border-rose-500 bg-rose-50/20' : 'border-slate-300 focus:border-slate-800'
                ]"
              >
                <option value="">— Chọn nhà cung cấp —</option>
                <option v-for="s in suppliers" :key="s.id" :value="s.id">
                  {{ s.name }}{{ s.isActive ? '' : ' (ngừng hoạt động)' }}
                </option>
              </select>
              <p v-if="errors.supplierId" class="text-rose-600 mt-1 font-medium">{{ errors.supplierId }}</p>
            </div>

            <div>
              <label class="block font-semibold text-slate-700 mb-1">Mã Đơn (để trống sẽ tự sinh)</label>
              <input
                v-model="form.orderCode"
                type="text"
                placeholder="VD: PO-20261204-A1B2C3"
                class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
              />
            </div>

            <div>
              <label class="block font-semibold text-slate-700 mb-1">Ngày Lập Đơn</label>
              <input
                v-model="form.orderDate"
                type="date"
                class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
              />
            </div>

            <div>
              <label class="block font-semibold text-slate-700 mb-1">Ngày Dự Kiến Nhận</label>
              <input
                v-model="form.expectedDate"
                type="date"
                class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
              />
            </div>
          </div>

          <!-- Items -->
          <div class="rounded-xl border border-slate-200 overflow-hidden">
            <div class="flex items-center justify-between px-3 py-2 bg-slate-50 border-b border-slate-200">
              <span class="text-[11px] font-bold uppercase tracking-wider text-slate-600">Mặt Hàng Nhập Kho</span>
              <button
                type="button"
                @click="addItemRow"
                class="inline-flex items-center gap-1 px-2 py-1 text-[11px] font-semibold text-slate-700 bg-white hover:bg-slate-100 border border-slate-300 rounded transition-colors"
              >
                <ShopIcon name="plus" size="sm" />
                Thêm mặt hàng
              </button>
            </div>

            <div v-if="errors.items" class="px-3 py-2 text-rose-600 border-b border-rose-100 bg-rose-50 font-medium">
              {{ errors.items }}
            </div>

            <div class="overflow-x-auto">
              <table class="w-full text-left border-collapse text-xs">
                <thead>
                  <tr class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 border-b border-slate-200">
                    <th class="py-2 px-3">Loại Bình Gas</th>
                    <th class="py-2 px-2 w-20 text-center">SL Nhập</th>
                    <th class="py-2 px-2 w-28 text-right">Đơn Giá</th>
                    <th class="py-2 px-2 w-20 text-center">Vỏ Đổi</th>
                    <th class="py-2 px-2 w-20 text-center">Vỏ Nợ</th>
                    <th class="py-2 px-2 w-24 text-right">Thành Tiền</th>
                    <th class="py-2 px-2 w-10"></th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="(item, index) in form.items" :key="index">
                    <td class="py-1.5 px-3">
                      <select
                        v-model="item.inventoryId"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded focus:outline-none focus:border-slate-800 font-medium"
                        @change="applySupplierPrice(item)"
                      >
                        <option value="">— Chọn loại bình —</option>
                        <option v-for="inv in filteredInventories" :key="inv.id" :value="inv.id">
                          {{ inv.containerType }} (tồn {{ inv.fullQuantity }})
                        </option>
                      </select>
                      <div v-if="supplierItemOf(item.inventoryId)" class="mt-1 text-[10px] text-slate-500 leading-tight">
                        Giá NCC:
                        <button
                          type="button"
                          class="font-mono font-semibold text-sky-700 hover:underline"
                          @click="useSupplierPrice(item)"
                          title="Áp dụng giá từ cấu hình NCC"
                        >
                          {{ formatCurrency(supplierItemOf(item.inventoryId).unitPrice) }}
                        </button>
                      </div>
                      <div v-else-if="latestPriceOf(item.inventoryId)" class="mt-1 text-[10px] text-slate-500 leading-tight">
                        Gần nhất
                        <button
                          type="button"
                          class="font-mono font-semibold text-emerald-700 hover:underline"
                          @click="useLatestPrice(item)"
                          title="Áp dụng giá nhập gần nhất"
                        >
                          {{ formatCurrency(latestPriceOf(item.inventoryId).unitPrice) }}
                        </button>
                        · {{ latestPriceOf(item.inventoryId).supplierName || '—' }}
                        · {{ formatDate(latestPriceOf(item.inventoryId).orderDate) }}
                      </div>
                    </td>
                    <td class="py-1.5 px-2">
                      <input
                        v-model.number="item.quantity"
                        type="number"
                        min="1"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-slate-800"
                      />
                    </td>
                    <td class="py-1.5 px-2">
                      <input
                        v-model.number="item.unitPrice"
                        type="number"
                        min="0"
                        step="1000"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded text-right font-mono focus:outline-none focus:border-slate-800"
                      />
                    </td>
                    <td class="py-1.5 px-2">
                      <input
                        v-model.number="item.emptyExchangedQty"
                        type="number"
                        min="0"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-slate-800"
                      />
                    </td>
                    <td class="py-1.5 px-2">
                      <input
                        v-model.number="item.emptyOwedQty"
                        type="number"
                        min="0"
                        :disabled="!form.allowEmptyDebt"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-slate-800 disabled:bg-slate-100 disabled:text-slate-400"
                      />
                    </td>
                    <td class="py-1.5 px-2 text-right font-mono font-semibold text-slate-800">
                      {{ formatCurrency(itemSubtotal(item)) }}
                    </td>
                    <td class="py-1.5 px-2 text-center">
                      <button
                        type="button"
                        @click="removeItemRow(index)"
                        :disabled="form.items.length === 1"
                        class="p-1 text-slate-400 hover:text-rose-600 disabled:opacity-30 transition-colors"
                        title="Xoá mặt hàng"
                      >
                        <ShopIcon name="trash" size="sm" />
                      </button>
                    </td>
                  </tr>
                </tbody>
                <tfoot>
                  <tr class="border-t border-slate-200 bg-slate-50">
                    <td colspan="5" class="py-2 px-3 text-right text-[11px] font-bold uppercase tracking-wider text-slate-600">
                      Tổng tiền đơn
                    </td>
                    <td class="py-2 px-2 text-right font-mono font-bold text-slate-900">
                      {{ formatCurrency(formTotal) }}
                    </td>
                    <td></td>
                  </tr>
                </tfoot>
              </table>
            </div>
          </div>

          <label class="inline-flex items-center gap-2 px-3 py-2 rounded-lg border border-slate-200 bg-slate-50 font-semibold text-slate-700 select-none">
            <input v-model="form.allowEmptyDebt" type="checkbox" class="h-3.5 w-3.5 rounded border-slate-300 text-slate-900 focus:ring-slate-800" />
            Cho phép nợ vỏ nhà cung cấp (ghi nhận số vỏ còn thiếu)
          </label>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Ghi Chú</label>
            <textarea
              v-model="form.notes"
              rows="2"
              placeholder="VD: Giao xe tải 1.5 tấn, liên hệ bảo vệ kho trước 30 phút..."
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            ></textarea>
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
              {{ submitting ? 'Đang lưu...' : (modal.isEdit ? 'Lưu Thay Đổi' : 'Tạo Đơn Đặt Hàng') }}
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
      <div class="bg-white w-full max-w-2xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div>
            <h3 class="text-sm font-bold text-slate-900 font-mono">{{ detail.order?.orderCode || '—' }}</h3>
            <p class="text-[11px] text-slate-500">{{ detail.order?.supplierName || '—' }} · Lập ngày {{ formatDate(detail.order?.orderDate) }}</p>
          </div>
          <button @click="closeDetail" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <div v-if="detail.loading" class="py-14 text-center">
          <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto"></div>
        </div>

        <div v-else-if="detail.order" class="p-5 space-y-4 text-xs">
          <!-- Stepper -->
          <div class="grid grid-cols-4 gap-1">
            <div v-for="(step, index) in statusSteps" :key="step.value" class="flex flex-col items-center gap-1">
              <div
                class="h-1.5 w-full rounded-full"
                :class="stepIndex(detail.order.status) >= index ? 'bg-slate-900' : 'bg-slate-200'"
              ></div>
              <span
                class="text-[10px] font-semibold text-center"
                :class="stepIndex(detail.order.status) >= index ? 'text-slate-900' : 'text-slate-400'"
              >
                {{ step.label }}
              </span>
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1">Ngày Dự Kiến Nhận</div>
              <div class="font-mono font-semibold text-slate-800">{{ formatDate(detail.order.expectedDate) }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1">Người Lập Đơn</div>
              <div class="font-semibold text-slate-800">{{ detail.order.createdByName || detail.order.createdByUsername || '—' }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1">Cho Phép Nợ Vỏ</div>
              <div class="font-semibold" :class="detail.order.allowEmptyDebt ? 'text-amber-700' : 'text-slate-500'">
                {{ detail.order.allowEmptyDebt ? 'Có' : 'Không' }}
              </div>
            </div>
          </div>

          <div class="rounded-xl border border-slate-200 overflow-hidden">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-slate-50 text-[10px] font-semibold uppercase tracking-wider text-slate-500 border-b border-slate-200">
                  <th class="py-2 px-3">Loại Bình</th>
                  <th class="py-2 px-2 text-center">SL</th>
                  <th class="py-2 px-2 text-center">Vỏ Đổi</th>
                  <th class="py-2 px-2 text-center">Vỏ Nợ</th>
                  <th class="py-2 px-2 text-right">Đơn Giá</th>
                  <th class="py-2 px-3 text-right">Thành Tiền</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="item in detail.order.items" :key="item.id">
                  <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType || '—' }}</td>
                  <td class="py-2 px-2 text-center font-mono">{{ item.quantity }}</td>
                  <td class="py-2 px-2 text-center font-mono text-slate-600">{{ item.emptyExchangedQty || 0 }}</td>
                  <td class="py-2 px-2 text-center font-mono" :class="item.emptyOwedQty > 0 ? 'text-amber-700 font-bold' : 'text-slate-400'">
                    {{ item.emptyOwedQty || 0 }}
                  </td>
                  <td class="py-2 px-2 text-right font-mono">{{ formatCurrency(item.unitPrice) }}</td>
                  <td class="py-2 px-3 text-right font-mono font-bold">{{ formatCurrency(item.subtotal) }}</td>
                </tr>
              </tbody>
              <tfoot>
                <tr class="bg-slate-50 border-t border-slate-200">
                  <td colspan="5" class="py-2 px-3 text-right text-[11px] font-bold uppercase tracking-wider text-slate-600">Tổng cộng</td>
                  <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">{{ formatCurrency(detail.order.totalAmount) }}</td>
                </tr>
              </tfoot>
            </table>
          </div>

          <div v-if="detail.order.notes" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-slate-600 italic">
            "{{ detail.order.notes }}"
          </div>
        </div>
      </div>
    </div>

    <!-- ===== Receive Modal (Nhập kho đối soát) ===== -->
    <div
      v-if="receiveModal.isOpen"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeReceiveModal"
    >
      <div class="bg-white w-full max-w-3xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-emerald-50">
          <div>
            <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Nhập Kho Đối Soát</h3>
            <p class="text-[11px] text-slate-600 mt-0.5">
              Đơn {{ receiveModal.order?.orderCode || '—' }} · NCC: {{ receiveModal.order?.supplierName || '—' }}
            </p>
          </div>
          <button @click="closeReceiveModal" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <div v-if="receiveModal.loading" class="py-14 text-center">
          <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto"></div>
        </div>

        <div v-else-if="receiveModal.order" class="p-5 space-y-4 text-xs">
          <div class="rounded-lg border border-sky-200 bg-sky-50 p-3 text-sky-800">
            <p class="font-semibold">Hướng dẫn đối soát:</p>
            <ul class="list-disc list-inside mt-1 space-y-0.5 text-[11px]">
              <li><strong>Số bình nhận:</strong> Số bình đầy thực tế nhận từ NCC (mặc định = số lượng đặt)</li>
              <li><strong>Vỏ đổi trả:</strong> Số vỏ bình rỗng trả lại NCC (mặc định = số bình nhận)</li>
              <li><strong>Vỏ nợ:</strong> Số vỏ còn thiếu. Nếu bỏ trống = trả đủ vỏ. Hệ thống tự tính nếu chưa nhập.</li>
            </ul>
          </div>

          <div class="rounded-xl border border-slate-200 overflow-hidden">
            <table class="w-full text-left border-collapse text-xs">
              <thead>
                <tr class="bg-slate-50 text-[10px] font-semibold uppercase tracking-wider text-slate-500 border-b border-slate-200">
                  <th class="py-2 px-3">Loại Bình</th>
                  <th class="py-2 px-2 text-center">Đặt hàng</th>
                  <th class="py-2 px-2 w-20 text-center">Bình Nhận</th>
                  <th class="py-2 px-2 w-20 text-center">Vỏ Đổi Trả</th>
                  <th class="py-2 px-2 w-20 text-center">Vỏ Nợ</th>
                </tr>
              </thead>
              <tbody class="divide-y divide-slate-100">
                <tr v-for="(item, idx) in receiveForm.items" :key="idx">
                  <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType || '—' }}</td>
                  <td class="py-2 px-2 text-center font-mono text-slate-500">{{ item.quantity }}</td>
                  <td class="py-2 px-2">
                    <input
                      v-model.number="item.receivedQty"
                      type="number"
                      min="0"
                      class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-emerald-600"
                    />
                  </td>
                  <td class="py-2 px-2">
                    <input
                      v-model.number="item.emptyExchangedQty"
                      type="number"
                      min="0"
                      @blur="calcReceiveOwed(item)"
                      class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-emerald-600"
                    />
                  </td>
                  <td class="py-2 px-2">
                    <input
                      v-model.number="item.emptyOwedQty"
                      type="number"
                      min="0"
                      class="w-full px-2 py-1.5 bg-amber-50 border border-amber-200 rounded text-center font-mono font-bold text-amber-700 focus:outline-none focus:border-amber-500"
                      placeholder="0"
                    />
                  </td>
                </tr>
              </tbody>
            </table>
          </div>

          <div class="flex items-center justify-end gap-2 pt-3 border-t border-slate-100">
            <button
              type="button"
              @click="closeReceiveModal"
              class="px-3.5 py-1.5 text-slate-600 hover:text-slate-800 hover:bg-slate-100 rounded-lg font-semibold transition-colors"
            >
              Huỷ
            </button>
            <button
              type="button"
              @click="submitReceive"
              class="px-4 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg font-semibold shadow-2xs transition-colors"
            >
              Xác Nhận Nhập Kho
            </button>
          </div>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import purchaseOrderService, { poStatusMeta } from '../services/purchaseOrderService.js'
import supplierService from '../services/supplierService.js'
import { inventoryService } from '../services/inventoryService.js'
import { supplierItemService } from '../services/supplierItemService.js'
import { reportService } from '../services/reportService.js'
import { formatCurrency } from '../utils/shop.js'

const orders = ref([])
const suppliers = ref([])
const inventories = ref([])
const supplierItems = ref([]) // Loại hàng của NCC đang chọn
const filteredInventories = ref([]) // Loại bình được lọc theo NCC
// Giá nhập gần nhất theo loại bình (inventoryId) — giá tham chiếu khi lập đơn
const latestPrices = ref({})
const loading = ref(false)
const submitting = ref(false)
const errors = ref({})
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({ status: '', keyword: '', supplierId: '' })

const statusTabs = [
  { value: '', label: 'Tất cả' },
  { value: 'DRAFT', label: 'Bản nháp' },
  { value: 'CONFIRMED', label: 'Đã xác nhận' },
  { value: 'RECEIVED', label: 'Đã nhập kho' },
  { value: 'CANCELLED', label: 'Đã huỷ' }
]

const statusSteps = [
  { value: 'DRAFT', label: 'Lập đơn' },
  { value: 'CONFIRMED', label: 'NCC xác nhận' },
  { value: 'RECEIVED', label: 'Nhập kho' },
  { value: 'COMPLETED', label: 'Hoàn tất' }
]

const modal = reactive({ isOpen: false, isEdit: false, editingId: null, status: 'DRAFT' })
const detail = reactive({ isOpen: false, loading: false, order: null })

// Receive modal state
const receiveModal = reactive({ isOpen: false, loading: false, order: null })
const receiveForm = reactive({ items: [] })

const form = reactive({
  supplierId: '',
  orderCode: '',
  orderDate: '',
  expectedDate: '',
  allowEmptyDebt: false,
  notes: '',
  items: []
})

const stats = computed(() => {
  const list = orders.value
  const received = list.filter(o => o.status === 'RECEIVED')
  return {
    draftCount: list.filter(o => o.status === 'DRAFT').length,
    confirmedCount: list.filter(o => o.status === 'CONFIRMED').length,
    receivedCount: received.length,
    receivedValue: received.reduce((sum, o) => sum + (Number(o.totalAmount) || 0), 0)
  }
})

const formTotal = computed(() =>
  form.items.reduce((sum, item) => sum + itemSubtotal(item), 0)
)

function itemSubtotal(item) {
  return (Number(item.quantity) || 0) * (Number(item.unitPrice) || 0)
}

function totalBottles(po) {
  return (po.items || []).reduce((sum, item) => sum + (Number(item.quantity) || 0), 0)
}

function stepIndex(status) {
  if (status === 'CANCELLED') return (statusSteps.findIndex(s => s.value === 'CANCELLED'))
  if (status === 'RECEIVED') return 2
  if (status === 'CONFIRMED') return 1
  return 0
}

function today() {
  const now = new Date()
  return now.toISOString().slice(0, 10)
}

function plusDays(days) {
  const date = new Date()
  date.setDate(date.getDate() + days)
  return date.toISOString().slice(0, 10)
}

function formatDate(value) {
  if (!value) return '—'
  const [year, month, day] = String(value).split('-')
  if (!year || !month || !day) return value
  return `${day}/${month}/${year}`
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
  debounceTimer = setTimeout(fetchOrders, 300)
}

async function fetchOrders() {
  loading.value = true
  try {
    orders.value = await purchaseOrderService.getPurchaseOrders({
      status: filters.status,
      supplierId: filters.supplierId,
      keyword: filters.keyword
    })
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách đơn đặt hàng', 'error')
  } finally {
    loading.value = false
  }
}

async function fetchLookups() {
  try {
    const [supplierList, inventoryRes, priceMap] = await Promise.all([
      supplierService.getSuppliers(),
      inventoryService.getInventories(),
      reportService.getLatestImportPriceMap().catch(() => ({}))
    ])
    suppliers.value = supplierList
    inventories.value = inventoryRes.data || []
    latestPrices.value = priceMap || {}
  } catch (err) {
    console.warn('Không tải được danh mục NCC / kho:', err)
  }
}

function latestPriceOf(inventoryId) {
  return inventoryId ? latestPrices.value[inventoryId] || null : null
}

function useLatestPrice(item) {
  const price = latestPriceOf(item.inventoryId)
  if (price) {
    item.unitPrice = Number(price.unitPrice) || 0
  }
}

function supplierItemOf(inventoryId) {
  if (!inventoryId || supplierItems.value.length === 0) return null
  return supplierItems.value.find(si => si.inventoryId === inventoryId) || null
}

function useSupplierPrice(item) {
  const si = supplierItemOf(item.inventoryId)
  if (si) {
    item.unitPrice = Number(si.unitPrice) || 0
  }
}

function applySupplierPrice(item) {
  // Ưu tiên giá từ cấu hình NCC, sau đó mới đến giá gần nhất
  const si = supplierItemOf(item.inventoryId)
  if (si) {
    useSupplierPrice(item)
  } else if (!Number(item.unitPrice)) {
    useLatestPrice(item)
  }
}

function applyLatestPrice(item) {
  // Chỉ gợi ý khi dòng chưa có đơn giá, không ghi đè giá người dùng đã nhập
  if (!Number(item.unitPrice)) {
    useLatestPrice(item)
  }
}

// === Watch supplier to filter inventories ===
watch(() => form.supplierId, async (newId) => {
  if (!newId) {
    supplierItems.value = []
    filteredInventories.value = inventories.value
    return
  }
  try {
    supplierItems.value = await supplierItemService.getBySupplier(newId)
    if (supplierItems.value.length > 0) {
      // Lọc chỉ còn loại bình NCC cung cấp
      const inventoryIds = new Set(supplierItems.value.map(si => si.inventoryId))
      filteredInventories.value = inventories.value.filter(inv => inventoryIds.has(inv.id))
    } else {
      // Fallback: NCC chưa cấu hình loại hàng, hiển thị toàn bộ kho
      filteredInventories.value = inventories.value
    }
  } catch (err) {
    console.warn('Không tải được loại hàng NCC:', err)
    filteredInventories.value = inventories.value
  }
}, { immediate: false })

function blankItem() {
  return { inventoryId: '', quantity: 1, unitPrice: 0, emptyExchangedQty: 0, emptyOwedQty: 0 }
}

function addItemRow() {
  form.items.push(blankItem())
}

function removeItemRow(index) {
  if (form.items.length === 1) return
  form.items.splice(index, 1)
}

function resetForm() {
  form.supplierId = ''
  form.orderCode = ''
  form.orderDate = today()
  form.expectedDate = plusDays(3)
  form.allowEmptyDebt = false
  form.notes = ''
  form.items = [blankItem()]
  errors.value = {}
}

function openCreateModal() {
  resetForm()
  modal.isEdit = false
  modal.editingId = null
  modal.status = 'DRAFT'
  modal.isOpen = true
}

async function openEditModal(po) {
  resetForm()
  modal.isEdit = true
  modal.editingId = po.id
  modal.status = po.status
  modal.isOpen = true

  try {
    const full = po.items && po.items.length ? po : await purchaseOrderService.getPurchaseOrderById(po.id)
    form.supplierId = full.supplierId || ''
    form.orderCode = full.orderCode || ''
    form.orderDate = full.orderDate || today()
    form.expectedDate = full.expectedDate || ''
    form.allowEmptyDebt = Boolean(full.allowEmptyDebt)
    form.notes = full.notes || ''
    form.items = (full.items || []).map(item => ({
      inventoryId: item.inventoryId,
      quantity: Number(item.quantity) || 1,
      unitPrice: Number(item.unitPrice) || 0,
      emptyExchangedQty: Number(item.emptyExchangedQty) || 0,
      emptyOwedQty: Number(item.emptyOwedQty) || 0
    }))
    if (form.items.length === 0) form.items = [blankItem()]
  } catch (err) {
    errors.value = { general: err.message || 'Không tải được chi tiết đơn đặt hàng' }
  }
}

function closeModal() {
  modal.isOpen = false
  errors.value = {}
}

function validateForm() {
  const errs = {}

  if (!form.supplierId) {
    errs.supplierId = 'Vui lòng chọn nhà cung cấp'
  }

  let itemsValid = true
  form.items.forEach(item => {
    if (!item.inventoryId) itemsValid = false
    if (!item.quantity || Number(item.quantity) < 1) itemsValid = false
    if (item.unitPrice === null || item.unitPrice === '' || Number(item.unitPrice) < 0) itemsValid = false
    const exchanged = Number(item.emptyExchangedQty) || 0
    const owed = Number(item.emptyOwedQty) || 0
    if (exchanged + owed > (Number(item.quantity) || 0)) itemsValid = false
    if (owed > 0 && !form.allowEmptyDebt) itemsValid = false
  })
  if (!itemsValid) {
    errs.items = 'Kiểm tra lại mặt hàng: cần chọn loại bình, số lượng ≥ 1, đơn giá ≥ 0, và tổng vỏ đổi + vỏ nợ không vượt quá số lượng nhập'
  }

  errors.value = errs
  return Object.keys(errs).length === 0
}

async function submitForm() {
  if (!validateForm()) return

  submitting.value = true
  errors.value = {}
  try {
    const payload = {
      supplierId: form.supplierId,
      orderCode: form.orderCode ? form.orderCode.trim() : null,
      orderDate: form.orderDate || today(),
      expectedDate: form.expectedDate || null,
      allowEmptyDebt: Boolean(form.allowEmptyDebt),
      notes: form.notes ? form.notes.trim() : null,
      status: modal.isEdit ? modal.status : 'DRAFT',
      items: form.items.map(item => ({
        inventoryId: item.inventoryId,
        quantity: Number(item.quantity) || 0,
        unitPrice: Number(item.unitPrice) || 0,
        emptyExchangedQty: Number(item.emptyExchangedQty) || 0,
        emptyOwedQty: Number(item.emptyOwedQty) || 0
      }))
    }

    if (modal.isEdit) {
      await purchaseOrderService.updatePurchaseOrder(modal.editingId, payload)
      showToast('Đã cập nhật đơn đặt hàng')
    } else {
      await purchaseOrderService.createPurchaseOrder(payload)
      showToast('Đã tạo đơn đặt hàng nhà cung cấp')
    }

    closeModal()
    await fetchOrders()
  } catch (err) {
    if (err.fieldErrors && Object.keys(err.fieldErrors).length > 0) {
      errors.value = err.fieldErrors
    } else {
      errors.value = { general: err.message || 'Lưu đơn đặt hàng thất bại' }
    }
  } finally {
    submitting.value = false
  }
}

async function changeStatus(po, status) {
  const label = status === 'CANCELLED' ? 'huỷ' : 'xác nhận'
  if (!window.confirm(`Bạn chắc chắn muốn ${label} đơn ${po.orderCode}?`)) return

  try {
    await purchaseOrderService.updateStatus(po.id, status)
    showToast(`Đã chuyển đơn ${po.orderCode} sang trạng thái ${poStatusMeta(status).label}`)
    await fetchOrders()
  } catch (err) {
    showToast(err.message || 'Chuyển trạng thái thất bại', 'error')
  }
}

async function receiveOrder(po) {
  receiveModal.loading = true
  receiveModal.order = null
  receiveForm.items = []
  receiveModal.isOpen = true
  try {
    const full = await purchaseOrderService.getPurchaseOrderById(po.id)
    receiveModal.order = full
    receiveForm.items = (full.items || []).map(item => ({
      inventoryId: item.inventoryId,
      containerType: item.containerType,
      quantity: Number(item.quantity) || 0,
      receivedQty: Number(item.quantity) || 0,
      emptyExchangedQty: Number(item.quantity) || 0,
      emptyOwedQty: 0
    }))
  } catch (err) {
    showToast(err.message || 'Không tải được chi tiết đơn', 'error')
    receiveModal.isOpen = false
  } finally {
    receiveModal.loading = false
  }
}

function closeReceiveModal() {
  receiveModal.isOpen = false
  receiveModal.order = null
  receiveForm.items = []
}

function calcReceiveOwed(item) {
  // Nếu bỏ trống vỏ nợ => tự tính = receivedQty - emptyExchangedQty
  const received = Number(item.receivedQty) || 0
  const exchanged = Number(item.emptyExchangedQty) || 0
  if (exchanged >= received) {
    item.emptyOwedQty = 0
  } else {
    item.emptyOwedQty = received - exchanged
  }
}

async function submitReceive() {
  if (!receiveModal.order) return
  const po = receiveModal.order
  
  // Validate
  for (const item of receiveForm.items) {
    if (item.receivedQty < 0) {
      showToast('Số bình nhận không được âm', 'error')
      return
    }
    if (item.emptyExchangedQty < 0) {
      showToast('Số vỏ đổi trả không được âm', 'error')
      return
    }
    if (item.emptyExchangedQty > item.receivedQty) {
      showToast('Số vỏ đổi trả không được vượt quá số bình nhận', 'error')
      return
    }
    calcReceiveOwed(item)
  }

  try {
    // Cập nhật lại đơn với số lượng thực nhận rồi chuyển RECEIVED
    const payload = {
      supplierId: po.supplierId,
      orderCode: po.orderCode,
      orderDate: po.orderDate,
      expectedDate: po.expectedDate,
      allowEmptyDebt: true,
      notes: po.notes,
      status: 'RECEIVED',
      items: receiveForm.items.map(item => ({
        inventoryId: item.inventoryId,
        quantity: Number(item.receivedQty) || 0,
        unitPrice: Number(po.items?.find(i => i.inventoryId === item.inventoryId)?.unitPrice) || 0,
        emptyExchangedQty: Number(item.emptyExchangedQty) || 0,
        emptyOwedQty: Number(item.emptyOwedQty) || 0
      }))
    }
    await purchaseOrderService.updatePurchaseOrder(po.id, payload)
    await purchaseOrderService.updateStatus(po.id, 'RECEIVED')
    showToast(`Đã nhập kho đơn ${po.orderCode}`)
    closeReceiveModal()
    await fetchOrders()
  } catch (err) {
    showToast(err.message || 'Nhập kho thất bại', 'error')
  }
}

async function deleteOrder(po) {
  if (!window.confirm(`Xoá vĩnh viễn đơn ${po.orderCode}? Chỉ đơn Bản nháp/Đã huỷ mới xoá được.`)) return

  try {
    await purchaseOrderService.deletePurchaseOrder(po.id)
    showToast(`Đã xoá đơn ${po.orderCode}`)
    await fetchOrders()
  } catch (err) {
    showToast(err.message || 'Xoá đơn thất bại', 'error')
  }
}

async function openDetail(po) {
  detail.isOpen = true
  detail.loading = true
  detail.order = null
  try {
    detail.order = await purchaseOrderService.getPurchaseOrderById(po.id)
  } catch (err) {
    showToast(err.message || 'Không tải được chi tiết đơn', 'error')
    detail.isOpen = false
  } finally {
    detail.loading = false
  }
}

function closeDetail() {
  detail.isOpen = false
  detail.order = null
}

onMounted(async () => {
  await Promise.all([fetchLookups(), fetchOrders()])
})

onBeforeUnmount(() => {
  clearTimeout(debounceTimer)
  clearTimeout(toastTimer)
})
</script>
