# 💰 COD & Đối Soát Tiền Mặt - Yêu Cầu Mới

## 🎯 Mục tiêu
Chuyển từ luồng "đối soát COD thu tiền" sang **"chốt ca nhân viên"** - tính toán doanh thu thực tế và chi phí để báo cáo.

## 📋 Yêu cầu chi tiết

### 1. Đối soát với gì?
**Trước**: Phải thu vs Thực nộp  
**Sau**: **Tổng thực nhận - Chi phí của nhân viên**

**Công thức**:
```
Tiền phải nộp = Tổng tiền thu từ khách - Tổng chi phí phát sinh
```

**Ví dụ**:
- Nhân viên A giao 10 đơn, thu được: 5,000,000đ
- Chi phí xăng: 200,000đ
- Chi phí ăn trưa: 50,000đ
- **Phải nộp** = 5,000,000 - 200,000 - 50,000 = **4,750,000đ**

### 2. Bộ lọc chọn nhân viên
**UI cần có**:
- Dropdown chọn nhân viên (tất cả employees)
- Chọn ngày đối soát (date picker)
- Button "Tạo phiếu đối soát"

**Hiển thị sau khi chọn**:
- Tổng số đơn giao (trong ngày)
- Tổng tiền thu
- Tổng chi phí
- **Tiền phải nộp** (highlight)

### 3. Chọn ngày đối soát
- Date picker: Chọn ngày làm việc
- Mặc định: Hôm nay
- Có thể đối soát ngày quá khứ

### 4. Luồng hoạt động

#### Bước 1: Nhân viên hết giờ làm
- Nhân viên đã hoàn thành các đơn giao hàng
- Đã ghi nhận chi phí phát sinh trong ngày

#### Bước 2: Admin tạo đối soát
1. Admin vào màn "COD & Đối soát"
2. Chọn nhân viên từ dropdown
3. Chọn ngày đối soát
4. Hệ thống tự động tính:
   - Lấy tất cả báo cáo giao gas (DeliveryReport) của nhân viên trong ngày
   - Tính tổng tiền thu từ khách (actualCollectedAmount)
   - Lấy tất cả chi phí (Expense) của nhân viên trong ngày
   - Tính tổng chi phí
   - **Tiền phải nộp** = Thu - Chi phí

#### Bước 3: Kiểm đếm số tiền
- Hiển thị:
  ```
  📊 Báo cáo giao gas
  - Số đơn: 10 đơn
  - Tiền thu: 5,000,000đ
  
  💸 Chi phí
  - Xăng: 200,000đ
  - Ăn trưa: 50,000đ
  - Tổng: 250,000đ
  
  💰 Phải nộp: 4,750,000đ
  ```

- Input: "Thực nộp" (admin nhập)
- Tính chênh lệch tự động

#### Bước 4: Bấm "Chốt ca"
- Lưu phiếu đối soát
- Status: PENDING_CONFIRM hoặc CONFIRMED
- Gửi thông báo cho nhân viên

#### Bước 5: Lưu báo cáo tổng
- Lưu vào bảng `cash_settlements`:
  - `settlement_date`: Ngày đối soát
  - `employee_id`: Nhân viên
  - `expected_amount`: Tiền phải nộp (Thu - Chi phí)
  - `submitted_amount`: Thực nộp
  - `difference`: Chênh lệch
  - `delivery_count`: Số đơn giao
  - `total_collected`: Tổng tiền thu
  - `total_expenses`: Tổng chi phí

#### Bước 6: Lưu vào doanh thu doanh nghiệp
**A. Lưu chi tiết giao dịch** (revenue_records):
```sql
INSERT INTO revenue_records (
  record_date,
  employee_id,
  total_revenue,     -- Tổng tiền thu
  total_expenses,    -- Tổng chi phí
  net_revenue,       -- Thu - Chi phí
  source_type,       -- 'CASH_SETTLEMENT'
  source_id          -- cash_settlement.id
)
```

**B. Cập nhật tổng hợp ngày** (daily_revenue_summary):
```sql
INSERT INTO daily_revenue_summary (summary_date, daily_revenue, daily_expenses, daily_profit, cash_settlements_count, total_deliveries)
VALUES (?, ?, ?, ?, 1, ?)
ON DUPLICATE KEY UPDATE
  daily_revenue = daily_revenue + VALUES(daily_revenue),
  daily_expenses = daily_expenses + VALUES(daily_expenses),
  daily_profit = daily_profit + VALUES(daily_profit),
  cash_settlements_count = cash_settlements_count + 1,
  total_deliveries = total_deliveries + VALUES(total_deliveries),
  updated_at = CURRENT_TIMESTAMP;
```

