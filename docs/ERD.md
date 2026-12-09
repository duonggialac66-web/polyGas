# ERD dự kiến — PolyGas / OriginGas (sau khi hoàn thành 41 task)

> **Nguồn dữ liệu:** đối soát trực tiếp 21 entity trong `src/main/java/poly/duantn/entity/` + 22 bảng trong `database/init_schema_and_data.sql` (05/12/2026), cộng các thay đổi đã chốt trong `docs/ROADMAP_100.md`.
> **Cách xem:** mở file này bằng Markdown Preview của IDE (hỗ trợ Mermaid). Nếu cần ảnh PNG/SVG: copy từng khối ```mermaid``` sang <https://mermaid.live> → Export.

## Chú giải

| Ký hiệu | Nghĩa |
|---|---|
| `PK` / `FK` / `UK` | Khoá chính / khoá ngoại / ràng buộc duy nhất |
| 🟡 trong tên cột | Cột **dự kiến thêm** khi làm task còn lại (ghi rõ mã task) |
| `"FK mềm"` | Cột kiểu UUID/NVARCHAR **không** có ràng buộc FK ở DB (xem mục 6) |

**Quy mô hiện tại:** 22 bảng = 21 entity đang dùng + 1 bảng trơ `inventory_batches` (không có entity, không dùng — quyết định bỏ phân lô 05/12/2026).
**Dự kiến sau khi xong:** vẫn **22 bảng**, không thêm bảng mới nào. Chỉ thêm 1–2 cột + 1 full-text index (mục 5).

---

## 1. Nhóm Kho & Nhà cung cấp

```mermaid
erDiagram
    inventories {
        uniqueidentifier id PK
        nvarchar container_type "12kg Xám, 45kg..."
        int full_quantity "bình đầy trong kho"
        int empty_quantity "vỏ rỗng trong kho"
        int warning_threshold "ngưỡng cảnh báo"
        float default_min_price
        nvarchar image_url
        datetime updated_at
    }
    suppliers {
        uniqueidentifier id PK
        nvarchar name
        nvarchar phone
        nvarchar address
        nvarchar tax_code
        nvarchar contact_person
        int owed_empty_qty "vỏ đang nợ - khớp sổ T2.1"
        bit is_active
    }
    purchase_orders {
        uniqueidentifier id PK
        nvarchar order_code UK
        uniqueidentifier supplier_id FK
        uniqueidentifier created_by FK
        date order_date
        date expected_date
        nvarchar status "DRAFT CONFIRMED RECEIVED CANCELLED"
        bit allow_empty_debt
        float total_amount
    }
    purchase_order_items {
        uniqueidentifier id PK
        uniqueidentifier purchase_order_id FK
        uniqueidentifier inventory_id FK
        int quantity
        int empty_exchanged_qty "vỏ đổi trả NCC"
        int empty_owed_qty "vỏ phát sinh nợ"
        float unit_price "nguồn của giá nhập gần nhất T2.3"
        float subtotal
    }
    supplier_cylinder_transactions {
        uniqueidentifier id PK
        uniqueidentifier supplier_id FK
        nvarchar transaction_type "DEBT_IMPORT RETURN ADJUST"
        int quantity_change
        int balance_after "số dư sau giao dịch"
        uniqueidentifier purchase_order_id FK
        uniqueidentifier performed_by FK
    }
    stocktakes {
        uniqueidentifier id PK
        nvarchar stocktake_code UK
        uniqueidentifier created_by FK
        date stocktake_date
        nvarchar status "DRAFT IN_PROGRESS COMPLETED CANCELLED"
    }
    stocktake_items {
        uniqueidentifier id PK
        uniqueidentifier stocktake_id FK
        uniqueidentifier inventory_id FK
        int system_full_qty
        int actual_full_qty
        int system_empty_qty
        int actual_empty_qty
        int diff_full "cột suy ra"
        int diff_empty "cột suy ra"
    }
    stock_transactions {
        uniqueidentifier id PK
        uniqueidentifier inventory_id FK
        uniqueidentifier performed_by FK
        nvarchar transaction_type "IMPORT SALE ADJUST STOCKTAKE"
        nvarchar quantity_type "FULL hoặc EMPTY - T2.2"
        int quantity_change
        int quantity_before
        int quantity_after
        nvarchar reference_id "FK mềm: mã đơn / mã phiếu"
        uniqueidentifier batch_id "cột cũ, luôn NULL"
    }
    users {
        uniqueidentifier id PK
    }

    suppliers ||--o{ purchase_orders : "cung cấp"
    users ||--o{ purchase_orders : "lập phiếu"
    purchase_orders ||--|{ purchase_order_items : "gồm"
    inventories ||--o{ purchase_order_items : "loại bình nhập"
    suppliers ||--o{ supplier_cylinder_transactions : "sổ công nợ vỏ"
    purchase_orders |o--o{ supplier_cylinder_transactions : "chứng từ gốc"
    users |o--o{ supplier_cylinder_transactions : "người ghi nhận"
    users ||--o{ stocktakes : "lập phiếu"
    stocktakes ||--|{ stocktake_items : "gồm"
    inventories ||--o{ stocktake_items : "đếm thực tế"
    inventories ||--o{ stock_transactions : "biến động tồn"
    users ||--o{ stock_transactions : "người thực hiện"
```

