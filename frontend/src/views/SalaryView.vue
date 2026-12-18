<template>
  <EmployeeLayout :wide="true" @refresh="loadAll">
    <!-- Header -->
    <div class="flex flex-col lg:flex-row lg:items-center justify-between gap-3 mb-6 pb-4 border-b border-slate-200 print:hidden">
      <div>
        <div class="flex items-center gap-2 flex-wrap">
          <span class="inline-block w-2.5 h-2.5 rounded-full bg-slate-900"></span>
          <h2 class="text-xl font-bold tracking-tight text-slate-900">Quản Lý Lương &amp; Hoa Hồng</h2>
          <span
            class="px-2 py-0.5 rounded text-[10px] font-bold uppercase tracking-wider border"
            :class="payroll.isFinalized
              ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
              : 'bg-amber-50 text-amber-700 border-amber-200'"
          >
            {{ payroll.isFinalized ? 'Đã Chốt Kỳ' : 'Kỳ Đang Mở' }}
          </span>
        </div>
        <p class="text-xs text-slate-500 mt-0.5">
          Cấu hình hoa hồng theo loại bình, công thức SpEL động, chấm ngày công và chốt bảng lương hàng tháng
        </p>
      </div>

      <div class="flex items-center gap-2 flex-wrap">
        <div class="flex items-center gap-1.5 bg-white border border-slate-300 rounded-lg px-2.5 py-1 shadow-2xs">
          <span class="text-[11px] font-semibold text-slate-500 uppercase">Tháng</span>
          <input
            v-model="selectedMonth"
            @change="loadPayroll"
            type="month"
            class="text-xs font-mono font-bold text-slate-800 bg-transparent focus:outline-none cursor-pointer"
          />
        </div>

        <button
          v-if="canManageSalary"
          @click="handleCalculate"
          :disabled="calculating || payroll.isFinalized"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 text-slate-800 border border-slate-300 text-xs font-semibold rounded-lg shadow-2xs transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
          :title="payroll.isFinalized ? 'Tháng đã chốt không thể tính lại' : 'Tính lại bảng lương theo công thức đang kích hoạt'"
        >
          <ShopIcon name="spark" size="sm" />
          <span>{{ calculating ? 'Đang tính...' : 'Tính Lương Tháng' }}</span>
        </button>

        <button
          v-if="canManageSalary"
          @click="handleFinalize"
          :disabled="finalizing || payroll.isFinalized || !payroll.employees.length"
          class="inline-flex items-center gap-1.5 px-3.5 py-1.5 bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors disabled:opacity-50 disabled:cursor-not-allowed"
          :title="payroll.isFinalized ? 'Kỳ lương đã được chốt khóa' : 'Chốt khóa bảng lương tháng này'"
        >
          <ShopIcon name="shield" size="sm" />
          <span>{{ finalizing ? 'Đang chốt...' : (payroll.isFinalized ? 'Đã Chốt Lương' : 'Chốt Kỳ Lương') }}</span>
        </button>

        <button
          @click="exportPayrollCsv"
          :disabled="!payroll.employees.length"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-emerald-700 hover:bg-emerald-800 text-white text-xs font-semibold rounded-lg shadow-2xs transition-colors disabled:opacity-50"
        >
          <ShopIcon name="receipt" size="sm" />
          <span>Xuất CSV</span>
        </button>

        <button
          @click="printPage"
          class="inline-flex items-center gap-1.5 px-3 py-1.5 bg-white hover:bg-slate-50 text-slate-700 border border-slate-300 text-xs font-semibold rounded-lg shadow-2xs transition-colors"
        >
          <span>In Bảng Lương</span>
        </button>
      </div>
    </div>

    <!-- Toast -->
    <div
      v-if="toast.message"
      class="mb-4 flex items-start justify-between gap-3 rounded-lg border px-4 py-2.5 text-xs print:hidden"
      :class="toast.type === 'error' ? 'border-rose-200 bg-rose-50 text-rose-700' : 'border-emerald-200 bg-emerald-50 text-emerald-700'"
    >
      <span>{{ toast.message }}</span>
      <button class="font-bold" @click="toast.message = ''">Đóng</button>
    </div>

    <!-- KPI Cards -->
    <div class="grid grid-cols-2 lg:grid-cols-4 gap-3.5 mb-6">
      <div class="bg-slate-900 text-white p-4 rounded-xl shadow-2xs border border-slate-800">
        <div class="text-[11px] font-semibold tracking-wider text-slate-300 uppercase mb-1">Tổng Quỹ Lương ({{ selectedMonth }})</div>
        <div class="text-xl font-bold font-mono text-emerald-400">
          {{ formatCurrency(payroll.totalPayroll) }}
        </div>
        <div class="text-[10px] text-slate-400 mt-1">
          {{ payroll.isFinalized ? `Đã chốt bởi ${payroll.finalizedBy || 'admin'}` : 'Số liệu tạm tính theo tháng' }}
        </div>
        <div v-if="payroll.totalDeduction > 0" class="text-[10px] text-rose-300 mt-1">
          Khấu trừ COD: <span class="font-mono">{{ formatCurrency(payroll.totalDeduction) }}</span>
          · Thực chi: <span class="font-mono font-semibold text-emerald-300">{{ formatCurrency(payroll.totalNetPayroll) }}</span>
        </div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Tổng Lương Cơ Bản</div>
        <div class="text-xl font-bold font-mono text-slate-900">
          {{ formatCurrency(payroll.totalBaseSalary) }}
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Quỹ lương cứng nhân sự</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-emerald-700 uppercase mb-1">Tổng Hoa Hồng Sản Lượng</div>
        <div class="text-xl font-bold font-mono text-emerald-700">
          {{ formatCurrency(payroll.totalCommission) }}
        </div>
        <div class="text-[10px] text-slate-400 mt-1">Theo đơn giá + thưởng mốc sản lượng</div>
      </div>

      <div class="bg-white border border-slate-200 p-4 rounded-xl shadow-2xs">
        <div class="text-[11px] font-semibold tracking-wider text-slate-500 uppercase mb-1">Nhân Sự &amp; Thưởng</div>
        <div class="text-xl font-bold font-mono text-slate-900">
          {{ payroll.employeeCount || 0 }} <span class="text-xs font-normal text-slate-500">người</span>
        </div>
        <div class="text-[10px] text-slate-500 mt-1">
          Tổng thưởng/phụ cấp: <span class="font-mono font-semibold text-slate-800">{{ formatCurrency(payroll.totalBonus) }}</span>
        </div>
      </div>
    </div>

    <!-- Active Formula Banner -->
    <div class="bg-white border border-slate-200 rounded-xl px-4 py-3 mb-4 flex flex-col sm:flex-row sm:items-center justify-between gap-2 shadow-2xs print:hidden">
      <div class="text-xs text-slate-700">
        <span class="font-semibold text-slate-500 uppercase text-[10px] tracking-wider mr-2">Công thức áp dụng:</span>
        <span class="font-bold text-slate-900">{{ payroll.formulaName || 'Công thức mặc định' }}</span>
        <code class="ml-2 px-2 py-0.5 rounded bg-slate-100 border border-slate-200 font-mono text-[11px] text-slate-800">
          {{ payroll.formulaExpression }}
        </code>
      </div>
      <div v-if="payroll.isFinalized" class="text-[11px] font-semibold text-emerald-700">
        Kỳ lương đã chốt lúc {{ formatDateTime(payroll.finalizedAt) }}
      </div>
    </div>

    <!-- Tabs -->
    <div class="flex items-center gap-1.5 mb-4 border-b border-slate-200 pb-2 print:hidden">
      <button
        @click="activeTab = 'payroll'"
        class="px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-colors"
        :class="activeTab === 'payroll' ? 'bg-slate-900 text-white' : 'bg-white text-slate-600 border border-slate-200 hover:bg-slate-50'"
      >
        Bảng Lương Tháng ({{ payroll.employees.length }})
      </button>
      <button
        @click="activeTab = 'configs'"
        class="px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-colors"
        :class="activeTab === 'configs' ? 'bg-slate-900 text-white' : 'bg-white text-slate-600 border border-slate-200 hover:bg-slate-50'"
      >
        Cấu Hình Hoa Hồng ({{ configs.length }})
      </button>
      <button
        @click="activeTab = 'formulas'"
        class="px-3.5 py-1.5 rounded-lg text-xs font-semibold transition-colors"
        :class="activeTab === 'formulas' ? 'bg-slate-900 text-white' : 'bg-white text-slate-600 border border-slate-200 hover:bg-slate-50'"
      >
        Công Thức Lương SpEL ({{ formulas.length }})
      </button>
    </div>

    <!-- TAB 1: BẢNG LƯƠNG THÁNG -->
    <div v-show="activeTab === 'payroll'" class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs">
      <div v-if="loadingPayroll" class="p-10 text-center text-xs text-slate-500">
        Đang tải bảng lương tháng {{ selectedMonth }}...
      </div>

      <div v-else-if="!payroll.employees.length" class="p-10 text-center text-xs text-slate-500">
        Chưa có nhân sự nào trong kỳ lương tháng {{ selectedMonth }}.
      </div>

      <div v-else class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-3">Nhân Sự</th>
              <th class="py-2.5 px-3 text-right">Lương Cơ Bản</th>
              <th class="py-2.5 px-3 text-center">Ngày Công</th>
              <th class="py-2.5 px-3 text-center">Hệ Số TC</th>
              <th class="py-2.5 px-3 text-right">Thưởng / PC</th>
              <th class="py-2.5 px-3 text-right">Hoa Hồng (SL)</th>
              <th class="py-2.5 px-3 text-right">Khấu Trừ</th>
              <th class="py-2.5 px-3 text-right">Thực Lĩnh</th>
              <th class="py-2.5 px-3 text-center">Trạng Thái</th>
              <th class="py-2.5 px-3 text-right print:hidden">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="emp in payroll.employees" :key="emp.employeeId" class="hover:bg-slate-50/70 transition-colors">
              <td class="py-3 px-3">
                <div class="font-bold text-slate-900">{{ emp.employeeName }}</div>
                <div class="text-[10px] text-slate-500 font-mono">
                  {{ emp.employeeUsername }} · {{ emp.employeeRole }}
                </div>
              </td>

              <td class="py-3 px-3 text-right font-mono text-slate-700">
                {{ formatCurrency(emp.baseSalary) }}
              </td>

              <td class="py-3 px-3 text-center">
                <input
                  v-model.number="emp.workDays"
                  type="number"
                  min="0"
                  max="31"
                  step="0.5"
                  :disabled="payroll.isFinalized || !canManageSalary"
                  class="w-16 px-2 py-1 text-center font-mono bg-slate-50 border border-slate-200 rounded focus:bg-white focus:outline-none focus:border-slate-800 disabled:bg-slate-100 disabled:text-slate-500"
                />
              </td>

              <td class="py-3 px-3 text-center">
                <input
                  v-model.number="emp.overtime"
                  type="number"
                  min="0"
                  max="5"
                  step="0.1"
                  :disabled="payroll.isFinalized || !canManageSalary"
                  class="w-16 px-2 py-1 text-center font-mono bg-slate-50 border border-slate-200 rounded focus:bg-white focus:outline-none focus:border-slate-800 disabled:bg-slate-100 disabled:text-slate-500"
                />
              </td>

              <td class="py-3 px-3 text-right">
                <input
                  v-model.number="emp.bonus"
                  type="number"
                  min="0"
                  step="50000"
                  :disabled="payroll.isFinalized || !canManageSalary"
                  class="w-28 px-2 py-1 text-right font-mono bg-slate-50 border border-slate-200 rounded focus:bg-white focus:outline-none focus:border-slate-800 disabled:bg-slate-100 disabled:text-slate-500"
                />
              </td>

              <td class="py-3 px-3 text-right">
                <button
                  @click="openPayslip(emp)"
                  class="font-mono font-bold text-emerald-700 hover:underline"
                  title="Bấm xem chi tiết hoa hồng từng loại bình"
                >
                  {{ formatCurrency(emp.commissionTotal) }}
                </button>
                <div class="text-[10px] text-slate-500">{{ emp.totalCylindersDelivered || 0 }} bình</div>
              </td>

              <td class="py-3 px-3 text-right">
                <input
                  v-model.number="emp.deduction"
                  type="number"
                  min="0"
                  step="1000"
                  :disabled="payroll.isFinalized || !canManageSalary"
                  class="w-28 px-2 py-1 text-right font-mono bg-rose-50 border border-rose-200 text-rose-700 rounded focus:bg-white focus:outline-none focus:border-rose-500 disabled:bg-slate-100 disabled:text-slate-500"
                  title="Khấu trừ COD thiếu / truy thu — tự động cộng khi admin xác nhận phiếu đối soát"
                />
              </td>

              <td class="py-3 px-3 text-right">
                <div class="font-mono font-bold text-slate-900 text-sm">
                  {{ formatCurrency(emp.netSalary != null ? emp.netSalary : (emp.calculatedSalary - (emp.deduction || 0))) }}
                </div>
                <div v-if="(emp.deduction || 0) > 0" class="text-[10px] text-slate-400 font-mono">
                  Gross: {{ formatCurrency(emp.calculatedSalary) }}
                </div>
              </td>

              <td class="py-3 px-3 text-center">
                <span
                  class="inline-block px-2 py-0.5 rounded text-[10px] font-bold border"
                  :class="emp.isFinalized
                    ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                    : 'bg-amber-50 text-amber-700 border-amber-200'"
                >
                  {{ emp.isFinalized ? 'Đã chốt' : 'Tạm tính' }}
                </span>
              </td>

              <td class="py-3 px-3 text-right whitespace-nowrap print:hidden">
                <button
                  v-if="!payroll.isFinalized && canManageSalary"
                  @click="saveRowInput(emp)"
                  :disabled="savingInputId === emp.employeeId"
                  class="px-2.5 py-1 rounded bg-slate-900 hover:bg-slate-800 text-white text-[11px] font-semibold mr-1.5 disabled:opacity-50"
                >
                  {{ savingInputId === emp.employeeId ? 'Đang lưu...' : 'Lưu' }}
                </button>
                <button
                  @click="openPayslip(emp)"
                  class="px-2.5 py-1 rounded border border-slate-300 bg-white hover:bg-slate-50 text-slate-700 text-[11px] font-semibold"
                >
                  Phiếu Lương
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- TAB 2: CẤU HÌNH HOA HỒNG -->
    <div v-show="activeTab === 'configs'" class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs print:hidden">
      <div class="px-4 py-3 border-b border-slate-200 bg-slate-50 flex items-center justify-between">
        <div>
          <h3 class="text-xs font-bold uppercase tracking-wider text-slate-800">Đơn Giá Hoa Hồng Theo Loại Bình Gas</h3>
          <p class="text-[11px] text-slate-500 mt-0.5">Thiết lập tiền hoa hồng mỗi bình và thưởng khi shipper đạt ngưỡng sản lượng trong tháng</p>
        </div>
      </div>

      <div v-if="loadingConfigs" class="p-8 text-center text-xs text-slate-500">Đang tải cấu hình hoa hồng...</div>
      <div v-else class="overflow-x-auto">
        <table class="w-full text-left border-collapse text-xs">
          <thead>
            <tr class="bg-slate-50 border-b border-slate-200 text-[11px] font-semibold text-slate-600 uppercase tracking-wider">
              <th class="py-2.5 px-4">Loại Bình Gas</th>
              <th class="py-2.5 px-4 text-right">Giá Tham Khảo</th>
              <th class="py-2.5 px-4 text-right">Hoa Hồng / Bình (VNĐ)</th>
              <th class="py-2.5 px-4 text-center">Ngưỡng Thưởng Mốc (Bình)</th>
              <th class="py-2.5 px-4 text-right">Thưởng Đạt Mốc (VNĐ)</th>
              <th class="py-2.5 px-4 text-right">Thao Tác</th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100">
            <tr v-for="cfg in configs" :key="cfg.inventoryId" class="hover:bg-slate-50/70">
              <td class="py-3 px-4 font-bold text-slate-900">{{ cfg.containerType }}</td>
              <td class="py-3 px-4 text-right font-mono text-slate-600">{{ formatCurrency(cfg.defaultMinPrice) }}</td>
              <td class="py-3 px-4 text-right">
                <input
                  v-model.number="cfg.commissionPerUnit"
                  type="number"
                  min="0"
                  step="1000"
                  :disabled="!canManageSalary"
                  class="w-32 px-2.5 py-1 text-right font-mono bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 disabled:opacity-60"
                />
              </td>
              <td class="py-3 px-4 text-center">
                <input
                  v-model.number="cfg.milestoneBonusThreshold"
                  type="number"
                  min="1"
                  placeholder="Không áp dụng"
                  :disabled="!canManageSalary"
                  class="w-28 px-2.5 py-1 text-center font-mono bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 disabled:opacity-60"
                />
              </td>
              <td class="py-3 px-4 text-right">
                <input
                  v-model.number="cfg.milestoneBonusAmount"
                  type="number"
                  min="0"
                  step="50000"
                  placeholder="0"
                  :disabled="!canManageSalary"
                  class="w-32 px-2.5 py-1 text-right font-mono bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800 disabled:opacity-60"
                />
              </td>
              <td class="py-3 px-4 text-right">
                <button
                  v-if="canManageSalary"
                  @click="saveConfigRow(cfg)"
                  :disabled="savingConfigId === cfg.inventoryId"
                  class="px-3 py-1 rounded-lg bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold disabled:opacity-50"
                >
                  {{ savingConfigId === cfg.inventoryId ? 'Đang lưu...' : 'Lưu Cấu Hình' }}
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <!-- TAB 3: CÔNG THỨC LƯƠNG SPEL -->
    <div v-show="activeTab === 'formulas'" class="grid grid-cols-1 lg:grid-cols-12 gap-5 print:hidden">
      <!-- Form Tạo / Sửa công thức (chỉ hiện khi có quyền SALARY_MANAGE) -->
      <div v-if="canManageSalary" class="lg:col-span-5 bg-white border border-slate-200 rounded-xl p-5 shadow-2xs">
        <div class="flex items-center justify-between pb-3 mb-4 border-b border-slate-100">
          <h3 class="text-sm font-bold text-slate-900">
            {{ formulaForm.id ? 'Cập Nhật Công Thức SpEL' : 'Tạo Công Thức SpEL Mới' }}
          </h3>
          <button
            v-if="formulaForm.id"
            @click="resetFormulaForm"
            class="text-xs font-semibold text-slate-500 hover:text-slate-800 underline"
          >
            Tạo mới
          </button>
        </div>

        <form @submit.prevent="submitFormula" class="space-y-3.5 text-xs">
          <div>
            <label class="block font-semibold text-slate-700 mb-1">Tên công thức *</label>
            <input
              v-model="formulaForm.name"
              type="text"
              required
              placeholder="VD: Công thức lương chuẩn PolyGas 2026"
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800"
            />
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Biểu thức SpEL *</label>
            <textarea
              v-model="formulaForm.formulaExpression"
              rows="3"
              required
              placeholder="(#baseSalary / 26 * #workDays) + (#commissionTotal * #overtime) + #bonus"
              class="w-full px-3 py-2 font-mono text-xs bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800"
            ></textarea>
            <div class="flex flex-wrap gap-1 mt-1.5">
              <button
                v-for="v in spelVariables"
                :key="v"
                type="button"
                @click="appendVar(v)"
                class="px-2 py-0.5 rounded bg-slate-100 hover:bg-slate-200 text-slate-700 font-mono text-[10px] border border-slate-200"
              >
                + {{ v }}
              </button>
            </div>
          </div>

          <div class="grid grid-cols-2 gap-3">
            <div>
              <label class="block font-semibold text-slate-700 mb-1">Ngày hiệu lực</label>
              <input
                v-model="formulaForm.effectiveDate"
                type="date"
                class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800"
              />
            </div>
            <div class="flex items-end pb-2">
              <label class="inline-flex items-center gap-2 cursor-pointer font-semibold text-slate-700">
                <input v-model="formulaForm.isActive" type="checkbox" class="rounded border-slate-300 text-slate-900" />
                <span>Kích hoạt áp dụng ngay</span>
              </label>
            </div>
          </div>

          <div>
            <label class="block font-semibold text-slate-700 mb-1">Mô tả</label>
            <input
              v-model="formulaForm.description"
              type="text"
              placeholder="Ghi chú diễn giải công thức..."
              class="w-full px-3 py-2 bg-slate-50 border border-slate-200 rounded-lg focus:bg-white focus:outline-none focus:border-slate-800"
            />
          </div>

          <button
            type="submit"
            :disabled="savingFormula"
            class="w-full py-2.5 bg-slate-900 hover:bg-slate-800 text-white font-semibold rounded-lg transition-colors disabled:opacity-50"
          >
            {{ savingFormula ? 'Đang kiểm tra & lưu...' : 'Lưu Công Thức Lương' }}
          </button>
        </form>
      </div>

      <!-- Danh sách công thức -->
      <div class="bg-white border border-slate-200 rounded-xl overflow-hidden shadow-2xs" :class="canManageSalary ? 'lg:col-span-7' : 'lg:col-span-12'">
        <div class="px-4 py-3 border-b border-slate-200 bg-slate-50">
          <h3 class="text-xs font-bold uppercase tracking-wider text-slate-800">Lịch Sử Công Thức Lương</h3>
        </div>
        <div class="divide-y divide-slate-100">
          <div v-for="f in formulas" :key="f.id" class="p-4 hover:bg-slate-50/70 transition-colors">
            <div class="flex items-start justify-between gap-3">
              <div>
                <div class="flex items-center gap-2">
                  <span class="font-bold text-sm text-slate-900">{{ f.name }}</span>
                  <span
                    v-if="f.isActive"
                    class="px-2 py-0.5 rounded text-[10px] font-bold bg-emerald-50 text-emerald-700 border border-emerald-200"
                  >
                    Đang áp dụng
                  </span>
                </div>
                <div class="mt-1.5 font-mono text-xs bg-slate-100 border border-slate-200 rounded px-2.5 py-1.5 text-slate-800 break-all">
                  {{ f.formulaExpression }}
                </div>
                <p v-if="f.description" class="text-[11px] text-slate-500 mt-1.5">{{ f.description }}</p>
                <p class="text-[10px] text-slate-400 mt-1 font-mono">Hiệu lực từ: {{ f.effectiveDate }}</p>
              </div>
              <button
                v-if="canManageSalary"
                @click="editFormula(f)"
                class="px-2.5 py-1 rounded border border-slate-300 bg-white hover:bg-slate-50 text-xs font-semibold text-slate-700 shrink-0"
              >
                Sửa
              </button>
            </div>
          </div>
          <div v-if="!formulas.length" class="p-8 text-center text-xs text-slate-500">
            Chưa có công thức lương nào.
          </div>
        </div>
      </div>
    </div>

    <!-- MODAL PHIẾU LƯƠNG CÁ NHÂN (IN ĐƯỢC) -->
    <div
      v-if="payslipModal.isOpen && payslipModal.data"
      class="fixed inset-0 z-50 flex items-center justify-center p-4 bg-slate-900/50 backdrop-blur-xs"
      @click.self="payslipModal.isOpen = false"
    >
      <div class="bg-white rounded-xl shadow-2xl border border-slate-200 max-w-xl w-full p-6 max-h-[90vh] overflow-y-auto">
        <div class="flex items-start justify-between pb-3 mb-4 border-b border-slate-200">
          <div>
            <div class="text-[10px] font-bold uppercase tracking-wider text-slate-500">PolyGas Enterprise · Phiếu Lương Tháng {{ payslipModal.data.month }}</div>
            <h3 class="text-base font-bold text-slate-900 mt-0.5">{{ payslipModal.data.employeeName }}</h3>
            <div class="text-xs text-slate-500 font-mono">{{ payslipModal.data.employeeUsername }} · {{ payslipModal.data.employeeRole }}</div>
          </div>
          <button @click="payslipModal.isOpen = false" class="text-slate-400 hover:text-slate-700 print:hidden">
            <ShopIcon name="close" size="sm" />
          </button>
        </div>

        <div class="grid grid-cols-2 gap-3 text-xs mb-4 bg-slate-50 p-3.5 rounded-lg border border-slate-200">
          <div>
            <span class="text-slate-500">Lương cơ bản:</span>
            <div class="font-mono font-bold text-slate-900">{{ formatCurrency(payslipModal.data.baseSalary) }}</div>
          </div>
          <div>
            <span class="text-slate-500">Ngày công / Hệ số TC:</span>
            <div class="font-mono font-bold text-slate-900">{{ payslipModal.data.workDays }} ngày · ×{{ payslipModal.data.overtime }}</div>
          </div>
          <div>
            <span class="text-slate-500">Thưởng / Phụ cấp:</span>
            <div class="font-mono font-bold text-slate-900">{{ formatCurrency(payslipModal.data.bonus) }}</div>
          </div>
          <div>
            <span class="text-slate-500">Tổng hoa hồng ({{ payslipModal.data.totalCylindersDelivered || 0 }} bình):</span>
            <div class="font-mono font-bold text-emerald-700">{{ formatCurrency(payslipModal.data.commissionTotal) }}</div>
          </div>
          <div>
            <span class="text-slate-500">Khấu trừ (COD thiếu / truy thu):</span>
            <div class="font-mono font-bold text-rose-600">-{{ formatCurrency(payslipModal.data.deduction) }}</div>
          </div>
          <div>
            <span class="text-slate-500">Lương gross (theo công thức):</span>
            <div class="font-mono font-bold text-slate-900">{{ formatCurrency(payslipModal.data.calculatedSalary) }}</div>
          </div>
        </div>

        <div class="mb-4">
          <div class="text-[11px] font-bold uppercase tracking-wider text-slate-600 mb-2">Chi Tiết Hoa Hồng Theo Loại Bình</div>
          <div v-if="!payslipModal.data.commissionDetails?.length" class="text-xs text-slate-500 italic py-2">
            Không có sản lượng giao hàng trong tháng này.
          </div>
          <table v-else class="w-full text-left border-collapse text-xs border border-slate-200 rounded-lg overflow-hidden">
            <thead>
              <tr class="bg-slate-50 border-b border-slate-200 text-[10px] uppercase text-slate-600">
                <th class="py-2 px-3">Loại Bình</th>
                <th class="py-2 px-3 text-center">SL</th>
                <th class="py-2 px-3 text-right">Đơn Giá HH</th>
                <th class="py-2 px-3 text-right">Thưởng Mốc</th>
                <th class="py-2 px-3 text-right">Thành Tiền</th>
              </tr>
            </thead>
            <tbody class="divide-y divide-slate-100">
              <tr v-for="item in payslipModal.data.commissionDetails" :key="item.inventoryId">
                <td class="py-2 px-3 font-semibold text-slate-800">{{ item.containerType }}</td>
                <td class="py-2 px-3 text-center font-mono">{{ item.quantity }}</td>
                <td class="py-2 px-3 text-right font-mono">{{ formatCurrency(item.commissionPerUnit) }}</td>
                <td class="py-2 px-3 text-right font-mono text-emerald-700">
                  {{ item.milestoneAchieved ? formatCurrency(item.milestoneBonusAmount) : '—' }}
                </td>
                <td class="py-2 px-3 text-right font-mono font-bold text-slate-900">{{ formatCurrency(item.totalCommission) }}</td>
              </tr>
            </tbody>
          </table>
        </div>

        <div class="flex items-center justify-between p-4 rounded-xl bg-slate-900 text-white mb-4">
          <div>
            <div class="text-[10px] uppercase tracking-wider text-slate-300">Thực Lĩnh (Sau Khấu Trừ)</div>
            <div class="text-[11px] text-slate-400 mt-0.5">
              {{ payslipModal.data.isFinalized ? 'Đã chốt chính thức' : 'Bảng tạm tính' }}
            </div>
          </div>
          <div class="text-2xl font-bold font-mono text-emerald-400">
            {{ formatCurrency(payslipModal.data.netSalary != null ? payslipModal.data.netSalary : (payslipModal.data.calculatedSalary - (payslipModal.data.deduction || 0))) }}
          </div>
        </div>

        <div class="flex items-center justify-end gap-2 print:hidden">
          <button
            @click="printPage"
            class="px-3.5 py-2 rounded-lg bg-slate-900 hover:bg-slate-800 text-white text-xs font-semibold"
          >
            In Phiếu Lương
          </button>
          <button
            @click="payslipModal.isOpen = false"
            class="px-3.5 py-2 rounded-lg border border-slate-300 text-xs font-semibold text-slate-700 hover:bg-slate-50"
          >
            Đóng
          </button>
        </div>
      </div>
    </div>
  </EmployeeLayout>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import EmployeeLayout from '../components/layout/EmployeeLayout.vue'