**C. Cập nhật tổng hợp tháng** (monthly_revenue_summary):
```sql
INSERT INTO monthly_revenue_summary (year, month, total_revenue, total_expenses, gross_profit, net_profit, total_deliveries)
VALUES (?, ?, ?, ?, ?, ?, ?)
ON DUPLICATE KEY UPDATE
  total_revenue = total_revenue + VALUES(total_revenue),
  revenue_from_cash = revenue_from_cash + VALUES(total_revenue),
  total_expenses = total_expenses + VALUES(total_expenses),
  expense_employee_operations = expense_employee_operations + VALUES(total_expenses),
  gross_profit = gross_profit + VALUES(gross_profit),
  net_profit = net_profit + VALUES(net_profit),
  total_deliveries = total_deliveries + VALUES(total_deliveries),
  profit_margin = (net_profit / total_revenue) * 100,
  last_updated_at = CURRENT_TIMESTAMP;
```

#### Bước 7: Tính lợi nhuận và chi phí cho Dashboard
**Query tổng hợp tháng**:
```sql
SELECT 
  year,
  month,
  total_revenue,
  total_expenses,
  net_profit,
  profit_margin,
  total_orders,
  total_deliveries,
  average_order_value
FROM monthly_revenue_summary
WHERE year = ? AND month = ?;
```

**Query xu hướng theo ngày trong tháng**:
```sql
SELECT 
  summary_date,
  daily_revenue,
  daily_expenses,
  daily_profit,
  total_deliveries
FROM daily_revenue_summary
WHERE summary_date BETWEEN ? AND ?
ORDER BY summary_date ASC;
```

**Query so sánh tháng với tháng trước**:
```sql
SELECT 
  CONCAT(year, '-', LPAD(month, 2, '0')) as period,
  total_revenue,
  total_expenses,
  net_profit,
  profit_margin
FROM monthly_revenue_summary
WHERE (year = ? AND month >= ?) OR (year = ? - 1 AND month >= ?)
ORDER BY year DESC, month DESC
LIMIT 12;
```

## 🗂️ Database Schema Changes

### Bảng `cash_settlements` (CẬP NHẬT)
```sql
ALTER TABLE cash_settlements ADD COLUMN IF NOT EXISTS delivery_count INT DEFAULT 0;
ALTER TABLE cash_settlements ADD COLUMN IF NOT EXISTS total_collected DECIMAL(15,2) DEFAULT 0;
ALTER TABLE cash_settlements ADD COLUMN IF NOT EXISTS total_expenses DECIMAL(15,2) DEFAULT 0;
```

### Bảng `revenue_records` (MỚI) - Chi tiết từng giao dịch
```sql
CREATE TABLE IF NOT EXISTS revenue_records (
  id BINARY(16) PRIMARY KEY DEFAULT (UUID_TO_BIN(UUID())),
  record_date DATE NOT NULL,
  employee_id BINARY(16) NULL,
  total_revenue DECIMAL(15,2) NOT NULL DEFAULT 0,
  total_expenses DECIMAL(15,2) NOT NULL DEFAULT 0,
  net_revenue DECIMAL(15,2) NOT NULL DEFAULT 0,
  source_type VARCHAR(50) NOT NULL, -- 'CASH_SETTLEMENT', 'SALES_ORDER', 'OTHER'
  source_id BINARY(16) NULL,
  notes TEXT,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  
  INDEX idx_record_date (record_date),
  INDEX idx_employee (employee_id),
  INDEX idx_source (source_type, source_id),
  
  FOREIGN KEY (employee_id) REFERENCES users(id) ON DELETE SET NULL,
  FOREIGN KEY (source_id) REFERENCES cash_settlements(id) ON DELETE SET NULL
);
```

