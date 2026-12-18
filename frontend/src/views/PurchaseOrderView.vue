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
        <p class="text-xs text-slate-500 mt-0.5">Lập phiếu đặt gas, duyệt nội bộ, ghi nhận xác nhận từ NCC và tạo phiếu nhận hàng (GRN)</p>
      </div>

      <div class="flex items-center gap-2 self-start sm:self-auto flex-wrap">
        <router-link
          v-if="canCreateGrn"
          to="/goods-receipts"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg transition-colors"
        >
          Phiếu nhận hàng (GRN) &rarr;
        </router-link>
        <button
          v-if="canCreate"
          @click="openCreateModal"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          <ShopIcon name="plus" size="sm" />
          <span>Lập Đơn Đặt Hàng</span>
        </button>
      </div>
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
        <div class="text-[10px] text-slate-400 mt-1">NCC đã xác nhận · {{ stats.pendingCount }} phiếu đang duyệt/chờ NCC</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-600 uppercase mb-1">Bản Nháp</div>
        <div class="text-2xl font-bold font-mono text-slate-700">
          {{ stats.draftCount }} <span class="text-xs font-normal text-slate-500">phiếu</span>
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Còn chỉnh sửa được trước khi trình duyệt</div>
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
          v-if="canViewSuppliers"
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
                    v-if="po.status === 'DRAFT' && canUpdate"
                    @click="openEditModal(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-200 rounded transition-colors"
                  >
                    Sửa
                  </button>
                  <button
                    v-if="po.status === 'DRAFT' && canSubmit"
                    @click="submitOrder(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-indigo-700 hover:bg-indigo-50 border border-indigo-200 rounded transition-colors"
                  >
                    Trình duyệt
                  </button>
                  <button
                    v-if="po.status === 'SUBMITTED' && canApprove"
                    @click="approveOrder(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-sky-700 hover:bg-sky-50 border border-sky-200 rounded transition-colors"
                  >
                    Duyệt nội bộ
                  </button>
                  <button
                    v-if="po.status === 'AWAITING_SUPPLIER' && canUpdate"
                    @click="openSupplierModal(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-violet-700 hover:bg-violet-50 border border-violet-200 rounded transition-colors"
                  >
                    Xác nhận từ NCC
                  </button>
                  <button
                    v-if="(po.status === 'CONFIRMED' || po.status === 'PARTIALLY_RECEIVED') && canCreateGrn"
                    @click="createGoodsReceipt(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded transition-colors"
                  >
                    Tạo phiếu GRN
                  </button>
                  <button
                    v-if="po.status === 'PARTIALLY_RECEIVED' && canUpdate"
                    @click="closeOrder(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-amber-700 hover:bg-amber-50 border border-amber-200 rounded transition-colors"
                  >
                    Đóng đơn
                  </button>
                  <button
                    v-if="['DRAFT', 'SUBMITTED', 'AWAITING_SUPPLIER', 'CONFIRMED'].includes(po.status) && canCancel"
                    @click="cancelOrder(po)"
                    class="px-2 py-1 text-[11px] font-semibold text-rose-700 hover:bg-rose-50 border border-rose-200 rounded transition-colors"
                  >
                    Huỷ
                  </button>
                  <button
                    v-if="(po.status === 'DRAFT' || po.status === 'CANCELLED') && canUpdate"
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
      v-if="modal.isOpen && (modal.isEdit ? canUpdate : canCreate)"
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
            <div class="flex items-center justify-between px-3 py-2 bg-slate-50 border-b border-slate-200 gap-2">
              <span class="text-[11px] font-bold uppercase tracking-wider text-slate-600">Mặt Hàng Nhập Kho</span>
              <div class="flex items-center gap-2">
                <button
                  v-if="form.supplierId"
                  type="button"
                  @click="togglePriceHistory"
                  class="inline-flex items-center gap-1 px-2 py-1 text-[11px] font-semibold text-sky-700 bg-sky-50 hover:bg-sky-100 border border-sky-200 rounded transition-colors"
                >
                  {{ priceHistory.open ? 'Ẩn lịch sử giá' : 'Lịch sử giá NCC' }}
                </button>
                <button
                  type="button"
                  @click="addItemRow"
                  class="inline-flex items-center gap-1 px-2 py-1 text-[11px] font-semibold text-slate-700 bg-white hover:bg-slate-100 border border-slate-300 rounded transition-colors"
                >
                  <ShopIcon name="plus" size="sm" />
                  Thêm mặt hàng
                </button>
              </div>
            </div>

            <div v-if="priceHistory.open" class="border-b border-slate-200 bg-sky-50/40 px-3 py-2.5">
              <div class="text-[11px] font-bold text-slate-700 mb-1.5">Lịch sử báo giá / giá xác nhận gần nhất từ NCC</div>
              <div v-if="priceHistory.loading" class="text-[11px] text-slate-500">Đang tải lịch sử giá...</div>
              <div v-else-if="priceHistory.rows.length === 0" class="text-[11px] text-slate-500 italic">Chưa có lịch sử cập nhật giá cho nhà cung cấp này.</div>
              <div v-else class="max-h-36 overflow-y-auto rounded-lg border border-slate-200 bg-white">
                <table class="w-full text-left border-collapse text-[11px]">
                  <thead>
                    <tr class="bg-slate-50 text-[10px] text-slate-500 uppercase border-b border-slate-200">
                      <th class="py-1.5 px-2">Loại bình</th>
                      <th class="py-1.5 px-2">Nguồn</th>
                      <th class="py-1.5 px-2 text-right">Giá cũ</th>
                      <th class="py-1.5 px-2 text-right">Giá mới</th>
                      <th class="py-1.5 px-2">Đơn / Ngày</th>
                    </tr>
                  </thead>
                  <tbody class="divide-y divide-slate-100">
                    <tr v-for="ph in priceHistory.rows" :key="ph.id">
                      <td class="py-1 px-2 font-medium text-slate-800">{{ ph.gasTypeName || ph.containerType || '—' }}</td>
                      <td class="py-1 px-2 text-slate-600">{{ ph.sourceLabel || '—' }}</td>
                      <td class="py-1 px-2 text-right font-mono text-slate-400">{{ ph.oldUnitPrice != null ? formatCurrency(ph.oldUnitPrice) : '—' }}</td>
                      <td class="py-1 px-2 text-right font-mono font-bold text-sky-700">{{ formatCurrency(ph.newUnitPrice) }}</td>
                      <td class="py-1 px-2 text-slate-500 font-mono">{{ ph.purchaseOrderCode || '—' }} · {{ formatDateTime(ph.createdAt) }}</td>
                    </tr>
                  </tbody>
                </table>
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
                        v-model="item.supplierItemId"
                        class="w-full px-2 py-1.5 bg-white border border-slate-300 rounded focus:outline-none focus:border-slate-800 font-medium"
                        @change="applySupplierItemPrice(item)"
                      >
                        <option value="">— Chọn loại gas —</option>
                        <option v-for="si in supplierItems" :key="si.id" :value="si.id">
                          {{ si.gasTypeName }} ({{ formatCurrency(si.unitPrice) }})
                        </option>
                      </select>
                      <div v-if="selectedSupplierItem(item)" class="mt-1 text-[10px] text-slate-500 leading-tight">
                        Giá NCC: <span class="font-mono font-semibold text-sky-700">{{ formatCurrency(selectedSupplierItem(item).unitPrice) }}</span>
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
          <!-- Banner trạng thái đặc biệt -->
          <div
            v-if="detail.order.status === 'REJECTED' || detail.order.status === 'CANCELLED'"
            class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700 font-medium"
          >
            {{ detail.order.status === 'REJECTED' ? 'Nhà cung cấp đã từ chối đơn đặt hàng này.' : 'Đơn đặt hàng đã bị huỷ.' }}
          </div>

          <!-- Stepper 5 bước -->
          <div class="grid grid-cols-5 gap-1">
            <div v-for="(step, index) in statusSteps" :key="step.value" class="flex flex-col items-center gap-1">
              <div
                class="h-1.5 w-full rounded-full"
                :class="stepIndex(detail.order.status) >= index ? 'bg-slate-900' : 'bg-slate-200'"
              ></div>
              <span
                class="text-[10px] font-semibold text-center leading-tight"
                :class="stepIndex(detail.order.status) >= index ? 'text-slate-900' : 'text-slate-400'"
              >
                {{ step.label }}
              </span>
            </div>
          </div>

          <div class="grid grid-cols-1 sm:grid-cols-4 gap-3">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1">Trạng Thái</div>
              <span class="inline-flex px-2 py-0.5 rounded-md text-[11px] font-semibold border" :class="poStatusMeta(detail.order.status).classes">
                {{ poStatusMeta(detail.order.status).label }}
              </span>
            </div>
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
                  <td class="py-2 px-3 font-semibold text-slate-800">{{ item.gasTypeName || item.containerType || '—' }}</td>
                  <td class="py-2 px-2 text-center font-mono">{{ item.quantity }}</td>
                  <td class="py-2 px-2 text-center font-mono text-slate-600">{{ item.emptyExchangedQty || 0 }}</td>
                  <td class="py-2 px-2 text-center font-mono" :class="item.emptyOwedQty > 0 ? 'text-amber-700 font-bold' : 'text-slate-400'">
                    {{ item.emptyOwedQty || 0 }}
                  </td>
                  <td class="py-2 px-2 text-right font-mono">
                    <span v-if="item.originalUnitPrice != null && Number(item.originalUnitPrice) !== Number(item.unitPrice)" class="block text-[10px] line-through text-slate-400">
                      {{ formatCurrency(item.originalUnitPrice) }}
                    </span>
                    <span>{{ formatCurrency(item.unitPrice) }}</span>
                  </td>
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

          <!-- Đợt giao hàng NCC -->
          <div v-if="detail.order.deliveries && detail.order.deliveries.length > 0" class="rounded-xl border border-slate-200 overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 border-b border-slate-200 flex items-center justify-between">
              <span class="text-[11px] font-bold uppercase tracking-wider text-slate-600">Kế Hoạch Đợt Giao ({{ detail.order.deliveries.length }} đợt)</span>
            </div>
            <div class="divide-y divide-slate-100">
              <div v-for="batch in detail.order.deliveries" :key="batch.id" class="p-3 flex flex-col sm:flex-row sm:items-center justify-between gap-2">
                <div>
                  <div class="flex items-center gap-2">
                    <span class="font-bold text-slate-800">Đợt #{{ batch.batchNo }}</span>
                    <span class="font-mono text-[11px] text-slate-500">Dự kiến: {{ formatDate(batch.expectedDate) }}</span>
                    <span
                      class="inline-flex px-1.5 py-0.5 rounded text-[10px] font-semibold border"
                      :class="batch.status === 'RECEIVED' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : (batch.status === 'CANCELLED' ? 'bg-rose-50 text-rose-700 border-rose-200' : 'bg-sky-50 text-sky-700 border-sky-200')"
                    >
                      {{ batch.statusLabel || batch.status }}
                    </span>
                  </div>
                  <div class="mt-1 flex flex-wrap gap-1.5 text-[11px] text-slate-600">
                    <span v-for="bi in batch.items" :key="bi.id" class="px-1.5 py-0.5 bg-slate-100 rounded font-mono">
                      {{ bi.gasTypeName || bi.containerType }}: {{ bi.quantity }} bình
                    </span>
                  </div>
                  <div v-if="batch.notes" class="mt-1 text-[11px] text-slate-400 italic">{{ batch.notes }}</div>
                </div>
                <button
                  v-if="['CONFIRMED', 'PARTIALLY_RECEIVED'].includes(detail.order.status) && batch.status === 'PENDING' && canCreateGrn"
                  @click="createGoodsReceipt(detail.order, batch.id)"
                  class="shrink-0 px-2.5 py-1.5 text-[11px] font-semibold text-emerald-700 bg-emerald-50 hover:bg-emerald-100 border border-emerald-200 rounded-lg transition-colors"
                >
                  Tạo GRN đợt #{{ batch.batchNo }}
                </button>
              </div>
            </div>
          </div>

          <!-- Lịch sử phản hồi từ NCC -->
          <div v-if="detail.order.supplierResponses && detail.order.supplierResponses.length > 0" class="rounded-xl border border-slate-200 overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 border-b border-slate-200 text-[11px] font-bold uppercase tracking-wider text-slate-600">
              Lịch Sử Phản Hồi Từ Nhà Cung Cấp
            </div>
            <div class="divide-y divide-slate-100">
              <div v-for="sr in detail.order.supplierResponses" :key="sr.id" class="p-3 flex items-start justify-between gap-2">
                <div>
                  <div class="flex items-center gap-2">
                    <span
                      class="inline-flex px-1.5 py-0.5 rounded text-[10px] font-semibold border"
                      :class="sr.responseType === 'CONFIRM' ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : (sr.responseType === 'QUOTE' ? 'bg-amber-50 text-amber-700 border-amber-200' : 'bg-rose-50 text-rose-700 border-rose-200')"
                    >
                      {{ sr.responseTypeLabel || sr.responseType }}
                    </span>
                    <span class="text-[11px] text-slate-500">{{ sr.performedByName || sr.performedByUsername || '—' }} · {{ formatDateTime(sr.createdAt) }}</span>
                  </div>
                  <div v-if="sr.note" class="mt-1 text-[11px] text-slate-700">{{ sr.note }}</div>
                </div>
                <div class="text-right font-mono text-[11px] font-semibold text-slate-700 shrink-0">
                  {{ formatCurrency(sr.totalAmount) }}
                </div>
              </div>
            </div>
          </div>

          <div v-if="detail.order.notes" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-slate-600 italic">
            "{{ detail.order.notes }}"
          </div>

          <!-- Thao tác nhanh trên chi tiết -->
          <div class="flex flex-wrap items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button
              v-if="detail.order.status === 'DRAFT' && canSubmit"
              @click="submitOrder(detail.order)"
              class="px-3 py-1.5 bg-indigo-600 hover:bg-indigo-700 text-white rounded-lg font-semibold transition-colors"
            >
              Trình duyệt nội bộ
            </button>
            <button
              v-if="detail.order.status === 'SUBMITTED' && canApprove"
              @click="approveOrder(detail.order)"
              class="px-3 py-1.5 bg-sky-600 hover:bg-sky-700 text-white rounded-lg font-semibold transition-colors"
            >
              Duyệt nội bộ
            </button>
            <button
              v-if="detail.order.status === 'AWAITING_SUPPLIER' && canUpdate"
              @click="openSupplierModal(detail.order)"
              class="px-3 py-1.5 bg-violet-600 hover:bg-violet-700 text-white rounded-lg font-semibold transition-colors"
            >
              Xác nhận từ NCC
            </button>
            <button
              v-if="(detail.order.status === 'CONFIRMED' || detail.order.status === 'PARTIALLY_RECEIVED') && canCreateGrn"
              @click="createGoodsReceipt(detail.order)"
              class="px-3 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white rounded-lg font-semibold transition-colors"
            >
              Tạo phiếu nhận hàng (GRN)
            </button>
            <button
              v-if="detail.order.status === 'PARTIALLY_RECEIVED' && canUpdate"
              @click="closeOrder(detail.order)"
              class="px-3 py-1.5 bg-amber-600 hover:bg-amber-700 text-white rounded-lg font-semibold transition-colors"
            >
              Đóng đơn sớm
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== Supplier Confirmation / Quote / Reject Modal ===== -->
    <div
      v-if="supplierModal.isOpen && supplierModal.order && canUpdate"
      class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs"
      @click.self="closeSupplierModal"
    >
      <div class="bg-white w-full max-w-3xl rounded-xl shadow-lg border border-slate-200 my-6 overflow-hidden">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Xác nhận từ Nhà Cung Cấp — {{ supplierModal.order.orderCode }}</h3>
            <p class="text-[11px] text-slate-500">{{ supplierModal.order.supplierName || '—' }} · Tổng hiện tại: {{ formatCurrency(supplierModal.order.totalAmount) }}</p>
          </div>
          <button @click="closeSupplierModal" class="text-slate-400 hover:text-slate-600" aria-label="Đóng">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <form @submit.prevent="submitSupplierResponse" class="p-5 space-y-4 text-xs">
          <div v-if="supplierModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700 font-medium">
            {{ supplierModal.error }}
          </div>

          <!-- Chọn phản hồi từ NCC -->
          <div class="grid grid-cols-3 gap-2">
            <button
              type="button"
              @click="supplierModal.responseType = 'CONFIRM'"
              class="px-3 py-2 rounded-lg border text-center font-semibold transition-colors"
              :class="supplierModal.responseType === 'CONFIRM' ? 'bg-emerald-600 text-white border-emerald-600' : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'"
            >
              NCC Xác nhận (Chia đợt)
            </button>
            <button
              type="button"
              @click="supplierModal.responseType = 'QUOTE'"
              class="px-3 py-2 rounded-lg border text-center font-semibold transition-colors"
              :class="supplierModal.responseType === 'QUOTE' ? 'bg-amber-600 text-white border-amber-600' : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'"
            >
              NCC Báo giá lại
            </button>
            <button
              type="button"
              @click="supplierModal.responseType = 'REJECT'"
              class="px-3 py-2 rounded-lg border text-center font-semibold transition-colors"
              :class="supplierModal.responseType === 'REJECT' ? 'bg-rose-600 text-white border-rose-600' : 'bg-white text-slate-700 border-slate-300 hover:bg-slate-50'"
            >
              NCC Từ chối
            </button>
          </div>

          <!-- Branch 1: CONFIRM -->
          <div v-if="supplierModal.responseType === 'CONFIRM'" class="space-y-3">
            <div class="grid grid-cols-1 sm:grid-cols-2 gap-3 items-end">
              <div>
                <label class="block font-semibold text-slate-700 mb-1">Ngày giao dự kiến toàn đơn</label>
                <input
                  v-model="supplierModal.expectedDate"
                  type="date"
                  class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-mono"
                />
              </div>
              <label class="flex items-center gap-2 rounded-lg border border-slate-200 bg-slate-50 px-3 py-2 cursor-pointer">
                <input v-model="supplierModal.splitDeliveries" type="checkbox" class="rounded border-slate-300" />
                <span class="font-semibold text-slate-700">NCC chia thành nhiều đợt giao</span>
              </label>
            </div>

            <div v-if="supplierModal.splitDeliveries" class="rounded-xl border border-slate-200 overflow-hidden">
              <div class="flex items-center justify-between px-3 py-2 bg-slate-50 border-b border-slate-200">
                <span class="text-[11px] font-bold uppercase tracking-wider text-slate-600">Phân bổ số lượng từng đợt giao</span>
                <button
                  type="button"
                  @click="addDeliveryBatch"
                  class="inline-flex items-center gap-1 px-2 py-1 text-[11px] font-semibold text-slate-700 bg-white hover:bg-slate-100 border border-slate-300 rounded"
                >
                  <ShopIcon name="plus" size="sm" />
                  Thêm đợt giao
                </button>
              </div>

              <!-- Kiểm tra tổng phân bổ từng mặt hàng -->
              <div class="px-3 py-2 bg-sky-50/50 border-b border-slate-200 flex flex-wrap gap-2">
                <span
                  v-for="summary in batchAllocationSummary"
                  :key="summary.itemId"
                  class="inline-flex items-center gap-1 px-2 py-0.5 rounded text-[11px] font-mono border"
                  :class="summary.allocated === summary.ordered ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-amber-50 text-amber-800 border-amber-300'"
                >
                  {{ summary.name }}: {{ summary.allocated }}/{{ summary.ordered }}
                </span>
              </div>

              <div class="divide-y divide-slate-200 max-h-72 overflow-y-auto">
                <div v-for="(batch, bIdx) in supplierModal.deliveries" :key="bIdx" class="p-3 space-y-2">
                  <div class="flex flex-wrap items-center justify-between gap-2">
                    <span class="font-bold text-slate-800">Đợt {{ bIdx + 1 }}</span>
                    <div class="flex items-center gap-2">
                      <input
                        v-model="batch.expectedDate"
                        type="date"
                        class="px-2 py-1 border border-slate-300 rounded font-mono text-[11px]"
                      />
                      <input
                        v-model="batch.notes"
                        type="text"
                        placeholder="Ghi chú đợt..."
                        class="px-2 py-1 border border-slate-300 rounded text-[11px] w-40"
                      />
                      <button
                        v-if="supplierModal.deliveries.length > 1"
                        type="button"
                        @click="removeDeliveryBatch(bIdx)"
                        class="text-rose-600 hover:underline text-[11px] font-semibold"
                      >
                        Xoá đợt
                      </button>
                    </div>
                  </div>
                  <div class="grid grid-cols-1 sm:grid-cols-2 gap-2">
                    <div
                      v-for="item in supplierModal.order.items || []"
                      :key="item.id"
                      class="flex items-center justify-between gap-2 rounded border border-slate-200 px-2.5 py-1.5 bg-slate-50/50"
                    >
                      <span class="text-slate-700 font-medium truncate">{{ item.gasTypeName || item.containerType }}</span>
                      <input
                        v-model.number="batch.quantities[item.id]"
                        type="number"
                        min="0"
                        :max="item.quantity"
                        class="w-20 px-2 py-1 bg-white border border-slate-300 rounded text-center font-mono"
                      />
                    </div>
                  </div>
                </div>
              </div>
            </div>

            <div class="rounded-lg border border-sky-200 bg-sky-50/50 px-3 py-2 text-[11px] text-sky-800">
              Khi xác nhận, hệ thống tự động lưu đơn giá gần nhất của nhà cung cấp vào danh mục giá và lịch sử giá NCC.
            </div>
          </div>

          <!-- Branch 2: QUOTE -->
          <div v-if="supplierModal.responseType === 'QUOTE'" class="space-y-3">
            <div class="rounded-xl border border-slate-200 overflow-hidden">
              <table class="w-full text-left border-collapse text-xs">
                <thead>
                  <tr class="bg-slate-50 text-[10px] font-semibold uppercase text-slate-500 border-b border-slate-200">
                    <th class="py-2 px-3">Loại Bình</th>
                    <th class="py-2 px-2 text-center">SL</th>
                    <th class="py-2 px-2 text-right">Giá Hiện Tại</th>
                    <th class="py-2 px-2 text-right w-32">Giá Báo Lại</th>
                    <th class="py-2 px-3 text-right">Thành Tiền Mới</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="q in supplierModal.quoteItems" :key="q.itemId">
                    <td class="py-2 px-3 font-medium text-slate-800">{{ q.name }}</td>
                    <td class="py-2 px-2 text-center font-mono">{{ q.quantity }}</td>
                    <td class="py-2 px-2 text-right font-mono text-slate-500">{{ formatCurrency(q.currentPrice) }}</td>
                    <td class="py-1.5 px-2">
                      <input
                        v-model.number="q.unitPrice"
                        type="number"
                        min="0"
                        step="1000"
                        class="w-full px-2 py-1 bg-white border border-slate-300 rounded text-right font-mono focus:outline-none focus:border-slate-800"
                      />
                    </td>
                    <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">
                      {{ formatCurrency((Number(q.quantity) || 0) * (Number(q.unitPrice) || 0)) }}
                    </td>
                  </tr>
                </tbody>
                <tfoot>
                  <tr class="bg-slate-50 border-t border-slate-200">
                    <td colspan="4" class="py-2 px-3 text-right text-[11px] font-bold uppercase text-slate-600">Tổng tiền mới sau báo giá</td>
                    <td class="py-2 px-3 text-right font-mono font-bold text-amber-700">{{ formatCurrency(quoteNewTotal) }}</td>
                  </tr>
                </tfoot>
              </table>
            </div>
            <div class="rounded-lg border border-amber-200 bg-amber-50/70 px-3 py-2 text-[11px] text-amber-800">
              Sau khi lưu báo giá lại, đơn giá sẽ được cập nhật và lưu lịch sử giá NCC. Nếu tổng tiền mới <strong>vượt ngưỡng phê duyệt</strong>, phiếu quay về <strong>Chờ duyệt nội bộ</strong> để duyệt lại; nếu vẫn trong ngưỡng, phiếu giữ nguyên <strong>Chờ NCC xác nhận</strong>.
            </div>
          </div>

          <!-- Ghi chú / Lý do -->
          <div>
            <label class="block font-semibold text-slate-700 mb-1">
              {{ supplierModal.responseType === 'REJECT' ? 'Lý do NCC từ chối' : 'Ghi chú phản hồi từ NCC' }}
              <span v-if="supplierModal.responseType === 'REJECT'" class="text-rose-500">*</span>
            </label>
            <textarea
              v-model="supplierModal.note"
              rows="2"
              :placeholder="supplierModal.responseType === 'REJECT' ? 'Nhập lý do nhà cung cấp từ chối giao đơn này...' : 'Ví dụ: NCC báo giá mới theo biến động thị trường / hẹn giao sáng thứ 3...'"
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800"
            ></textarea>
          </div>

          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button
              type="button"
              @click="closeSupplierModal"
              class="px-3.5 py-1.5 border border-slate-300 text-slate-700 rounded-lg font-medium hover:bg-slate-50"
            >
              Huỷ
            </button>
            <button
              type="submit"
              :disabled="supplierModal.submitting"
              class="px-4 py-1.5 text-white rounded-lg font-semibold shadow-2xs disabled:opacity-50 transition-colors"
              :class="supplierModal.responseType === 'REJECT' ? 'bg-rose-600 hover:bg-rose-700' : (supplierModal.responseType === 'QUOTE' ? 'bg-amber-600 hover:bg-amber-700' : 'bg-emerald-600 hover:bg-emerald-700')"
            >
              {{ supplierModal.submitting ? 'Đang xử lý...' : (supplierModal.responseType === 'REJECT' ? 'Ghi nhận Từ chối' : (supplierModal.responseType === 'QUOTE' ? 'Lưu báo giá từ NCC' : 'Xác nhận đơn từ NCC')) }}
            </button>
          </div>
        </form>
      </div>
    </div>

  </EmployeeLayout>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue'