import ShopIcon from '../components/shop/ShopIcon.vue'
import { salaryService } from '../services/salaryService.js'
import { usePermissions } from '../composables/usePermissions.js'

const { hasPermission } = usePermissions()
const canManageSalary = computed(() => hasPermission('SALARY_MANAGE'))

const currentMonth = new Date().toISOString().slice(0, 7)
const selectedMonth = ref(currentMonth)
const activeTab = ref('payroll')

const loadingPayroll = ref(false)
const loadingConfigs = ref(false)
const calculating = ref(false)
const finalizing = ref(false)
const savingInputId = ref(null)
const savingConfigId = ref(null)
const savingFormula = ref(false)

const toast = reactive({ message: '', type: 'success' })
function showToast(message, type = 'success') {
  toast.message = message
  toast.type = type
}

const payroll = reactive({
  month: currentMonth,
  isFinalized: false,
  finalizedAt: null,
  finalizedBy: null,
  formulaId: null,
  formulaName: '',
  formulaExpression: '',
  employeeCount: 0,
  totalBaseSalary: 0,
  totalCommission: 0,
  totalBonus: 0,
  totalDeduction: 0,
  totalPayroll: 0,
  totalNetPayroll: 0,
  employees: []
})

const configs = ref([])
const formulas = ref([])
const spelVariables = ['#baseSalary', '#workDays', '#commissionTotal', '#overtime', '#bonus']

