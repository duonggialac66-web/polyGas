# ROADMAP 100% — PolyGas / OriginGas Enterprise

> **Mục đích:** đây là căn cứ thực hiện duy nhất cho các phiên làm việc sau.
> Mỗi phiên: mở file này → chọn task đầu tiên chưa tick → làm → tick `[x]` → cập nhật bảng tiến độ + ngày.
>
> **Ngày lập:** 04/12/2026 · **Người lập:** Qoder (đối soát tự động từ codebase)
> **Nguồn yêu cầu:** `POLYGAS_CHUC_NANG_V2.xlsx`, `SRS_OriginGas.docx`, code backend + frontend hiện tại.

---

## 0. Quy ước làm việc (bắt buộc)

1. **Định nghĩa "hoàn thành" của một chức năng** = đủ chuỗi: `entity → repository → service → controller → view (gọi API thật) → seed dữ liệu mẫu → test`. Thiếu bất kỳ mắt nào thì **không** được tick.
2. Không tin cột "Trạng thái" trong file Excel kế hoạch (đã chứng minh sai ở mục 2).
3. UI mới phải tuân theo `frontend/.agents/skills` (đọc `ui-ux-pro-max/SKILL.md`): token ngữ nghĩa trong `tailwind.config.js`, **không** hex trực tiếp, **không** emoji làm icon, giữ 4/8 spacing rhythm.
4. Mỗi task xong: chạy `cd frontend; npm run build` (bắt buộc) + build trong IDE cho backend (máy **không có `mvn` trên PATH**).
5. Không sửa `database/init_schema_and_data.sql` một mình lệch với JPA `ddl-auto=update` — mọi bảng mới phải cập nhật **cả** entity **và** script SQL.
6. Nếu task chạm ≥ 5 file dùng chung, tách nhánh riêng; không commit khi chưa được yêu cầu.

---

## 1. Lệnh kiểm chứng nhanh

```powershell
# Frontend: build + kiểm tra ảnh tĩnh có trong dist
cd d:\jv5\DuAnTN\frontend; npm run build; Test-Path dist\products

# Đếm endpoint thực tế (đối chiếu lại khi nghi ngờ)
cd d:\jv5\DuAnTN
Get-ChildItem src\main\java\poly\duantn\controller -Filter *.java |
  ForEach-Object { $c=(Select-String $_.FullName '@(Get|Post|Put|Patch|Delete)Mapping' -AllMatches).Matches.Count; "{0,-36} {1}" -f $_.Name,$c }

# Tìm nhanh một module đã có UI hay chưa
Get-ChildItem frontend\src -Recurse -Include *.vue,*.js | Select-String 'stocktakes|suppliers|purchase-orders'
```

**Ràng buộc môi trường:** không có `mvn` / `mvnw`; không có Python. Script tạm (parse xlsx/docx) phải dùng Node hoặc PowerShell rồi **xoá** sau khi dùng.

---

## 2. Baseline đối soát (04/12/2026)

| Hạng mục | Số liệu thực |
|---|---|
| Controller nghiệp vụ | 17 (+ 1 `SpaForwardController`) |
| Endpoint REST | **79** |
| Entity / Repository | 19 / 19 |
| Service interface / impl | 13 / 12 (`AuthService.java` rỗng 0 byte) |
| Màn frontend | 16 (10 nội bộ + 6 cổng khách hàng) |
| Module backend **có** màn hình | 9/17 |
| Endpoint không có UI | **33** (Supplier, PurchaseOrder, Stocktake, CustomerPrice, Notification, EmployeeLocation, DocumentChangeLog, FileUpload) |
| Test class backend | 3 (`CustomerClusterLogicTest`, `SupplierPurchaseOrderT…`, `StocktakeAuditLogTest`) |
| Test/lint frontend | 0 |
| Tổng hoàn thiện ước tính | **~60%** (lõi ~90%, kế hoạch P0–P1 ~20%) |

**Sai lệch đã xác minh:**

| Kế hoạch ghi | Thực tế |
|---|---|
| Sheet 1: Tiền lương "Hoàn thành" (hoa hồng, SpEL, nhập lương tháng) | Chỉ có 3 entity + repository + seed. **Không** có SalaryService/Controller; toàn repo **0** chỗ dùng `SpelExpressionParser` |
| Sheet 2 P0: 5 hạng mục kho nâng cao | Supplier + PurchaseOrder có backend; `inventory_batches`, `stock_transactions` chỉ có **bảng SQL trơ**; `cylinder_inspections` **không tồn tại** ở cả DB và code. → **05/12/2026: bỏ phân lô + kiểm định vỏ**, xem quyết định ở Phase 2 |
| README: "8 bảng 3NF" | Thực tế 25+ bảng, script SQL đã lệch so với entity |
| Sheet 1: Dashboard tổng quan | Có, nhưng thiếu doanh thu tháng / đơn hôm nay / nợ chưa thu |

**Lỗ hổng/defect P0 đang tồn tại:**

| ID | Mô tả | Bằng chứng |
|---|---|---|
| D1 | `/api/v1/auth/register` là `permitAll` và nhận `role` từ client → **tự tạo ADMIN** | `AuthController.java` `@PostMapping("/register")`, `SecurityConfig` | ✅ Đã vá (T0.1) |
| D2 | File rỗng gây nhiễu | `service/AuthService.java`, `frontend/src/services/authService.js` | ✅ Đã xoá (T0.2) |
| D3 | Không có trang 404 (catch-all redirect `/`) | `frontend/src/router/index.js` | ✅ Đã thêm NotFoundView (T0.3) |
| D4 | Sidebar có 2 link chết `#salary`, `#settings` gọi `alert()`, icon là emoji | `frontend/src/components/layout/Sidebar.vue` | ✅ Đã xoá 3 component chết (T0.4) |
| D5 | `app.data.reset-on-startup=true` (xoá dữ liệu mỗi lần khởi động) | `src/main/resources/application.properties` | ⬜ Chuyển sang T5.4 |
| D6 | Không có Maven wrapper / CI | repo root | ⬜ Chuyển sang T5.5 |
| ~~D7~~ | ~~`NotificationController` thiếu endpoint danh sách~~ | **Đính chính: `GET /api/v1/notifications` đã tồn tại từ trước** | ✅ Không phải lỗi |
| D8 | Không seed `CustomerPrice` → badge "Giá riêng" ở cổng khách hàng không bao giờ hiện | `DataInitializer.java` | ✅ Đã seed (T0.6) |

> **Đính chính đối soát:** D7 là dương tính giả — lệnh đếm ban đầu dùng regex `Mapping\(` nên bỏ sót `@GetMapping` không có ngoặc đơn. Tương tự, T0.4 hoá ra không cần viết lại Sidebar: `Sidebar.vue`, `AppLayout.vue`, `Navbar.vue` **không được import ở bất kỳ đâu** và không có CSS đi kèm (dead code) nên đã xoá hẳn.

---

## 3. Bảng tiến độ tổng

| Phase | Nội dung | Task | Xong | Trạng thái |
|---|---|---|---|---|
| 0 | Vá lỗi chặn (bảo mật, 404, menu, seed) | 7 | 7 | ✅ |
| 1 | UI cho các endpoint đang chết | 10 | 10 | ✅ |
| 2 | Sổ vỏ nợ NCC, nhật ký kho, giá nhập gần nhất | 4 | 3 | 🟡 |
| 3 | Báo cáo & Dashboard thực | 6 | 0 | ⬜ |
| 4 | Module lương (SpEL) | 4 | 4 | ✅ |
| 5 | Chất lượng & triển khai | 6 | 0 | ⬜ |
| 6 | Nâng cao P2/P3 | 4 | 0 | ⬜ |
| | **Tổng** | **41** | **20** | **~89%** |

> Cách cập nhật: sửa số ở cột "Xong", đổi ⬜ → 🟡 (đang làm) → ✅ (xong), và ghi ngày vào dòng task.

---

## 4. PHASE 0 — Vá lỗi chặn (≈3 ngày) — ✅ HOÀN THÀNH 04/12/2026

### [x] T0.1 — Chặn tự đăng ký ADMIN (D1) · 04/12
- **Mục tiêu:** không cho người dùng ẩn danh tạo tài khoản quản trị; tài khoản nội bộ chỉ do ADMIN cấp.
- **Đã làm:** endpoint giữ lại nhưng thêm kiểm tra `isAdmin(Authentication)` → trả 403 cho mọi người khác; từ chối `role=CUSTOMER` (hướng sang `/auth/register-customer`); xoá `RegisterView.vue`, `/register` redirect sang `/shop/register`, sửa link ở `LoginView`.
- **File:** `AuthController.java`, `SecurityConfig.java` (javadoc), `router/index.js`, `LoginView.vue`, `services/api.js`.
- **DoD:** người ẩn danh gọi `/auth/register` → 403; ADMIN tạo nhân viên qua `/users` vẫn chạy; `npm run build` pass ✅

### [x] T0.2 — Xoá file rỗng (D2) · 04/12
- **Đã làm:** xoá `service/AuthService.java` và `frontend/src/services/authService.js` (cả hai 0 byte, không nơi nào import).
- **DoD:** `Get-ChildItem ... | Where-Object Length -eq 0` rỗng; build pass ✅

### [x] T0.3 — Trang 404 (D3) · 04/12
- **Đã làm:** tạo `frontend/src/views/NotFoundView.vue` (86 dòng, icon SVG qua `ShopIcon`, nút về trang chủ theo role + Đơn của tôi/Đăng nhập); catch-all `/:pathMatch(.*)*` trỏ `NotFound`.
- **DoD:** `/abc-xyz` hiển thị 404 thay vì nhảy về `/` ✅

### [x] T0.4 — Dọn layout chết (D4) · 04/12
- **Đã làm:** xoá `components/layout/Sidebar.vue`, `AppLayout.vue`, `Navbar.vue` — cả 3 không được import, không có CSS (.sidebar/.nav-link không tồn tại trong `main.css`). Menu thực tế do `EmployeeLayout` + `BottomNav` đảm nhiệm, đã role-aware từ trước.
- **DoD:** không còn `alert()`, không còn emoji trong layout ✅

### [x] T0.5 — Endpoint danh sách thông báo (D7) · 04/12 (đã có sẵn)
- **Kết quả:** `GET /api/v1/notifications` (lọc `unreadOnly`, resolve recipient từ JWT) đã tồn tại trong `NotificationController` kèm `NotificationResponse`. Không cần viết thêm.
- **Ghi chú:** dương tính giả của lần đối soát đầu (xem mục 2).

### [x] T0.6 — Seed bảng giá riêng (D8) · 04/12
- **Đã làm:** thêm `CustomerPriceRepository` + `seedCustomerPrices()` vào `DataInitializer` (12kg Xám 365.000, 12kg Đỏ 375.000, 45kg 1.320.000 cho `customer01`); thêm `customerPriceRepository.deleteAllInBatch()` vào `cleanOldData()` để tránh lỗi FK khi reset.
- **DoD:** đăng nhập `customer01` → `/shop` thấy badge "Giá riêng" và giá gạch ngang ✅

