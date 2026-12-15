# ĐẶC TẢ USE CASE HỆ THỐNG POLYGAS ENTERPRISE

> Tài liệu Use Case được thiết kế lại **100% dựa trên mã nguồn hiện có** trên nhánh `fixFull/lac` (đối soát từ 20 REST Controller trong `src/main/java/poly/duantn/controller/`, `SecurityConfig.java` và định tuyến `frontend/src/router/index.js`).

---

## 1. Xác định Tác nhân (Actors)

| # | Tác nhân | Vai trò kỹ thuật (`Role`) | Mô tả trách nhiệm thực tế trong hệ thống |
|---|---|---|---|
| 1 | **Khách vãng lai (Guest)** | Chưa xác thực (`Anonymous`) | Xem trang chủ cửa hàng 3D (`/shop`), xem chi tiết bình gas, quản lý giỏ hàng cục bộ, đăng ký tài khoản khách hàng (`/shop/register`), đăng nhập (`/login`). |
| 2 | **Khách hàng (Customer)** | `CUSTOMER` | Kế thừa quyền xem của Guest; đặt yêu cầu mua gas online, xác nhận/từ chối báo giá, hủy đơn khi chưa phân công, theo dõi trạng thái đơn (`/shop/orders`), cập nhật hồ sơ (`/shop/profile`), xem thông báo. |
| 3 | **Nhân viên / Shipper (Employee)** | `EMPLOYEE` | Vào `/shipper/orders` mặc định; nhận & hoàn thành đơn giao gas kèm thu vỏ (chuẩn, hỏng, vỏ lạ) và upload biên lai, lập phiếu giao gas trực tiếp (`/shipper/delivery-reports`), cập nhật vị trí GPS, xem hoa hồng cá nhân, ghi nhận chi phí, thu công nợ, quản lý khách hàng, kho & đơn nhập NCC. |
| 4 | **Quản trị viên (Admin)** | `ADMIN` | Vào `/dashboard` mặc định; kế thừa quyền vận hành đơn/kho/khách/nợ/chi phí (trừ endpoint riêng của shipper khi hoàn thành đơn được gán & `/api/v1/shipper/delivery-reports`), đồng thời độc quyền: quản lý nhân sự & phân vai trò, khóa/mở tài khoản khách, báo giá & phân công shipper, cấu hình lương SpEL & chốt lương tháng, cấu hình cửa hàng 3D `/shop`. |

> **Phạm vi triển khai thực tế trong code:** Các API vận hành kho (`inventories`, `suppliers`, `supplier-items`, `suppliers/*/cylinders`, `purchase-orders`, `stocktakes`, `customers`, `debts`, `expenses`) hiện đều dùng `@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")` ở backend; riêng phần nhân sự (`/users`), cấu hình hoa hồng/lương (`/salary`), khóa tài khoản khách, và cấu hình giao diện 3D (`/admin/storefront`) khóa chặt `hasRole('ADMIN')`.

---

## 2. Sơ đồ Use Case tổng quát

### 2.1. Sơ đồ Mermaid (xem trực tiếp trong IDE / Markdown Preview)

