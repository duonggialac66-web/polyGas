<template>
  <EmployeeLayout :wide="true" @refresh="refreshAll">
    <!-- Header -->
    <div class="flex flex-col sm:flex-row sm:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200">
      <div>
        <div class="flex items-center gap-2">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-sky-600"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Hóa Đơn Nhà Cung Cấp &amp; Công Nợ Phải Trả</h2>
          <span class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider bg-sky-100 text-sky-700 border border-sky-200">NCC</span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">Ghi nhận hóa đơn kèm VAT, đối chiếu với phiếu nhận hàng GRN và theo dõi công nợ phải trả nhà cung cấp.</p>
      </div>
      <button v-if="canRecord" @click="openCreateModal" class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg self-start sm:self-auto">+ Tạo hóa đơn NCC</button>
    </div>

    <!-- Toast -->
    <div v-if="toast.message" class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-3.5 py-2 text-xs" :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'">
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPI -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Hóa Đơn</div>
        <div class="text-2xl font-bold font-mono text-slate-900">{{ invoices.length }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Theo bộ lọc hiện tại</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-amber-700 uppercase mb-1">Bản Nháp / Ghi Nhận</div>
        <div class="text-2xl font-bold font-mono text-amber-700">{{ countStatus('DRAFT') }} / {{ countStatus('RECORDED') }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Chưa hoàn tất thanh toán</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Đã Thanh Toán</div>
        <div class="text-2xl font-bold font-mono text-emerald-700">{{ countStatus('PAID') }}</div>
        <div class="text-[10px] text-slate-400 mt-1">Hóa đơn đã trả NCC</div>
      </div>
      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-rose-700 uppercase mb-1">Tổng Công Nợ Phải Trả</div>
        <div class="text-xl font-bold font-mono text-rose-700">{{ formatCurrency(payableTotal) }}</div>
        <div class="text-[10px] text-slate-400 mt-1">{{ payables.length }} hóa đơn đang nợ</div>
      </div>
    </div>

    <!-- Tabs -->
    <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-wrap items-center gap-2">
      <button @click="activeTab = 'invoices'" class="px-3 py-1.5 rounded-lg text-[11px] font-semibold border transition-colors" :class="activeTab === 'invoices' ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'">Danh sách hóa đơn</button>
      <button @click="activeTab = 'payables'; fetchPayables()" class="px-3 py-1.5 rounded-lg text-[11px] font-semibold border transition-colors" :class="activeTab === 'payables' ? 'bg-slate-900 text-white border-slate-900' : 'bg-white text-slate-600 border-slate-200 hover:bg-slate-50'">Công nợ phải trả ({{ payables.length }})</button>
    </div>

    <!-- ===== INVOICES TAB ===== -->
    <template v-if="activeTab === 'invoices'">
      <div class="bg-white p-2.5 rounded-xl border border-slate-200 mb-4 shadow-2xs flex flex-col lg:flex-row lg:items-end gap-2">
        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Trạng thái</span>
          <select v-model="filters.status" @change="fetchInvoices" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg">
            <option value="">Tất cả</option>
            <option v-for="(meta, key) in SUPPLIER_INVOICE_STATUS_META" :key="key" :value="key">{{ meta.label }}</option>
          </select>
        </label>
        <label v-if="canViewSuppliers" class="flex flex-col gap-1 min-w-[200px]">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Nhà cung cấp</span>
          <select v-model="filters.supplierId" @change="fetchInvoices" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg">
            <option value="">Tất cả NCC</option>
            <option v-for="s in suppliers" :key="s.id" :value="s.id">{{ s.name }}</option>
          </select>
        </label>
        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Từ ngày</span>
          <input v-model="filters.fromDate" @change="fetchInvoices" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg" />
        </label>
        <label class="flex flex-col gap-1">
          <span class="text-[10px] font-semibold uppercase tracking-wider text-slate-500">Đến ngày</span>
          <input v-model="filters.toDate" @change="fetchInvoices" type="date" class="px-2.5 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-lg" />
        </label>
        <button @click="resetFilters" class="px-3 py-1.5 text-[11px] font-semibold text-slate-600 border border-slate-200 rounded-lg hover:bg-slate-50">Xoá lọc</button>
      </div>

      <div v-if="loading" class="text-center py-14 bg-white rounded-xl border border-slate-200">
        <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin mx-auto mb-2"></div>
        <p class="text-xs text-slate-500">Đang tải hóa đơn nhà cung cấp...</p>
      </div>
      <div v-else-if="invoices.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
        <p class="text-sm font-semibold text-slate-700">Chưa có hóa đơn nhà cung cấp nào</p>
        <p class="text-xs text-slate-500 mt-1">Tạo hóa đơn từ phiếu nhận hàng đã xác nhận hoặc nhập hóa đơn thủ công.</p>
      </div>
      <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
                <th class="py-2.5 px-4">Số / Ngày HĐ</th>
                <th class="py-2.5 px-4">Nhà Cung Cấp</th>
                <th class="py-2.5 px-4">Phiếu GRN</th>
                <th class="py-2.5 px-4 text-right">Trước VAT</th>
                <th class="py-2.5 px-4 text-right">VAT</th>
                <th class="py-2.5 px-4 text-right">Tổng Tiền</th>
                <th class="py-2.5 px-4 text-center">Trạng Thái</th>
                <th class="py-2.5 px-4 text-right">Thao Tác</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="inv in invoices" :key="inv.id" class="hover:bg-slate-50/70">
                <td class="py-3 px-4">
                  <button @click="openDetail(inv)" class="font-mono font-bold text-slate-900 hover:text-sky-700 hover:underline">{{ inv.invoiceNumber }}</button>
                  <div class="text-[10px] text-slate-500 font-mono">{{ formatDate(inv.invoiceDate) }}</div>
                </td>
                <td class="py-3 px-4 font-semibold text-slate-800">{{ inv.supplierName || '—' }}</td>
                <td class="py-3 px-4 font-mono text-slate-600">
                  <div>{{ inv.goodsReceiptCode || '—' }}</div>
                  <div v-if="inv.emptyShellPurchaseCode" class="text-[10px] font-sans font-semibold text-violet-700">Mua vỏ: {{ inv.emptyShellPurchaseCode }}</div>
                </td>
                <td class="py-3 px-4 text-right font-mono text-slate-700">{{ formatCurrency(inv.subtotal) }}</td>
                <td class="py-3 px-4 text-right font-mono text-amber-700">{{ formatCurrency(inv.vatAmount) }}</td>
                <td class="py-3 px-4 text-right font-mono font-bold text-slate-900">{{ formatCurrency(inv.totalAmount) }}</td>
                <td class="py-3 px-4 text-center">
                  <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="supplierInvoiceStatusMeta(inv.status).classes">{{ inv.statusLabel || supplierInvoiceStatusMeta(inv.status).label }}</span>
                </td>
                <td class="py-3 px-4 text-right">
                  <div class="flex flex-wrap items-center justify-end gap-1">
                    <button v-if="canRecord && inv.status === 'DRAFT'" @click="doRecord(inv)" class="px-2 py-1 text-[11px] font-semibold text-amber-700 hover:bg-amber-50 border border-amber-200 rounded">Ghi nhận</button>
                    <button v-if="canRecord && inv.status === 'RECORDED'" @click="doPay(inv)" class="px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded">Thanh toán</button>
                    <button @click="openDetail(inv)" class="px-2 py-1 text-[11px] font-semibold text-slate-700 hover:bg-slate-100 border border-slate-300 rounded">Chi tiết</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template>

    <!-- ===== PAYABLES TAB ===== -->
    <template v-else>
      <div v-if="loadingPayables" class="text-center py-14 bg-white rounded-xl border border-slate-200">
        <div class="w-6 h-6 border-2 border-slate-300 border-t-slate-900 rounded-full animate-spin mx-auto mb-2"></div>
        <p class="text-xs text-slate-500">Đang tải công nợ phải trả...</p>
      </div>
      <div v-else-if="payables.length === 0" class="text-center py-12 bg-white rounded-xl border border-dashed border-slate-300">
        <p class="text-sm font-semibold text-slate-700">Không có công nợ phải trả nhà cung cấp</p>
      </div>
      <div v-else class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
        <div class="overflow-x-auto">
          <table class="w-full text-left border-collapse text-xs">
            <thead>
              <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
                <th class="py-2.5 px-4">Số Hóa Đơn</th>
                <th class="py-2.5 px-4">Nhà Cung Cấp</th>
                <th class="py-2.5 px-4">Ngày HĐ</th>
                <th class="py-2.5 px-4 text-right">Tổng Phải Trả</th>
                <th class="py-2.5 px-4 text-center">Trạng Thái</th>
                <th class="py-2.5 px-4 text-right">Thao Tác</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="inv in payables" :key="inv.id" class="hover:bg-slate-50/70">
                <td class="py-3 px-4 font-mono font-bold text-slate-900">{{ inv.invoiceNumber }}</td>
                <td class="py-3 px-4 font-semibold text-slate-800">{{ inv.supplierName || '—' }}</td>
                <td class="py-3 px-4 font-mono text-slate-600">{{ formatDate(inv.invoiceDate) }}</td>
                <td class="py-3 px-4 text-right font-mono font-bold text-rose-700">{{ formatCurrency(inv.totalAmount) }}</td>
                <td class="py-3 px-4 text-center">
                  <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="supplierInvoiceStatusMeta(inv.status).classes">{{ inv.statusLabel || supplierInvoiceStatusMeta(inv.status).label }}</span>
                </td>
                <td class="py-3 px-4 text-right">
                  <button v-if="canRecord" @click="doPay(inv)" class="px-2 py-1 text-[11px] font-semibold text-emerald-700 hover:bg-emerald-50 border border-emerald-200 rounded">Đánh dấu đã trả</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </div>
    </template>

    <!-- ===== Create Invoice Modal ===== -->
    <div v-if="createModal.isOpen && canRecord" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="createModal.isOpen = false">
      <div class="bg-white w-full max-w-3xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <h3 class="text-sm font-bold text-slate-900 uppercase tracking-tight">Tạo Hóa Đơn Nhà Cung Cấp</h3>
          <button @click="createModal.isOpen = false" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>
        <form @submit.prevent="submitCreate" class="p-5 space-y-4 text-xs">
          <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Số hóa đơn <span class="text-rose-500">*</span></label>
              <input v-model="createModal.form.invoiceNumber" type="text" required placeholder="VD: HD-2026-001" class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Ngày hóa đơn <span class="text-rose-500">*</span></label>
              <input v-model="createModal.form.invoiceDate" type="date" required class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
            </div>
            <div v-if="canViewReceipts">
              <label class="block font-semibold text-slate-700 mb-1">Phiếu nhận hàng (GRN đã xác nhận)</label>
              <select v-model="createModal.form.goodsReceiptId" class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg">
                <option value="">— Không gắn GRN (nhập thủ công) —</option>
                <option v-for="g in confirmedReceipts" :key="g.id" :value="g.id">{{ g.receiptCode }} · {{ g.supplierName || 'NCC' }} · {{ formatCurrency(g.totalGoodAmount) }}</option>
              </select>
            </div>
            <div v-if="canViewSuppliers">
              <label class="block font-semibold text-slate-700 mb-1">
                Nhà cung cấp
                <span v-if="!createModal.form.goodsReceiptId" class="text-rose-500">*</span>
                <span v-else class="text-[10px] font-normal text-slate-400">(tự lấy theo GRN)</span>
              </label>
              <select v-model="createModal.form.supplierId" :disabled="!!createModal.form.goodsReceiptId" required class="w-full px-3 py-2 bg-white border border-slate-300 rounded-lg disabled:bg-slate-100 disabled:text-slate-500">
                <option value="">— Chọn nhà cung cấp —</option>
                <option v-for="s in suppliers" :key="s.id" :value="s.id">{{ s.name }}</option>
              </select>
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Thuế suất VAT mặc định (%)</label>
              <input v-model.number="createModal.form.vatRate" type="number" min="0" step="0.1" class="w-full px-3 py-2 border border-slate-300 rounded-lg font-mono" />
            </div>
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Ghi chú</label>
              <input v-model="createModal.form.note" type="text" class="w-full px-3 py-2 border border-slate-300 rounded-lg" />
            </div>
          </div>

          <div v-if="createModal.form.goodsReceiptId" class="rounded-lg border border-sky-200 bg-sky-50 p-3 text-sky-800">
            <p class="font-semibold">Xuất hóa đơn tự động từ phiếu GRN</p>
            <p class="text-[11px] mt-0.5">Hệ thống tự dựng dòng hóa đơn theo số lượng hàng tốt thực nhận và đơn giá trên GRN, áp dụng thuế suất mặc định ở trên. Bỏ trống danh sách dòng hàng để dùng tự động.</p>
          </div>

          <div v-else class="rounded-xl border border-slate-200 overflow-hidden">
            <div class="flex items-center justify-between px-3 py-2 bg-slate-50 border-b border-slate-200">
              <span class="text-[11px] font-bold uppercase tracking-wider text-slate-600">Dòng hàng hóa đơn (nhập thủ công)</span>
              <button type="button" @click="addItemRow" class="px-2 py-1 text-[11px] font-semibold text-slate-700 bg-white hover:bg-slate-100 border border-slate-300 rounded">+ Thêm dòng</button>
            </div>
            <div class="overflow-x-auto">
              <table class="w-full text-left border-collapse text-xs">
                <thead>
                  <tr class="text-[10px] font-semibold uppercase tracking-wider text-slate-500 border-b border-slate-200">
                    <th class="py-2 px-3">Diễn giải</th>
                    <th class="py-2 px-2 w-24 text-center">SL</th>
                    <th class="py-2 px-2 w-32 text-right">Đơn giá</th>
                    <th class="py-2 px-2 w-24 text-center">VAT %</th>
                    <th class="py-2 px-2 w-10"></th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="(item, idx) in createModal.form.items" :key="idx">
                    <td class="py-1.5 px-3"><input v-model="item.description" type="text" placeholder="VD: Bình gas 12kg" class="w-full px-2 py-1.5 border border-slate-300 rounded" /></td>
                    <td class="py-1.5 px-2"><input v-model.number="item.quantity" type="number" min="1" class="w-full px-2 py-1.5 border border-slate-300 rounded text-center font-mono" /></td>
                    <td class="py-1.5 px-2"><input v-model.number="item.unitPrice" type="number" min="0" step="1000" class="w-full px-2 py-1.5 border border-slate-300 rounded text-right font-mono" /></td>
                    <td class="py-1.5 px-2"><input v-model.number="item.vatRate" type="number" min="0" step="0.1" class="w-full px-2 py-1.5 border border-slate-300 rounded text-center font-mono" /></td>
                    <td class="py-1.5 px-2 text-center"><button type="button" @click="removeItemRow(idx)" :disabled="createModal.form.items.length === 1" class="text-slate-400 hover:text-rose-600 disabled:opacity-30">✕</button></td>
                  </tr>
                </tbody>
              </table>
            </div>
          </div>

          <div v-if="createModal.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ createModal.error }}</div>

          <div class="flex items-center justify-end gap-2 pt-2 border-t border-slate-100">
            <button type="button" @click="createModal.isOpen = false" class="px-3.5 py-1.5 text-slate-600 hover:bg-slate-100 rounded-lg font-semibold">Hủy</button>
            <button type="submit" :disabled="createModal.submitting" class="px-4 py-1.5 bg-slate-900 hover:bg-slate-800 disabled:opacity-50 text-white rounded-lg font-semibold">{{ createModal.submitting ? 'Đang tạo...' : 'Tạo Hóa Đơn' }}</button>
          </div>
        </form>
      </div>
    </div>

    <!-- ===== Detail Modal ===== -->
    <div v-if="detail.isOpen && detail.invoice" class="fixed inset-0 z-50 flex items-start justify-center overflow-y-auto p-4 bg-slate-900/40 backdrop-blur-xs" @click.self="closeDetail">
      <div class="bg-white w-full max-w-3xl rounded-xl shadow-lg border border-slate-200 my-6">
        <div class="px-5 py-3.5 border-b border-slate-200 flex items-center justify-between bg-slate-50">
          <div>
            <div class="flex items-center gap-2">
              <h3 class="text-sm font-bold text-slate-900 font-mono">{{ detail.invoice.invoiceNumber }}</h3>
              <span class="inline-flex rounded border px-2 py-0.5 text-[10px] font-semibold" :class="supplierInvoiceStatusMeta(detail.invoice.status).classes">{{ detail.invoice.statusLabel || supplierInvoiceStatusMeta(detail.invoice.status).label }}</span>
            </div>
            <p class="text-[11px] text-slate-500 mt-0.5">{{ detail.invoice.supplierName || '—' }} · Ngày HĐ {{ formatDate(detail.invoice.invoiceDate) }}<span v-if="detail.invoice.goodsReceiptCode"> · GRN {{ detail.invoice.goodsReceiptCode }}</span><span v-if="detail.invoice.emptyShellPurchaseCode" class="text-violet-700 font-semibold"> · Mua vỏ {{ detail.invoice.emptyShellPurchaseCode }}</span></p>
          </div>
          <button @click="closeDetail" class="text-slate-400 hover:text-slate-600">✕</button>
        </div>

        <div class="p-5 space-y-4 text-xs">
          <div class="grid grid-cols-2 sm:grid-cols-4 gap-3">
            <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Trước VAT</div><div class="font-mono font-bold text-slate-900">{{ formatCurrency(detail.invoice.subtotal) }}</div></div>
            <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Tiền VAT</div><div class="font-mono font-bold text-amber-700">{{ formatCurrency(detail.invoice.vatAmount) }}</div></div>
            <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Tổng tiền</div><div class="font-mono font-bold text-slate-900">{{ formatCurrency(detail.invoice.totalAmount) }}</div></div>
            <div class="rounded-lg border border-slate-200 p-3"><div class="text-[10px] uppercase text-slate-500 font-semibold mb-1">Phải trả</div><div class="font-bold" :class="detail.invoice.payable ? 'text-rose-700' : 'text-slate-500'">{{ detail.invoice.payable ? 'Có' : 'Không' }}</div></div>
          </div>

          <div v-if="detail.reconciliation" class="rounded-lg border p-3" :class="detail.reconciliation.matched ? 'border-emerald-200 bg-emerald-50 text-emerald-800' : 'border-amber-200 bg-amber-50 text-amber-800'">
            <p class="font-semibold">Kết quả đối chiếu với GRN: {{ detail.reconciliation.matched ? 'Khớp' : 'Có chênh lệch' }}</p>
            <p class="text-[11px] mt-1">{{ detail.reconciliation.message }}</p>
            <div class="mt-1 flex flex-wrap gap-x-4 gap-y-1 text-[11px]">
              <span>GRN: <strong class="font-mono">{{ formatCurrency(detail.reconciliation.goodsReceiptAmount) }}</strong></span>
              <span>Hóa đơn: <strong class="font-mono">{{ formatCurrency(detail.reconciliation.invoiceAmount) }}</strong></span>
              <span>Chênh lệch: <strong class="font-mono">{{ formatCurrency(detail.reconciliation.difference) }}</strong></span>
            </div>
          </div>

          <div class="rounded-xl border border-slate-200 overflow-hidden">
            <div class="px-3 py-2 bg-slate-50 border-b border-slate-200 text-[010px] font-bold uppercase tracking-wider text-slate-600">Chi tiết dòng hàng</div>
            <div class="overflow-x-auto">
              <table class="w-full text-left border-collapse text-xs">
                <thead>
                  <tr class="bg-slate-50 text-[10px] font-semibold uppercase tracking-wider text-slate-600 border-b border-slate-200">
                    <th class="py-2 px-3">Diễn Giải</th>
                    <th class="py-2 px-2 text-center">SL</th>
                    <th class="py-2 px-2 text-right">Đơn Giá</th>
                    <th class="py-2 px-2 text-center">VAT %</th>
                    <th class="py-2 px-2 text-right">Trước VAT</th>
                    <th class="py-2 px-3 text-right">Thành Tiền</th>
                  </tr>
                </thead>
                <tbody class="divide-y divide-slate-100">
                  <tr v-for="item in detail.invoice.items || []" :key="item.id">
                    <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType || item.description || '—' }}</td>
                    <td class="py-2 px-2 text-center font-mono">{{ item.quantity }}</td>
                    <td class="py-2 px-2 text-right font-mono">{{ formatCurrency(item.unitPrice) }}</td>
                    <td class="py-2 px-2 text-center font-mono">{{ item.vatRate ?? 0 }}%</td>
                    <td class="py-2 px-2 text-right font-mono text-slate-600">{{ formatCurrency(item.lineSubtotal) }}</td>
                    <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">{{ formatCurrency(item.lineTotal) }}</td>
                  </tr>
                  <tr v-if="!(detail.invoice.items || []).length"><td colspan="6" class="py-4 text-center text-slate-400">Không có dòng chi tiết</td></tr>
                </tbody>
              </table>
            </div>
          </div>

          <div v-if="detail.invoice.note" class="rounded-lg border border-slate-200 bg-slate-50 p-3 text-slate-600 italic">"{{ detail.invoice.note }}"</div>
          <div v-if="detail.error" class="rounded-lg border border-rose-200 bg-rose-50 px-3 py-2 text-rose-700">{{ detail.error }}</div>
        </div>

        <div class="px-5 py-3.5 border-t border-slate-200 bg-slate-50 flex flex-wrap items-center justify-end gap-2">
          <button v-if="detail.invoice.goodsReceiptId && canViewPayables" @click="runReconcile" :disabled="detail.loading" class="px-3 py-1.5 bg-white hover:bg-sky-50 border border-sky-200 text-sky-700 text-xs font-semibold rounded-lg">{{ detail.loading ? 'Đang đối chiếu...' : 'Đối Chiếu GRN' }}</button>
          <button v-if="canRecord && detail.invoice.status === 'DRAFT'" @click="doRecord(detail.invoice)" class="px-3 py-1.5 bg-amber-600 hover:bg-amber-700 text-white text-xs font-semibold rounded-lg">Ghi Nhận Công Nợ</button>
          <button v-if="canRecord && detail.invoice.status === 'RECORDED'" @click="doPay(detail.invoice)" class="px-3 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-semibold rounded-lg">Đánh Dấu Đã Trả</button>
          <template v-if="canRecord && (detail.invoice.status === 'DRAFT' || detail.invoice.status === 'RECORDED')">
            <button @click="doCancel(detail.invoice)" class="px-3 py-1.5 bg-white hover:bg-rose-50 border border-rose-200 text-rose-700 text-xs font-semibold rounded-lg">Hủy Hóa Đơn</button>
          </template>
          <button @click="closeDetail" class="px-3 py-1.5 bg-white hover:bg-slate-100 border border-slate-300 text-slate-700 text-xs font-semibold rounded-lg">Đóng</button>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import supplierInvoiceService, {
  SUPPLIER_INVOICE_STATUS_META,
  supplierInvoiceStatusMeta
} from '../services/supplierInvoiceService.js'
import goodsReceiptService from '../services/goodsReceiptService.js'
import supplierService from '../services/supplierService.js'
import { usePermissions } from '../composables/usePermissions.js'
import { formatCurrency } from '../utils/shop.js'