---

## 2. Nhóm Khách hàng & Bán hàng

```mermaid
erDiagram
    customers {
        uniqueidentifier id PK
        uniqueidentifier user_id FK "tài khoản cổng khách - nullable"
        nvarchar name
        nvarchar name_hash UK "chống trùng tên"
        nvarchar phone
        nvarchar address
        float latitude
        float longitude
        nvarchar customer_tier
        int owed_empty_qty "vỏ khách đang giữ"
        date last_order_date
    }
    customer_prices {
        uniqueidentifier id PK
        uniqueidentifier customer_id FK
        uniqueidentifier inventory_id FK
        float current_price
        float previous_price
    }
    customer_orders {
        uniqueidentifier id PK
        nvarchar order_code UK
        uniqueidentifier customer_id FK
        uniqueidentifier assigned_employee_id FK
        nvarchar delivery_address
        float total_amount
        nvarchar status "PENDING ... DELIVERING COMPLETED CANCELLED"
        nvarchar cancel_reason
    }
    customer_order_items {
        uniqueidentifier id PK
        uniqueidentifier customer_order_id FK
        uniqueidentifier inventory_id FK
        int quantity
        float unit_price
        float subtotal
        float cost_price "DỰ KIẾN THÊM - T2.4 snapshot giá vốn"
    }
    delivery_reports {
        uniqueidentifier id PK
        uniqueidentifier employee_id FK
        uniqueidentifier customer_id FK "nullable - khách lẻ"
        uniqueidentifier inventory_id FK
        uniqueidentifier customer_order_id "FK có ở DB, JPA map UUID để chống trừ tồn 2 lần"
        date report_date
        int quantity
        int empty_returned_qty
        int damaged_empty_qty
        float unit_price
        float total
        float actual_received
        nvarchar payment_status "PAID UNPAID PARTIAL"
        nvarchar receipt_url "ảnh biên lai"
    }
    inventories {
        uniqueidentifier id PK
    }
    users {
        uniqueidentifier id PK
    }

    users |o--o| customers : "tài khoản cổng khách"
    customers ||--o{ customer_orders : "đặt đơn"
    users ||--o{ customer_orders : "shipper được phân công"
    customer_orders ||--|{ customer_order_items : "gồm"
    inventories ||--o{ customer_order_items : "bán ra"
    customers ||--o{ customer_prices : "giá riêng"
    inventories ||--o{ customer_prices : "áp cho loại bình"
    customers |o--o{ delivery_reports : "mua hàng"
    users ||--o{ delivery_reports : "nhân viên lập"
    inventories ||--o{ delivery_reports : "loại bình giao"
```

> `customer_prices` có `UK(customer_id, inventory_id)`; `delivery_reports.customer_id` cho phép NULL (khách lẻ không có hồ sơ).

---

## 3. Nhóm Tài chính & Lương