const formulaForm = reactive({
  id: null,
  name: '',
  formulaExpression: '(#baseSalary / 26 * #workDays) + (#commissionTotal * #overtime) + #bonus',
  effectiveDate: new Date().toISOString().slice(0, 10),
  isActive: true,
  description: ''
})

const payslipModal = reactive({
  isOpen: false,
  data: null
})

function applyPayrollData(data) {
  if (!data) return
  payroll.month = data.month || selectedMonth.value
  payroll.isFinalized = Boolean(data.isFinalized)
  payroll.finalizedAt = data.finalizedAt || null
  payroll.finalizedBy = data.finalizedBy || null
  payroll.formulaId = data.formulaId || null
  payroll.formulaName = data.formulaName || ''
  payroll.formulaExpression = data.formulaExpression || ''
  payroll.employeeCount = data.employeeCount || 0
  payroll.totalBaseSalary = data.totalBaseSalary || 0
  payroll.totalCommission = data.totalCommission || 0
  payroll.totalBonus = data.totalBonus || 0
  payroll.totalDeduction = data.totalDeduction || 0
  payroll.totalPayroll = data.totalPayroll || 0
  payroll.totalNetPayroll = data.totalNetPayroll != null ? data.totalNetPayroll : (data.totalPayroll || 0)
  payroll.employees = Array.isArray(data.employees) ? data.employees : []
}