```mermaid
flowchart LR
    Guest["Khách vãng lai"]
    Cust["Khách hàng (CUSTOMER)"]
    Emp["Nhân viên / Shipper (EMPLOYEE)"]
    Admin["Quản trị viên (ADMIN)"]

    Cust -->|Kế thừa| Guest
    Admin -->|Quản trị mở rộng| Emp

    subgraph A["Nhóm Xác thực & Cá nhân"]
        UC01(["UC-01 Đăng ký tài khoản khách"])
        UC02(["UC-02 Đăng nhập hệ thống"])
        UC03(["UC-03 Quản lý hồ sơ & Đổi mật khẩu"])
        UC04(["UC-04 Quản lý nhân sự & Phân vai trò"])
        UC05(["UC-05 Xem thông báo hệ thống"])
    end

    subgraph B["Nhóm Cổng bán hàng 3D"]
        UC06(["UC-06 Xem gian hàng & Model 3D"])
        UC07(["UC-07 Quản lý giỏ hàng"])
        UC08(["UC-08 Cấu hình Cửa hàng 3D"])
    end

    subgraph C["Nhóm Đơn đặt gas & Giao hàng"]
        UC09(["UC-09 Gửi yêu cầu đặt gas"])
        UC10(["UC-10 Báo giá đơn đặt gas"])
        UC11(["UC-11 Xác nhận / Từ chối báo giá"])
        UC12(["UC-12 Phân công Shipper & Hủy đơn"])
        UC13(["UC-13 Nhận & Hoàn thành đơn kèm thu vỏ"])
        UC14(["UC-14 Lập báo cáo giao gas trực tiếp"])
    end

    subgraph D["Nhóm Khách hàng & Công nợ"]
        UC15(["UC-15 Quản lý khách hàng & GPS"])
        UC16(["UC-16 Khóa / Mở tài khoản khách"])
        UC17(["UC-17 Theo dõi sổ nợ & Thu nợ"])
    end

    subgraph E["Nhóm Kho, NCC & Kiểm kê"]
        UC18(["UC-18 Cấu hình loại bình & Cảnh báo tồn"])
        UC19(["UC-19 Quản lý NCC & Mặt hàng NCC"])
        UC20(["UC-20 Đặt hàng NCC & Nhập kho"])
        UC21(["UC-21 Sổ công nợ vỏ NCC"])
        UC22(["UC-22 Lập & Chốt kiểm kê kho"])
    end

    subgraph F["Nhóm GPS, Chi phí, Lương & Báo cáo"]
        UC23(["UC-23 Cập nhật & Giám sát GPS Shipper"])
        UC24(["UC-24 Ghi nhận chi phí vận hành"])
        UC25(["UC-25 Cấu hình hoa hồng & Công thức lương"])
        UC26(["UC-26 Tính & Chốt bảng lương tháng"])
        UC27(["UC-27 Xem hoa hồng cá nhân"])
        UC28(["UC-28 Xem Dashboard tổng quan"])
    end

    Guest --> UC01
    Guest --> UC02
    Guest --> UC06
    Guest --> UC07

    Cust --> UC03
    Cust --> UC05
    Cust --> UC09
    Cust --> UC11
    Cust --> UC12

    Emp --> UC02
    Emp --> UC03
    Emp --> UC05
    Emp --> UC09
    Emp --> UC13
    Emp --> UC14
    Emp --> UC15
    Emp --> UC17
    Emp --> UC18
    Emp --> UC19
    Emp --> UC20
    Emp --> UC21
    Emp --> UC22
    Emp --> UC23
    Emp --> UC24
    Emp --> UC27

    Admin --> UC04
    Admin --> UC08
    Admin --> UC10
    Admin --> UC12
    Admin --> UC16
    Admin --> UC25
    Admin --> UC26
    Admin --> UC28
```

### 2.2. Mã PlantUML (dùng vẽ sơ đồ UML chuẩn oval/stickman chèn vào báo cáo Word/PDF)