```mermaid
erDiagram
    expenses {
        uniqueidentifier id PK
        uniqueidentifier employee_id FK
        date expense_date
        nvarchar description
        float amount
    }
    salary_configs {
        uniqueidentifier id PK
        uniqueidentifier inventory_id FK "UK - 1 dòng mỗi loại bình"
        float commission_per_unit "hoa hồng mỗi bình"
        int milestone_bonus_threshold
        float milestone_bonus_amount
    }
    salary_formulas {
        uniqueidentifier id PK
        nvarchar name
        nvarchar formula_expression "biểu thức SpEL - T4.1"
        bit is_active
        date effective_date
    }
    monthly_salary_inputs {
        uniqueidentifier id PK
        uniqueidentifier employee_id FK "UK cùng month"
        uniqueidentifier salary_formula_id FK
        nvarchar month "YYYY-MM"
        float work_days
        float overtime
        float bonus
        float calculated_salary
        nvarchar status "DỰ KIẾN THÊM - T4.2 DRAFT/FINALIZED"
    }
    users {
        uniqueidentifier id PK
        float base_salary
    }
    inventories {
        uniqueidentifier id PK
    }

    users ||--o{ expenses : "chi phí vận hành"
    inventories ||--|| salary_configs : "hoa hồng theo loại bình"
    salary_formulas ||--o{ monthly_salary_inputs : "áp công thức"
    users ||--o{ monthly_salary_inputs : "bảng lương tháng"
```

> Chuỗi phụ thuộc khi code: `salary_formulas` → `SalaryService` (T4.1) → API (T4.2) → `SalaryView` (T4.3). Đây là cụm **duy nhất** đang có entity + repo nhưng 0 dòng code nghiệp vụ.

---

## 4. Nhóm Hệ thống (người dùng, thông báo, audit)

```mermaid
erDiagram
    users {
        uniqueidentifier id PK
        nvarchar username UK
        nvarchar password "BCrypt"
        datetime password_changed_at "thu hồi JWT cũ"
        nvarchar role "ADMIN EMPLOYEE CUSTOMER"
        nvarchar status "ACTIVE INACTIVE"
        nvarchar phone
        date start_date
        float base_salary
        nvarchar avatar_url
    }
    notifications {
        uniqueidentifier id PK
        uniqueidentifier recipient_id FK
        nvarchar title
        nvarchar message
        nvarchar type
        nvarchar reference_id "FK mềm: mã đơn"
        bit is_read
        datetime created_at
    }
    employee_locations {
        uniqueidentifier id PK
        uniqueidentifier employee_id FK "UK - 1 dòng mỗi nhân viên"
        float latitude
        float longitude
        nvarchar availability_status "ONLINE BUSY OFFLINE"
        int active_orders_count "đếm thật từ customer_orders"
        datetime updated_at
    }
    document_change_logs {
        uniqueidentifier id PK
        uniqueidentifier performed_by FK
        nvarchar document_type "INVENTORY SUPPLIER ..."
        uniqueidentifier document_id "FK mềm - polymorphic"
        nvarchar document_code
        nvarchar action_type "CREATE UPDATE ADJUST DELETE"
        nvarchar reason
        nvarchar old_data_json
        nvarchar new_data_json
    }

    users ||--o| employee_locations : "vị trí GPS hiện tại"
    users ||--o{ notifications : "nhận thông báo"
    users ||--o{ document_change_logs : "thao tác"
```

---

## 5. Toàn cảnh quan hệ (không thuộc tính)

```mermaid
erDiagram
    users ||--o| customers
    users ||--o| employee_locations
    users ||--o{ notifications
    users ||--o{ document_change_logs
    users ||--o{ customer_orders : "shipper"
    users ||--o{ delivery_reports : "nhân viên"
    users ||--o{ purchase_orders : "lập"
    users |o--o{ supplier_cylinder_transactions : "ghi nhận"
    users ||--o{ stocktakes : "lập"
    users ||--o{ stock_transactions : "thực hiện"
    users ||--o{ expenses
    users ||--o{ monthly_salary_inputs
    customers ||--o{ customer_orders
    customers ||--o{ customer_prices
    customers |o--o{ delivery_reports
    customer_orders ||--|{ customer_order_items
    customer_orders |o--o{ delivery_reports : "FK mềm"
    suppliers ||--o{ purchase_orders
    suppliers ||--o{ supplier_cylinder_transactions
    purchase_orders ||--|{ purchase_order_items
    purchase_orders |o--o{ supplier_cylinder_transactions
    stocktakes ||--|{ stocktake_items
    inventories ||--o{ purchase_order_items
    inventories ||--o{ customer_order_items
    inventories ||--o{ customer_prices
    inventories ||--o{ delivery_reports
    inventories ||--o{ stocktake_items
    inventories ||--o{ stock_transactions
    inventories ||--|| salary_configs
    salary_formulas ||--o{ monthly_salary_inputs
```