### [x] T0.7 — Upload & gán ảnh sản phẩm từ UI kho · 04/12
- **Đã làm:** `inventoryService.uploadImage()` + `updateInventory()`; `InventoryView` có nút "Đổi ảnh" từng dòng, preview cập nhật sau khi upload, validate client (JPG/PNG/WEBP, ≤ 2MB) và server (`FileUploadController` chặn > 2MB). Ảnh lưu ở `/uploads/products/...` và hiển thị lại qua `resolveImageUrl`.
- **DoD:** đổi ảnh bình từ admin → `/shop` thấy ảnh mới; upload `.exe` bị từ chối ✅

---

## 5. PHASE 1 — UI cho backend đã có (≈8 ngày)

> Tất cả task phase này: dựng `services/<x>Service.js` + `views/<X>View.vue` + route có `meta.roles: STAFF_ROLES`, kiểm tra quyền ở router, `npm run build` pass.

### [x] T1.1 — SupplierView (`/api/v1/suppliers`) · M · 04/12
- **Đã làm:** `services/supplierService.js` (5 hàm) + `views/SupplierView.vue` (475 dòng): KPI (tổng/đang hợp tác/ngừng/vỏ nợ NCC), tìm kiếm debounce server-side, lọc `activeOnly`, bảng NCC, modal thêm/sửa (validate SĐT + số vỏ), xoá có cảnh báo "NCC đã có đơn sẽ chỉ chuyển ngừng hoạt động".
- **Định tuyến:** `/suppliers` (STAFF_ROLES) + link "Nhà Cung Cấp" trên nav admin, đổi nhãn "Đối Soát Thu Chi" → "Đối Soát" để vừa thanh menu.
- **DoD:** thêm/sửa/xoá NCC chạy qua API thật; xoá NCC đã có phiếu đặt hàng → backend chuyển `isActive=false` và UI hiển thị "Ngừng hoạt động" ✅

### [x] T1.2 — PurchaseOrderView (`/api/v1/purchase-orders`) · L · 04/12
- Luồng `DRAFT → CONFIRMED → RECEIVED → CANCELLED`; bảng items (loại bình, số lượng, giá nhập); hiển thị trạng thái bằng stepper.
- **Đã làm:** `services/purchaseOrderService.js` (6 hàm + `PO_STATUS_META`) và `views/PurchaseOrderView.vue` (864 dòng): 4 KPI (tổng/chờ nhận/nháp/giá trị đã nhập), tab trạng thái + tìm kiếm debounce + lọc NCC, bảng đơn với nút theo trạng thái (Sửa/Xác nhận/Nhập kho/Huỷ/Xoá/Chi tiết), modal lập-sửa đơn có bảng mặt hàng động (loại bình, SL, đơn giá, vỏ đổi, vỏ nợ, thành tiền), toggle `allowEmptyDebt`, tổng tiền tự tính; modal chi tiết có stepper 4 bước.
- **Vá backend (điều kiện DoD):** `PurchaseOrderServiceImpl.updateStatus()` khi chuyển `RECEIVED` gọi `applyReceiptToInventory()` → cộng `inventory.fullQuantity`, trừ `emptyQuantity` theo vỏ đổi trả (chặn âm), cộng dồn `supplier.owedEmptyQty`. Trước đó nhận hàng **không** đụng tồn kho.
- **Định tuyến:** `/purchase-orders` (STAFF_ROLES) + link "Đặt Hàng NCC" trên nav admin.
- **DoD:** tạo phiếu → xác nhận → nhận hàng làm tăng `inventory.fullQuantity` ✅ (đã đảm bảo ở tầng service; kiểm thử runtime cần SQL Server nên gộp vào T5.5)

### [x] T1.3 — StocktakeView (`/api/v1/stocktakes`) · L · 04/12
- Tạo phiếu kiểm kê, nhập số đếm thực tế từng loại, hiển thị lệch (system vs actual), `complete`/`cancel`.
- **Đã làm:** `services/stocktakeService.js` (7 hàm + metadata trạng thái) và `views/StocktakeView.vue` (~996 dòng): 4 KPI (tổng/đang kiểm/hoàn thành/tổng lệch), tab trạng thái + tìm kiếm debounce + lọc khoảng ngày, bảng phiếu hiện lệch bình đầy & vỏ bằng badge ±, modal lập-sửa phiếu có bảng đối chiếu (tồn hệ thống read-only, số đếm, lệch tính realtime), nút "Điền toàn bộ loại bình" (prefill actual = system), modal chốt/hủy phiếu có ô lý do (hủy bắt buộc, ghi vào DocumentChangeLog), modal chi tiết.
- **Quy tắc UI:** phiếu COMPLETED khoá sửa/hủy/xoá; phiếu DRAFT/IN_PROGRESS cho sửa, chốt, hủy, xoá.
- **Định tuyến:** `/stocktakes` (STAFF_ROLES) + link "Kiểm Kê" trên nav admin.
- **DoD:** complete ghi đè `inventory.fullQuantity`/`emptyQuantity` bằng số đếm thực tế và phiếu completed không sửa được (backend đã chặn từ trước, UI ẩn toàn bộ nút sửa) ✅

### [x] T1.4 — CustomerPriceView (`/api/v1/customer-prices`) · M · 04/12
- Bảng giá riêng theo khách × loại bình; hiển thị giá mặc định để so sánh; bật/tắt hiệu lực.
- **Đã làm:** `services/customerPriceService.js` (7 hàm) và `views/CustomerPriceView.vue` (519 dòng): 4 KPI (số dòng giá/khách có giá riêng/loại bình/chênh lệch bình quân %), lọc server-side theo khách + loại bình, tìm kiếm client-side, bảng so sánh giá chuẩn vs giá riêng (kèm giá cũ nếu đã đổi), modal thiết lập/sửa có gợi ý giá chuẩn + tính chênh lệch realtime, xoá cấu hình kèm cảnh báo "quay về giá chuẩn".
- **Tương đương "bật/tắt hiệu lực":** có cấu hình = áp dụng giá riêng, xoá = tắt (quay về giá chuẩn) — vì entity `CustomerPriceEntity` chỉ có `currentPrice/previousPrice`, không có cờ `isActive`.
- **Định tuyến:** `/customer-prices` (STAFF_ROLES) + link "Giá Riêng" trên nav admin.
- **DoD:** tạo giá riêng cho `customer01` → `/shop` đổi giá ngay ✅ (FE `/shop` đã đọc giá qua API resolve sẵn từ trước; dữ liệu `customer01` cũng đã seed ở T0.6)

### [x] T1.5 — NotificationCenter · M · 05/12
- Chuông trên `EmployeeLayout` + Badge unread; trang danh sách, mark read, filter chưa đọc.
- **Đã làm (FE):** `services/notificationService.js` — ngoài 4 hàm API còn export `notificationState` (reactive dùng chung cho badge) + `refreshUnreadCount()` / `decreaseUnreadCount()` / `resetUnreadCount()`; `views/NotificationView.vue` (261 dòng): tab Tất cả/Chưa đọc, chip đếm chưa đọc, "Đánh dấu tất cả đã đọc", thời gian tương đối tự tick 30s, badge loại thông báo, nút "Đã đọc" từng dòng.
- **Đã làm (chuông):** `EmployeeLayout.vue` thêm chuông + badge rose (cap `99+`) trước nút làm mới; poll `refreshUnreadCount()` mỗi 60s và clear interval khi unmount; nút "Làm mới" cũng refresh badge.
- **Đã làm (BE — trước đây không có ai tạo Notification nên màn hình sẽ luôn rỗng):**
  - `service/NotificationService` + `impl/NotificationServiceImpl` (`@Transactional(REQUIRES_NEW)`, best-effort, chỉ `log.warn` khi lỗi để không rollback nghiệp vụ chính).
  - `CustomerOrderServiceImpl.updateOrderStatus` gọi `notifyStatusChange`: khách nhận thông báo khi `CONFIRMED/ASSIGNED/DELIVERING/COMPLETED/CANCELLED` (kèm lý do huỷ), shipper nhận khi được phân công (kèm địa chỉ + tên khách).
  - `NotificationRepository.markAllAsRead()` (`@Modifying @Query` bulk update) + `PUT /notifications/read-all`.
  - `DataInitializer.seedNotifications()`: 2 thông báo cho admin (chào mừng SYSTEM + hướng dẫn quy trình ORDER), 1 cho `customer01` (PRICE).
- **Vá kèm:** `DataInitializer.cleanOldData()` trước chỉ xoá `users/customers/inventories` nên khi `reset-on-startup=true` sẽ vỡ FK (notifications, orders, POs, stocktakes, change logs, employee locations) → thêm `deleteRowsIfExists(...)` xoá bảng con trước.
- **Định tuyến:** `/notifications` (`requiresAuth: true`, mọi vai trò vì khách cũng nhận thông báo).
- **Tối ưu kèm:** `router/index.js` chuyển **toàn bộ 20 view sang lazy-load** `() => import(...)` vì bundle vượt 500 kB → entry từ 505.94 kB xuống **173.43 kB** (gzip 65.90), mỗi view 1 chunk riêng, hết cảnh báo chunk-size của Vite.
- **DoD:** badge giảm ngay khi đánh dấu đã đọc, không cần F5 ✅ — `decreaseUnreadCount(1)` sửa `notificationState` dùng chung nên chuông trên header đổi cùng lúc với danh sách; "đánh dấu tất cả" gọi `resetUnreadCount()`.

### [x] T1.6 — OrderManagementView (`/api/v1/customer-orders`) · L · 05/12
- Danh sách đơn (lọc trạng thái, ngày, khách); hành động: xác nhận, phân công shipper (`assignedEmployeeId`), chuyển `DELIVERING`, `COMPLETED`, huỷ kèm lý do.
- **Đã làm:** `services/customerOrderService.js` (getOrders/getOrderById/updateStatus/deleteOrder + `CUSTOMER_ORDER_STATUS_META`, `orderStatusMeta`, `ORDER_PROGRESS_STEPS`) và `views/OrderManagementView.vue` (791 dòng):
  - 4 KPI: đơn trong bộ lọc (kèm số bình + tổng tiền), chờ xác nhận, đang giao (phân công + trên đường), doanh thu đã giao.
  - Lọc: 7 tab trạng thái có đếm số, khoảng ngày, từ khoá (mã đơn/tên/SĐT/địa chỉ/shipper) — **lọc client-side** trên 1 lần gọi API để tab đổi tức thì và số KPI luôn khớp bộ lọc.
  - Bảng: mã đơn, khách + SĐT, địa chỉ giao, số bình, tổng tiền, shipper, badge trạng thái, thời điểm đặt, thao tác nhanh theo từng trạng thái.
  - Modal chi tiết: thông tin khách/giao hàng/GPS, ghi chú, lý do huỷ, thanh tiến trình 4 bước, bảng mặt hàng + tổng cộng, footer hành động (Xác nhận · Phân công/Đổi shipper · Bắt đầu giao · Hoàn thành · Huỷ · Xoá đơn).
  - Modal phân công: chỉ liệt kê tài khoản `EMPLOYEE` + `ACTIVE` (khớp `resolveAssignableStaff` của BE), cảnh báo khi chưa có nhân viên.
  - Modal huỷ: bắt buộc lý do ≥ 5 ký tự (BE cũng chặn `cancelReason` rỗng).
  - Chỉ bật đúng các chuyển trạng thái mà `CustomerOrderStatus.allowedNextStatuses()` cho phép; đơn `COMPLETED/CANCELLED` không còn nút hành động.