async function loadPayroll() {
  loadingPayroll.value = true
  try {
    const data = await salaryService.getMonthlyPayroll(selectedMonth.value)
    applyPayrollData(data)
  } catch (err) {
    showToast(err.message || 'Không tải được bảng lương tháng', 'error')
  } finally {
    loadingPayroll.value = false
  }
}

async function loadConfigs() {
  loadingConfigs.value = true
  try {
    configs.value = await salaryService.getConfigs()
  } catch (err) {
    showToast(err.message || 'Không tải được cấu hình hoa hồng', 'error')
  } finally {
    loadingConfigs.value = false
  }
}

async function loadFormulas() {
  try {
    formulas.value = await salaryService.getFormulas()
  } catch (err) {
    showToast(err.message || 'Không tải được danh sách công thức', 'error')
  }
}

async function loadAll() {
  await Promise.all([loadPayroll(), loadConfigs(), loadFormulas()])
}

async function saveRowInput(emp) {
  if (!canManageSalary.value) return
  savingInputId.value = emp.employeeId
  try {
    await salaryService.saveMonthlyInput({
      employeeId: emp.employeeId,
      month: selectedMonth.value,
      workDays: Number(emp.workDays) || 0,
      overtime: Number(emp.overtime) || 0,
      bonus: Number(emp.bonus) || 0,
      deduction: Number(emp.deduction) || 0
    })
    await loadPayroll()
    showToast(`Đã lưu ngày công & tính lại lương cho ${emp.employeeName}`)
  } catch (err) {
    showToast(err.message || 'Lưu biến số thất bại', 'error')
  } finally {
    savingInputId.value = null
  }
}