```plantuml
@startuml
left to right direction
skinparam packageStyle rectangle

actor "Khách vãng lai" as Guest
actor "Khách hàng\n(CUSTOMER)" as Customer
actor "Nhân viên / Shipper\n(EMPLOYEE)" as Employee
actor "Quản trị viên\n(ADMIN)" as Admin

Customer --|> Guest
Admin --|> Employee

rectangle "Hệ thống PolyGas Enterprise" {
  package "Xác thực & Tài khoản" {
    usecase "UC-01: Đăng ký tài khoản khách hàng" as UC01
    usecase "UC-02: Đăng nhập & Phân luồng vai trò" as UC02
    usecase "UC-03: Cập nhật hồ sơ & Đổi mật khẩu" as UC03
    usecase "UC-04: Quản lý nhân sự & Phân vai trò" as UC04
    usecase "UC-05: Theo dõi thông báo đơn hàng" as UC05
  }

  package "Cổng bán hàng 3D (/shop)" {
    usecase "UC-06: Xem gian hàng & Model bình gas 3D" as UC06
    usecase "UC-07: Quản lý giỏ hàng" as UC07
    usecase "UC-08: Cấu hình Storefront & Sản phẩm 3D" as UC08
  }

  package "Đơn hàng & Giao nhận" {
    usecase "UC-09: Tạo yêu cầu / Đơn đặt gas" as UC09
    usecase "UC-10: Báo giá đơn đặt gas" as UC10
    usecase "UC-11: Xác nhận / Từ chối báo giá" as UC11
    usecase "UC-12: Phân công Shipper / Hủy đơn" as UC12
    usecase "UC-13: Nhận & Hoàn thành đơn (thu vỏ, biên lai)" as UC13
    usecase "UC-14: Lập báo cáo giao gas trực tiếp" as UC14
  }

  package "Khách hàng & Công nợ" {
    usecase "UC-15: Quản lý danh bạ khách hàng & GPS" as UC15
    usecase "UC-16: Khóa / Mở khóa tài khoản khách" as UC16
    usecase "UC-17: Theo dõi sổ nợ & Thu tiền nợ" as UC17
  }

  package "Kho, Nhà cung cấp & Kiểm kê" {
    usecase "UC-18: Cấu hình tồn kho & Cảnh báo" as UC18
    usecase "UC-19: Quản lý NCC & Mặt hàng NCC" as UC19
    usecase "UC-20: Đặt hàng NCC & Nhập kho" as UC20
    usecase "UC-21: Quản lý sổ công nợ vỏ NCC" as UC21
    usecase "UC-22: Lập & Chốt kiểm kê kho" as UC22
  }

  package "GPS, Tài chính, Lương & Điều hành" {
    usecase "UC-23: Cập nhật & Giám sát vị trí GPS" as UC23
    usecase "UC-24: Ghi nhận chi phí vận hành" as UC24
    usecase "UC-25: Cấu hình hoa hồng & Công thức lương" as UC25
    usecase "UC-26: Tính lương & Chốt bảng lương tháng" as UC26
    usecase "UC-27: Xem hoa hồng cá nhân" as UC27
    usecase "UC-28: Xem Dashboard điều hành" as UC28
  }
}

Guest --> UC01
Guest --> UC02
Guest --> UC06
Guest --> UC07

Customer --> UC03
Customer --> UC05
Customer --> UC09
Customer --> UC11
Customer --> UC12

Employee --> UC02
Employee --> UC03
Employee --> UC05
Employee --> UC09
Employee --> UC13
Employee --> UC14
Employee --> UC15
Employee --> UC17
Employee --> UC18
Employee --> UC19
Employee --> UC20
Employee --> UC21
Employee --> UC22
Employee --> UC23
Employee --> UC24
Employee --> UC27

Admin --> UC04
Admin --> UC08
Admin --> UC10
Admin --> UC12
Admin --> UC16
Admin --> UC25
Admin --> UC26
Admin --> UC28

UC09 ..> UC02 : <<include>>
UC13 ..> UC05 : <<include>>
UC11 ..> UC05 : <<include>>
UC20 ..> UC21 : <<extend>>
@enduml
```

---

## 3. Bảng tổng hợp 28 Use Case đối chiếu hệ thống thực tế