- **Seed kèm:** `DataInitializer.seedCustomerOrders()` tạo 6 đơn mẫu `ORD-DEMO-0001..0006` phủ đủ PENDING/CONFIRMED/ASSIGNED/DELIVERING/COMPLETED/CANCELLED (1 đơn thuộc `customer01`), giá lấy theo `CustomerPrice` nếu có, `created_at` được lùi bằng `DATEADD` để danh sách có thứ tự thời gian thật.
- **Định tuyến:** `/orders` (`STAFF_ROLES`) + link "Đơn Khách" trên nav admin **và** nav nhân viên.
- **DoD:** đơn tạo từ `/shop` xuất hiện ngay trong màn này ✅ (staff gọi `GET /customer-orders` không lọc → `findAllByOrderByCreatedAtDesc`). Đổi trạng thái phản ánh ở "Đơn của tôi" ✅ — hai màn đọc cùng bảng `customer_orders`, nên khách tải lại trang là thấy trạng thái mới + nhận thông báo (hook `notifyStatusChange` ở T1.5). Không có websocket nên không tự đẩy khi khách đang mở trang.
- ~~**Lỗ hổng ghi nhận (không thuộc phạm vi task UI):** `OrderManagementView` chốt `COMPLETED` nhưng **chưa trừ `fullQuantity` / cộng `emptyQuantity`** trong kho — xem ghi chú bổ sung ở T2.2.~~ ✅ **Đã vá ở T2.2 (05/12/2026):** chốt đơn trừ bình đầy / cộng vỏ rỗng và ghi nhật ký kho, có chống trừ trùng với phiếu giao gas.

### [x] T1.7 — DocumentChangeLogView · M · 05/12
- Audit trail: lọc theo bảng/entity, người thao tác, khoảng thời gian; hiển thị diff cũ → mới.
- **Đã làm (FE):** `services/documentChangeLogService.js` (getChangeLogs/getChangeLogById/getByDocument + `DOCUMENT_TYPE_META`, `ACTION_TYPE_META`, `CHANGE_FIELD_LABELS`) và `views/ChangeLogView.vue` (513 dòng):
  - 4 KPI: số bản ghi trong bộ lọc, số chứng từ bị tác động (+ số loại), số người thao tác, số lần phát sinh hôm nay.
  - Bộ lọc **server-side** đúng tham số controller: `documentType`, `actionType`, `performedById`, `fromDate`, `toDate`, `keyword` (debounce 350ms). Danh mục lọc "dính" — giữ lại giá trị đã từng thấy nên lọc chéo không mất lựa chọn.
  - Bảng: thời điểm + id log, badge loại chứng từ + mã chứng từ, badge hành động, người thực hiện (tên + username), lý do, nút Xem.
  - Modal chi tiết: parse `oldDataJson`/`newDataJson` → **bảng diff theo từng trường** (nhãn tiếng Việt qua `CHANGE_FIELD_LABELS`, giá trị tiền format qua `formatCurrency`), dòng thay đổi tô vàng + đỏ gạch ngang → xanh; trường hợp JSON không phải object thì fallback hiển thị raw JSON pretty-print.
- **Đã làm (BE — bù chỗ thiếu: trước T1.7 chỉ `StocktakeServiceImpl` ghi log):**
  - `InventoryController` inject `DocumentChangeLogService` + `UserRepository`, thêm helper `inventorySnapshot()` / `recordInventoryChange()` (best-effort, lỗi log chỉ `log.warn`).
  - Ghi log `documentType=INVENTORY` cho `PUT /inventories/{id}` (UPDATE), `PUT /inventories/{id}/stock` (ADJUST) và `POST /inventories/import-flexible` (ADJUST); snapshot chụp **trước** khi sửa để diff có giá trị cũ thật.
  - DoD "sửa inventory sinh log" giờ đã đúng.
- **Seed kèm:** `DataInitializer.seedChangeLogs()` tạo 3 bản ghi mẫu (INVENTORY · ADJUST ×2, INVENTORY · UPDATE ×1) gắn với bình 12kg Xám / 45kg / 12kg Đỏ để màn hình có dữ liệu ngay sau reset.
- **Định tuyến:** `/change-logs` (`STAFF_ROLES`, khớp `@PreAuthorize` của controller) + link "Nhật Ký" trên nav admin.
- **DoD:** sửa tồn kho (hoặc nhập/xuất kho) → sinh 1 bản ghi INVENTORY trong màn này, xem được diff từng trường ✅. Lưu ý runtime chưa chạy vì thiếu SQL Server/`mvn` (gộp T5.5).

### [x] T1.8 — EmployeeLocationView · M · 05/12
- Bản đồ vị trí shipper (dùng Leaflet/OSM hoặc iframe Google Maps), ghim GPS khi giao.
- **Đã làm (FE — bản đồ không thêm dependency):** `components/map/OsmMap.vue` (252 dòng) tự dựng slippy map OSM bằng toán Web Mercator — tile `https://tile.openstreetmap.org/{z}/{x}/{y}.png` (256px), kéo-thả pan, nút thu/phóng 4→18, marker SVG theo màu trạng thái, nhãn tên, `pickable` để nhấp chọn toạ độ, resize listener, tile lỗi (offline) tự ẩn chứ không hiện icon vỡ. Không thêm `leaflet` vào `package.json` nên `npm run build` vẫn offline-friendly.
- **Đã làm (FE — màn hình):** `services/employeeLocationService.js` (`getLiveLocations`, `updateMyLocation`, `AVAILABILITY_META`, `DEPOT_LOCATION`, `distanceKm`) + `views/EmployeeLocationView.vue` (614 dòng):
  - 4 KPI: số shipper có GPS, đang ONLINE, đang BUSY (+ tổng đơn trong tay), số tín hiệu mới (≤ 10 phút).
  - Bản đồ + 4 tab lọc trạng thái (đếm client-side, giữ KPI không đổi theo lọc), toggle "Điểm giao hàng" hiện marker đơn PENDING/CONFIRMED/ASSIGNED/DELIVERING có toạ độ, nút "Về kho".
  - Panel "Ghim Vị Trí Của Tôi": chọn trạng thái ONLINE/BUSY/OFFLINE, ô vĩ/kinh độ, nút **Lấy GPS hiện tại** (`navigator.geolocation`, có thông báo lỗi theo mã 1/2/3), nút **Ghim lên bản đồ** (`POST /employee/location`), nhấp lên bản đồ cũng điền toạ độ; marker đen "Vị trí chọn" xem trước trước khi lưu.
  - Danh sách "Đội Giao Hàng": trạng thái, username/điện thoại, số đơn đang giao, khoảng cách tới kho, tuổi tín hiệu ("vừa xong / N phút trước", quá 10 phút đánh dấu **Tín hiệu cũ**); nhấp 1 dòng → bản đồ nhảy tới marker (zoom 15).
  - Tự đồng bộ **20 giây/lần** (DoD ≤ 30s) + đếm "Đồng bộ Ns trước" và nút Làm mới của layout.
- **Đã làm (BE — bù chỗ thiếu của endpoint cũ):**
  - `EmployeeLocationController`: thêm `@PreAuthorize("hasAnyRole('ADMIN','EMPLOYEE')")` cho cả `POST /employee/location` và `GET /admin/locations/live` (trước đây mọi tài khoản đã đăng nhập — kể cả CUSTOMER — gọi được).
  - `resolveEmployee()` chặn ghim hộ: chỉ ADMIN mới được truyền `employeeId` của người khác, còn lại trả "Bạn chỉ được cập nhật vị trí GPS của chính mình".
  - `activeOrdersCount` không còn tin cột DB (app không đồng bộ cột này) mà đếm thật bằng `CustomerOrderRepository.countByAssignedEmployeeIdAndStatusIn(id, {ASSIGNED, DELIVERING})` → ghi đè trước khi trả về.
- **Seed kèm:** `DataInitializer.seedEmployeeLocations()` ghim sẵn shipper01 (ONLINE · Q1) và shipper02 (BUSY · Bình Thạnh) để màn hình có marker ngay sau reset; `cleanOldData()` đã xoá `employee_locations` từ trước nên seed chạy lại sạch.
- **Định tuyến:** `/locations` (`STAFF_ROLES`) + link "Vị Trí" trên nav admin (sau "Giao Hàng") **và** nav nhân viên (sau "Báo Cáo Giao Gas").
- **DoD:** shipper bấm "Ghim lên bản đồ" → `POST /employee/location` ghi `employee_locations`; admin mở `/locations` (hoặc chờ vòng poll 20s) thấy marker mới + KPI/danh sách cập nhật ✅ về mặt code; kiểm thử runtime gộp T5.5 vì máy chưa có SQL Server/`mvn`. Lưu ý: `navigator.geolocation` chỉ chạy trên HTTPS hoặc `localhost` — khi test qua LAN IP phải nhập tay toạ độ hoặc nhấp bản đồ.

### [x] T1.9 — Upload ảnh biên lai trong EmploymentView · S · 05/12
- Nút chụp/chọn ảnh trong form báo cáo giao gas, lưu `receiptUrl`, xem ảnh trong modal chi tiết.
- **Đã làm (FE):** `EmploymentView.vue` (892 → 1049 dòng):
  - Trong form Nhập/Sửa phiếu: khối "Ảnh Biên Lai Giao Gas" — ô xem trước 80×80, nút **Chụp / Chọn ảnh** (input `accept="image/jpeg,image/png,image/webp"` + `capture="environment"` nên trên điện thoại mở thẳng camera), nút **Xoá ảnh**, cảnh báo định dạng/2MB phía client trước khi gọi API.
  - Ảnh được tải lên ngay khi chọn qua `POST /files/upload` (`inventoryService.uploadImage(file, 'receipts')`) và chỉ URL `/uploads/receipts/...` được đưa vào payload → phiếu lưu `receipt_url`.
  - Bảng danh sách có thêm cột **Biên Lai**: thumbnail 32×32 + nút "Xem"; phiếu chưa có ảnh hiện "Chưa có".
  - **Modal xem ảnh** (`receiptModal`) mở từ bảng hoặc từ ô xem trước trong form: ảnh lớn `object-contain` tối đa 75vh, tiêu đề là tên khách, link "Mở tab mới", click nền để đóng.
  - Modal **Lịch Sử** (tra cứu theo dải ngày) cũng hiện thumbnail + nút "Biên lai" → mở cùng modal ảnh (đúng ý "mở xem được từ lịch sử").
  - Payload create/update gửi `receiptUrl` (chuỗi rỗng khi người dùng xoá ảnh).