import { useRouter } from 'vue-router'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import purchaseOrderService, { poStatusMeta } from '../services/purchaseOrderService.js'
import goodsReceiptService from '../services/goodsReceiptService.js'
import supplierService from '../services/supplierService.js'
import { supplierItemService } from '../services/supplierItemService.js'
import { usePermissions } from '../composables/usePermissions.js'
import { formatCurrency } from '../utils/shop.js'

const { hasPermission } = usePermissions()
const canCreate = computed(() => hasPermission('PURCHASE_ORDER_CREATE'))
const canUpdate = computed(() => hasPermission('PURCHASE_ORDER_UPDATE'))
const canSubmit = computed(() => hasPermission('PURCHASE_ORDER_SUBMIT'))
const canApprove = computed(() => hasPermission('PURCHASE_ORDER_APPROVE'))
const canCancel = computed(() => hasPermission('PURCHASE_ORDER_CANCEL'))
const canCreateGrn = computed(() => hasPermission('GOODS_RECEIPT_CREATE'))
const canViewSuppliers = computed(() => hasPermission('SUPPLIER_VIEW'))

const orders = ref([])
const suppliers = ref([])
const supplierItems = ref([]) // Loại hàng của NCC đang chọn
const loading = ref(false)
const submitting = ref(false)
const errors = ref({})
const toast = reactive({ message: '', type: 'success' })

