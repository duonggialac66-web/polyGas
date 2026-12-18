<template>
  <EmployeeLayout :wide="true" @refresh="fetchReceipts">
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-emerald-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Phiếu Nhận Hàng (GRN)</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-emerald-100 text-emerald-700 border border-emerald-200">Nhập hàng</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Kiểm đếm thực nhận, kiểm tra chất lượng và chốt nhập kho từ đơn đặt hàng nhà cung cấp.</p>
      </div>
      <div class="flex flex-wrap items-center gap-2 self-start sm:self-auto">
        <router-link
          v-if="canViewEmptyShell"
          to="/empty-shell-purchases"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-violet-600 hover:bg-violet-700 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          Mua vỏ NCC
        </router-link>
        <button
          v-if="canCreate"
          @click="openCreateModal"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          + Tạo phiếu nhận hàng
        </button>
      </div>
    </div>

    <div v-if="toast.message" class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-4 py-2.5 text-xs" :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'">
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Phiếu GRN</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ receipts.length }} <span class="text-xs font-normal text-slate-500">phiếu</span></div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Đang Xử Lý</div>
        <div class="text-2xl font-bold font-mono text-amber-700">{{ countStatus(['DRAFT', 'COUNTING']) }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Chờ kiểm đếm / kiểm tra</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-sky-700 uppercase mb-1">Đã Kiểm Tra</div>
        <div class="text-2xl font-bold font-mono text-sky-700">{{ countStatus(['INSPECTED']) }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Chờ xác nhận nhập kho</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Đã Xác Nhận</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">{{ countStatus(['CONFIRMED']) }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Đã cộng tồn kho</div>
      </div>
    </div>

    <!-- Filters -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col lg:flex-row lg:items-center gap-2">
      <div class="flex flex-wrap items-center gap-1">
        <button
          v-for="tab in statusTabs"
          :key="tab.value"
          @click="filters.status = tab.value; fetchReceipts()"
          class="px-2.5 py-1 rounded-md text-[11px] font-semibold border transition-colors"
          :class="filters.status === tab.value ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'"
        >{{ tab.label }}</button>
      </div>
      <div class="flex flex-1 flex-col sm:flex-row gap-2">
        <input v-model="filters.fromDate" @change="fetchReceipts" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800" title="Từ ngày" />
        <input v-model="filters.toDate" @change="fetchReceipts" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800" title="Đến ngày" />
        <select v-model="filters.supplierId" @change="fetchReceipts" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg focus:outline-none focus:border-slate-800 text-slate-700">
          <option value="">Tất cả nhà cung cấp</option>
          <option v-for="s in suppliers" :key="s.id" :value="s.id">{{ s.name }}</option>
        </select>
      </div>
    </div>

    <div v-if="loading" class="text-center py-16 bg-white rounded-xl border border-slate-200">
      <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-800 rounded-full animate-spin mx-auto mb-2"></div>
      <p class="text-xs text-slate-500">Đang tải phiếu nhận hàng...</p>
    </div>
    <div v-else-if="receipts.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
      <p class="text-sm font-semibold text-slate-700">Chưa có phiếu nhận hàng nào</p>
      <p class="text-xs text-slate-500 mt-1">Tạo phiếu GRN từ đơn đặt hàng NCC đã được duyệt/xác nhận.</p>
    </div>
    <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Mã GRN</th>
              <th class="py-2.5 px-4">Đơn NCC</th>
              <th class="py-2.5 px-4">Nhà Cung Cấp</th>
              <th class="py-2.5 px-4 text-center">Đặt / Thực Nhận / Tốt</th>
              <th class="py-2.5 px-4 text-center">Chênh Lệch</th>
              <th class="py-2.5 px-4 text-right">Giá Trị Tốt</th>
              <th class="py-2.5 px-4 text-center">Trạng Thái</th>
              <th class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="grn in receipts" :key="grn.id" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-4">
                <button @click="openDetail(grn)" class="font-mono font-bold text-slate-900 hover:text-sky-700 hover:underline">{{ grn.receiptCode }}</button>
                <div class="text-[10px] text-slate-500">
                  Nhận: {{ formatDateOnly(grn.receivedAt) }}
                  <span v-if="grn.inspectedByName || grn.inspectedByUsername"> · Kiểm: {{ grn.inspectedByName || grn.inspectedByUsername }}</span>
                </div>
              </td>
              <td class="py-3 px-4 font-mono font-semibold text-slate-700">
                <span>{{ grn.purchaseOrderCode || '—' }}</span>
                <span v-if="grn.deliveryBatchNo" class="ml-1 inline-flex rounded bg-sky-50 text-sky-700 border border-sky-200 px-1.5 py-0.5 text-[10px]">Đợt #{{ grn.deliveryBatchNo }}</span>
              </td>
              <td class="py-3 px-4 font-semibold text-slate-800">{{ grn.supplierName || '—' }}</td>
              <td class="py-3 px-4 text-center font-mono text-slate-700">
                {{ grn.totalOrderedQuantity ?? 0 }} / <span class="font-bold text-slate-900">{{ grn.totalActualQuantity ?? 0 }}</span> / <span class="font-bold text-emerald-700">{{ grn.totalGoodQuantity ?? 0 }}</span>
              </td>
              <td class="py-3 px-4 text-center">
                <span v-if="grn.hasDiscrepancy" class="inline-flex rounded border px-2 py-0.5 text-[10px] font-bold bg-amber-50 text-amber-700 border-amber-200">Có chênh lệch</span>
                <span v-else class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold bg-emerald-50 text-emerald-700 border-emerald-200">Khớp</span>
              </td>
              <td class="py-3 px-4 text-right font-mono font-bold text-slate-900">{{ formatCurrency(grn.totalGoodAmount) }}</td>
              <td class="py-3 px-4 text-center">
                <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-semibold" :class="grnStatusMeta(grn.status).classes">{{ grn.statusLabel || grnStatusMeta(grn.status).label }}</span>
              </td>
              <td class="py-3 px-4 text-right">
                <button @click="openDetail(grn)" class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-300 rounded transition-colors">Xử lý / Chi tiết</button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- Create GRN Modal -->
    <div v-if="createModal.isOpen && canCreate" class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="createModal.isOpen = false">
      <div class="bg-white w-full max-w-lg rounded-xl shadow-lg border border-slate-200">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Tạo Phiếu Nhận Hàng Từ Đơn NCC</h3>
          <button @click="createModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitCreate" class="p-5 space-y-4 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Đơn đặt hàng nhà cung cấp <span class="text-rose-500">*</span></label>
            <select
              v-model="createModal.purchaseOrderId"
              @change="createModal.deliveryId = ''"
              class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium"
            >
              <option value="">— Chọn đơn đặt hàng —</option>
              <option v-for="po in selectablePurchaseOrders" :key="po.id" :value="po.id">
                {{ po.orderCode }} · {{ po.supplierName || 'NCC' }} · {{ poStatusMeta(po.status).label }}
              </option>
            </select>
            <p v-if="!selectablePurchaseOrders.length" class="text-[11px] text-amber-700 bg-amber-50 border border-amber-200 rounded p-2 mt-2">
              Không có đơn NCC nào ở trạng thái đã xác nhận / nhận một phần. Hãy hoàn tất duyệt nội bộ và xác nhận từ NCC trước.
            </p>
          </div>
          <div v-if="pendingDeliveries.length > 0">
            <label class="block font-semibold text-slate-700 mb-1">Đợt giao hàng NCC (nếu nhận theo đợt)</label>
            <select v-model="createModal.deliveryId" class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg focus:outline-none focus:border-slate-800 font-medium">
              <option value="">— Không chọn đợt (lấy theo toàn đơn còn lại) —</option>
              <option v-for="d in pendingDeliveries" :key="d.id" :value="d.id">
                Đợt #{{ d.batchNo }} · Dự kiến {{ formatDateOnly(d.expectedDate) }} ({{ (d.items || []).reduce((s, i) => s + (i.quantity || 0), 0) }} bình)
              </option>
            </select>
          </div>
          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="createModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Hủy</button>
            <button type="submit" :disabled="createModal.submitting || !createModal.purchaseOrderId" class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold">
              {{ createModal.submitting ? 'Đang tạo...' : 'Tạo Phiếu GRN' }}
            </button>
          </div>
        </form>
      </div>
    </div>

    <!-- Detail / Workflow Modal -->
    <div v-if="detail.isOpen && detail.grn" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="closeDetail">
      <div class="bg-white w-full max-w-4xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div>
            <div class="flex items-center gap-2">
              <h3 class="text-sm font-bold text-slate-900 font-mono">{{ detail.grn.receiptCode }}</h3>
              <span class="inline-flex items-center rounded border px-2 py-0.5 text-[10px] font-semibold" :class="grnStatusMeta(detail.grn.status).classes">
                {{ detail.grn.statusLabel || grnStatusMeta(detail.grn.status).label }}
              </span>
            </div>
            <p class="text-[11px] text-slate-500 mt-0.5">
              Đơn NCC: {{ detail.grn.purchaseOrderCode || '—' }}
              <span v-if="detail.grn.deliveryBatchNo"> · Đợt #{{ detail.grn.deliveryBatchNo }}</span>
              · NCC: {{ detail.grn.supplierName || '—' }}
            </p>
          </div>
          <button @click="closeDetail" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>

        <div class="p-5 space-y-4 text-xs">
          <div class="grid grid-cols-2 sm:grid-cols-4 gap-3">
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1">Tổng đặt</div>
              <div class="font-mono font-bold text-slate-900">{{ detail.grn.totalOrderedQuantity ?? 0 }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1">Thực nhận</div>
              <div class="font-mono font-bold text-slate-900">{{ detail.grn.totalActualQuantity ?? 0 }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1">Đạt chuẩn</div>
              <div class="font-mono font-bold text-emerald-700">{{ detail.grn.totalGoodQuantity ?? 0 }}</div>
            </div>
            <div class="rounded-lg border border-slate-200 p-3">
              <div class="text-[10px] uppercase tracking-wider text-slate-500 font-semibold mb-1">Giá trị đạt chuẩn</div>
              <div class="font-mono font-bold text-slate-900">{{ formatCurrency(detail.grn.totalGoodAmount) }}</div>
            </div>
          </div>

          <!-- Truy xuất trách nhiệm & vỏ đổi/nợ -->
          <div class="grid grid-cols-1 sm:grid-cols-3 gap-2 rounded-lg border border-slate-200 bg-slate-50 p-3 text-[11px]">
            <div>
              <span class="text-slate-500">Người lập/nhận:</span>
              <strong class="ml-1 text-slate-800">{{ detail.grn.receivedByUsername || '—' }}</strong>
            </div>
            <div>
              <span class="text-slate-500">Nhân viên kiểm nhận:</span>
              <strong class="ml-1 text-sky-800">{{ detail.grn.inspectedByName || detail.grn.inspectedByUsername || 'Chưa kiểm nhận' }}</strong>
              <span v-if="detail.grn.inspectedAt" class="text-[10px] text-slate-400 block font-mono">{{ formatDateTime(detail.grn.inspectedAt) }}</span>
            </div>
            <div>
              <span class="text-slate-500">Xác nhận nhập kho:</span>
              <strong class="ml-1 text-emerald-700">{{ detail.grn.confirmedByUsername || 'Chưa xác nhận' }}</strong>
              <span v-if="detail.grn.confirmedAt" class="text-[10px] text-slate-400 block font-mono">{{ formatDateTime(detail.grn.confirmedAt) }}</span>
            </div>
          </div>

          <div v-if="(detail.grn.totalEmptyExchangedQuantity || 0) > 0 || (detail.grn.totalEmptyOwedQuantity || 0) > 0" class="rounded-lg border border-sky-200 bg-sky-50/50 px-3 py-2 flex flex-wrap gap-4 text-[11px] text-sky-900">
            <span>Vỏ rỗng đổi trả NCC: <strong class="font-mono">{{ detail.grn.totalEmptyExchangedQuantity || 0 }}</strong></span>
            <span>Vỏ nợ NCC phát sinh: <strong class="font-mono text-amber-700">{{ detail.grn.totalEmptyOwedQuantity || 0 }}</strong></span>
            <span v-if="(detail.grn.totalEmptyPurchaseAmount || 0) > 0" class="text-violet-800">
              Mua vỏ NCC cộng hóa đơn: <strong class="font-mono">{{ formatCurrency(detail.grn.totalEmptyPurchaseAmount) }}</strong>
            </span>
            <span v-if="(detail.grn.totalEmptyOwedQuantity || 0) > 0 && (detail.grn.totalEmptyPurchaseAmount || 0) <= 0" class="text-amber-800">
              Ghi nợ vỏ NCC
            </span>
            <router-link to="/empty-shell-purchases" class="ml-auto font-semibold text-violet-700 hover:underline">
              Mở trang mua vỏ NCC &rarr;
            </router-link>
          </div>

          <!-- Discrepancy summary -->
          <div v-if="detail.grn.hasDiscrepancy" class="rounded-lg border border-amber-200 bg-amber-50 p-3 text-amber-800">
            <p class="font-semibold">Biên bản chênh lệch &amp; phân loại:</p>
            <div class="mt-1 flex flex-wrap gap-x-4 gap-y-1 text-[11px]">
              <span>Thiếu: <strong>{{ detail.grn.totalShortQuantity || 0 }}</strong></span>
              <span>Thừa: <strong>{{ detail.grn.totalExtraQuantity || 0 }}</strong></span>
              <span>Hỏng: <strong>{{ detail.grn.totalDamagedQuantity || 0 }}</strong></span>
              <span>Sai yêu cầu: <strong>{{ detail.grn.totalWrongTypeQuantity || 0 }}</strong></span>
              <span>Trả lại NCC: <strong>{{ detail.grn.totalReturnedQuantity || 0 }}</strong></span>
            </div>
          </div>

          <!-- Action panel -->
          <div class="rounded-xl border border-slate-200 overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 border-b border-slate-200 text-[11px] font-bold uppercase tracking-wider text-slate-600">Dòng hàng &amp; Kiểm nhận</div>
            <div class="overflow-x-auto">
              <table class="w-full text-left border-collapse text-xs">
                <thead>
                  <tr class="bg-slate-50 text-[10px] font-semibold uppercase tracking-wider text-slate-500 border-b border-slate-200">
                    <th class="py-2 px-3">Loại Bình</th>
                    <th class="py-2 px-2 text-center">Đặt</th>
                    <th class="py-2 px-2 text-center">Thực Nhận</th>
                    <th class="py-2 px-2 text-center">Đạt</th>
                    <th class="py-2 px-2 text-center">Hỏng</th>
                    <th class="py-2 px-2 text-center">Sai YC</th>
                    <th class="py-2 px-2 text-center">Thiếu/Thừa</th>
                    <th class="py-2 px-2 text-center">Trả Lại</th>
                    <th class="py-2 px-2 text-center">Vỏ Đổi/Nợ</th>
                    <th class="py-2 px-2 text-right">Đơn Giá</th>
                    <th class="py-2 px-3 text-right">Thành Tiền Đạt</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="item in detail.grn.items || []" :key="item.id">
                    <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType || '—' }}</td>
                    <td class="py-2 px-2 text-center font-mono text-slate-500">{{ item.orderedQuantity }}</td>

                    <!-- Counting -->
                    <td class="py-2 px-2 text-center">
                      <input
                        v-if="(detail.grn.status === 'DRAFT' || detail.grn.status === 'COUNTING') && canCount"
                        v-model.number="countForm[item.inventoryId]"
                        type="number"
                        min="0"
                        class="w-20 px-2 py-1 border border-slate-300 rounded text-center font-mono focus:outline-none focus:border-slate-800"
                      />
                      <span v-else class="font-mono font-bold text-slate-900">{{ item.actualQuantity ?? '—' }}</span>
                    </td>

                    <td class="py-2 px-2 text-center font-mono text-emerald-700 font-bold">{{ item.goodQuantity ?? '—' }}</td>
                    <td class="py-2 px-2 text-center font-mono text-rose-600">{{ item.damagedQuantity ?? '—' }}</td>
                    <td class="py-2 px-2 text-center font-mono text-orange-600">{{ item.wrongTypeQuantity ?? '—' }}</td>
                    <td class="py-2 px-2 text-center font-mono text-amber-700 text-[11px]">
                      <span v-if="item.shortQuantity > 0">Thiếu {{ item.shortQuantity }}</span>
                      <span v-else-if="item.extraQuantity > 0">Thừa {{ item.extraQuantity }}</span>
                      <span v-else class="text-slate-400">—</span>
                      <span v-if="item.shortageReason" class="block text-[10px] font-sans text-amber-600 italic">Lý do: {{ item.shortageReason }}</span>
                    </td>
                    <td class="py-2 px-2 text-center font-mono text-slate-600">{{ item.returnedQuantity ?? '—' }}</td>
                    <td class="py-2 px-2 text-center font-mono text-[11px]">
                      <span class="text-slate-700">{{ item.emptyExchangedQuantity ?? 0 }}</span>
                      <span class="text-slate-400"> / </span>
                      <span :class="(item.emptyOwedQuantity || 0) > 0 ? 'text-amber-700 font-bold' : 'text-slate-400'">{{ item.emptyOwedQuantity ?? 0 }}</span>
                      <div
                        v-if="(item.emptyOwedQuantity || 0) > 0"
                        class="font-sans text-[10px] mt-0.5"
                        :class="item.emptyDisposition === 'BUY' ? 'text-violet-700 font-semibold' : 'text-amber-700'"
                      >
                        {{ item.emptyDisposition === 'BUY' ? `Mua vỏ @${formatCurrency(item.emptyPurchaseUnitPrice)}` : 'Ghi nợ vỏ NCC' }}
                      </div>
                    </td>
                    <td class="py-2 px-2 text-right font-mono text-slate-600">{{ formatCurrency(item.unitPrice) }}</td>
                    <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">{{ formatCurrency(item.goodAmount) }}</td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <!-- Inspect form (COUNTING) -->
          <div v-if="detail.grn.status === 'COUNTING' && canInspect" class="rounded-xl border border-sky-200 bg-sky-50/40 p-3 space-y-2.5">
            <p class="font-semibold text-sky-800">
              Biên bản kiểm nhận hàng NCC: phân loại Đạt chuẩn + Hỏng + Sai yêu cầu = Thực nhận; Trả lại NCC ≤ Hỏng + Sai YC; nhập vỏ đổi trả và vỏ thiếu ghi nợ.
            </p>
            <div v-for="item in detail.grn.items || []" :key="'ins-' + item.id" class="bg-white rounded-lg border border-slate-200 p-2.5 space-y-2">
              <div class="flex flex-wrap items-center justify-between gap-2">
                <span class="font-semibold text-slate-800">{{ item.containerType }} <span class="text-[11px] font-mono text-slate-500">(Thực nhận: {{ item.actualQuantity }})</span></span>
                <span
                  class="text-[10px] font-mono px-2 py-0.5 rounded border"
                  :class="inspectSum(item.id) === (item.actualQuantity || 0) ? 'bg-emerald-50 text-emerald-700 border-emerald-200' : 'bg-rose-50 text-rose-700 border-rose-200'"
                >
                  Đạt + Hỏng + Sai YC: {{ inspectSum(item.id) }}/{{ item.actualQuantity || 0 }}
                </span>
              </div>
              <div class="grid grid-cols-2 sm:grid-cols-5 gap-2">
                <label class="text-[10px] text-emerald-700 font-semibold">Đạt chuẩn
                  <input v-model.number="inspectForm[item.id].good" type="number" min="0" class="mt-0.5 w-full px-2 py-1 border border-slate-300 rounded text-center font-mono" />
                </label>
                <label class="text-[10px] text-rose-600 font-semibold">Bình lỗi/Hỏng
                  <input v-model.number="inspectForm[item.id].damaged" type="number" min="0" class="mt-0.5 w-full px-2 py-1 border border-slate-300 rounded text-center font-mono" />
                </label>
                <label class="text-[10px] text-orange-600 font-semibold">Sai yêu cầu
                  <input v-model.number="inspectForm[item.id].wrongType" type="number" min="0" class="mt-0.5 w-full px-2 py-1 border border-slate-300 rounded text-center font-mono" />
                </label>
                <label class="text-[10px] text-amber-700 font-semibold">Trả lại NCC
                  <input v-model.number="inspectForm[item.id].returned" type="number" min="0" class="mt-0.5 w-full px-2 py-1 border border-slate-300 rounded text-center font-mono" />
                </label>
                <label class="text-[10px] text-sky-700 font-semibold">Vỏ đổi trả
                  <input v-model.number="inspectForm[item.id].emptyExchanged" type="number" min="0" class="mt-0.5 w-full px-2 py-1 border border-slate-300 rounded text-center font-mono" />
                </label>
              </div>
              <div v-if="computedOwed(item) > 0" class="rounded-lg border border-amber-200 bg-amber-50 p-2.5 space-y-2">
                <div class="flex flex-wrap items-center justify-between gap-2">
                  <div class="text-[11px] text-amber-900">
                    Hệ thống tính vỏ nợ NCC:
                    <strong class="font-mono text-amber-800">{{ computedOwed(item) }} vỏ</strong>
                    <span class="text-[10px] text-amber-700">(đạt chuẩn {{ Number(inspectForm[item.id]?.good) || 0 }} − vỏ đổi {{ Number(inspectForm[item.id]?.emptyExchanged) || 0 }})</span>
                  </div>
                  <div class="flex flex-wrap items-center gap-1.5">
                    <button
                      type="button"
                      @click="inspectForm[item.id].emptyDisposition = 'DEBT'"
                      :disabled="!detail.grn.allowEmptyDebt"
                      class="px-2.5 py-1 rounded-lg border text-[11px] font-semibold transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
                      :class="inspectForm[item.id].emptyDisposition === 'DEBT' ? 'bg-amber-600 border-amber-600 text-white' : 'bg-white border-amber-300 text-amber-800 hover:bg-amber-100'"
                    >
                      Ghi nợ vỏ NCC
                    </button>
                    <button
                      type="button"
                      @click="inspectForm[item.id].emptyDisposition = 'BUY'"
                      class="px-2.5 py-1 rounded-lg border text-[11px] font-semibold transition-colors"
                      :class="inspectForm[item.id].emptyDisposition === 'BUY' ? 'bg-violet-600 border-violet-600 text-white' : 'bg-white border-violet-300 text-violet-800 hover:bg-violet-100'"
                    >
                      Mua vỏ NCC
                    </button>
                  </div>
                </div>
                <p v-if="!detail.grn.allowEmptyDebt" class="text-[10px] text-rose-700 font-medium">
                  Đơn NCC không bật ghi nợ vỏ — bắt buộc chọn Mua vỏ NCC.
                </p>
                <div v-if="inspectForm[item.id].emptyDisposition === 'BUY'" class="grid grid-cols-1 sm:grid-cols-2 gap-2 bg-white/80 rounded-lg border border-violet-200 p-2">
                  <label class="text-[10px] text-violet-800 font-semibold">
                    Đơn giá mua vỏ (VNĐ/vỏ) <span class="text-rose-500">*</span>
                    <input
                      v-model.number="inspectForm[item.id].emptyUnitPrice"
                      type="number"
                      min="0"
                      step="1000"
                      placeholder="VD: 25000"
                      class="mt-0.5 w-full px-2 py-1 border border-violet-300 rounded font-mono text-right text-xs focus:outline-none focus:border-violet-600"
                    />
                  </label>
                  <div class="text-[10px] text-violet-800 font-semibold flex flex-col justify-end">
                    <span>Thành tiền cộng vào hóa đơn NCC:</span>
                    <span class="font-mono font-bold text-sm text-violet-900">{{ formatCurrency(shellBuyAmount(item)) }}</span>
                  </div>
                </div>
                <div v-else-if="inspectForm[item.id].emptyDisposition === 'DEBT'" class="text-[10px] text-amber-800">
                  Lưu công nợ vỏ NCC: <strong class="font-mono">+{{ computedOwed(item) }} vỏ</strong> cho {{ detail.grn.supplierName || 'nhà cung cấp' }}.
                </div>
                <div v-else class="text-[10px] text-slate-600 italic">
                  Chưa chọn xử lý vỏ nợ — bấm “Lưu Kiểm Tra Chất Lượng” để chọn Mua vỏ hay Ghi nợ vỏ NCC.
                </div>
              </div>
              <div v-if="(item.shortQuantity || 0) > 0" class="rounded-lg border border-amber-200 bg-amber-50 p-2">
                <label class="text-[10px] text-amber-800 font-semibold flex items-center gap-1">
                  Lý do NCC giao thiếu <span class="font-mono text-amber-700">({{ item.shortQuantity }} bình)</span>
                </label>
                <input
                  v-model="inspectForm[item.id].shortageReason"
                  type="text"
                  maxlength="500"
                  placeholder="VD: NCC hết hàng, giao thiếu theo thoả thuận..."
                  class="mt-1 w-full px-2 py-1 border border-amber-300 rounded text-xs focus:outline-none focus:border-amber-500"
                />
                <p class="text-[10px] text-amber-700 mt-1">Ghi lý do thiếu ⇒ sau khi xác nhận nhập kho đơn đặt hàng sẽ tự động đóng.</p>
              </div>
            </div>
          </div>

          <div v-if="detail.grn.note" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-slate-600 italic">"{{ detail.grn.note }}"</div>

          <div v-if="detail.actionError" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ detail.actionError }}</div>
        </div>

        <div class="px-5 py-3.5 border-t border-slate-200 bg-slate-50 flex flex-wrap items-center justify-end gap-2">
          <router-link
            v-if="canViewEmptyShell"
            to="/empty-shell-purchases"
            class="px-3.5 py-1.5 bg-violet-50 hover:bg-violet-100 border border-violet-200 text-violet-800 text-xs font-semibold rounded-lg transition-colors"
          >
            Mua vỏ NCC
          </router-link>
          <button
            v-if="canCount && (detail.grn.status === 'DRAFT' || detail.grn.status === 'COUNTING')"
            @click="saveCount"
            :disabled="detail.submitting"
            class="px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white text-xs font-semibold rounded-lg"
          >
            {{ detail.submitting ? 'Đang lưu...' : 'Lưu Kiểm Đếm' }}
          </button>
          <button
            v-if="canInspect && detail.grn.status === 'COUNTING'"
            @click="saveInspect"
            :disabled="detail.submitting"
            class="px-3.5 py-1.5 bg-sky-600 hover:bg-sky-700 disabled:opacity-50 text-white text-xs font-semibold rounded-lg"
          >
            {{ detail.submitting ? 'Đang lưu...' : 'Lưu Kiểm Tra Chất Lượng' }}
          </button>
          <button v-if="canConfirm && detail.grn.status === 'INSPECTED'" @click="confirmGrn" :disabled="detail.submitting" class="px-3.5 py-1.5 bg-emerald-600 hover:bg-emerald-700 disabled:opacity-50 text-white text-xs font-semibold rounded-lg">
            {{ detail.submitting ? 'Đang xác nhận...' : 'Xác Nhận Nhập Kho' }}
          </button>
          <template v-if="canCreate && !isTerminal(detail.grn.status)">
            <input v-model="cancelReason" type="text" placeholder="Lý do hủy (nếu hủy)..." class="px-2.5 py-1.5 border border-slate-300 rounded-lg text-xs w-48" />
            <button @click="cancelGrn" :disabled="detail.submitting" class="px-3 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold rounded-lg">Hủy Phiếu</button>
          </template>
          <button @click="closeDetail" class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg">Đóng</button>
        </div>
      </div>
    </div>
    <!-- Shell Decision Modal: Mua vỏ hay ghi nợ vỏ NCC -->
    <div v-if="shellDecisionModal.isOpen && canInspect" class="fixed inset-0 z-[60] flex items-start justify-center overflow-y-auto p-4 bg-slate-900/50 backdrop-blur-xs">
      <div class="bg-white w-full max-w-xl rounded-xl shadow-xl border border-slate-200 my-8">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-amber-50">
          <div>
            <h3 class="text-sm font-bold text-slate-900">Xử lý vỏ nợ nhà cung cấp</h3>
            <p class="text-[11px] text-slate-500 mt-0.5">
              Phiếu {{ detail.grn?.receiptCode }} · Hệ thống tự tính vỏ nợ = Đạt chuẩn − Vỏ đổi trả
            </p>
          </div>
          <button type="button" @click="shellDecisionModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>

        <div class="p-5 space-y-3 text-xs">
          <p class="rounded-lg border border-amber-200 bg-amber-50 px-3 py-2 text-amber-900">
            Chọn <strong>Mua vỏ NCC</strong> để cộng dồn tiền mua vỏ vào hóa đơn nhà cung cấp,
            hoặc <strong>Ghi nợ vỏ NCC</strong> để lưu công nợ vỏ nhà cung cấp.
          </p>

          <div v-for="row in shellDecisionItems" :key="'shell-dec-' + row.item.id" class="rounded-xl border border-slate-200 p-3 space-y-2.5">
            <div class="flex flex-wrap items-center justify-between gap-2">
              <div class="font-semibold text-slate-800">{{ row.item.containerType }}</div>
              <div class="text-[11px] text-amber-800 bg-amber-50 border border-amber-200 rounded px-2 py-0.5">
                Vỏ nợ NCC: <strong class="font-mono">{{ row.owed }}</strong> vỏ
              </div>
            </div>

            <div class="grid grid-cols-2 gap-2">
              <button
                type="button"
                @click="inspectForm[row.item.id].emptyDisposition = 'BUY'"
                class="px-3 py-2 rounded-lg border text-xs font-semibold transition-colors text-left"
                :class="inspectForm[row.item.id]?.emptyDisposition === 'BUY' ? 'bg-violet-600 border-violet-600 text-white' : 'bg-white border-violet-300 text-violet-800 hover:bg-violet-50'"
              >
                <span class="block">Mua vỏ NCC</span>
                <span class="block text-[10px] font-normal opacity-80">Cộng tiền vào hóa đơn NCC</span>
              </button>
              <button
                type="button"
                @click="inspectForm[row.item.id].emptyDisposition = 'DEBT'"
                :disabled="!detail.grn?.allowEmptyDebt"
                class="px-3 py-2 rounded-lg border text-xs font-semibold transition-colors text-left disabled:opacity-40 disabled:cursor-not-allowed"
                :class="inspectForm[row.item.id]?.emptyDisposition === 'DEBT' ? 'bg-amber-600 border-amber-600 text-white' : 'bg-white border-amber-300 text-amber-800 hover:bg-amber-50'"
              >
                <span class="block">Ghi nợ vỏ NCC</span>
                <span class="block text-[10px] font-normal opacity-80">Lưu công nợ vỏ NCC</span>
              </button>
            </div>

            <p v-if="!detail.grn?.allowEmptyDebt" class="text-[10px] text-rose-700 font-medium">
              Đơn NCC không bật ghi nợ vỏ — bắt buộc chọn Mua vỏ NCC.
            </p>

            <div v-if="inspectForm[row.item.id]?.emptyDisposition === 'BUY'" class="grid grid-cols-1 sm:grid-cols-2 gap-2 rounded-lg border border-violet-200 bg-violet-50/50 p-2.5">
              <label class="text-[10px] text-violet-800 font-semibold">
                Đơn giá mua vỏ (VNĐ/vỏ) <span class="text-rose-500">*</span>
                <input
                  v-model.number="inspectForm[row.item.id].emptyUnitPrice"
                  type="number"
                  min="0"
                  step="1000"
                  placeholder="VD: 25000"
                  class="mt-0.5 w-full px-2 py-1 border border-violet-300 rounded font-mono text-right text-xs focus:outline-none focus:border-violet-600"
                />
              </label>
              <div class="text-[10px] text-violet-800 font-semibold flex flex-col justify-end">
                <span>Cộng vào hóa đơn NCC:</span>
                <span class="font-mono font-bold text-base text-violet-900">{{ formatCurrency(shellBuyAmount(row.item)) }}</span>
              </div>
            </div>
          </div>

          <div v-if="shellDecisionModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">
            {{ shellDecisionModal.error }}
          </div>
        </div>

        <div class="px-5 py-3.5 border-t border-slate-200 bg-slate-50 flex flex-wrap items-center justify-end gap-2">
          <button
            type="button"
            @click="shellDecisionModal.isOpen = false"
            :disabled="detail.submitting"
            class="px-3.5 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg"
          >
            Hủy
          </button>
          <button
            type="button"
            @click="confirmShellDecision"
            :disabled="detail.submitting"
            class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white text-xs font-semibold rounded-lg"
          >
            {{ detail.submitting ? 'Đang lưu...' : 'Xác nhận & Lưu kiểm nhận' }}
          </button>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute } from 'vue-router'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import goodsReceiptService, { grnStatusMeta } from '../services/goodsReceiptService.js'