| Mã UC | Tên Use Case | Tác nhân chính | Endpoint Backend tương ứng | Màn hình Frontend |
|---|---|---|---|---|
| **UC-01** | Đăng ký tài khoản Khách hàng | Guest | `POST /api/v1/auth/register-customer`, `POST /api/v1/public/customers/register` | `/shop/register` |
| **UC-02** | Đăng nhập & Điều hướng theo vai trò | Guest, Customer, Employee, Admin | `POST /api/v1/auth/login`, `POST /api/v1/auth/logout`, `GET /api/v1/auth/me` | `/login` |
| **UC-03** | Cập nhật hồ sơ cá nhân & Đổi mật khẩu | Customer, Employee, Admin | `PUT /api/v1/auth/me`, `POST /api/v1/auth/change-password`, `GET/PUT /api/v1/customers/me` | `/profile`, `/shop/profile` |
| **UC-04** | Quản lý tài khoản nhân sự & Phân vai trò | Admin | `GET/POST/PUT/PATCH/DELETE /api/v1/users/**`, `POST /api/v1/auth/register` | `/users` |
| **UC-05** | Xem & Đánh dấu đã đọc thông báo | Customer, Employee, Admin | `GET /api/v1/notifications`, `/unread-count`, `PUT /{id}/read`, `/read-all` | `/notifications` |
| **UC-06** | Xem gian hàng & Mô hình bình gas 3D | Guest, Customer | `GET /api/v1/public/catalog/**`, `GET /api/v1/public/storefront` | `/shop`, `/shop/product/:id` |
| **UC-07** | Quản lý giỏ hàng đặt gas | Guest, Customer | Xử lý giỏ hàng client + đồng bộ giá từ catalog | `/shop/cart` |
| **UC-08** | Cấu hình Storefront & Sản phẩm lên 3D | Admin | `PUT /api/v1/admin/storefront`, `POST /api/v1/files/upload` | `/storefront-settings` |
| **UC-09** | Tạo yêu cầu / Đơn đặt gas | Customer, Employee, Admin | `POST/PUT/GET /api/v1/customer-orders`, `GET /my-orders`, `GET /{id}` | `/shop/cart`, `/shop/orders`, `/orders` |
| **UC-10** | Báo giá đơn đặt gas (`QUOTED`) | Admin (tại màn hình Điều phối) | `POST /api/v1/customer-orders/{id}/quote` | `/orders` |
| **UC-11** | Xác nhận / Từ chối báo giá (`PENDING` / `REJECTED`) | Customer | `POST /api/v1/customer-orders/{id}/confirm`, `POST .../reject` | `/shop/orders` |
| **UC-12** | Phân công Shipper / Hủy hoặc Xóa đơn | Admin (phân công/hủy), Customer (hủy khi chờ) | `PATCH /api/v1/customer-orders/{id}/status`, `DELETE /api/v1/customer-orders/{id}` | `/orders`, `/shop/orders` |
| **UC-13** | Nhận đơn & Hoàn thành giao gas có thu vỏ | Employee (Shipper) | `GET /shipper/orders`, `PUT /{id}/accept`, `PUT /{id}/complete`, `POST /api/v1/files/upload` | `/shipper/orders` |
| **UC-14** | Lập & Xem báo cáo giao gas trực tiếp | Employee (Shipper) | `POST /api/v1/shipper/delivery-reports`, `GET /my-reports`, `GET /{reportId}` | `/shipper/delivery-reports` |
| **UC-15** | Quản lý danh bạ, tọa độ & hạng khách hàng | Employee, Admin | `GET/POST/PUT /api/v1/customers/**`, `GET /search` | `/customers` |
| **UC-16** | Khóa / Mở khóa tài khoản cổng khách | Admin | `PATCH /api/v1/customers/{id}/toggle-account-status` | `/customers` |
| **UC-17** | Theo dõi sổ nợ & Thu tiền nợ từng phần | Employee, Admin | `GET /api/v1/debts`, `POST /api/v1/debts/{reportId}/pay` | `/debts` |
| **UC-18** | Quản lý loại bình tồn kho & Cảnh báo sắp hết | Employee, Admin | `GET/POST/PUT/DELETE /api/v1/inventories/**`, `GET /low-stock` | `/inventory` |
| **UC-19** | Quản lý Nhà cung cấp & Mặt hàng cung ứng | Employee, Admin | `GET/POST/PUT/DELETE /api/v1/suppliers/**`, `/api/v1/supplier-items/**` | `/suppliers` |
| **UC-20** | Tạo, cập nhật & Nhập kho Đơn đặt hàng NCC | Employee, Admin | `GET/POST/PUT/PATCH/DELETE /api/v1/purchase-orders/**` | `/purchase-orders` |
| **UC-21** | Quản lý Sổ công nợ vỏ Nhà cung cấp | Employee, Admin | `GET /api/v1/suppliers/cylinders/summary`, `GET/POST /api/v1/suppliers/{id}/cylinders` | `/supplier-debts` |
| **UC-22** | Lập, Hoàn thành & Hủy Phiếu kiểm kê kho | Employee, Admin | `GET/POST/PUT/PATCH/DELETE /api/v1/stocktakes/**` | `/stocktakes` |
| **UC-23** | Cập nhật vị trí GPS & Giám sát Shipper trực tuyến | Employee (gửi), Admin/Employee (xem) | `POST /api/v1/employee/location`, `GET /api/v1/admin/locations/live` | `/locations` |
| **UC-24** | Ghi nhận & Theo dõi chi phí vận hành ngày | Employee, Admin | `POST /api/v1/expenses`, `GET /api/v1/expenses/daily` | `/expenses` |
| **UC-25** | Cấu hình hoa hồng & Công thức lương SpEL | Admin | `GET/PUT /api/v1/salary/configs`, `GET/PUT /api/v1/salary/formulas` | `/salary` |
| **UC-26** | Nhập công, Tính lương & Chốt bảng lương tháng | Admin | `GET /payroll`, `POST /inputs`, `POST /calculate`, `POST /finalize` | `/salary` |
| **UC-27** | Xem hoa hồng & thu nhập cá nhân | Employee, Admin | `GET /api/v1/salary/my-commission` | `/profile` / `/salary` |
| **UC-28** | Xem Dashboard điều hành tổng quan | Admin | Tổng hợp từ `inventories`, `expenses`, `customer-orders`, `debts`, `customers` | `/dashboard` |