---

## 6. Thay đổi schema dự kiến khi hoàn thành dự án

| # | Thay đổi | Bảng | Task | Loại |
|---|---|---|---|---|
| 1 | Thêm `cost_price FLOAT NULL` (snapshot giá vốn lúc chốt đơn) | `customer_order_items` | **T2.4** | Cột mới |
| 2 | Thêm `status NVARCHAR(20)` + `finalized_at DATETIME` (khoá kỳ lương) | `monthly_salary_inputs` | **T4.2** | Cột mới (nếu thiết kế chọn lưu trên bảng này) |
| 3 | Full-text index cho `customers`, `suppliers` | — | **T6.2** | Index, không đổi cột |
| 4 | Giữ nguyên `batch_id` nhưng luôn `NULL` | `stock_transactions` | — | Đã chốt, không xoá cột |
| 5 | `inventory_batches` không dùng, không map entity | `inventory_batches` | — | Bảng trơ, để nguyên |

**Không phát sinh bảng mới** cho T2.3, T3.1–T3.6, T4.1, T4.3, T4.4, T5.x, T6.1, T6.3, T6.4 — các task này chỉ đọc/tổng hợp dữ liệu sẵn có.

---

## 7. Cột tham chiếu không map quan hệ JPA — điểm dễ hiểu sai khi đọc ERD

| Cột | Kiểu | Vì sao dễ hiểu sai |
|---|---|---|
| `delivery_reports.customer_order_id` | `UUID` | DB **có** FK thật (`FK_DeliveryReports_CustomerOrder` trong script SQL) nhưng entity khai báo `UUID` thuần → JPA không điều hướng được quan hệ, chỉ dùng để **chống trừ tồn kho 2 lần** (T2.2). Xoá đơn khách sẽ bị FK chặn nếu còn phiếu giao. |
| `document_change_logs.document_id` | `UUID` | Quan hệ **đa hình**: `document_type` quyết định trỏ bảng nào. |
| `notifications.reference_id` | `NVARCHAR` | Mã nghiệp vụ dạng chuỗi (mã đơn, mã phiếu). |
| `stock_transactions.reference_id` | `NVARCHAR(100)` | Mã chứng từ sinh ra biến động (mã đơn NCC / đơn khách / phiếu kiểm kê). |

---

## 8. Ghi chú thiết kế cần nhớ khi chia task

1. **`stock_transactions` ghi 1 dòng / 1 chiều tồn.** Đổi cả bình đầy và vỏ trong cùng 1 nghiệp vụ → **2 dòng** (`quantity_type = FULL` và `EMPTY`). Đừng thiết kế báo cáo giả định 1 dòng = 1 nghiệp vụ.
2. **`suppliers.owed_empty_qty` là số dư dẫn xuất** của `supplier_cylinder_transactions.balance_after` mới nhất. Hai nguồn phải khớp; script `database/supplier_cylinder_transactions.sql` có query đối chiếu.
3. **`customers.owed_empty_qty` chưa có sổ chi tiết** (khác NCC). T3.3 chỉ suy được "để lâu bao nhiêu ngày" từ `delivery_reports.created_at`. Nếu muốn sổ vỏ khách đầy đủ thì phải phát sinh task mới (bảng `customer_cylinder_transactions`).
4. **`employee_locations.active_orders_count` là cột trang trí** — service ghi đè bằng `countByAssignedEmployeeIdAndStatusIn` trước khi trả API. Đừng dùng cột này để báo cáo.
5. **`stocktake_items.diff_*` là cột suy ra** từ `actual - system`; mọi báo cáo nên tính lại thay vì tin cột.
6. **`salary_configs.inventory_id` là UNIQUE** → 1 loại bình chỉ có 1 cấu hình hoa hồng. T4.3 muốn "nhiều mức hoa hồng theo bậc" thì phải đổi ràng buộc này.
7. **`monthly_salary_inputs` UNIQUE(employee_id, month)** → mỗi nhân viên 1 dòng/kỳ. `finalize` (T4.2) nên khoá bằng cột trạng thái trên chính bảng này, không tạo bảng kỳ lương riêng.
8. **Chưa từng chạy runtime.** ERD này suy từ entity + script SQL; 2 nguồn đã từng lệch nhau (xem mục 2 của roadmap). Khi có SQL Server, nên dump schema thật để đối chiếu lại.