import purchaseOrderService, { poStatusMeta } from '../services/purchaseOrderService.js'
import supplierService from '../services/supplierService.js'
import { usePermissions } from '../composables/usePermissions.js'
import { formatCurrency } from '../utils/shop.js'

const { hasPermission, hasAnyPermission } = usePermissions()
const canCreate = computed(() => hasPermission('GOODS_RECEIPT_CREATE'))
const canCount = computed(() => hasPermission('GOODS_RECEIPT_COUNT'))
const canInspect = computed(() => hasPermission('GOODS_RECEIPT_INSPECT'))
const canConfirm = computed(() => hasPermission('GOODS_RECEIPT_CONFIRM'))
const canViewEmptyShell = computed(() => hasAnyPermission([
  'GOODS_RECEIPT_CREATE', 'INVENTORY_ADJUST_APPROVE', 'SUPPLIER_PAYABLE_VIEW'
]))

const route = useRoute()
const loading = ref(false)
const receipts = ref([])
const suppliers = ref([])
const purchaseOrders = ref([])
const cancelReason = ref('')
const toast = reactive({ message: '', type: 'success' })
const filters = reactive({ status: '', supplierId: '', fromDate: '', toDate: '' })

const statusTabs = [
  { value: '', label: 'Tất cả' },
  { value: 'DRAFT', label: 'Bản nháp' },
  { value: 'COUNTING', label: 'Đang kiểm đếm' },
  { value: 'INSPECTED', label: 'Đã kiểm tra' },
  { value: 'CONFIRMED', label: 'Đã xác nhận' },
  { value: 'CANCELLED', label: 'Đã hủy' }
]