const filters = reactive({ status: '', keyword: '', supplierId: '' })

const router = useRouter()

const statusTabs = [
  { value: '', label: 'Tất cả' },
  { value: 'DRAFT', label: 'Bản nháp' },
  { value: 'SUBMITTED', label: 'Chờ duyệt nội bộ' },
  { value: 'AWAITING_SUPPLIER', label: 'Chờ NCC xác nhận' },
  { value: 'CONFIRMED', label: 'NCC đã xác nhận' },
  { value: 'PARTIALLY_RECEIVED', label: 'Nhận một phần' },
  { value: 'RECEIVED', label: 'Đã nhập kho' },
  { value: 'CLOSED', label: 'Đã đóng' },
  { value: 'REJECTED', label: 'NCC từ chối' },
  { value: 'CANCELLED', label: 'Đã huỷ' }
]

const statusSteps = [
  { value: 'DRAFT', label: 'Lập đơn' },
  { value: 'SUBMITTED', label: 'Duyệt nội bộ' },
  { value: 'AWAITING_SUPPLIER', label: 'Xác nhận từ NCC' },
  { value: 'CONFIRMED', label: 'Chờ nhận hàng' },
  { value: 'RECEIVED', label: 'Đã nhập kho' }
]

const modal = reactive({ isOpen: false, isEdit: false, editingId: null, status: 'DRAFT' })
const detail = reactive({ isOpen: false, loading: false, order: null })
const priceHistory = reactive({ open: false, loading: false, rows: [] })
const supplierModal = reactive({
  isOpen: false,
  submitting: false,
  order: null,
  responseType: 'CONFIRM',
  expectedDate: '',
  note: '',
  splitDeliveries: false,
  quoteItems: [],
  deliveries: [],
  error: ''
})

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
  const received = list.filter(o => o.status === 'RECEIVED' || o.status === 'CLOSED')
  return {
    draftCount: list.filter(o => o.status === 'DRAFT').length,
    confirmedCount: list.filter(o => ['CONFIRMED', 'PARTIALLY_RECEIVED'].includes(o.status)).length,
    pendingCount: list.filter(o => ['SUBMITTED', 'AWAITING_SUPPLIER'].includes(o.status)).length,
    receivedCount: received.length,
    receivedValue: received.reduce((sum, o) => sum + (Number(o.totalAmount) || 0), 0)
  }
})