---

## 4. Đặc tả chi tiết các Use Case trọng tâm (đưa vào phần Đặc tả báo cáo)

### UC-01: Đăng ký tài khoản Khách hàng
- **Tác nhân chính:** Khách vãng lai (`Guest`).
- **Mục tiêu:** Khách hàng tự tạo tài khoản cổng mua hàng trực tuyến (không cấp quyền tự đăng ký tài khoản nội bộ).
- **Điều kiện tiên quyết:** Người dùng chưa đăng nhập; tên đăng nhập chưa tồn tại trong bảng `nguoi_dung`.
- **Luồng sự kiện chính:**
  1. Khách hàng mở `/shop/register` (hoặc bị điều hướng từ `/register`), nhập họ tên, tên đăng nhập, mật khẩu, SĐT, địa chỉ.
  2. Hệ thống gọi `POST /api/v1/auth/register-customer`.
  3. Backend kiểm tra hợp lệ dữ liệu (`@Valid`), kiểm tra trùng `ten_dang_nhap`, mã hóa mật khẩu BCrypt, tạo bản ghi `nguoi_dung` với `vai_tro = CUSTOMER` và tạo đồng thời hồ sơ `khach_hang` liên kết `nguoi_dung_id`.
  4. Backend cấp JWT qua HttpOnly Cookie (`access_token`) và frontend chuyển thẳng về `/shop`.
- **Luồng ngoại lệ:**
  - `ten_dang_nhap` đã tồn tại → trả lỗi và yêu cầu chọn tên khác.
  - Khách hàng thử tạo nhân viên nội bộ → chỉ `ADMIN` mới gọi được `POST /api/v1/auth/register` hoặc `/api/v1/users`.

### UC-08: Cấu hình Cửa hàng 3D & Chọn sản phẩm trưng bày
- **Tác nhân chính:** Quản trị viên (`ADMIN`).
- **Mục tiêu:** Quản lý nội dung hiển thị, hình ảnh, thông tin liên hệ và danh sách bình gas xoay 3D trên trang chủ `/shop`.
- **Điều kiện tiên quyết:** Đã đăng nhập với quyền `ADMIN`.
- **Luồng sự kiện chính:**
  1. Admin truy cập `/storefront-settings`. Hệ thống tải cấu hình từ `GET /api/v1/public/storefront` và danh mục tồn kho từ `GET /api/v1/inventories`.
  2. Admin bấm `+ Đưa lên 3D`, `↑` / `↓` sắp xếp thứ tự hoặc `Chọn tất cả` / `Tự động theo kho`.
  3. Giao diện tự động gửi `PUT /api/v1/admin/storefront` cập nhật khóa `products.featuredIds` trong bảng `cau_hinh_cua_hang`.
  4. Admin có thể upload ảnh mới (`POST /api/v1/files/upload`) hoặc sửa nhanh giá/mô tả bình trong kho, sau đó bấm `Lưu thay đổi` cho các trường văn bản/ảnh.
- **Hậu điều kiện:** Trang `/shop` tải dữ liệu mới nhất qua `loadStorefrontContent(true)` và dựng lại mô hình 3D xoay vòng trong `ProductCarousel3D`.

### UC-10 & UC-11: Chu trình Báo giá & Xác nhận đơn hàng trực tuyến
- **Tác nhân chính:** Khách hàng (`CUSTOMER`) và Quản trị viên (`ADMIN`).
- **Mục tiêu:** Đảm bảo minh bạch đơn giá trước khi điều phối giao gas.
- **Điều kiện tiên quyết:** Khách hàng đã gửi đơn hàng (`trang_thai = QUOTE_REQUESTED`).
- **Luồng sự kiện chính:**
  1. **Báo giá (`UC-10`):** Admin mở `/orders`, xem đơn `QUOTE_REQUESTED`, nhập đơn giá từng dòng bình và xác nhận gửi (`POST /api/v1/customer-orders/{id}/quote`).
  2. Hệ thống tính lại `thanh_tien`, `tong_tien`, đổi trạng thái đơn sang `QUOTED` và tạo bản ghi `thong_bao` gửi tới khách hàng.
  3. **Xác nhận (`UC-11`):** Khách hàng mở `/shop/orders`, xem báo giá và chọn **Xác nhận** (`POST /api/v1/customer-orders/{id}/confirm`).
  4. Backend kiểm tra tồn kho bình đầy đủ (`validateStockAvailability`), chuyển đơn sang `PENDING` để chờ phân công shipper.