const createModal = reactive({ isOpen: false, submitting: false, purchaseOrderId: '', deliveryId: '' })
const detail = reactive({ isOpen: false, grn: null, submitting: false, actionError: '' })
const countForm = reactive({})
const inspectForm = reactive({})
const shellDecisionModal = reactive({ isOpen: false, error: '' })

const shellDecisionItems = computed(() => {
  if (!detail.grn) return []
  return (detail.grn.items || [])
    .map(item => ({ item, owed: computedOwed(item) }))
    .filter(row => row.owed > 0)
})

function computedOwed(item) {
  const row = inspectForm[item.id] || {}
  const good = Number(row.good) || 0
  const exchanged = Number(row.emptyExchanged) || 0
  return Math.max(0, good - exchanged)
}

function shellBuyAmount(item) {
  const owed = computedOwed(item)
  const price = Number(inspectForm[item.id]?.emptyUnitPrice) || 0
  return Math.round(owed * price * 100) / 100
}

const selectablePurchaseOrders = computed(() =>
  purchaseOrders.value.filter(po => ['CONFIRMED', 'PARTIALLY_RECEIVED'].includes(po.status))
)

const selectedCreatePo = computed(() =>
  selectablePurchaseOrders.value.find(po => String(po.id) === String(createModal.purchaseOrderId)) || null
)