---

## 9. Bảng ERD — tiếng Việt (22 bảng)

| # | Bảng | Nghiệp vụ | Mục đích | PK | Khoá ngoại (n-1) | Ghi chú |
|---|---|---|---|---|---|---|
| 1 | `users` | Người dùng | Tài khoản nội bộ + cổng khách: vai trò, trạng thái, mốc đổi mật khẩu | `id` | — | `username` UNIQUE; `password_changed_at` dùng thu hồi JWT cũ |
| 2 | `customers` | Khách hàng | Hồ sơ khách: tên, SĐT, địa chỉ, GPS, hạng, số vỏ đang giữ | `id` | `user_id` | 1-1 `users`; `name_hash` UNIQUE chống trùng tên |
| 3 | `inventories` | Kho theo loại bình | Mỗi dòng = 1 loại bình: bình đầy, vỏ rỗng, ngưỡng cảnh báo, giá mặc định | `id` | — | `container_type` UNIQUE — mọi tra cứu đều theo cột này |
| 4 | `suppliers` | Nhà cung cấp | Hồ sơ NCC: MST, người liên hệ, số vỏ đang nợ, đang hợp tác | `id` | — | `owed_empty_qty` phải khớp `balance_after` mới nhất của sổ |
| 5 | `supplier_cylinder_transactions` | Sổ công nợ vỏ NCC | Từng giao dịch tăng/giảm vỏ nợ kèm số dư sau giao dịch | `id` | `supplier_id`, `purchase_order_id`, `performed_by` | 3 loại: DEBT_IMPORT / RETURN / ADJUST |
| 6 | `purchase_orders` | Đơn đặt hàng NCC | Đơn nhập gas: mã, NCC, ngày đặt/nhận, trạng thái, tổng tiền | `id` | `supplier_id`, `created_by` | `order_code` UNIQUE; chỉ RECEIVED mới nhập kho |
| 7 | `purchase_order_items` | Chi tiết đơn NCC | Loại bình, số lượng, đơn giá, vỏ đổi trả, vỏ phát sinh nợ | `id` | `purchase_order_id`, `inventory_id` | Nguồn của "giá nhập gần nhất" (T2.3) và giá vốn (T2.4) |
| 8 | `stocktakes` | Phiếu kiểm kê | Mã phiếu, người lập, ngày kiểm, trạng thái | `id` | `created_by` | `stocktake_code` UNIQUE; COMPLETED thì khoá sửa |
| 9 | `stocktake_items` | Chi tiết kiểm kê | Số hệ thống, số đếm thực tế, lệch của từng loại bình | `id` | `stocktake_id`, `inventory_id` | **Thiếu** UK(`stocktake_id`,`inventory_id`) → có thể trùng dòng |
| 10 | `stock_transactions` | Nhật ký kho | Mọi biến động tồn theo từng chiều (bình đầy hoặc vỏ) | `id` | `inventory_id`, `performed_by` | 1 nghiệp vụ đổi cả 2 chiều = **2 dòng**; `batch_id` luôn NULL |
| 11 | `customer_orders` | Đơn khách đặt | Đơn từ cổng khách: mã, khách, shipper, địa chỉ, tổng tiền, 6 trạng thái | `id` | `customer_id`, `assigned_employee_id` | `order_code` UNIQUE; COMPLETED mới trừ tồn |
| 12 | `customer_order_items` | Chi tiết đơn khách | Loại bình, số lượng, đơn giá, thành tiền | `id` | `customer_order_id`, `inventory_id` | Sẽ thêm `cost_price` (T2.4) để tính lãi |
| 13 | `customer_prices` | Giá riêng khách | Giá riêng theo khách × loại bình | `id` | `customer_id`, `inventory_id` | UK(customer,inventory); `previous_price` chỉ giữ 1 mức |
| 14 | `delivery_reports` | Phiếu giao gas | Phiếu giao: nhân viên, khách, loại bình, số lượng, vỏ thu, tiền, biên lai | `id` | `employee_id`, `customer_id`, `inventory_id`, `customer_order_id` | **1 phiếu = 1 loại bình** → đơn nhiều loại phải lập nhiều phiếu |
| 15 | `expenses` | Chi phí vận hành | Chi phí theo nhân viên và ngày | `id` | `employee_id` | Chưa có phân loại chi phí → báo cáo chỉ group theo mô tả |
| 16 | `salary_configs` | Cấu hình hoa hồng | Hoa hồng mỗi bình + thưởng mốc | `id` | `inventory_id` | `inventory_id` UNIQUE → 1 loại bình 1 cấu hình |
| 17 | `salary_formulas` | Công thức lương | Biểu thức SpEL + ngày hiệu lực | `id` | — | Có bảng nhưng **chưa có service nào dùng** (T4.1) |
| 18 | `monthly_salary_inputs` | Bảng lương tháng | Ngày công, tăng ca, thưởng, lương tính được từng nhân viên/kỳ | `id` | `employee_id`, `salary_formula_id` | UK(employee,month); cần cột trạng thái kỳ (T4.2) |
| 19 | `notifications` | Thông báo | Thông báo khi đơn đổi trạng thái | `id` | `recipient_id` | Index(recipient_id, is_read) đã có |
| 20 | `employee_locations` | Vị trí shipper | Toạ độ GPS + trạng thái online/busy/offline | `id` | `employee_id` | 1-1 `users`; `active_orders_count` là cột trang trí |
| 21 | `document_change_logs` | Nhật ký thay đổi | Audit: ai sửa gì, dữ liệu cũ/mới | `id` | `performed_by` | `document_id` đa hình; hiện chỉ phủ kho + kiểm kê |
| 22 | `inventory_batches` | Lô nhập (**bỏ**) | Bảng cũ của mô hình phân lô | `id` | `supplier_id`, `inventory_id`, `purchase_order_id` | Không có entity, không dùng — bỏ phân lô 05/12/2026 |