const quoteNewTotal = computed(() =>
  supplierModal.quoteItems.reduce((sum, q) => sum + (Number(q.quantity) || 0) * (Number(q.unitPrice) || 0), 0)
)

const batchAllocationSummary = computed(() => {
  const items = supplierModal.order?.items || []
  return items.map(item => {
    const allocated = supplierModal.deliveries.reduce(
      (sum, batch) => sum + (Number(batch.quantities?.[item.id]) || 0),
      0
    )
    return {
      itemId: item.id,
      name: item.gasTypeName || item.containerType || '—',
      ordered: Number(item.quantity) || 0,
      allocated
    }
  })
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
  if (status === 'CANCELLED' || status === 'REJECTED') return -1
  if (['RECEIVED', 'CLOSED'].includes(status)) return 4
  if (['CONFIRMED', 'PARTIALLY_RECEIVED'].includes(status)) return 3
  if (status === 'AWAITING_SUPPLIER') return 2
  if (status === 'SUBMITTED') return 1
  return 0
}

function formatDateTime(value) {
  if (!value) return '—'
  const dt = new Date(value)
  if (Number.isNaN(dt.getTime())) return value
  return dt.toLocaleString('vi-VN')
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

async function fetchSuppliers() {
  if (!canViewSuppliers.value) {
    suppliers.value = []
    return
  }
  try {
    suppliers.value = await supplierService.getSuppliers()
  } catch (err) {
    console.warn('Không tải được danh mục NCC:', err)
  }
}

function selectedSupplierItem(item) {
  if (!item.supplierItemId || supplierItems.value.length === 0) return null
  return supplierItems.value.find(si => si.id === item.supplierItemId) || null
}

function applySupplierItemPrice(item) {
  const si = selectedSupplierItem(item)
  if (si) {
    item.unitPrice = Number(si.unitPrice) || 0
    item.gasTypeName = si.gasTypeName || ''
  } else {
    item.gasTypeName = ''
  }
}

// === Watch supplier to load supplier items ===
watch(() => form.supplierId, async (newId) => {
  priceHistory.open = false
  priceHistory.rows = []
  if (!newId || !canViewSuppliers.value) {
    supplierItems.value = []
    return
  }
  try {
    supplierItems.value = await supplierItemService.getBySupplier(newId)
  } catch (err) {
    console.warn('Không tải được loại hàng NCC:', err)
    supplierItems.value = []
  }
}, { immediate: false })

function blankItem() {
  return { supplierItemId: '', gasTypeName: '', quantity: 1, unitPrice: 0, emptyExchangedQty: 0, emptyOwedQty: 0 }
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
  if (!canCreate.value) return
  resetForm()
  modal.isEdit = false
  modal.editingId = null
  modal.status = 'DRAFT'
  modal.isOpen = true
}

async function openEditModal(po) {
  if (!canUpdate.value) return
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
      supplierItemId: '',
      gasTypeName: item.gasTypeName || '',
      quantity: Number(item.quantity) || 1,
      unitPrice: Number(item.unitPrice) || 0,
      emptyExchangedQty: Number(item.emptyExchangedQty) || 0,
      emptyOwedQty: Number(item.emptyOwedQty) || 0
    }))
    // Match supplierItemId from gasTypeName
    if (form.items.length > 0 && supplierItems.value.length > 0) {
      form.items.forEach(fi => {
        const match = supplierItems.value.find(si => si.gasTypeName === fi.gasTypeName)
        if (match) fi.supplierItemId = match.id
      })
    }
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
    if (!item.supplierItemId) itemsValid = false
    if (!item.quantity || Number(item.quantity) < 1) itemsValid = false
    if (item.unitPrice === null || item.unitPrice === '' || Number(item.unitPrice) < 0) itemsValid = false
    const exchanged = Number(item.emptyExchangedQty) || 0
    const owed = Number(item.emptyOwedQty) || 0
    const qty = Number(item.quantity) || 0
    if (exchanged > qty && owed > 0) itemsValid = false
    else if (exchanged <= qty && exchanged + owed > qty) itemsValid = false
    if (owed > 0 && !form.allowEmptyDebt) itemsValid = false
  })
  if (!itemsValid) {
    errs.items = 'Kiểm tra lại mặt hàng: cần chọn loại gas NCC, số lượng ≥ 1, đơn giá ≥ 0, và tổng vỏ đổi + vỏ nợ không vượt quá số lượng nhập'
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
      supplierId: form.supplierId,
      orderCode: form.orderCode ? form.orderCode.trim() : null,
      orderDate: form.orderDate || today(),
      expectedDate: form.expectedDate || null,
      allowEmptyDebt: Boolean(form.allowEmptyDebt),
      notes: form.notes ? form.notes.trim() : null,
      status: modal.isEdit ? modal.status : 'DRAFT',
      items: form.items.map(item => {
        const si = selectedSupplierItem(item)
        return {
          gasTypeName: si ? si.gasTypeName : item.gasTypeName,
          inventoryId: null,
          quantity: Number(item.quantity) || 0,
          unitPrice: Number(item.unitPrice) || 0,
          emptyExchangedQty: Number(item.emptyExchangedQty) || 0,
          emptyOwedQty: Number(item.emptyOwedQty) || 0
        }
      })
    }

    if (modal.isEdit) {
      await purchaseOrderService.updatePurchaseOrder(modal.editingId, payload)
      showToast('Đã cập nhật đơn đặt hàng')
    } else {
      await purchaseOrderService.createPurchaseOrder(payload)
      showToast('Đã tạo đơn đặt hàng nhà cung cấp')
    }

    closeModal()
    // Reset bộ lọc để thấy đơn mới
    filters.status = ''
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