const pendingDeliveries = computed(() =>
  (selectedCreatePo.value?.deliveries || []).filter(d => d.status === 'PENDING')
)

function inspectSum(itemId) {
  const row = inspectForm[itemId] || {}
  return (Number(row.good) || 0) + (Number(row.damaged) || 0) + (Number(row.wrongType) || 0)
}

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
}

function countStatus(statuses) {
  return receipts.value.filter(r => statuses.includes(r.status)).length
}

function isTerminal(status) {
  return status === 'CONFIRMED' || status === 'CANCELLED'
}

function formatDateOnly(value) {
  if (!value) return '—'
  const [y, m, d] = String(value).slice(0, 10).split('-')
  return y ? `${d}/${m}/${y}` : value
}

function formatDateTime(value) {
  if (!value) return '—'
  const dt = new Date(value)
  if (Number.isNaN(dt.getTime())) return value
  return dt.toLocaleString('vi-VN')
}

async function fetchReceipts() {
  loading.value = true
  try {
    receipts.value = await goodsReceiptService.getAll({
      status: filters.status,
      supplierId: filters.supplierId,
      fromDate: filters.fromDate,
      toDate: filters.toDate
    })
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách phiếu nhận hàng', 'error')
    receipts.value = []
  } finally {
    loading.value = false
  }
}