---

## 10. ERD table — English (22 tables)

| No | Table | Business object | Purpose | PK | Foreign keys (n-1) | Notes |
|---|---|---|---|---|---|---|
| 1 | `users` | User | Internal staff and storefront accounts: role, status, credential rotation timestamp | `id` | — | `username` UNIQUE; `password_changed_at` revokes old JWTs |
| 2 | `customers` | Customer | Customer profile: name, phone, address, GPS, tier, empty cylinders held | `id` | `user_id` | 1-1 with `users`; `name_hash` UNIQUE prevents duplicates |
| 3 | `inventories` | Stock by cylinder type | One row per cylinder type: full cylinders, empty shells, warning threshold, default price | `id` | — | `container_type` UNIQUE — every lookup keys on it |
| 4 | `suppliers` | Supplier | Supplier profile: tax code, contact, empty shells owed, active flag | `id` | — | `owed_empty_qty` must match the latest ledger `balance_after` |
| 5 | `supplier_cylinder_transactions` | Supplier shell ledger | Every shell movement with running balance after the entry | `id` | `supplier_id`, `purchase_order_id`, `performed_by` | Three kinds: DEBT_IMPORT / RETURN / ADJUST |
| 6 | `purchase_orders` | Supplier purchase order | Gas purchase order: code, supplier, order/expected date, status, total | `id` | `supplier_id`, `created_by` | `order_code` UNIQUE; only RECEIVED affects stock |
| 7 | `purchase_order_items` | Purchase order line | Cylinder type, quantity, unit price, shells exchanged, shells owed | `id` | `purchase_order_id`, `inventory_id` | Source of "latest import price" (T2.3) and cost basis (T2.4) |
| 8 | `stocktakes` | Stocktake sheet | Stocktake code, author, count date, status | `id` | `created_by` | `stocktake_code` UNIQUE; COMPLETED is read-only |
| 9 | `stocktake_items` | Stocktake line | System quantity, counted quantity and variance per cylinder type | `id` | `stocktake_id`, `inventory_id` | **Missing** UK(`stocktake_id`,`inventory_id`) → duplicate lines possible |
| 10 | `stock_transactions` | Stock ledger | Every stock movement per dimension (full cylinders or empty shells) | `id` | `inventory_id`, `performed_by` | One business action touching both dimensions = **2 rows**; `batch_id` always NULL |
| 11 | `customer_orders` | Customer order | Storefront order: code, customer, shipper, address, total, six statuses | `id` | `customer_id`, `assigned_employee_id` | `order_code` UNIQUE; stock is deducted only on COMPLETED |
| 12 | `customer_order_items` | Customer order line | Cylinder type, quantity, unit price, line total | `id` | `customer_order_id`, `inventory_id` | `cost_price` snapshot to be added (T2.4) |
| 13 | `customer_prices` | Customer-specific price | Per-customer price per cylinder type | `id` | `customer_id`, `inventory_id` | UK(customer,inventory); only one previous price is retained |
| 14 | `delivery_reports` | Gas delivery receipt | Delivery: employee, customer, cylinder type, quantity, shells returned, money, receipt image | `id` | `employee_id`, `customer_id`, `inventory_id`, `customer_order_id` | **One receipt = one cylinder type** → multi-item orders need several receipts |
| 15 | `expenses` | Operating expense | Expense per employee and date | `id` | `employee_id` | No expense category → reports can only group by free-text description |
| 16 | `salary_configs` | Commission settings | Commission per cylinder plus milestone bonus | `id` | `inventory_id` | `inventory_id` UNIQUE → one config per cylinder type |
| 17 | `salary_formulas` | Salary formula | SpEL expression and effective date | `id` | — | Table exists but **no service uses it yet** (T4.1) |
| 18 | `monthly_salary_inputs` | Monthly payroll | Work days, overtime, bonus and computed salary per employee and period | `id` | `employee_id`, `salary_formula_id` | UK(employee,month); needs a period status column (T4.2) |
| 19 | `notifications` | Notification | Notifications pushed when an order changes status | `id` | `recipient_id` | Index(recipient_id, is_read) already present |
| 20 | `employee_locations` | Shipper location | GPS coordinates plus online/busy/offline status | `id` | `employee_id` | 1-1 with `users`; `active_orders_count` is a display-only column |
| 21 | `document_change_logs` | Change log | Audit trail: who changed what, before/after payloads | `id` | `performed_by` | `document_id` is polymorphic; currently covers stock and stocktake only |
| 22 | `inventory_batches` | Import batch (**unused**) | Legacy table from the batch-tracking model | `id` | `supplier_id`, `inventory_id`, `purchase_order_id` | No entity, not used — batch tracking dropped 05/12/2026 |