async function togglePriceHistory() {
  priceHistory.open = !priceHistory.open
  if (!priceHistory.open || !form.supplierId) return
  priceHistory.loading = true
  try {
    priceHistory.rows = await purchaseOrderService.getSupplierPriceHistory(form.supplierId)
  } catch (err) {
    showToast(err.message || 'Không tải được lịch sử giá NCC', 'error')
  } finally {
    priceHistory.loading = false
  }
}

async function submitOrder(po) {
  if (!canSubmit.value) return
  if (!window.confirm(`Trình duyệt nội bộ đơn ${po.orderCode}?`)) return
  try {
    await purchaseOrderService.submit(po.id)
    closeDetail()
    modal.isOpen = false
    filters.status = ''
    showToast(`Đã trình duyệt nội bộ đơn ${po.orderCode}`)
    await fetchOrders()
  } catch (err) {
    showToast(err.message || 'Trình duyệt đơn thất bại', 'error')
  }
}

async function approveOrder(po) {
  if (!canApprove.value) return
  if (!window.confirm(`Duyệt nội bộ đơn ${po.orderCode}? Đơn vượt ngưỡng sẽ yêu cầu phê duyệt; đạt chuẩn sẽ chuyển sang Chờ xác nhận từ NCC.`)) return
  try {
    await purchaseOrderService.approve(po.id)
    closeDetail()
    modal.isOpen = false
    filters.status = ''
    showToast(`Đã duyệt nội bộ đơn ${po.orderCode}, chuyển sang Chờ xác nhận từ NCC`)
    await fetchOrders()
  } catch (err) {
    const msg = err.message || 'Duyệt đơn thất bại'
    showToast(msg, 'error')
    const lower = String(msg).toLowerCase()
    if (lower.includes('phê duyệt') || lower.includes('ngưỡng')) {
      if (window.confirm(`${msg}\n\nMở trang Phê duyệt vượt ngưỡng để xử lý?`)) {
        router.push('/approvals')
      }
    }
  }
}