### Bảng `monthly_revenue_summary` (MỚI) - Tổng hợp theo tháng cho doanh nghiệp
```sql
CREATE TABLE IF NOT EXISTS monthly_revenue_summary (
  id BINARY(16) PRIMARY KEY DEFAULT (UUID_TO_BIN(UUID())),
  year INT NOT NULL,
  month INT NOT NULL,
  
  -- Doanh thu
  total_revenue DECIMAL(15,2) NOT NULL DEFAULT 0,              -- Tổng doanh thu trong tháng
  revenue_from_cash DECIMAL(15,2) DEFAULT 0,                   -- Từ COD (cash settlements)
  revenue_from_transfer DECIMAL(15,2) DEFAULT 0,               -- Từ chuyển khoản
  revenue_from_other DECIMAL(15,2) DEFAULT 0,                  -- Nguồn khác
  
  -- Chi phí
  total_expenses DECIMAL(15,2) NOT NULL DEFAULT 0,             -- Tổng chi phí trong tháng
  expense_employee_operations DECIMAL(15,2) DEFAULT 0,         -- Chi phí vận hành nhân viên (xăng, ăn uống)
  expense_salaries DECIMAL(15,2) DEFAULT 0,                    -- Lương nhân viên
  expense_supplier_payments DECIMAL(15,2) DEFAULT 0,           -- Thanh toán nhà cung cấp
  expense_other_costs DECIMAL(15,2) DEFAULT 0,                 -- Chi phí khác
  
  -- Lợi nhuận
  gross_profit DECIMAL(15,2) NOT NULL DEFAULT 0,               -- Lợi nhuận gộp = Revenue - COGS
  net_profit DECIMAL(15,2) NOT NULL DEFAULT 0,                 -- Lợi nhuận ròng = Gross profit - Expenses
  profit_margin DECIMAL(5,2) DEFAULT 0,                        -- % Biên lợi nhuận
  
  -- Thống kê
  total_orders INT DEFAULT 0,                                  -- Tổng số đơn hàng
  total_deliveries INT DEFAULT 0,                              -- Tổng số lượt giao hàng
  average_order_value DECIMAL(15,2) DEFAULT 0,                 -- Giá trị đơn hàng trung bình
  
  -- Metadata
  last_updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  
  UNIQUE KEY unique_year_month (year, month),
  INDEX idx_year_month (year, month)
);
```

### Bảng `daily_revenue_summary` (MỚI) - Tổng hợp theo ngày
```sql
CREATE TABLE IF NOT EXISTS daily_revenue_summary (
  id BINARY(16) PRIMARY KEY DEFAULT (UUID_TO_BIN(UUID())),
  summary_date DATE NOT NULL,
  
  -- Doanh thu ngày
  daily_revenue DECIMAL(15,2) NOT NULL DEFAULT 0,
  daily_expenses DECIMAL(15,2) NOT NULL DEFAULT 0,
  daily_profit DECIMAL(15,2) NOT NULL DEFAULT 0,
  
  -- Chi tiết
  cash_settlements_count INT DEFAULT 0,                        -- Số phiếu chốt ca
  total_deliveries INT DEFAULT 0,                              -- Số lượt giao
  total_orders INT DEFAULT 0,                                  -- Số đơn hàng
  
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  
  UNIQUE KEY unique_date (summary_date),
  INDEX idx_date (summary_date)
);
```

## 🎨 UI Changes

### CodReconciliationView.vue

#### Tab 1: "Chốt ca nhân viên"
```vue
<div class="filters">
  <!-- Chọn nhân viên -->
  <select v-model="selectedEmployeeId">
    <option value="">-- Chọn nhân viên --</option>
    <option v-for="emp in employees" :value="emp.id">
      {{ emp.name }} ({{ emp.username }})
    </option>
  </select>
  
  <!-- Chọn ngày -->
  <input type="date" v-model="settlementDate" />
  
  <!-- Button load dữ liệu -->
  <button @click="loadShiftData">Xem báo cáo ca</button>
</div>

<!-- Hiển thị dữ liệu ca -->
<div v-if="shiftData" class="shift-summary">
  <div class="card">
    <h3>📊 Báo cáo giao gas</h3>
    <div>Số đơn: {{ shiftData.deliveryCount }}</div>
    <div>Tiền thu: {{ formatMoney(shiftData.totalCollected) }}</div>
  </div>
  
  <div class="card">
    <h3>💸 Chi phí phát sinh</h3>
    <div>Xăng: {{ formatMoney(shiftData.fuelExpense) }}</div>
    <div>Ăn uống: {{ formatMoney(shiftData.mealExpense) }}</div>
    <div>Khác: {{ formatMoney(shiftData.otherExpense) }}</div>
    <div class="font-bold">Tổng: {{ formatMoney(shiftData.totalExpenses) }}</div>
  </div>
  
  <div class="card highlight">
    <h3>💰 Phải nộp</h3>
    <div class="text-3xl font-bold">
      {{ formatMoney(shiftData.expectedAmount) }}
    </div>
    <div class="text-sm">= Thu ({{ formatMoney(shiftData.totalCollected) }}) - Chi phí ({{ formatMoney(shiftData.totalExpenses) }})</div>
  </div>
  
  <div class="card">
    <h3>Thực nộp</h3>
    <input 
      type="number" 
      v-model="actualSubmitted" 
      placeholder="Nhập số tiền thực nộp"
      class="input-money"
    />
    <div v-if="difference !== 0" :class="difference > 0 ? 'text-green' : 'text-red'">
      Chênh lệch: {{ formatMoney(difference) }}
    </div>
  </div>
  
  <button @click="closeShift" class="btn-primary btn-large">
    🔒 Chốt ca
  </button>
</div>
```