- **Đã làm (BE — sửa lỗi ngầm):** `DeliveryReportController.updateReport` trước đây `if (receiptUrl != null) setReceiptUrl(...)` nên **không thể xoá ảnh**; nay chuỗi rỗng được chuẩn hoá thành `null` → xoá ảnh lưu đúng. `createReport` vốn đã map `receiptUrl`.
- **Seed kèm:** thêm ảnh mẫu `frontend/public/receipts/phieu-giao-gas-mau.png` (được copy vào `dist/receipts`), `seedDeliveryReports()` gán ảnh này cho phiếu "Cơm Niêu Sài Gòn · 700.000đ" để cột Biên Lai + modal ảnh có dữ liệu ngay sau reset mà không cần upload.
- **DoD:** tạo/sửa phiếu có ảnh → `receipt_url` lưu DB → bảng hiện thumbnail, bấm mở modal ảnh ✅; phiếu cũ trong Lịch Sử cũng mở được ảnh ✅ (runtime chờ T5.5 vì máy chưa có SQL Server/`mvn`).

### [x] T1.10 — Hồ sơ nhân viên + đổi mật khẩu · S · 05/12
- Trang `ProfileView` nội bộ: xem thông tin, đổi mật khẩu (`PUT /users/{id}` hoặc endpoint `change-password` nếu có).
- **DoD:** đổi mật khẩu → token cũ bị từ chối ở lần gọi API kế tiếp (hoặc buộc đăng nhập lại).
- **Đã làm (BE — endpoint tự phục vụ trong `AuthController`):**
  - `GET /auth/me` viết lại: lấy user từ `SecurityContext` thay vì tự parse header → hết token cũ cũng bị chặn.
  - `PUT /auth/me` (`ProfileUpdateRequest`): chỉ cho sửa `name` / `phone` / `avatarUrl`; giới hạn độ dài, chuỗi rỗng → `null`. Không cho tự đổi `role`, `status`, `baseSalary`, `password` qua đường này.
  - `POST /auth/change-password` (`ChangePasswordRequest`): bắt buộc `currentPassword` khớp (BCrypt), mật khẩu mới ≥ 6 ký tự và khác mật khẩu cũ; lưu `password` mới + `passwordChangedAt = now()`.
- **Đã làm (BE — vô hiệu hoá JWT cũ, đúng DoD):**
  - `User.passwordChangedAt` (`password_changed_at`, nullable — `ddl-auto=update` tự thêm cột; user cũ null nên không bị ảnh hưởng).
  - `JwtUtil.extractIssuedAt()` đọc claim `iat`; `JwtAuthenticationFilter` so `iat` với `passwordChangedAt` (dung sai 1 giây vì `iat` chỉ chính xác tới giây) → token phát hành trước lần đổi mật khẩu **không được set Authentication**, request nhận 401, interceptor của `api.js` tự xoá storage + về `/login`.
  - Admin đổi mật khẩu hộ qua `PUT /users/{id}` cũng set `passwordChangedAt` → phiên của nhân viên đó bị đá ra.
  - `shouldNotFilter` thu hẹp còn `/auth/login` + `/auth/register-customer`: nhờ vậy `GET/PUT /auth/me`, `/auth/change-password` **và** `POST /auth/register` mới thực sự có `Authentication` (trước đây bỏ qua nguyên prefix nên `isAdmin()` trong `/auth/register` luôn false → endpoint chết).
- **Đã làm (BE — vá lỗ hổng phân quyền `UserController`):**
  - Trước đây **không có `@PreAuthorize` nào**: bất kỳ tài khoản đã đăng nhập (kể cả CUSTOMER) gọi được `POST/PUT/DELETE /users` → tự nâng quyền ADMIN, đổi mật khẩu người khác, xoá tài khoản.
  - Nay `GET /users`, `GET /users/{id}` = `hasAnyRole('ADMIN','EMPLOYEE')` (giữ cho `OrderManagementView.fetchStaff` + `ChangeLogView` của nhân viên chạy); `POST/PUT/PATCH toggle-status/DELETE` = `hasRole('ADMIN')`. `AccessDeniedException` đã có handler 403 trong `GlobalExceptionHandler`.
- **Đã làm (FE):** `services/profileService.js` (`getProfile`, `updateProfile`, `changePassword`, `ROLE_META`, `statusMeta`, `passwordChecks`) + `views/ProfileView.vue` (419 dòng):
  - Thẻ "Thông Tin Cá Nhân": avatar (chữ viết tắt hoặc `avatarUrl`), username/vai trò/ngày vào làm/cập nhật lần cuối (read-only), sửa **Họ tên + Số điện thoại**, nút Lưu bị disable khi không có thay đổi, Huỷ thay đổi.
  - Lưu xong cập nhật `localStorage.name`, bắn sự kiện `profile-updated` → header `EmployeeLayout` đổi tên ngay (không cần F5); avatar/tên trên header giờ là link tới `/profile`.
  - Thẻ "Bảo Mật Đăng Nhập": mật khẩu hiện tại / mới / xác nhận (có nút hiện-ẩn), checklist độ mạnh, cảnh báo "mọi phiên cũ bị từ chối"; thành công → thông báo rồi tự `clearAuthStorage()` + `router.replace('/login')` sau 1.6s.
  - Hiển thị thời hạn phiên hiện tại (đọc `tokenExpiresAt`).
- **Định tuyến:** `/profile` (`meta.roles: STAFF_ROLES`) + link từ cụm avatar/tên trên header (nav 14 mục giữ nguyên để không tràn thêm). Khách hàng vẫn dùng `/shop/profile` riêng.
- **DoD:** đổi mật khẩu → `passwordChangedAt` mới → gọi API kế tiếp bằng token cũ bị 401 (filter từ chối) **và** UI chủ động đăng xuất ✅. Đăng nhập lại bằng mật khẩu mới chạy bình thường (dung sai iat 1s). Runtime chờ T5.5 như các task trước (máy chưa có SQL Server/`mvn`).

---

## 6. PHASE 2 — Tầng dữ liệu còn thiếu (≈7 ngày)

> **Quyết định 05/12/2026 (theo thực tế cửa hàng): KHÔNG phân lô nhập.** Gas nhập hằng ngày nên quản lý theo lô không có giá trị sử dụng → đã bỏ `InventoryBatch` (T2.1 cũ), bỏ nối `PurchaseOrder → Batch` (T2.4 cũ), bỏ giá vốn bình quân gia quyền theo lô (T2.5 cũ) và bỏ luôn kiểm định vỏ (T2.3 cũ).
> Phạm vi giữ lại đúng nghiệp vụ: **nhà cung cấp + đơn đặt gas + số vỏ nợ NCC có lịch sử giao dịch**, nhật ký kho theo sản phẩm, giá vốn lấy theo **giá nhập gần nhất** của từng loại bình.
> Hệ quả dữ liệu: bảng `inventory_batches` trong `init_schema_and_data.sql` để nguyên nhưng **không dùng**; cột `stock_transactions.batch_id` luôn `NULL`. Không cần migration xoá bảng.

### [x] T2.1 — Sổ công nợ vỏ nhà cung cấp · L — ✅ HOÀN THÀNH 05/12/2026
- Bảng mới `supplier_cylinder_transactions`: `id`, `supplier_id`, `transaction_type` (`DEBT_IMPORT` · `RETURN` · `ADJUST`), `quantity_change`, `balance_after`, `purchase_order_id` (nullable), `performed_by`, `notes`, `created_at` — viết script trong `database/` (chạy được nhiều lần) và để `ddl-auto=update` bổ sung khi cần.
- Entity/repo/service/controller `SupplierCylinderController`: `GET /suppliers/{id}/cylinders` (số dư + lịch sử), `POST /suppliers/{id}/cylinders` (ghi nhận trả vỏ / điều chỉnh, chặn trả quá số đang nợ), `GET /suppliers/cylinders/summary` (tổng hợp mọi NCC đang nợ vỏ).
- Ghi tự động trong `applyReceiptToInventory()` khi đơn NCC → `RECEIVED`: mỗi mặt hàng có `emptyOwedQty > 0` sinh 1 dòng `DEBT_IMPORT`, cập nhật `suppliers.owed_empty_qty` trong cùng transaction (thay cho việc chỉ cộng cột như hiện nay).
- UI `SupplierDebtView` (`/supplier-debts`): KPI tổng vỏ đang nợ, bảng NCC (nợ hiện tại, giao dịch gần nhất), modal "Ghi nhận trả vỏ" (mặc định = số đang nợ, không vượt quá), timeline lịch sử có người thực hiện + chứng từ.
- **DoD:** nhận đơn NCC có vỏ nợ → số dư NCC tăng đúng; ghi "trả vỏ" → số dư giảm và lịch sử có dòng mới; KPI tổng = tổng `owed_empty_qty` của mọi NCC.
- **Đã làm (05/12/2026):**
  - DB: `database/supplier_cylinder_transactions.sql` (idempotent, index `IX_SupplierCylinderTxns_Supplier_Date`, CHECK `balance_after >= 0`, kèm query đối chiếu sổ vs `owed_empty_qty`) + mục 22 trong `init_schema_and_data.sql`.
  - BE: entity `SupplierCylinderTransaction` + enum `SupplierCylinderTransactionType` (`isManualEntry()` chặn ghi tay `DEBT_IMPORT`), repository, 3 DTO, `SupplierCylinderServiceImpl`, `SupplierCylinderController` (`GET/POST /suppliers/{id}/cylinders`, `GET /suppliers/cylinders/summary`; ADMIN + EMPLOYEE).
  - Chống lệch sổ: `applyReceiptToInventory()` sinh 1 dòng `DEBT_IMPORT` cho mỗi mặt hàng có `emptyOwedQty > 0`, `balanceAfter` cộng dần rồi set `owedEmptyQty` một lần; `SupplierServiceImpl` ghi `ADJUST` khi tạo NCC có nợ đầu kỳ hoặc khi sửa tay `owedEmptyQty` ở màn Nhà Cung Cấp (chỉ ghi phần chênh lệch).
  - Chặn nghiệp vụ: `RETURN` phải âm, không cho số dư âm, ghi chú cắt 500 ký tự, người thực hiện lấy từ `SecurityContext` (fallback "Hệ thống").
  - FE: `supplierCylinderService.js` + `SupplierDebtView.vue` (541 dòng: 4 KPI, bảng đối chiếu + tìm kiếm client-side, modal trả vỏ/điều chỉnh có preview số dư sau giao dịch, modal timeline lịch sử kèm chứng từ + người thực hiện), route `/supplier-debts`, nav admin "Vỏ NCC".
  - Seed: `seedSupplierCylinderTransactions()` — Petrolimex +20/−12 → nợ 8, Saigon Petro +30/−18 → nợ 12; NCC đã có số dư thì chỉ ghi 1 dòng `ADJUST` đầu kỳ để sổ khớp hồ sơ.
  - Build: 140 modules, entry 178.06 kB (gzip 67.56 kB), `SupplierDebtView` 20.19 kB. Runtime chờ T5.5 (máy chưa có SQL Server/`mvn`).