async function handleCalculate() {
  if (!canManageSalary.value) return
  calculating.value = true
  try {
    const data = await salaryService.calculatePayroll(selectedMonth.value)
    applyPayrollData(data)
    showToast(`Đã tính xong bảng lương tháng ${selectedMonth.value}`)
  } catch (err) {
    showToast(err.message || 'Tính lương tháng thất bại', 'error')
  } finally {
    calculating.value = false
  }
}

async function handleFinalize() {
  if (!canManageSalary.value) return
  if (!confirm(`Xác nhận CHỐT KHÓA kỳ lương tháng ${selectedMonth.value}? Sau khi chốt sẽ không thể tính lại hoặc sửa biến số.`)) {
    return
  }
  finalizing.value = true
  try {
    const data = await salaryService.finalizePayroll(selectedMonth.value)
    applyPayrollData(data)
    showToast(`Đã chốt khóa kỳ lương tháng ${selectedMonth.value} thành công`)
  } catch (err) {
    showToast(err.message || 'Chốt kỳ lương thất bại', 'error')
  } finally {
    finalizing.value = false
  }
}

async function saveConfigRow(cfg) {
  if (!canManageSalary.value) return
  savingConfigId.value = cfg.inventoryId
  try {
    await salaryService.saveConfig({
      inventoryId: cfg.inventoryId,
      commissionPerUnit: Number(cfg.commissionPerUnit) || 0,
      milestoneBonusThreshold: cfg.milestoneBonusThreshold ? Number(cfg.milestoneBonusThreshold) : null,
      milestoneBonusAmount: cfg.milestoneBonusAmount ? Number(cfg.milestoneBonusAmount) : null
    })
    await loadConfigs()
    if (!payroll.isFinalized) {
      await loadPayroll()
    }
    showToast(`Đã lưu cấu hình hoa hồng cho ${cfg.containerType}`)
  } catch (err) {
    showToast(err.message || 'Lưu cấu hình hoa hồng thất bại', 'error')
  } finally {
    savingConfigId.value = null
  }
}