async function fetchSuppliers() {
  if (!hasPermission('SUPPLIER_VIEW')) {
    suppliers.value = []
    return
  }
  try { suppliers.value = await supplierService.getSuppliers() } catch (e) { suppliers.value = [] }
}

async function fetchPurchaseOrders() {
  if (!hasPermission('PURCHASE_ORDER_VIEW')) {
    purchaseOrders.value = []
    return
  }
  try { purchaseOrders.value = await purchaseOrderService.getPurchaseOrders() } catch (e) { purchaseOrders.value = [] }
}

function openCreateModal() {
  if (!canCreate.value) return
  createModal.purchaseOrderId = route.query.purchaseOrderId ? String(route.query.purchaseOrderId) : ''
  createModal.deliveryId = route.query.deliveryId ? String(route.query.deliveryId) : ''
  createModal.isOpen = true
  fetchPurchaseOrders()
}

async function submitCreate() {
  if (!canCreate.value) return
  if (!createModal.purchaseOrderId) return
  createModal.submitting = true
  try {
    const created = await goodsReceiptService.create(
      createModal.purchaseOrderId,
      createModal.deliveryId || null
    )
    createModal.isOpen = false
    showToast(`Đã tạo phiếu nhận hàng ${created.receiptCode}`)
    await fetchReceipts()
    await openDetail(created)
  } catch (err) {
    showToast(err.message || 'Tạo phiếu nhận hàng thất bại', 'error')
  } finally {
    createModal.submitting = false
  }
}