async function openSupplierModal(po) {
  if (!canUpdate.value) return
  supplierModal.error = ''
  supplierModal.note = ''
  supplierModal.responseType = 'CONFIRM'
  supplierModal.splitDeliveries = false
  try {
    const full = po.items && po.items.length > 0 ? po : await purchaseOrderService.getPurchaseOrderById(po.id)
    supplierModal.order = full
    supplierModal.expectedDate = full.expectedDate || plusDays(3)
    supplierModal.quoteItems = (full.items || []).map(item => ({
      itemId: item.id,
      name: item.gasTypeName || item.containerType || '—',
      quantity: Number(item.quantity) || 0,
      currentPrice: Number(item.unitPrice) || 0,
      unitPrice: Number(item.unitPrice) || 0
    }))
    const initialQuantities = {}
    for (const item of full.items || []) {
      initialQuantities[item.id] = Number(item.quantity) || 0
    }
    supplierModal.deliveries = [{
      expectedDate: full.expectedDate || plusDays(3),
      notes: '',
      quantities: initialQuantities
    }]
    supplierModal.isOpen = true
  } catch (err) {
    showToast(err.message || 'Không tải được thông tin đơn đặt hàng', 'error')
  }
}

function closeSupplierModal() {
  supplierModal.isOpen = false
  supplierModal.order = null
  supplierModal.error = ''
}