function appendVar(v) {
  formulaForm.formulaExpression = `${formulaForm.formulaExpression || ''} ${v}`.trim()
}

function editFormula(f) {
  formulaForm.id = f.id
  formulaForm.name = f.name
  formulaForm.formulaExpression = f.formulaExpression
  formulaForm.effectiveDate = f.effectiveDate || new Date().toISOString().slice(0, 10)
  formulaForm.isActive = Boolean(f.isActive)
  formulaForm.description = f.description || ''
}

function resetFormulaForm() {
  formulaForm.id = null
  formulaForm.name = ''
  formulaForm.formulaExpression = '(#baseSalary / 26 * #workDays) + (#commissionTotal * #overtime) + #bonus'
  formulaForm.effectiveDate = new Date().toISOString().slice(0, 10)
  formulaForm.isActive = true
  formulaForm.description = ''
}

async function submitFormula() {
  if (!canManageSalary.value) return
  savingFormula.value = true
  try {
    await salaryService.saveFormula({
      id: formulaForm.id,
      name: formulaForm.name,
      formulaExpression: formulaForm.formulaExpression,
      effectiveDate: formulaForm.effectiveDate,
      isActive: formulaForm.isActive,
      description: formulaForm.description
    })
    await loadFormulas()
    if (!payroll.isFinalized) {
      await loadPayroll()
    }
    showToast('Đã lưu công thức tính lương SpEL thành công')
    resetFormulaForm()
  } catch (err) {
    showToast(err.message || 'Công thức lương không hợp lệ', 'error')
  } finally {
    savingFormula.value = false
  }
}