function resetForms(grn) {
  Object.keys(countForm).forEach(k => delete countForm[k])
  Object.keys(inspectForm).forEach(k => delete inspectForm[k])
  shellDecisionModal.isOpen = false
  shellDecisionModal.error = ''
  for (const item of grn.items || []) {
    if (item.inventoryId) countForm[item.inventoryId] = item.actualQuantity ?? item.orderedQuantity ?? 0
    inspectForm[item.id] = {
      good: item.goodQuantity ?? 0,
      damaged: item.damagedQuantity ?? 0,
      wrongType: item.wrongTypeQuantity ?? 0,
      returned: item.returnedQuantity ?? 0,
      emptyExchanged: item.emptyExchangedQuantity ?? 0,
      emptyDisposition: item.emptyDisposition || '',
      emptyUnitPrice: item.emptyPurchaseUnitPrice ?? '',
      shortageReason: item.shortageReason ?? ''
    }
  }
}

async function openDetail(grn) {
  detail.actionError = ''
  cancelReason.value = ''
  try {
    const full = await goodsReceiptService.getById(grn.id)
    detail.grn = full
    detail.isOpen = true
    resetForms(full)
  } catch (err) {
    showToast(err.message || 'Không tải được chi tiết phiếu nhận hàng', 'error')
  }
}