function addDeliveryBatch() {
  const quantities = {}
  for (const item of supplierModal.order?.items || []) {
    quantities[item.id] = 0
  }
  supplierModal.deliveries.push({
    expectedDate: supplierModal.expectedDate || plusDays(3),
    notes: '',
    quantities
  })
}

function removeDeliveryBatch(index) {
  if (supplierModal.deliveries.length <= 1) return
  supplierModal.deliveries.splice(index, 1)
}

async function submitSupplierResponse() {
  if (!canUpdate.value) return
  if (!supplierModal.order) return
  supplierModal.error = ''

  if (supplierModal.responseType === 'REJECT' && !supplierModal.note.trim()) {
    supplierModal.error = 'Vui lòng nhập lý do nhà cung cấp từ chối đơn'
    return
  }

  const payload = {
    responseType: supplierModal.responseType,
    note: supplierModal.note.trim() || null
  }

  if (supplierModal.responseType === 'QUOTE') {
    payload.quoteItems = supplierModal.quoteItems.map(q => ({
      itemId: q.itemId,
      unitPrice: Number(q.unitPrice) || 0
    }))
  } else if (supplierModal.responseType === 'CONFIRM') {
    if (supplierModal.expectedDate) {
      payload.expectedDate = supplierModal.expectedDate
    }
    if (supplierModal.splitDeliveries) {
      const mismatched = batchAllocationSummary.value.find(s => s.allocated !== s.ordered)
      if (mismatched) {
        supplierModal.error = `Số lượng phân bổ các đợt của "${mismatched.name}" (${mismatched.allocated}) phải bằng tổng đặt (${mismatched.ordered})`
        return
      }
      payload.deliveries = supplierModal.deliveries.map(batch => ({
        expectedDate: batch.expectedDate || null,
        notes: batch.notes ? batch.notes.trim() : null,
        items: (supplierModal.order.items || [])
          .map(item => ({
            itemId: item.id,
            quantity: Number(batch.quantities?.[item.id]) || 0
          }))
          .filter(x => x.quantity > 0)
      })).filter(b => b.items.length > 0)
    }
  }

  supplierModal.submitting = true
  try {
    const updated = await purchaseOrderService.recordSupplierResponse(supplierModal.order.id, payload)
    const quoteNeedsApproval = supplierModal.responseType === 'QUOTE' && updated?.status === 'SUBMITTED'
    const msgMap = {
      CONFIRM: `NCC đã xác nhận đơn ${supplierModal.order.orderCode}`,
      QUOTE: quoteNeedsApproval
        ? `Đã lưu báo giá NCC cho đơn ${supplierModal.order.orderCode} — tổng tiền vượt ngưỡng, chờ duyệt lại`
        : `Đã lưu báo giá NCC cho đơn ${supplierModal.order.orderCode} — giữ nguyên Chờ NCC xác nhận`,
      REJECT: `Đã ghi nhận NCC từ chối đơn ${supplierModal.order.orderCode}`
    }
    showToast(msgMap[supplierModal.responseType] || 'Đã ghi nhận phản hồi NCC')
    closeSupplierModal()
    if (detail.isOpen && detail.order?.id === updated?.id) {
      detail.order = updated
    } else {
      closeDetail()
    }
    await fetchOrders()
  } catch (err) {
    supplierModal.error = err.message || 'Ghi nhận phản hồi NCC thất bại'
  } finally {
    supplierModal.submitting = false
  }
}