function openPayslip(emp) {
  payslipModal.data = emp
  payslipModal.isOpen = true
}

function printPage() {
  window.print()
}

function exportPayrollCsv() {
  const headers = ['Nhan vien', 'Username', 'Vai tro', 'Thang', 'Luong co ban', 'Ngay cong', 'He so TC', 'Thuong', 'So binh', 'Hoa hong', 'Khau tru', 'Thuc linh', 'Trang thai']
  const rows = payroll.employees.map(e => [
    `"${(e.employeeName || '').replaceAll('"', '""')}"`,
    e.employeeUsername || '',
    e.employeeRole || '',
    payroll.month,
    e.baseSalary || 0,
    e.workDays || 0,
    e.overtime || 0,
    e.bonus || 0,
    e.totalCylindersDelivered || 0,
    e.commissionTotal || 0,
    e.deduction || 0,
    e.netSalary != null ? e.netSalary : (Number(e.calculatedSalary) || 0) - (Number(e.deduction) || 0),
    e.isFinalized ? 'Da chot' : 'Tam tinh'
  ])
  const csv = '\uFEFF' + [headers.join(','), ...rows.map(r => r.join(','))].join('\n')
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = `bang-luong-${payroll.month}.csv`
  link.click()
  URL.revokeObjectURL(url)
}

function formatCurrency(amount) {
  return new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(Number(amount) || 0)
}

function formatDateTime(dt) {
  if (!dt) return '—'
  return new Date(dt).toLocaleString('vi-VN')
}

onMounted(() => {
  loadAll()
})
</script>