function closeDetail() {
  detail.isOpen = false
  detail.grn = null
  detail.actionError = ''
  shellDecisionModal.isOpen = false
  shellDecisionModal.error = ''
}

async function saveCount() {
  if (!canCount.value) return
  if (!detail.grn) return
  detail.submitting = true
  detail.actionError = ''
  try {
    const items = (detail.grn.items || []).map(item => ({
      inventoryId: item.inventoryId,
      actualQuantity: Number(countForm[item.inventoryId]) || 0
    }))
    await goodsReceiptService.count(detail.grn.id, items)
    showToast('Đã lưu số lượng kiểm đếm')
    await refreshDetail()
  } catch (err) {
    detail.actionError = err.message || 'Lưu kiểm đếm thất bại'
  } finally {
    detail.submitting = false
  }
}

function saveInspect() {
  if (!canInspect.value) return
  if (!detail.grn) return
  detail.actionError = ''
  if (shellDecisionItems.value.length === 0) {
    submitInspect()
    return
  }
  shellDecisionModal.error = ''
  shellDecisionModal.isOpen = true
}

function confirmShellDecision() {
  if (!canInspect.value) return
  if (!detail.grn) return
  shellDecisionModal.error = ''
  for (const row of shellDecisionItems.value) {
    const form = inspectForm[row.item.id] || {}
    const disposition = form.emptyDisposition
    if (disposition !== 'DEBT' && disposition !== 'BUY') {
      shellDecisionModal.error = `Vui lòng chọn Mua vỏ NCC hoặc Ghi nợ vỏ NCC cho ${row.item.containerType}.`
      return
    }
    if (disposition === 'DEBT' && !detail.grn.allowEmptyDebt) {
      shellDecisionModal.error = `Đơn NCC không cho phép ghi nợ vỏ cho ${row.item.containerType}. Vui lòng chọn Mua vỏ NCC.`
      return
    }
    if (disposition === 'BUY') {
      const price = form.emptyUnitPrice
      if (price === null || price === undefined || price === '' || Number.isNaN(Number(price)) || Number(price) < 0) {
        shellDecisionModal.error = `Vui lòng nhập đơn giá mua vỏ không âm cho ${row.item.containerType}.`
        return
      }
    }
  }
  shellDecisionModal.isOpen = false
  submitInspect()
}