- **Luồng rẽ nhánh:**
  - Nếu khách bấm **Từ chối** (`POST .../reject`) → đơn chuyển sang `REJECTED`.
  - Nếu tồn kho bình đầy không đủ tại bước xác nhận → báo lỗi, không chuyển sang `PENDING`.

### UC-13: Shipper Nhận đơn & Hoàn thành giao gas kèm thu vỏ
- **Tác nhân chính:** Nhân viên giao hàng (`EMPLOYEE` / Shipper).
- **Mục tiêu:** Cập nhật trạng thái giao thực tế, trừ bình đầy trong kho, hạch toán vỏ thu về (vỏ đạt chuẩn, vỏ hỏng, vỏ lạ) và sinh báo cáo giao hàng.
- **Điều kiện tiên quyết:** Đơn ở trạng thái `ASSIGNED` (hoặc `DELIVERING`) và đúng nhân viên được gán (`nhan_vien_phan_cong_id`).
- **Luồng sự kiện chính:**
  1. Shipper mở `/shipper/orders`, chọn **Nhận đơn** (`PUT /api/v1/customer-orders/{id}/accept`) → chuyển `DELIVERING`.
  2. Khi giao xong, shipper chọn **Hoàn thành đơn**, nhập trạng thái thanh toán (`PAID`, `DEBT`, hoặc `TRANSFER`), số tiền thực nhận và chi tiết vỏ thu về (`shellReturns`). Nếu chọn `TRANSFER`, shipper bắt buộc upload ảnh biên lai (`POST /api/v1/files/upload`).
  3. Hệ thống gọi `PUT /api/v1/customer-orders/{id}/complete`:
     - Trừ `so_binh_day` trong `ton_kho` theo số lượng bán.
     - Cộng vỏ quen đạt chuẩn vào `so_vo_rong` trong `ton_kho`; tách riêng vỏ hỏng (`vo_hu`) và vỏ lạ (`la_vo_la`, kèm `tien_bu_vo_la`) lưu vào bảng `chi_tiet_vo_thu_bao_cao`.
     - Sinh bản ghi `bao_cao_giao_hang` gắn `don_khach_id` và chuyển đơn sang `COMPLETED`.
- **Luồng ngoại lệ:**
  - Chọn `TRANSFER` nhưng thiếu `receiptUrl` → từ chối hoàn thành (`400 Bad Request`).
  - Không phải shipper được phân công hoặc tồn kho bình đầy không đủ → từ chối thao tác.

### UC-17: Theo dõi Sổ nợ & Thu tiền nợ từng phần
- **Tác nhân chính:** Nhân viên / Quản trị viên (`EMPLOYEE`, `ADMIN`).
- **Mục tiêu:** Ghi nhận tiền thu công nợ từ các phiếu giao hàng đang ở trạng thái `DEBT`.
- **Luồng sự kiện chính:**
  1. Người dùng mở `/debts` (`GET /api/v1/debts`) để xem danh sách các phiếu `bao_cao_giao_hang` còn công nợ.
  2. Chọn phiếu cần thu, nhập số tiền thu (`amountPaid > 0`) và ghi chú → gọi `POST /api/v1/debts/{reportId}/pay`.
  3. Backend cộng dồn `thuc_nhan = thuc_nhan + amountPaid` và ghi nối lịch sử thu nợ vào `ghi_chu`.
  4. Khi `thuc_nhan >= tong_tien`, hệ thống tự động đổi `trang_thai_thanh_toan` từ `DEBT` sang `PAID`.