---

## 11. Kết luận: ERD này đủ để ứng dụng chạy tốt chưa?

**Đủ cho vận hành hằng ngày của một cửa hàng:** đặt gas từ NCC, bán/giao gas, thu tiền mặt và ghi nợ, quản kho theo loại bình, kiểm kê, sổ vỏ nợ NCC, nhật ký kho, lương theo công thức. Không thiếu bảng nào cho các luồng này — nên **không cần vẽ lại ERD**.

**Chưa đủ ở 4 điểm** (chi tiết + đề xuất nằm ở file Excel `docs/POLYGAS_ERD_VI_EN_05-12-2026.xlsx`, sheet `DanhGia_VI`):

| # | Thiếu gì | Ảnh hưởng | Xử lý |
|---|---|---|---|
| 1 | `delivery_reports` chỉ chứa **1 loại bình/phiếu** | Đơn nhiều loại bình phải lập nhiều phiếu → báo cáo theo đơn dễ đếm trùng doanh thu | Chốt quy ước "1 đơn = n phiếu, báo cáo theo phiếu" **trước T3.1** |
| 2 | Không có **sổ thanh toán** (chỉ có `actual_received` luỹ kế) | Mất lịch sử từng lần thu tiền, không biết ai thu | Chấp nhận cho bản này; cần kế toán chuẩn thì thêm `payment_transactions` |
| 3 | Không có **sổ vỏ khách** (chỉ `customers.owed_empty_qty`) | Không đối soát được tranh chấp vỏ với khách | T3.3 chỉ cảnh báo; muốn đủ thì thêm bảng giống NCC |
| 4 | `expenses` **không có phân loại** + thiếu ~8 index cho báo cáo | Báo cáo chi phí chỉ group theo chuỗi tự do; T2.3/T3.1/T3.6 quét bảng | Thêm `category`; thêm index khi làm T3.x |

**Rủi ro lớn nhất không nằm ở ERD:** chưa từng chạy runtime, chỉ 3 test class, 0 lint. ERD đúng đến đâu cũng chưa được chứng minh bằng một lần chạy thật → **T5.5 (Maven wrapper + CI) vẫn là ưu tiên số 1**. Khi chạy được: dump schema thật rồi đối chiếu lại file này, vì script SQL và entity từng lệch nhau (mục 2 roadmap).