async function submitInspect() {
  if (!canInspect.value) return
  if (!detail.grn) return
  detail.submitting = true
  detail.actionError = ''
  try {
    const items = (detail.grn.items || []).map(item => {
      const row = inspectForm[item.id] || {}
      const owed = computedOwed(item)
      const disposition = owed > 0 ? (row.emptyDisposition || null) : null
      const isBuy = disposition === 'BUY'
      return {
        itemId: item.id,
        good: Number(row.good) || 0,
        damaged: Number(row.damaged) || 0,
        wrongType: Number(row.wrongType) || 0,
        returned: Number(row.returned) || 0,
        emptyExchanged: Number(row.emptyExchanged) || 0,
        emptyDisposition: disposition,
        emptyUnitPrice: isBuy ? Number(row.emptyUnitPrice) : null,
        shortageReason: (row.shortageReason || '').trim() || null
      }
    })
    await goodsReceiptService.inspect(detail.grn.id, items)
    showToast('Đã lưu kết quả kiểm nhận và phân loại hàng')
    await refreshDetail()
  } catch (err) {
    detail.actionError = err.message || 'Lưu kiểm tra chất lượng thất bại'
  } finally {
    detail.submitting = false
  }
}

async function confirmGrn() {
  if (!canConfirm.value) return
  if (!detail.grn) return
  const shortQty = Number(detail.grn.totalShortQuantity) || 0
  const extra = shortQty > 0
    ? ` NCC giao thiếu ${shortQty} bình ⇒ đơn đặt hàng sẽ tự động đóng sau khi nhập kho.`
    : ''
  const shellItems = (detail.grn.items || []).filter(i => (i.emptyOwedQuantity || 0) > 0)
  const buyQty = shellItems.filter(i => i.emptyDisposition === 'BUY').reduce((s, i) => s + (i.emptyOwedQuantity || 0), 0)
  const debtQty = shellItems.filter(i => i.emptyDisposition !== 'BUY').reduce((s, i) => s + (i.emptyOwedQuantity || 0), 0)
  const shellExtra = [
    buyQty > 0 ? `${buyQty} vỏ mua NCC (cộng vào hóa đơn NCC)` : '',
    debtQty > 0 ? `${debtQty} vỏ ghi nợ NCC` : ''
  ].filter(Boolean).join(' · ')
  const shellMessage = shellExtra ? ` Xử lý vỏ: ${shellExtra}.` : ''
  if (!window.confirm(`Xác nhận nhập kho phiếu ${detail.grn.receiptCode}? Tồn bình đầy sẽ cộng theo hàng đạt chuẩn, trừ vỏ rỗng đã đổi.${shellMessage}${extra}`)) return
  detail.submitting = true
  detail.actionError = ''
  try {
    await goodsReceiptService.confirm(detail.grn.id)
    showToast(`Đã xác nhận nhập kho phiếu ${detail.grn.receiptCode}${buyQty > 0 ? ' · đã tạo phiếu mua vỏ và cộng vào hóa đơn NCC' : ''}`)
    await refreshDetail()
    await fetchReceipts()
  } catch (err) {
    detail.actionError = err.message || 'Xác nhận nhập kho thất bại'
  } finally {
    detail.submitting = false
  }
}

async function cancelGrn() {
  if (!canCreate.value) return
  if (!detail.grn) return
  if (!window.confirm(`Hủy phiếu nhận hàng ${detail.grn.receiptCode}?`)) return
  detail.submitting = true
  detail.actionError = ''
  try {
    await goodsReceiptService.cancel(detail.grn.id, cancelReason.value || '')
    showToast(`Đã hủy phiếu ${detail.grn.receiptCode}`)
    await refreshDetail()
    await fetchReceipts()
  } catch (err) {
    detail.actionError = err.message || 'Hủy phiếu thất bại'
  } finally {
    detail.submitting = false
  }
}

async function refreshDetail() {
  if (!detail.grn) return
  const full = await goodsReceiptService.getById(detail.grn.id)
  detail.grn = full
  resetForms(full)
}

onMounted(async () => {
  await Promise.all([fetchReceipts(), fetchSuppliers(), fetchPurchaseOrders()])
  if (route.query.purchaseOrderId) openCreateModal()
})
</script>