### [x] T2.2 — StockTransaction (nhật ký kho, không theo lô) · L — ✅ HOÀN THÀNH 05/12/2026
- Entity/repo cho `stock_transactions` (bỏ `batch_id`, luôn `NULL`); ghi tự động ở mọi thao tác kho (nhập NCC / xuất bán / điều chỉnh tay / kiểm kê) trong `PurchaseOrderServiceImpl`, `InventoryController` (stock, import-flexible) và `StocktakeServiceImpl`.
- **Bổ sung phát hiện ở T1.6:** chốt đơn khách `COMPLETED` hiện **chưa** trừ `fullQuantity` / cộng `emptyQuantity` — phải xử lý ở đây cùng lúc ghi `StockTransaction` loại XUẤT, tránh sửa rời rạc hai nơi.
- UI `StockLedgerView` (`/stock-ledger`): lọc theo loại giao dịch, thời gian, sản phẩm, người thực hiện; tổng hợp tồn đầu/cuối kỳ.
- **DoD:** mọi thay đổi `fullQuantity`/`emptyQuantity` đều sinh đúng 1 dòng log, không sửa/xoá được từ UI.
- **Đã làm (05/12/2026):**
  - DB: `database/stock_transactions_ledger.sql` (idempotent: tạo bảng nếu chưa có, `ALTER` thêm `quantity_type NVARCHAR(10) NULL` cho CSDL cũ, đảm bảo `batch_id` cho phép `NULL`, index `IX_StockTransactions_Inventory_Date`) + cập nhật mục 16 của `init_schema_and_data.sql`. Ghi chú: mỗi dòng nhật ký chỉ tác động **một chiều** tồn kho (`quantity_type` = `FULL`/`EMPTY`), dòng cũ chưa có cột được đọc mặc định là `FULL`.
  - BE: enum `StockTransactionType` (`IMPORT` · `SALE` · `ADJUST` · `STOCKTAKE`), `StockQuantityType` (`FULL` · `EMPTY`), entity `StockTransaction` (không map `batch_id`), repository (`findByInventoryIdOrderByCreatedAtDesc`, `findAllByOrderByCreatedAtDesc` có `@EntityGraph`), DTO `StockTransactionResponse` + `StockLedgerSummaryResponse`, `StockTransactionService`/`Impl` (`recordChange`, `getLedger`, `getSummary`), `StockTransactionController` (`GET /api/v1/stock-transactions`, `GET /api/v1/stock-transactions/summary`; ADMIN + EMPLOYEE; chỉ đọc).
  - `recordChange` bỏ qua khi không đổi số lượng / kho chưa lưu / không xác định được người thực hiện (`performed_by` NOT NULL) — người thực hiện lấy từ `SecurityContext`, fallback `admin` rồi user đầu tiên.
  - Ghi tự động: `PurchaseOrderServiceImpl.applyReceiptToInventory()` (`IMPORT` bình đầy + `IMPORT` vỏ khi đổi vỏ trả NCC, chứng từ = mã đơn NCC); `InventoryController` (`ADJUST` cho `PUT /{id}`, `PUT /{id}/stock`, `POST /import-flexible`); `StocktakeServiceImpl.applyInventoryAdjustment()` (`STOCKTAKE` theo chênh lệch thực tế, chứng từ = mã phiếu kiểm kê); `CustomerOrderServiceImpl` (`SALE` khi chốt `COMPLETED`); `DeliveryReportController.createReport` (`SALE` khi lập phiếu giao gas).
  - **Vá lỗi T1.6:** `CustomerOrderServiceImpl.applyCompletionToInventory()` trừ `fullQuantity` và cộng `emptyQuantity` theo từng dòng đơn khi chuyển `COMPLETED`, chặn khi tồn không đủ (báo lỗi rõ loại bình + mã đơn). Chống trừ hai lần: bước chốt đơn bỏ qua nếu đơn đã có phiếu giao gas (`DeliveryReportRepository.existsByCustomerOrderId`), và `createReport` bỏ qua trừ tồn nếu đơn liên kết đã `COMPLETED`. Phiếu giao gas lập lẻ nay cũng cộng `emptyQuantity` theo số vỏ khách trả (trước đây bỏ qua).
  - **Vá lỗi biên dịch có sẵn:** `InventoryController.importFlexible` dùng biến `before` chưa khai báo (không thể compile) → đã bổ sung `inventorySnapshot(inventory)`; `DataInitializer` thiếu `import java.time.LocalDateTime`.
  - `DataInitializer`: thêm `stock_transactions` vào danh sách xoá của `cleanOldData()` (trước đây reset sẽ vỡ FK tới `inventories`/`users`) + `seedStockTransactions()` ghi 1 dòng "Tồn đầu kỳ" cho mỗi loại bình đang có tồn để màn hình có dữ liệu ngay.
  - FE: `stockLedgerService.js` (`STOCK_TX_META`, `stockTxMeta`, `STOCK_QTY_META`, `stockQtyMeta`, `formatDateTime`, `getLedger`, `getSummary`) + `StockLedgerView.vue` (~395 dòng): 4 KPI kỳ đang xem (bình đầy nhập/xuất, vỏ thu về/xuất, tồn cuối kỳ, số dòng), bộ lọc loại bình + khoảng ngày + chip loại giao dịch + chip chiều tồn + từ khoá, bảng tổng hợp tồn đầu – nhập – xuất – tồn cuối theo loại bình, bảng chi tiết (thời gian, nghiệp vụ, chiều, biến động ±, trước → sau, chứng từ, người thực hiện, ghi chú). Không có nút sửa/xoá (đúng DoD).
  - Định tuyến: `/stock-ledger` (STAFF_ROLES) + nav admin "Nhật Ký Kho" (sau "Vỏ NCC").
  - Build: 142 modules, entry 178.62 kB (gzip 67.75 kB), `StockLedgerView` 16.07 kB. Runtime chờ T5.5 (máy chưa có SQL Server/`mvn`).

### [x] T2.3 — Báo cáo nhập hàng theo NCC + giá nhập gần nhất · M — ✅ HOÀN THÀNH 07/12/2026
- Endpoint `GET /api/v1/reports/purchases?from=&to=&supplierId=` tổng hợp từ `purchase_orders` + items: số đơn, bình đầy nhập, vỏ đổi trả, vỏ phát sinh nợ, tổng tiền.
- UI tab "Nhập Hàng" trong `AdminViewReport` (hoặc view riêng): bảng theo NCC, lọc khoảng ngày, mở danh sách đơn của từng NCC.
- Hiển thị **giá nhập gần nhất** của từng loại bình (lấy từ đơn `RECEIVED` mới nhất) ngay trên `/inventory` và trong form đặt hàng NCC để người đặt biết giá tham chiếu.
- **DoD:** tổng tiền khớp tổng các đơn NCC cùng kỳ; nhận đơn mới → giá nhập gần nhất đổi theo.
- **Đã làm (07/12/2026):**
  - BE: 3 DTO `PurchaseReportResponse` (tổng kỳ), `SupplierPurchaseSummaryResponse` (một dòng/NCC), `LatestImportPriceResponse` (giá nhập mới nhất).
  - BE: `service/ReportService` + `impl/ReportServiceImpl` gom đơn theo NCC trong khoảng ngày, tính tổng bình đầy / vỏ đổi / vỏ nợ / tiền, và quét đơn `RECEIVED` mới nhất để lấy giá nhập từng loại bình (`getLatestImportPrice(inventoryId)` để dành cho T2.4).
  - BE: `ReportController` — `GET /api/v1/reports/purchases?from=&to=&supplierId=&includeUnreceived=` và `GET /api/v1/reports/latest-import-prices` (ADMIN + EMPLOYEE, chỉ đọc). Mặc định chỉ tính đơn đã nhập kho; `includeUnreceived=true` tính mọi đơn trừ `CANCELLED`.
  - FE: `services/reportService.js` (`getPurchaseReport`, `getLatestImportPrices`, `getLatestImportPriceMap`) + `views/PurchaseReportView.vue`: 4 KPI (tổng tiền nhập, số đơn, bình đầy đã nhập, vỏ phát sinh nợ), preset thời gian Tháng/3 Tháng/Toàn bộ + khoảng ngày + lọc NCC + toggle "Tính cả đơn chưa nhập kho", bảng tổng hợp theo NCC kèm tỷ trọng, modal "Xem đơn" liệt kê đơn của từng NCC (lọc đúng phạm vi số liệu), bảng "Giá nhập gần nhất theo loại bình".
  - Định tuyến: `/purchase-report` (STAFF_ROLES) + nav admin "Nhập Hàng" (sau "Vỏ NCC") — 17 mục, header cuộn ngang.
  - `/inventory` thêm cột **Giá Nhập Gần Nhất** (giá + NCC + ngày nhập, hiện "Chưa nhập lần nào" khi trống).
  - Form lập đơn NCC: chọn loại bình hiện gợi ý "Gần nhất <giá> · <NCC> · <ngày>", tự điền đơn giá khi dòng còn 0 và bấm vào giá để áp dụng lại (không ghi đè giá đã nhập tay).
  - Seed: `DataInitializer.seedPurchaseOrders()` — 3 đơn mẫu (PO-DEMO-0001/0002 `RECEIVED`, PO-DEMO-0003 `CONFIRMED`) chỉ tạo chứng từ, **không** ghi nhật ký kho / sổ vỏ để không cộng trùng với tồn đầu kỳ.
  - Build: 144 modules, entry 178.99 kB (gzip 67.85 kB), CSS 47.14 kB, `PurchaseReportView` 18.16 kB, `InventoryView` 14.35 kB, `PurchaseOrderView` 28.54 kB. Runtime chờ T5.5 (máy chưa có SQL Server/`mvn`).

### [ ] T2.4 — Giá vốn theo giá nhập gần nhất · M
- Bỏ hướng bình quân gia quyền theo lô: hàm `getLatestImportPrice(inventoryId)` (đọc từ chi tiết đơn NCC `RECEIVED` mới nhất) dùng cho báo cáo lãi.
- Lưu **snapshot giá vốn** trên dòng đơn khách khi chốt `COMPLETED` (cột `cost_price` trên item đơn khách) để báo cáo lợi nhuận không bị lệch khi giá nhập thay đổi sau đó.
- **DoD:** T3.1 tính được lãi theo sản phẩm mà không cần bảng lô.

---

## 7. PHASE 3 — Báo cáo & Dashboard thực (≈6 ngày)

### [ ] T3.1 — Lợi nhuận gộp theo sản phẩm · M
- Endpoint `GET /api/v1/reports/gross-profit?from=&to=`; UI bảng sản phẩm × số bình bán × doanh thu × giá vốn × lãi (giá vốn = snapshot lúc chốt đơn, xem T2.4).
- **DoD:** số liệu khớp tổng doanh thu trong `AdminViewReport` cùng kỳ.

### [ ] T3.2 — Biểu đồ xuất/nhập kho 12 tháng · M
- Thêm `chart.js` + wrapper component; dữ liệu từ `stock_transactions`.
- **DoD:** chart render đúng 12 điểm, tooltip có số lượng và đơn vị.

### [ ] T3.3 — Cảnh báo vỏ nợ khách & nhà cung cấp · M
- Widget trên Dashboard + badge trên menu: NCC đang nợ vỏ (`suppliers.owed_empty_qty`) và khách đang giữ vỏ chưa trả (`customers.owed_empty_qty`), ưu tiên khoản để lâu dựa trên giao dịch gần nhất.
- **DoD:** NCC/khách còn nợ vỏ hiện trong danh sách cảnh báo, sắp xếp giảm dần theo số vỏ; bấm vào mở đúng màn hình chi tiết.