const { hasPermission } = usePermissions()
const canViewPayables = computed(() => hasPermission('SUPPLIER_PAYABLE_VIEW'))
const canRecord = computed(() => hasPermission('SUPPLIER_PAYMENT_RECORD'))
const canViewSuppliers = computed(() => hasPermission('SUPPLIER_VIEW'))
const canViewReceipts = computed(() => hasPermission('INVENTORY_VIEW'))

const activeTab = ref('invoices')
const loading = ref(false)
const loadingPayables = ref(false)
const invoices = ref([])
const payables = ref([])
const payableTotal = ref(0)
const suppliers = ref([])
const receipts = ref([])
const toast = reactive({ message: '', type: 'success' })
const filters = reactive({ status: '', supplierId: '', fromDate: '', toDate: '' })

const createModal = reactive({
  isOpen: false, submitting: false, error: '',
  form: {
    invoiceNumber: '',
    invoiceDate: new Date().toISOString().slice(0, 10),
    supplierId: '',
    goodsReceiptId: '',
    vatRate: 8,
    note: '',
    items: []
  }
})

const detail = reactive({ isOpen: false, invoice: null, reconciliation: null, loading: false, error: '' })

const confirmedReceipts = computed(() => receipts.value.filter(r => r.status === 'CONFIRMED'))