#### Tab 2: "Lịch sử đối soát"
- Giữ nguyên table hiện tại
- Thêm cột "Chi phí"
- Cột "Phải thu" đổi thành "Thu - Chi phí"

## 📡 API Endpoints

### GET `/api/v1/cash-settlements/shift-data`
**Query params**:
- `employeeId`: UUID
- `settlementDate`: YYYY-MM-DD

**Response**:
```json
{
  "employeeId": "uuid",
  "employeeName": "Nguyễn Văn A",
  "settlementDate": "2024-01-15",
  "deliveryCount": 10,
  "totalCollected": 5000000,
  "expenses": [
    { "type": "FUEL", "amount": 200000, "description": "Xăng xe" },
    { "type": "MEAL", "amount": 50000, "description": "Ăn trưa" }
  ],
  "totalExpenses": 250000,
  "expectedAmount": 4750000
}
```

### POST `/api/v1/cash-settlements/close-shift`
**Request**:
```json
{
  "employeeId": "uuid",
  "settlementDate": "2024-01-15",
  "expectedAmount": 4750000,
  "submittedAmount": 4750000,
  "notes": "Chốt ca ngày 15/1"
}
```

**Response**:
```json
{
  "id": "settlement-uuid",
  "status": "CONFIRMED",
  "difference": 0,
  "revenueRecordId": "revenue-uuid"
}
```

### GET `/api/v1/dashboard/monthly-revenue`
**Query params**:
- `month`: 1-12
- `year`: 2024

**Response**:
```json
{
  "totalRevenue": 150000000,
  "totalExpenses": 20000000,
  "netRevenue": 130000000,
  "profitMargin": 86.67,
  "breakdown": [
    { "date": "2024-01-01", "revenue": 5000000, "expenses": 500000 },
    ...
  ]
}
```

## 🧪 Test Cases

### TC1: Tạo phiếu chốt ca
1. Admin chọn nhân viên "Nguyễn Văn A"
2. Chọn ngày: 15/1/2024
3. Click "Xem báo cáo ca"
4. Hệ thống hiển thị:
   - 10 đơn giao
   - Thu: 5,000,000đ
   - Chi phí: 250,000đ
   - Phải nộp: 4,750,000đ
5. Admin nhập "Thực nộp": 4,750,000đ
6. Click "Chốt ca"
7. Hệ thống lưu vào DB và tính doanh thu

### TC2: Chốt ca có chênh lệch
1. Nhân viên thu: 5,000,000đ
2. Chi phí: 250,000đ
3. Phải nộp: 4,750,000đ
4. Thực nộp: 4,700,000đ
5. Chênh lệch: **-50,000đ** (thiếu)
6. Status: PENDING_CONFIRM (cần giải trình)

### TC3: Dashboard tính doanh thu tháng
1. Có 20 phiếu chốt ca trong tháng 1
2. Tổng thu: 100,000,000đ
3. Tổng chi phí: 5,000,000đ
4. Dashboard hiển thị:
   - Doanh thu tháng: 100,000,000đ
   - Chi phí: 5,000,000đ
   - Lợi nhuận: 95,000,000đ

## 📝 Implementation Order

1. ✅ **Xóa Audit Log** (đã xong)
2. ⏳ **Database migrations** (revenue_records, update cash_settlements)
3. ⏳ **Backend API**:
   - ShiftDataService.java
   - RevenueRecordService.java
   - Update CashSettlementController
4. ⏳ **Frontend UI**:
   - Update CodReconciliationView.vue
   - Tab "Chốt ca nhân viên"
   - Tab "Lịch sử đối soát"
5. ⏳ **Dashboard integration**:
   - Monthly revenue chart
   - Profit calculation

---
**Created**: $(Get-Date -Format "yyyy-MM-dd HH:mm:ss")  
**Status**: Specification ready, waiting for implementation