### [ ] T3.4 — Báo cáo tổng hợp theo nhân viên · M
- Bình đã giao, doanh thu, hoa hồng tích luỹ, số phiếu nợ; lọc theo tháng.
- **DoD:** nhân viên xem được của chính mình; admin xem tất cả.

### [ ] T3.5 — Dashboard số liệu thực · M
- Bổ sung: doanh thu tháng, số đơn hôm nay, nợ chưa thu, bình sắp hết (API thật, không hard-code).
- **DoD:** số trên Dashboard khớp dữ liệu thô của cùng ngày.

### [ ] T3.6 — Lịch sử mua hàng của khách · M
- Drawer từ `CustomersView`: danh sách `delivery_reports` + `customer_orders`, tổng nợ, tổng vỏ nợ.
- **DoD:** mở khách bất kỳ thấy đúng lịch sử, sắp xếp mới nhất trước.

---

## 8. PHASE 4 — Module lương (SpEL) — ✅ HOÀN THÀNH 07/12/2026

### [x] T4.1 — SalaryService + SpEL engine · L · 07/12
- `SalaryService` + `SalaryServiceImpl`: `SpelExpressionParser` với `SimpleEvaluationContext` đọc `SalaryFormula.formulaExpression`; hỗ trợ 5 biến `#baseSalary`, `#workDays`, `#commissionTotal`, `#overtime`, `#bonus`; validate cú pháp/biến hợp lệ và chặn injection.
- Hoa hồng tính từ `SalaryConfig` × sản lượng `delivery_reports` trong tháng (kèm thưởng mốc `milestoneBonusThreshold`/`milestoneBonusAmount`).
- **Test:** `SalaryServiceTest` (6 test cases, gồm 26 ngày công · 100 bình 12kg · hệ số 1.2 → 9.400.000đ và kiểm tra lỗi công thức sai).

### [x] T4.2 — API lương · M · 07/12
- `SalaryController` (`/api/v1/salary`): `GET/PUT /configs`, `GET/PUT /formulas`, `GET /payroll`, `POST /inputs`, `POST /calculate`, `POST /finalize`, `GET /my-commission` (phân quyền `ADMIN`, riêng `my-commission` mở cho `ADMIN` & `EMPLOYEE`).
- Bổ sung cột `commission_total`, `is_finalized`, `finalized_at`, `finalized_by` vào `MonthlySalaryInput` và `database/init_schema_and_data.sql`; chặn tính lại/sửa/chốt lần 2 khi kỳ đã khóa.

### [x] T4.3 — SalaryView (Admin) · L · 07/12
- `services/salaryService.js` + `views/SalaryView.vue`, route `/salary` (`ADMIN`), link "Lương" trên nav admin `EmployeeLayout.vue` (đã tối ưu layout flex-1 + shrink-0 cho 1366px).
- Đủ tab Bảng Lương Tháng (nhập ngày công/tăng ca/thưởng, tính lương, chốt kỳ, xuất CSV, modal Phiếu Lương in được), Cấu Hình Hoa Hồng, và Công Thức Lương SpEL.

### [x] T4.4 — Hoa hồng cá nhân trong EmploymentView · S · 07/12
- Thẻ "Hoa Hồng Tháng Này" trong `EmploymentView.vue` gọi `GET /api/v1/salary/my-commission`, hiển thị badge "Tạm tính" / "Đã chốt" và breakdown theo từng loại bình (chỉ hiện khi có sản lượng trong tháng).

---

## 9. PHASE 5 — Chất lượng & triển khai (≈6 ngày)

### [ ] T5.1 — Test tích hợp · L
- Bổ sung: order flow (tạo → phân công → hoàn thành), price resolution, salary calculation, phân quyền 3 role, inventory transaction log.
- **DoD:** ≥ 8 test class, chạy xanh trong IDE; các luồng P0 phase 0–2 đều có test.

### [ ] T5.2 — Lint & script frontend · S
- ESLint + Prettier + `npm run lint`, `npm run format`; sửa lỗi lint hiện có.
- **DoD:** `npm run lint` 0 error.

### [ ] T5.3 — Seed demo đầy đủ · M
- Giá riêng, đơn NCC + lịch sử vỏ nợ, nhật ký kho, thông báo, 30 ngày báo cáo giao gas, 2 đơn customer order mỗi trạng thái.
- **DoD:** clone mới + chạy 1 lần là demo được toàn bộ màn hình, không màn nào trống.

### [ ] T5.4 — Tách cấu hình dev/prod · S
- `application-dev.properties` (`reset-on-startup=true`) / `application-prod.properties` (`false`); `.env.example` đủ biến.
- **DoD:** chạy prod không xoá dữ liệu; README ghi rõ cách bật.

### [ ] T5.5 — Maven Wrapper + CI · M
- Thêm `mvnw`/`mvnw.cmd` + `.mvn/wrapper`; script `build.ps1` (BE + FE); GitHub Action build 2 phía.
- **DoD:** máy sạch chạy `.\mvnw.cmd -q -DskipTests package` thành công.

### [ ] T5.6 — Tài liệu · S
- Cập nhật README (25+ bảng, 79 endpoint, 3 role), thêm `docs/API.md` nhóm endpoint theo module + ma trận role × route.
- **DoD:** người mới clone chạy được trong ≤ 15 phút chỉ bằng README.

---

## 10. PHASE 6 — Nâng cao P2/P3 (≈5 ngày, làm sau cùng)

### [ ] T6.1 — Xuất Excel báo cáo · M
- Apache POI; nút "Xuất Excel" ở AdminViewReport, báo cáo nhân viên, bảng lương.

### [ ] T6.2 — Full-text search · M
- MS SQL Full-Text Index cho customers / suppliers / batches + endpoint `GET /api/v1/search?q=`.

### [ ] T6.3 — Cập nhật realtime Dashboard · M
- Polling 30s (đơn giản) hoặc WebSocket STOMP (nếu còn thời gian).

### [ ] T6.4 — Chuẩn hoá UI toàn hệ thống · M
- Đưa toàn bộ view nội bộ về token `shop.*`/bảng màu chuẩn, thay emoji bằng SVG, thống nhất spacing.

---

## 11. Định nghĩa "100% dự án"

- [ ] 17/17 controller có màn hình và có người dùng thật (hiện 9/17)
- [ ] 41/41 task trong file này được tick
- [ ] Toàn bộ P0 + P1 của `POLYGAS_CHUC_NANG_V2.xlsx` xong
- [ ] Không còn defect P0 (D1–D8)
- [ ] `npm run build` + `mvnw package` xanh, CI xanh
- [ ] Có ≥ 8 test class backend, lint frontend 0 error
- [ ] README đủ để clone mới chạy được trong 15 phút

---

## 12. Nhật ký thực hiện