async function closeOrder(po) {
  if (!canUpdate.value) return
  if (!window.confirm(`Đóng sớm đơn ${po.orderCode}? Phần chưa giao sẽ không tạo phiếu nhận hàng tiếp.`)) return
  try {
    await purchaseOrderService.updateStatus(po.id, 'CLOSED')
    closeDetail()
    showToast(`Đã đóng đơn ${po.orderCode}`)
    await fetchOrders()
  } catch (err) {
    showToast(err.message || 'Đóng đơn thất bại', 'error')
  }
}

async function cancelOrder(po) {
  if (!canCancel.value) return
  const reason = window.prompt(`Nhập lý do huỷ đơn ${po.orderCode}:`, '')
  if (reason === null) return
  if (!reason.trim()) {
    showToast('Vui lòng nhập lý do huỷ đơn', 'error')
    return
  }
  try {
    await purchaseOrderService.cancel(po.id, reason.trim())
    closeDetail()
    modal.isOpen = false
    filters.status = ''
    showToast(`Đã huỷ đơn ${po.orderCode}`)
    await fetchOrders()
  } catch (err) {
    showToast(err.message || 'Huỷ đơn thất bại', 'error')
  }
}

async function createGoodsReceipt(po, deliveryId = null) {
  if (!canCreateGrn.value) return
  const confirmText = deliveryId
    ? `Tạo phiếu nhận hàng (GRN) cho đợt giao đã chọn của đơn ${po.orderCode}?`
    : `Tạo phiếu nhận hàng (GRN) cho đơn ${po.orderCode}?`
  if (!window.confirm(confirmText)) return
  try {
    await goodsReceiptService.create(po.id, deliveryId)
    closeDetail()
    showToast(`Đã tạo phiếu nhận hàng cho đơn ${po.orderCode}`)
    router.push('/goods-receipts')
  } catch (err) {
    showToast(err.message || 'Tạo phiếu nhận hàng thất bại', 'error')
  }
}

async function deleteOrder(po) {
  if (!canUpdate.value) return
  if (!window.confirm(`Xoá vĩnh viễn đơn ${po.orderCode}? Chỉ đơn Bản nháp/Đã huỷ mới xoá được.`)) return

  try {
    await purchaseOrderService.deletePurchaseOrder(po.id)
    showToast(`Đã xoá đơn ${po.orderCode}`)
    filters.status = ''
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
  await Promise.all([fetchSuppliers(), fetchOrders()])
})

onBeforeUnmount(() => {
  clearTimeout(debounceTimer)
  clearTimeout(toastTimer)
})
</script>