### UC-20 & UC-22: Nhập hàng NCC & Kiểm kê cân chỉnh kho
- **Tác nhân chính:** Quản trị viên / Nhân viên (`ADMIN`, `EMPLOYEE`).
- **Mục tiêu:** Đồng bộ chuẩn xác số lượng bình đầy (`so_binh_day`), vỏ rỗng (`so_vo_rong`) và sổ nợ vỏ NCC (`nha_cung_cap.no_vo`).
- **Luồng nhập hàng (`UC-20`):**
  1. Tạo đơn nhập hàng (`DRAFT`) chọn NCC, loại gas, số lượng, vỏ đổi trả, vỏ nợ → `POST /api/v1/purchase-orders`.
  2. Khi nhận hàng thực tế, chuyển trạng thái đơn sang `RECEIVED` (`PATCH /api/v1/purchase-orders/{id}/status`).
  3. Hệ thống tự động cộng `so_binh_day` vào `ton_kho` (nếu loại bình chưa có thì tự khởi tạo dòng `ton_kho` mới), xử lý chênh lệch vỏ đổi trả và ghi nhận biến động nợ vỏ vào `giao_dich_vo_ncc`.
- **Luồng kiểm kê (`UC-22`):**
  1. Lập phiếu kiểm kê (`POST /api/v1/stocktakes`), nhập số bình đầy thực tế & vỏ rỗng thực tế.
  2. Chốt hoàn thành (`PATCH /api/v1/stocktakes/{id}/complete`): khóa sửa phiếu (`COMPLETED`) và cập nhật số lượng thực tế lên bảng `ton_kho`.

### UC-25 & UC-26: Cấu hình Công thức & Chốt Bảng lương tháng
- **Tác nhân chính:** Quản trị viên (`ADMIN`).
- **Mục tiêu:** Tính lương tổng hợp dựa trên lương cơ bản, ngày công, tăng ca, thưởng, hoa hồng bán hàng và biểu thức SpEL.
- **Luồng sự kiện chính:**
  1. Admin thiết lập hoa hồng/bình & thưởng mốc (`PUT /api/v1/salary/configs`) và công thức SpEL (`PUT /api/v1/salary/formulas`, hỗ trợ biến `#baseSalary`, `#workDays`, `#commissionTotal`, `#overtime`, `#bonus`).
  2. Nhập ngày công, tăng ca, thưởng từng nhân viên theo tháng `YYYY-MM` (`POST /api/v1/salary/inputs`).
  3. Bấm **Tính lương** (`POST /api/v1/salary/calculate`) để hệ thống đánh giá SpEL kết hợp sản lượng hoa hồng từ `bao_cao_giao_hang`.
  4. Bấm **Chốt bảng lương** (`POST /api/v1/salary/finalize`) lưu trạng thái `da_chot = true`, `thoi_gian_chot`, `nguoi_chot`.

---

## 5. Lưu ý kỹ thuật phát hiện khi đối chiếu code (phục vụ rà soát trước khi bảo vệ)

1. **Lệch quyền ở màn hình Báo cáo giao gas (`/shipper/delivery-reports`):** `router/index.js` mở quyền vào trang cho cả `ADMIN` và `EMPLOYEE`, nhưng [DeliveryReportController.java](file:///d:/jv5/DuAnTN/src/main/java/poly/duantn/controller/DeliveryReportController.java#L21) đang đặt `@PreAuthorize("hasAnyRole('EMPLOYEE', 'ROLE_EMPLOYEE')")` nên `ADMIN` vào trang này sẽ bị lỗi `403`.
2. **Validate khách vãng lai ở form tạo báo cáo trực tiếp:** [DeliveryReportsView.vue](file:///d:/jv5/DuAnTN/frontend/src/views/DeliveryReportsView.vue) (bản đang sửa) cho phép nhập tay `customerName` khi bỏ trống `customerId`, nhưng [DeliveryReportRequest.java](file:///d:/jv5/DuAnTN/src/main/java/poly/duantn/dto/DeliveryReportRequest.java#L21-L22) vẫn để `@NotNull` trên `customerId`.
3. **Các controller nội bộ dùng chung `ADMIN` & `EMPLOYEE`:** Phần lớn API kho/NCC/chi phí/sổ nợ hiện mở cho `hasAnyRole('ADMIN', 'EMPLOYEE')` trên backend, trong khi menu giao diện [EmployeeLayout.vue](file:///d:/jv5/DuAnTN/frontend/src/components/layout/EmployeeLayout.vue) điều hướng tách bạch menu Admin và menu Shipper.