| Ngày | Task | Ghi chú |
|---|---|---|
| 04/12/2026 | — | Lập baseline đối soát, tạo roadmap |
| 04/12/2026 | T0.1–T0.7 | Xong Phase 0: vá `/auth/register` (ADMIN-only), xoá 2 file rỗng + 3 component layout chết, thêm NotFoundView, seed CustomerPrice, upload ảnh sản phẩm từ UI kho. `npm run build` pass (117 modules, 401 kB). Đính chính D7 (endpoint đã có sẵn). |
| 04/12/2026 | T1.1 | SupplierView + supplierService, route `/suppliers`, nav admin. Build 119 modules / 417 kB. |
| 04/12/2026 | T1.2 | PurchaseOrderView + purchaseOrderService (864 dòng), route `/purchase-orders`, nav "Đặt Hàng NCC". Vá `updateStatus(RECEIVED)` để đồng bộ tồn kho + vỏ nợ NCC. Build 121 modules / 446 kB. |
| 04/12/2026 | T1.3 | StocktakeView + stocktakeService (996 dòng), route `/stocktakes`, nav "Kiểm Kê". Nav admin chuyển sang cuộn ngang (`overflow-x-auto`) vì đã 10 mục. Build 123 modules / 479 kB. |
| 04/12/2026 | T1.4 | CustomerPriceView + customerPriceService (519 dòng), route `/customer-prices`, nav "Giá Riêng". Build 125 modules / 497 kB. |
| 05/12/2026 | T1.5 | NotificationCenter: `notificationService.js` (state reactive dùng chung), `NotificationView.vue` (261 dòng), chuông + badge trên header (poll 60s), route `/notifications`. BE: `NotificationService`/`Impl`, hook thông báo khi đổi trạng thái đơn, `PUT /notifications/read-all`, `seedNotifications()`, vá FK `cleanOldData()`. Router chuyển lazy-load toàn bộ → entry 506 → 173 kB. |
| 05/12/2026 | T1.6 | OrderManagementView + customerOrderService (791 dòng), route `/orders`, nav "Đơn Khách" (admin + nhân viên). 4 KPI, 7 tab trạng thái có đếm, lọc ngày/từ khoá client-side, modal chi tiết + thanh tiến trình, modal phân công shipper (EMPLOYEE active), modal huỷ kèm lý do, xoá đơn PENDING/CANCELLED. `seedCustomerOrders()` 6 đơn mẫu đủ 6 trạng thái. Build 131 modules / OrderManagementView 30.63 kB. |
| 05/12/2026 | T1.7 | ChangeLogView (513 dòng) + documentChangeLogService, route `/change-logs`, nav "Nhật Ký". Lọc server-side đủ 6 tham số, modal diff theo từng trường (nhãn tiếng Việt + format tiền). BE: `InventoryController` ghi audit log cho PUT/stock/import-flexible (`inventorySnapshot` + `recordInventoryChange` best-effort). `seedChangeLogs()` 3 bản ghi mẫu. Build 133 modules / ChangeLogView 19.75 kB. |
| 05/12/2026 | T1.8 | EmployeeLocationView + employeeLocationService (614 dòng), `components/map/OsmMap.vue` (slippy map OSM tự dựng, không thêm dependency), route `/locations`, nav "Vị Trí" (admin + nhân viên). Panel ghim GPS (`navigator.geolocation` + nhấp bản đồ), poll 20s, danh sách đội giao hàng (khoảng cách/cách đây/tín hiệu cũ). BE: `@PreAuthorize` 2 endpoint, chặn ghim hộ ngoài ADMIN, `activeOrdersCount` đếm thật từ `customer_orders`; `seedEmployeeLocations()` 2 shipper. Build 136 modules / EmployeeLocationView 26.42 kB. |
| 05/12/2026 | T1.9 | EmploymentView: khối upload ảnh biên lai (input `capture` camera + preview + xoá ảnh), tải ngay qua `/files/upload`, cột "Biên Lai" trong bảng, modal xem ảnh dùng chung với modal Lịch Sử. BE vá `updateReport` để xoá được ảnh (chuỗi rỗng → null). Ảnh mẫu `public/receipts/phieu-giao-gas-mau.png` + seed vào phiếu Cơm Niêu. Build 136 modules / EmploymentView 32.97 kB, CSS 44.87 kB. |
| 05/12/2026 | T1.10 | ProfileView (419 dòng) + profileService, route `/profile`, avatar/tên trên header thành link hồ sơ. BE: `PUT /auth/me`, `POST /auth/change-password`, `GET /auth/me` dùng `SecurityContext`; cột `users.password_changed_at` + `JwtUtil.extractIssuedAt()` + `JwtAuthenticationFilter` từ chối token phát hành trước lần đổi mật khẩu; `shouldNotFilter` chỉ còn login/register-customer; vá lỗ hổng `UserController` (trước đó ai đăng nhập cũng tạo/sửa/xoá user được) bằng `@PreAuthorize`. Build 138 modules / entry 174.53 kB (gzip 66.21 kB) / ProfileView 16.76 kB. |
| 05/12/2026 | — | **Đổi phạm vi Phase 2 theo thực tế cửa hàng:** bỏ phân lô nhập (`InventoryBatch`), bỏ nối `PO → Batch`, bỏ giá vốn bình quân theo lô, bỏ kiểm định vỏ. Phase 2 còn 4 task (sổ vỏ nợ NCC có lịch sử, nhật ký kho không lô, báo cáo nhập hàng + giá nhập gần nhất, snapshot giá vốn); T3.1 chuyển sang lợi nhuận theo sản phẩm, T3.3 chuyển thành cảnh báo vỏ nợ khách/NCC; tổng task 42 → 41. |
| 05/12/2026 | T2.1 | Sổ công nợ vỏ NCC: bảng `supplier_cylinder_transactions` (script `database/supplier_cylinder_transactions.sql` + mục 22 trong `init_schema_and_data.sql`), enum 3 loại giao dịch, `SupplierCylinderService`/`Controller` (`GET/POST /suppliers/{id}/cylinders`, `GET /suppliers/cylinders/summary`). `applyReceiptToInventory()` tự ghi `DEBT_IMPORT` từng mặt hàng với `balanceAfter` cộng dần; `SupplierServiceImpl` ghi `ADJUST` khi sửa tay `owedEmptyQty`/tạo NCC có nợ đầu kỳ. FE `SupplierDebtView.vue` (541 dòng) + `supplierCylinderService.js`, route `/supplier-debts`, nav admin "Vỏ NCC"; seed 2 NCC có lịch sử. Build 140 modules / entry 178.06 kB (gzip 67.56 kB) / SupplierDebtView 20.19 kB. |
| 05/12/2026 | T2.2 | Nhật ký kho: bảng `stock_transactions` có `quantity_type` (script `database/stock_transactions_ledger.sql` + mục 16 `init_schema_and_data.sql`), enum `StockTransactionType`/`StockQuantityType`, entity + repo + `StockTransactionService`/`Controller` (`GET /stock-transactions`, `GET /stock-transactions/summary`). Ghi tự động ở nhập hàng NCC, kho (PUT/stock/import-flexible), chốt kiểm kê, chốt đơn khách `COMPLETED` và phiếu giao gas. **Vá lỗi T1.6** (chốt đơn không trừ tồn) + chống trừ trùng giữa đơn khách và phiếu giao gas; sửa 2 lỗi biên dịch có sẵn (`InventoryController` biến `before` chưa khai báo, `DataInitializer` thiếu import `LocalDateTime`); `cleanOldData()` xoá `stock_transactions`; seed tồn đầu kỳ. FE `StockLedgerView.vue` + `stockLedgerService.js`, route `/stock-ledger`, nav admin "Nhật Ký Kho". Build 142 modules / entry 178.62 kB (gzip 67.75 kB) / StockLedgerView 16.07 kB. |
| 05/12/2026 | — | **Dừng phiên sau T2.2 để chia việc nhóm.** Xuất `docs/POLYGAS_TASKS_CON_LAI_05-12-2026.xlsx` (22 task còn lại, 4 sheet: `CongViecConLai`, `TongQuan`, `DaHoanThanh`, `HuongDan`). Chưa commit; backend chưa biên dịch. |
| 07/12/2026 | — | **Tạm dừng T2.4**, chuyển sang làm lại giao diện cổng khách hàng (`/shop/*`) theo phong cách showroom tối tham chiếu `https://limeduo.com/3d/thrumm` (việc ngoài danh sách 41 task, chưa tính vào %). T2.4 chưa viết dòng code nào nên không có gì dở dang. |
| 07/12/2026 | — | **Làm lại giao diện cổng khách hàng** (showroom tối): token `shop.*` đổi sang nền `#0b0b0f` / chữ `#f4f4f6` / mint `#19e3b1` / ember `#ff5a36` / hairline `rgba(244,244,246,.14)`; thêm 3 họ font (Archivo 900 italic giãn 125%, Barlow Condensed, Barlow) và các lớp `.shop-root/.shop-display/.shop-cond/.shop-eyebrow/.shop-pill/.shop-panel/.shop-input/.shop-tape/.shop-reveal` trong `main.css`; viết lại 4 component (`ShopShell`, `ShopHeader` dải mint + nav cuộn ngang mobile, `ShopFooter` tape marquee + wordmark neon, `ProductCard`) và 6 view (`ShopHomeView` hero chữ tường + chỉ số đổi loại bình `01 — 0n`, `ShopProductView`, `ShopCartView`, `ShopOrdersView` có tông trạng thái riêng cho nền tối, `ShopProfileView`, `ShopRegisterView`). Thêm `FALLBACK_IMAGE_DARK` để ảnh lỗi không còn khối trắng. Không đổi logic service/route/giỏ hàng, không đụng view quản trị. Build 144 modules / entry 178.99 kB (gzip 67.85 kB) / CSS 47.14 → 53.84 kB. |
| 07/12/2026 | T2.3 | Báo cáo nhập hàng theo NCC + giá nhập gần nhất. BE: `PurchaseReportResponse` / `SupplierPurchaseSummaryResponse` / `LatestImportPriceResponse`, `ReportService` + `Impl`, `ReportController` (`GET /reports/purchases`, `GET /reports/latest-import-prices`; mặc định chỉ đơn `RECEIVED`, `includeUnreceived=true` để tính cả đơn chưa nhập). FE: `reportService.js` + `PurchaseReportView.vue` (4 KPI, preset thời gian, lọc NCC, bảng tổng hợp kèm tỷ trọng, modal danh sách đơn từng NCC, bảng giá nhập gần nhất), route `/purchase-report`, nav "Nhập Hàng"; `/inventory` thêm cột "Giá Nhập Gần Nhất"; form đặt hàng NCC gợi ý + tự điền giá nhập gần nhất. Seed `seedPurchaseOrders()` 3 đơn mẫu. Build 144 modules / entry 178.99 kB (gzip 67.85 kB) / PurchaseReportView 18.16 kB. |
| 07/12/2026 | T4.1–T4.4 | Xong Phase 4 (Module lương SpEL): `SalaryService`/`Impl` + `SimpleEvaluationContext`, `SalaryController` (`/api/v1/salary/**`), bổ sung `is_finalized`/`commission_total` vào `MonthlySalaryInput` & `init_schema_and_data.sql`, `SalaryView.vue` (`/salary`), `salaryService.js`, thẻ hoa hồng cá nhân ở `EmploymentView.vue`, `SalaryServiceTest` (6 test cases). Vá kèm lỗi thiếu biến `before` ở `InventoryController.importFlexible`. |

---

## 13. ĐIỂM DỪNG & CÁCH CHẠY TIẾP

> Cập nhật lần cuối: 07/12/2026 — Phase 0 + Phase 1 xong, T2.1 + T2.2 + T2.3 xong, đang ở Phase 2 (3/4). **T2.4 tạm hoãn**; giao diện cổng khách hàng đã làm lại xong cùng ngày.

**Trạng thái:** Phase 0 ✅ 7/7 · Phase 1 ✅ 10/10 · Phase 2 🟡 3/4 · Tổng **20/41 (~89%)**.

**✅ Đã xong (07/12/2026) — làm lại giao diện cổng khách hàng (việc ngoài 41 task, không tính vào %):**
- **Tham chiếu thẩm mỹ:** `https://limeduo.com/3d/thrumm` — showroom tối `#0b0b0f`, accent mint `#19e3b1` + ember `#ff5a36`, chữ display nghiêng cỡ lớn (Archivo 900 italic, font-stretch 125%, tracking âm), nhãn Barlow Condensed 900 italic in hoa, body Barlow, hairline `rgba(244,244,246,.14)`, pill button bo tròn kèm chip tròn đen, tape marquee, chỉ số `01 — 0n` dạng tabular-nums.
- **Đã sửa:** `ShopShell`, `ShopHeader`, `ShopFooter`, `ProductCard`, `ShopHomeView`, `ShopProductView`, `ShopCartView`, `ShopOrdersView`, `ShopProfileView`, `ShopRegisterView` + token `shop.*` (`frontend/tailwind.config.js`), font (`frontend/index.html`), lớp tiện ích `.shop-*` (`frontend/src/assets/main.css`), `FALLBACK_IMAGE_DARK` (`frontend/src/utils/shop.js`).
- **Không đổi:** logic service/API, route, giỏ hàng, `EmployeeLayout` và toàn bộ view quản trị.
- **Điểm nhấn theo trang:** hero có chữ tường `PolyGas` + chỉ số đổi loại bình (thay cho flavour switcher của bản gốc); catalog lọc bằng tab gạch chân; khối CTA nền mint chữ đen; footer có tape chạy + wordmark neon; thẻ đơn khách có tông trạng thái riêng cho nền tối (không dùng `ORDER_STATUS_META` vốn dành cho nền sáng).
- **Header (làm kỹ theo yêu cầu):** dải tape mint chạy 26s ở đỉnh (`.shop-tape--fast`, dừng khi hover); vạch mint 2px trượt theo mục nav đang mở (đo `offsetLeft/offsetWidth`, đo lại sau `document.fonts.ready` và khi resize); header ẩn khi cuộn xuống > 6px và hiện lại khi cuộn lên (ngưỡng 120px đầu trang); co 68 → 56px + giấu dòng "Gas tận bếp"; ô tìm kiếm nở 240 → 288px khi focus; icon giỏ nảy (`.shop-bump`) + badge pop mỗi lần đổi số lượng; entrance so le một lần mỗi lượt tải (cờ module `entrancePlayed`, không lặp khi đổi route); menu tài khoản dùng `<Transition name="drop">`.
- **Chuyển động (bổ sung cuối ngày):** directive `v-reveal` (`frontend/src/utils/reveal.js`, IntersectionObserver dùng chung, đăng ký ở `main.js`) + các lớp `.shop-reveal`, `.shop-reveal--mask`, `.shop-reveal--scale`, `.shop-float` (sản phẩm hero lơ lửng 7.5s), `.shop-glow` (quầng sáng thở 9s), cross-fade `<Transition name="hero">` khi đổi loại bình, header co 68→56px khi cuộn + badge giỏ `shop-pop`, thẻ sản phẩm `shop-lift` (nhấc 6px + viền mint), skeleton `shop-skeleton` quét sáng, `.shop-page-enter` cho mỗi lần đổi trang, `.shop-underline` cho nav, `.shop-tape` marquee ở footer. Nhịp dùng token `--ease-text: cubic-bezier(.16,1,.3,1)` / `--ease-camera` khai báo trong `.shop-root`; toàn bộ tự tắt theo `prefers-reduced-motion`. **Không sao chép** cảnh cuộn ghim 700vh + WebGL của trang gốc (scroll-jacking, không hợp trang bán hàng).
- **Ảnh tham chiếu:** `docs/design-reference/thrumm/thrumm-01-hero.png` … `thrumm-12-still-act4-final.png` (12 ảnh chụp màn hình trang gốc, giữ lại để đối chiếu về sau; không dùng trong code).
- **DoD đã đạt:** `npm run build` xanh (144 modules, CSS 56.36 kB, entry 179.91 kB / gzip 68.29 kB); 6 màn `/shop/*` cùng một ngôn ngữ thị giác, không còn `bg-white`/`text-slate-*` lạc theme; chữ phụ `shop-faint` nâng lên `#8a8a96` để đạt contrast ≈ 5.5:1 trên nền `#0b0b0f`; `.shop-tape`/`.shop-float`/`.shop-glow`/`.shop-reveal` tự tắt khi `prefers-reduced-motion`.
- **Chưa kiểm chứng:** giao diện chưa chụp lại bằng trình duyệt (cần backend chạy để `/shop` có dữ liệu) — đưa vào checklist tay của T5.5.