function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
}

function formatDate(value) {
  if (!value) return '—'
  const [y, m, d] = String(value).slice(0, 10).split('-')
  return y ? `${d}/${m}/${y}` : value
}

function countStatus(status) {
  return invoices.value.filter(i => i.status === status).length
}

async function fetchInvoices() {
  loading.value = true
  try {
    invoices.value = await supplierInvoiceService.getAll({
      status: filters.status,
      supplierId: filters.supplierId,
      fromDate: filters.fromDate,
      toDate: filters.toDate
    })
  } catch (err) {
    showToast(err.message || 'Không tải được hóa đơn nhà cung cấp', 'error')
    invoices.value = []
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.status = ''
  filters.supplierId = ''
  filters.fromDate = ''
  filters.toDate = ''
  fetchInvoices()
}

async function fetchPayables() {
  loadingPayables.value = true
  try {
    const [list, total] = await Promise.all([
      supplierInvoiceService.getPayables(filters.supplierId),
      supplierInvoiceService.getPayableTotal(filters.supplierId)
    ])
    payables.value = list
    payableTotal.value = total
  } catch (err) {
    showToast(err.message || 'Không tải được công nợ phải trả', 'error')
    payables.value = []
    payableTotal.value = 0
  } finally {
    loadingPayables.value = false
  }
}

async function fetchSuppliers() {
  if (!canViewSuppliers.value) {
    suppliers.value = []
    return
  }
  try { suppliers.value = await supplierService.getSuppliers() } catch (err) { suppliers.value = [] }
}

async function fetchReceipts() {
  if (!canViewReceipts.value) {
    receipts.value = []
    return
  }
  try { receipts.value = await goodsReceiptService.getAll() } catch (err) { receipts.value = [] }
}

function blankItem() {
  return { description: '', quantity: 1, unitPrice: 0, vatRate: 8 }
}

function addItemRow() {
  createModal.form.items.push(blankItem())
}

function removeItemRow(idx) {
  if (createModal.form.items.length === 1) return
  createModal.form.items.splice(idx, 1)
}

function openCreateModal() {
  if (!canRecord.value) return
  createModal.error = ''
  createModal.form = {
    invoiceNumber: '',
    invoiceDate: new Date().toISOString().slice(0, 10),
    supplierId: '',
    goodsReceiptId: '',
    vatRate: 8,
    note: '',
    items: [blankItem()]
  }
  createModal.isOpen = true
  fetchReceipts()
}

async function submitCreate() {
  if (!canRecord.value) return
  createModal.error = ''
  const f = createModal.form
  if (!f.goodsReceiptId && !f.supplierId) {
    createModal.error = !canViewSuppliers.value
      ? 'Bạn không có quyền xem danh sách nhà cung cấp để tạo hóa đơn thủ công'
      : 'Vui lòng chọn nhà cung cấp hoặc phiếu nhận hàng'
    return
  }
  const payload = {
    invoiceNumber: f.invoiceNumber.trim(),
    invoiceDate: f.invoiceDate,
    supplierId: f.goodsReceiptId ? null : f.supplierId,
    goodsReceiptId: f.goodsReceiptId || null,
    vatRate: Number(f.vatRate) || 0,
    note: f.note?.trim() || null,
    items: f.goodsReceiptId ? [] : f.items.map(item => ({
      description: item.description?.trim() || null,
      quantity: Number(item.quantity) || 0,
      unitPrice: Number(item.unitPrice) || 0,
      vatRate: Number(item.vatRate) || 0
    }))
  }
  createModal.submitting = true
  try {
    const created = await supplierInvoiceService.create(payload)
    createModal.isOpen = false
    showToast(`Đã tạo hóa đơn ${created.invoiceNumber}`)
    await Promise.all([fetchInvoices(), fetchPayables()])
  } catch (err) {
    createModal.error = err.message || 'Tạo hóa đơn thất bại'
  } finally {
    createModal.submitting = false
  }
}

async function openDetail(inv) {
  detail.invoice = inv
  detail.reconciliation = null
  detail.error = ''
  detail.isOpen = true
  try {
    detail.invoice = await supplierInvoiceService.getById(inv.id)
  } catch (err) {
    detail.error = err.message || 'Không tải được chi tiết hóa đơn'
  }
}

function closeDetail() {
  detail.isOpen = false
  detail.invoice = null
  detail.reconciliation = null
  detail.error = ''
}

async function refreshDetail(id) {
  const full = await supplierInvoiceService.getById(id)
  detail.invoice = full
}

async function runReconcile() {
  if (!canViewPayables.value) return
  if (!detail.invoice) return
  detail.loading = true
  detail.error = ''
  try {
    detail.reconciliation = await supplierInvoiceService.reconcile(detail.invoice.id)
  } catch (err) {
    detail.error = err.message || 'Đối chiếu hóa đơn thất bại'
  } finally {
    detail.loading = false
  }
}

async function doRecord(inv) {
  if (!canRecord.value) return
  if (!window.confirm(`Ghi nhận hóa đơn ${inv.invoiceNumber} vào công nợ phải trả?`)) return
  try {
    await supplierInvoiceService.record(inv.id)
    showToast(`Đã ghi nhận hóa đơn ${inv.invoiceNumber}`)
    await Promise.all([fetchInvoices(), fetchPayables()])
    if (detail.isOpen && detail.invoice?.id === inv.id) await refreshDetail(inv.id)
  } catch (err) {
    if (detail.isOpen) detail.error = err.message || 'Ghi nhận hóa đơn thất bại'
    showToast(err.message || 'Ghi nhận hóa đơn thất bại', 'error')
  }
}

async function doPay(inv) {
  if (!canRecord.value) return
  if (!window.confirm(`Đánh dấu hóa đơn ${inv.invoiceNumber} đã thanh toán cho NCC?`)) return
  try {
    await supplierInvoiceService.pay(inv.id)
    showToast(`Đã thanh toán hóa đơn ${inv.invoiceNumber}`)
    await Promise.all([fetchInvoices(), fetchPayables()])
    if (detail.isOpen && detail.invoice?.id === inv.id) await refreshDetail(inv.id)
  } catch (err) {
    if (detail.isOpen) detail.error = err.message || 'Thanh toán hóa đơn thất bại'
    showToast(err.message || 'Thanh toán hóa đơn thất bại', 'error')
  }
}

async function doCancel(inv) {
  if (!canRecord.value) return
  const reason = window.prompt(`Nhập lý do hủy hóa đơn ${inv.invoiceNumber}:`, '')
  if (reason === null) return
  try {
    await supplierInvoiceService.cancel(inv.id, reason)
    showToast(`Đã hủy hóa đơn ${inv.invoiceNumber}`)
    await Promise.all([fetchInvoices(), fetchPayables()])
    if (detail.isOpen && detail.invoice?.id === inv.id) await refreshDetail(inv.id)
  } catch (err) {
    if (detail.isOpen) detail.error = err.message || 'Hủy hóa đơn thất bại'
    showToast(err.message || 'Hủy hóa đơn thất bại', 'error')
  }
}

async function refreshAll() {
  await Promise.all([fetchInvoices(), fetchPayables(), fetchSuppliers()])
}

onMounted(refreshAll)
</script>