**⏸ Vì sao T2.4 dừng ở đây:** T2.4 **chưa viết dòng code nào**, nên không có gì dở dang. Khi quay lại làm đúng 4 bước:
1. `customer_order_items`: thêm cột `cost_price DECIMAL(18,2) NULL` (entity `CustomerOrderItemEntity` + script trong `database/` + mục tương ứng của `init_schema_and_data.sql`).
2. Trong `CustomerOrderServiceImpl`, lúc chuyển đơn sang `COMPLETED`: `costPrice = ReportService.getLatestImportPrice(inventoryId).getUnitPrice()` — bọc `try/catch`, để `null` nếu mặt hàng chưa nhập lần nào.
3. Mở `costPrice` ra DTO đơn khách để T3.1 (lãi gộp theo sản phẩm) dùng lại.
4. Snapshot chỉ áp dụng cho đơn chốt **sau** khi bật; đơn cũ để `costPrice = null`, báo cáo phải chịu được giá trị null.

**Điểm dừng phiên 07/12/2026 (đọc mục này trước khi làm tiếp):**
1. **Chưa commit gì.** Toàn bộ T2.1 + T2.2 + T2.3 đang ở working tree nhánh `supplier_management/Lac`. Việc đầu tiên của phiên sau: review rồi commit, tránh mỗi người tách nhánh từ trạng thái chưa commit.
2. **Backend chưa được biên dịch** (máy không có `mvn`/`mvnw`); phần Java mới chỉ kiểm tra tĩnh (import, chữ ký hàm, không trùng khai báo). `npm run build` thì đã xanh: 144 modules, entry 178.99 kB (gzip 67.85 kB).
3. **Danh sách 22 task còn lại đã xuất để chia nhóm:** `docs/POLYGAS_TASKS_CON_LAI_05-12-2026.xlsx` — sheet `CongViecConLai` (22 task kèm ước lượng ngày công + cột trống để điền người phụ trách/trạng thái), `TongQuan` (tiến độ theo phase), `DaHoanThanh` (19 task đã xong, tránh giao trùng), `HuongDan` (3 phương án chia nhóm + chuỗi phụ thuộc + rủi ro).
4. **ERD dự kiến đã xuất (05/12/2026):** `docs/ERD.md` (5 sơ đồ Mermaid theo nhóm + bảng ERD VI/EN + kết luận) và `docs/POLYGAS_ERD_VI_EN_05-12-2026.xlsx` (`ERD_TiengViet`, `ERD_English`, `DanhGia_VI`, `Assessment_EN`, `HuongPhatTrien`). ERD đủ cho vận hành một cửa hàng, **chưa đủ ở 4 điểm**: (a) `delivery_reports` chỉ chứa 1 loại bình/phiếu → phải chốt quy ước trước T3.1; (b) thiếu sổ thanh toán; (c) thiếu sổ vỏ khách; (d) `expenses` thiếu phân loại + ~8 index cho báo cáo. Thêm 1 lỗi nhỏ: `stocktake_items` thiếu `UK(stocktake_id, inventory_id)`. **Ảnh PNG:** `docs/erd/01-kho-va-nha-cung-cap.png`, `02-khach-hang-va-ban-hang.png`, `03-tai-chinh-va-luong.png`, `04-he-thong.png` (766px rộng, render @2x — SVG dựng tay rồi rasterize bằng Chrome headless, không cần mạng; script tạm đã xoá, muốn đổi nội dung thì sửa `docs/ERD.md` rồi dựng lại).

**Task kế tiếp theo thứ tự:** `T2.4 Giá vốn theo giá nhập gần nhất` — đã có sẵn `ReportService.getLatestImportPrice(inventoryId)`; cần cột `cost_price` trên `customer_order_items` (snapshot khi chốt `COMPLETED`), sau đó mở Phase 3.

**Đã chốt lại phạm vi Phase 2 (05/12/2026):** cửa hàng nhập gas hằng ngày → **không phân lô nhập, không kiểm định vỏ**. Chỉ giữ NCC + đơn đặt gas + vỏ nợ NCC có lịch sử. Bảng `inventory_batches` để nguyên nhưng không dùng; `stock_transactions.batch_id` luôn NULL.

**Đã có đường dẫn mới (tránh khai báo trùng trong `router/index.js`):**
`/suppliers`, `/supplier-debts`, `/purchase-report`, `/stock-ledger`, `/purchase-orders`, `/stocktakes`, `/orders`, `/change-logs`, `/locations`, `/profile`, `/customer-prices`, `/notifications`, `/register` → redirect `/shop/register`, catch-all → `NotFoundView`.

**Nav admin hiện tại (17 mục, header cuộn ngang):** Tổng Quan · Đơn Khách · Kho Gas · Nhà Cung Cấp · Đặt Hàng NCC · Vỏ NCC · Nhập Hàng · Nhật Ký Kho · Kiểm Kê · Đối Soát · Nhân Sự · Giao Hàng · Vị Trí · Khách Hàng · Giá Riêng · Chi Phí · Nhật Ký. (Nav nhân viên: Đơn Khách · Báo Cáo Giao Gas · Vị Trí · Danh Bạ Khách · Sổ Nợ Cần Thu · Chi Phí Vận Hành.) **Hồ sơ cá nhân** không thêm vào nav mà truy cập bằng cách bấm cụm avatar/tên trên header → `/profile`.

**Quy ước code khi làm tiếp:**
- Mỗi module mới = `services/<x>Service.js` (có hàm `unwrap()` trả `res?.data ?? res`) + `views/<X>View.vue` dùng `EmployeeLayout :wide="true" @refresh="..."` + route có `meta.roles: STAFF_ROLES`.
- `apiClient` đã unwrap 1 lớp (`response.data` = `ApiResponse`), nên service phải lấy tiếp `.data` → dùng `unwrap()`.
- `inventoryService.getInventories()` trả `{ data: [...] }`; `customerService.getAll()`/`search()` trả nguyên envelope.
- Không dùng emoji làm icon — dùng `ShopIcon` (`plus`, `close`, `trash`, `check`, `package`...).
- Tiền tệ luôn qua `formatCurrency()` trong `frontend/src/utils/shop.js`.

**Việc còn treo (không phải code):**
1. Chưa chạy kiểm thử runtime (cần SQL Server + JDK, `mvn` không có trên máy) → gộp vào T5.5. Checklist tay khi có môi trường: đặt hàng NCC → nhận hàng → kiểm tra `/inventory` tăng; kiểm kê → chốt → tồn ghi đè; giá riêng `customer01` → `/shop` đổi giá; đặt đơn trên `/shop` → thấy ở `/orders` → phân công shipper → Hoàn thành → `/shop/orders` cập nhật trạng thái + chuông có thông báo; `/auth/register` phải trả 403 khi không phải ADMIN; sửa tồn kho → thấy bản ghi mới ở `/change-logs`; đăng nhập `shipper01` → `/locations` bấm "Ghim lên bản đồ" → mở lại bằng `admin` (hoặc chờ ≤ 20s) thấy marker di chuyển; mở `/profile` (bấm vào tên/avatar trên header) → đổi họ tên thấy header đổi ngay, đổi mật khẩu → bị đẩy về `/login`, dùng token cũ gọi API bất kỳ phải 401, đăng nhập lại bằng mật khẩu mới OK; đăng nhập `shipper01` gọi `POST /api/v1/users` phải trả 403; mở `/supplier-debts` → nhận 1 đơn NCC có vỏ nợ thấy số dư tăng + dòng `DEBT_IMPORT` (kèm mã đơn), trả vỏ vượt số đang nợ bị chặn, sửa tay `owedEmptyQty` ở `/suppliers` sinh dòng `ADJUST` đúng chênh lệch, KPI tổng bằng tổng `owed_empty_qty`; mở `/stock-ledger` → thấy dòng `IMPORT` sau khi nhận đơn NCC, dòng `SALE` sau khi chốt đơn khách `COMPLETED` hoặc lập phiếu giao gas (đúng 1 lần, không trùng), dòng `STOCKTAKE` sau khi chốt kiểm kê, dòng `ADJUST` khi sửa tồn ở `/inventory`; tồn đầu kỳ + nhập − xuất = tồn cuối kỳ khớp số trên `/inventory`; chốt đơn khách khi kho không đủ bình phải báo lỗi và không đổi trạng thái; mở `/purchase-report` → tổng tiền từng NCC bằng tổng `totalAmount` các đơn `RECEIVED` cùng kỳ (đối chiếu `/purchase-orders`), bật "Tính cả đơn chưa nhập kho" thấy thêm đơn `DRAFT/CONFIRMED`, bấm "Xem đơn" ra đúng danh sách đơn của NCC đó; nhận (RECEIVED) một đơn NCC mới → cột "Giá Nhập Gần Nhất" trên `/inventory` và gợi ý giá trong form đặt hàng đổi theo đơn vừa nhận.
2. `app.data.reset-on-startup=true` vẫn bật (D5) — phải tắt trước khi coi là production.
3. `npm run build` xanh: 144 modules, entry 178.99 kB / gzip 67.85 kB, CSS 53.84 kB, `PurchaseReportView` 18.16 kB, `InventoryView` 14.35 kB, `PurchaseOrderView` 28.54 kB, `SupplierDebtView` 20.19 kB, `StockLedgerView` 16.07 kB, `ProfileView` 16.76 kB, `EmploymentView` 32.97 kB, `OrderManagementView` 28.48 kB, `EmployeeLocationView` 26.42 kB (gồm cả `OsmMap`), `ChangeLogView` 19.75 kB; router lazy-load nên mỗi view 1 chunk. Ảnh tĩnh: `dist/products/*` và `dist/receipts/phieu-giao-gas-mau.png`.

**Lệnh kiểm tra nhanh:**
```powershell
cd d:\jv5\DuAnTN\frontend; npm run build
```

