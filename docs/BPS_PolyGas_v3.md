# POLYGAS — ĐẶC TẢ NGHIỆP VỤ TỔNG THỂ (BPS v3.0)

> **Tên tài liệu:** Business Process Specification — PolyGas
> **Phiên bản:** 3.0 (sửa đổi từ bản 2.0 ngày 10/12/2026)
> **Ngày cập nhật:** 10/12/2026
> **Trạng thái:** Bản nghiệp vụ đã chốt phạm vi, sẵn sàng dùng làm căn cứ thiết kế UI/DB/Backend.
> **Đối tượng đọc:** chủ cửa hàng, người phát triển, người kiểm thử.
> **Tài liệu liên quan:** `PHASE_A_BUSINESS_FLOWS.md` (sơ đồ chi tiết), `ERD_v2.md` (mô hình dữ liệu), `PLAN_TONG_THE.md` (lộ trình code).

---

## 0. NHẬT KÝ THAY ĐỔI SO VỚI BẢN 2.0

| # | Nội dung thay đổi | Lý do |
|---|---|---|
| 1 | Chốt **1 công ty – 1 kho vật lý** cho phạm vi hiện tại | Tránh thiết kế đa kho khi chưa cần |
| 2 | Làm rõ **“phiếu giao” = phiếu giao của NCC**, không phải phiếu giao cho khách | Chống nhầm lẫn chứng từ hai chiều |
| 3 | Tách **Phiếu nhận hàng (GRN)** khỏi PO | PO không còn tự cộng tồn |
| 4 | **Vỏ quản lý theo số lượng, theo loại bình**; thêm **tồn “vỏ tạp”** | Khớp nghiệp vụ thực tế |
| 5 | **Vỏ thuộc chủ cửa hàng**; có mua/bán/đặt cọc/mượn cả 2 chiều (khách & NCC) | Khớp nghiệp vụ thực tế |
| 6 | Chốt **giá vốn bình quân gia quyền**; lợi nhuận = doanh thu − giá vốn − chi phí | Đơn giản, phù hợp cửa hàng |
| 7 | Ghi nhận **nhật ký kho (`nhat_ky_kho`) là bắt buộc** cho mọi biến động | Truy vết, giải trình kiểm kê |
| 8 | **Một đường hoàn thành đơn duy nhất** (qua xác nhận giao hàng) | Xóa tình trạng 2 đường cho kết quả lệch |
| 9 | Tách bạch **COD shipper giữ ≠ tiền đã về quỹ** | Kiểm soát dòng tiền |
| 10 | Bổ sung **hóa đơn NCC + hướng kê khai thuế** (phase sau) | Yêu cầu kế toán |
| 11 | Giữ **2 chế độ phân quyền Đơn giản / Nâng cao** | Phù hợp nhiều quy mô |

---

## 1. TỔNG QUAN NGHIỆP VỤ

### 1.1. Mục tiêu vận hành
Đảm bảo gas được **mua đúng – nhập đủ – bán đúng giá – giao đúng – thu đủ tiền – quản lý vỏ chặt**, đồng thời mọi biến động kho, tiền, công nợ đều **truy vết được** và **không ghi nhận trùng**.

### 1.2. Ba luồng phải quản lý đồng thời

| Luồng | Nội dung | Ví dụ dữ liệu |
|---|---|---|
| **Hàng hóa** | Gas (bình đầy) và vỏ bình luân chuyển theo số lượng | nhập 90 bình, xuất 3 bình, thu 2 vỏ |
| **Tiền** | Giá bán, COD, công nợ, thu/chi, quỹ | thu 1.050.000đ, shipper giữ 2.000.000đ |
| **Chứng từ & trạng thái** | PO, GRN, đơn bán, phiếu giao, biên bản, phiếu thu/chi | PO đang giao, GRN đã xác nhận, đơn hoàn thành |

### 1.3. Nguyên tắc bất biến (không được phá vỡ)

1. **PO ≠ Nhập kho.** Đặt hàng không làm tăng tồn; chỉ **phiếu nhận hàng đã xác nhận** mới cộng tồn.
2. **Bàn giao shipper ≠ Giao hàng thành công.** Hàng rời kho chưa đồng nghĩa đã bán.
3. **Tiền COD shipper giữ ≠ Tiền đã về quỹ.** Chỉ ghi quỹ khi có phiếu thu/đối soát.
4. **Doanh thu ≠ Dòng tiền.** Doanh thu ghi khi giao; tiền ghi khi thu/nộp.
5. **Gas ≠ Vỏ.** Gas là hàng bán; vỏ là tài sản luân chuyển, có công nợ riêng.
6. **Một sự kiện chỉ ghi sổ một lần.** Chống ghi trùng bằng mã tham chiếu duy nhất.
7. **Không xóa vết.** Sửa sai bằng giao dịch điều chỉnh/đảo, không xóa chứng từ đã ghi sổ.
8. **Mỗi đối tượng có trạng thái riêng.** Đơn, chuyến, phiếu nhận, thanh toán không dùng chung một trường trạng thái.
9. **Tồn khả dụng ≠ Tồn vật lý.** Phải trừ hàng đã giữ cho đơn.
10. **Mọi biến động tồn/vỏ có nhật ký.** Không sửa thẳng số dư mà không ghi log.

### 1.4. Phạm vi đã chốt

| Chủ đề | Quyết định |
|---|---|
| Tổ chức | 1 công ty duy nhất, 1 kho vật lý (mở rộng đa kho sau) |
| Vỏ | Theo số lượng, theo loại bình công ty kinh doanh |
| Vỏ lạ | Khách bù tiền + cộng dồn tồn “vỏ tạp” (đếm được) |
| Sở hữu vỏ | Thuộc chủ cửa hàng; có mua/bán/đặt cọc/mượn |
| Vỏ với khách | Cả mua đứt và đặt cọc/mượn → có sổ công nợ vỏ khách |
| Vỏ với NCC | Cả nhận kèm đổi/nợ vỏ và trả/bán vỏ lại NCC |
| Giá vốn | Bình quân gia quyền từ giá nhập NCC |
| Hóa đơn | Lưu hóa đơn NCC, liên kết PO/GRN, hướng kê khai thuế |
| Đóng PO | Chờ thầy hướng dẫn; MVP dùng quy tắc tạm (mục 4.5) |

---

## 2. MÔ HÌNH NHÂN SỰ VÀ PHÂN QUYỀN

### 2.1. Mô hình phù hợp quy mô
Hệ thống chỉ xây **một** nền tảng, nhưng cấu hình được cho cửa hàng nhỏ (1–3 người) đến cửa hàng lớn (có kế toán, kho, shipper riêng). Không cố định cứng ai làm gì; quyền gán theo **vai trò + hành động + phạm vi dữ liệu**.

### 2.2. Hai chế độ sử dụng

| Tiêu chí | Đơn giản (mặc định) | Nâng cao |
|---|---|---|
| Vai trò | Chủ/Admin, Nhân viên, Khách | Nhiều vai trò tùy chỉnh |
| Phê duyệt | Không bắt buộc | Theo hạn mức, nhiều cấp |
| Phân quyền | Theo vai trò | Theo permission + data scope |
| Phù hợp | Cửa hàng nhỏ | Cửa hàng lớn/nhiều bộ phận |

### 2.3. Vai trò nền tảng

| Vai trò | Mục đích | Quyền chính (mặc định) |
|---|---|---|
| **Owner/Admin** | Quản trị gốc | Toàn quyền, cấu hình, gán vai trò |
| **Kế toán** | Tiền, công nợ, hóa đơn | Xem/ghi nhận thanh toán, đối soát, báo cáo |
| **Kho** | Mua hàng, nhập/xuất, kiểm kê | Tạo PO/GRN, nhập/xuất, kiểm kê |
| **Bán hàng** | Đơn hàng, báo giá | Tạo/sửa đơn, báo giá, phân công |
| **Shipper** | Giao hàng | Nhận chuyến, xác nhận giao, thu tiền/vỏ |
| **Khách hàng** | Đặt gas | Xem đơn của mình, hủy đơn chờ |

### 2.4. Cách quyền được tính
- **Permission** = một hành động cụ thể, ví dụ `PO_CREATE`, `GRN_CONFIRM`, `ORDER_QUOTE`, `DELIVERY_CONFIRM`, `STOCKTAKE_APPROVE`, `CASH_RECEIPT_CREATE`, `REPORT_VIEW`.
- **Role** = tập permission.
- **Data scope** = phạm vi dữ liệu được thấy: toàn bộ / theo kho / theo nhân viên phụ trách / chỉ của mình.
- Backend **luôn kiểm tra** permission + scope ở API, không tin UI.

### 2.5. Vai trò mẫu

| Nhóm quyền | Owner/Admin | Kế toán | Kho | Bán hàng | Shipper |
|---|---|---|---|---|---|
| Cấu hình hệ thống | ✅ | — | — | — | — |
| PO/GRN | ✅ | xem | ✅ | — | — |
| Kiểm kê | ✅ | — | ✅ | — | — |
| Báo giá/đơn | ✅ | — | — | ✅ | — |
| Xác nhận giao | ✅ | — | — | — | ✅ |
| Thu/chi, công nợ | ✅ | ✅ | — | — | nộp COD |
| Báo cáo | ✅ | ✅ | tồn | đơn | chuyến |

### 2.6. Quy tắc an toàn
- Owner là tài khoản quản trị gốc; không tự xóa chính mình.
- Thay đổi quyền phải ghi **audit log**: ai, khi nào, từ quyền nào sang quyền nào.
- Thu hồi quyền có hiệu lực ngay; JWT cũ bị vô hiệu theo mốc đổi mật khẩu/quyền.
- Hành động nhạy cảm (hủy chứng từ đã ghi sổ, sửa giá, điều chỉnh kho) cần quyền riêng + lý do.

---

## 3. DỮ LIỆU NỀN TẢNG

| Nhóm | Trường/thông tin chính |
|---|---|
| **Loại bình / sản phẩm** | mã, tên loại gas, trọng lượng, đơn vị, giá tham chiếu, ngưỡng tồn, trạng thái |
| **Vỏ bình** | loại bình, phân loại (tốt/hỏng/vỏ tạp), giá vỏ mua/bán/đặt cọc |
| **Kho** | 1 kho mặc định; vị trí/trạng thái tồn (khả dụng, giữ đơn, trên shipper, tại khách, cách ly) |
| **Nhà cung cấp** | mã, tên, liên hệ, mặt hàng cung cấp, giá, công nợ vỏ/tiền |
| **Khách hàng** | mã, tên, liên hệ, địa chỉ, hạn mức công nợ, công nợ vỏ |
| **Giá** | giá mua NCC, giá vốn, giá bán chung, giá riêng khách, giá vỏ |
| **Nhân viên** | vai trò, ca, khu vực, trạng thái |
| **Cấu hình** | ngưỡng cảnh báo, chính sách giá vốn, chế độ phân quyền |

---

## 4. QUY TRÌNH MUA HÀNG TỪ NHÀ CUNG CẤP

### 4.1. Phát sinh nhu cầu mua
Nhu cầu xuất phát từ: tồn dưới ngưỡng, đơn hàng chờ, dự báo, hoặc quyết định của chủ. Hệ thống cảnh báo hàng sắp hết nhưng **không tự tạo PO** khi chưa có người duyệt.

### 4.2. Lấy báo giá và chọn NCC
So sánh tối thiểu: giá, thời gian giao, chính sách đổi vỏ, công nợ, chất lượng. Có thể lưu nhiều báo giá; chọn một để lập PO.

### 4.3. Tạo và duyệt PO
Bước:
1. Tạo PO (nháp) với NCC, ngày, mặt hàng, số lượng, đơn giá, số vỏ dự kiến đổi/trả.
2. Duyệt/gửi NCC.
3. Theo dõi trạng thái đến khi nhận đủ/đóng.

### 4.4. Giao hàng nhiều đợt
Một PO có thể giao **nhiều đợt**. Mỗi đợt:
- Có thể có **phiếu giao của NCC** (số, ngày) — đây là chứng từ NCC phát hành.
- Cửa hàng lập **phiếu nhận hàng (GRN)** tương ứng.
- Hệ thống cộng dồn lượng đã nhận đạt và giữ lượng còn thiếu.

### 4.5. Trạng thái và quy tắc PO

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> CONFIRMED: duyệt / gửi NCC
    DRAFT --> CANCELLED
    CONFIRMED --> PARTIALLY_RECEIVED: nhận một phần
    CONFIRMED --> RECEIVED: nhận đủ 1 lần
    PARTIALLY_RECEIVED --> RECEIVED: cộng đủ
    RECEIVED --> CLOSED: đối soát / hóa đơn
    PARTIALLY_RECEIVED --> CANCELLED: hủy phần còn lại
    CONFIRMED --> CANCELLED
```

Quy tắc:
- **PO không tự cộng tồn** ở bất kỳ trạng thái nào.
- Chỉ chuyển `RECEIVED` khi **tổng lượng đạt của các GRN ≥ lượng đặt**, hoặc người có quyền chốt đóng thiếu.
- **Đóng PO (`CLOSED`)** — *tạm hoãn, chờ thầy hướng dẫn*. Quy tắc tạm cho MVP: đã nhận đủ **và** đã lưu hóa đơn/đối soát công nợ.
- Không sửa số lượng PO sau khi đã có GRN, trừ khi hủy phần chưa nhận.

---

## 5. TIẾP NHẬN HÀNG, KIỂM TRA CHẤT LƯỢNG VÀ NGOẠI LỆ

### 5.1. Quy trình nhận hàng chuẩn

| Bước | Tác nhân | Thao tác | Hệ thống ghi nhận |
|---|---|---|---|
| 1 | NCC | Giao gas + phiếu giao NCC | — |
| 2 | Kho | Mở GRN từ PO, nhập số phiếu giao NCC | GRN `DRAFT` |
| 3 | Kho | Kiểm đếm thực tế | `INSPECTING` |
| 4 | Kho | Phân loại đạt/lỗi/cách ly/thiếu | các trường số lượng |
| 5 | Kho/Quản lý | Duyệt GRN | `CONFIRMED` → **ghi sổ kho 1 lần** |
| 6 | Hệ thống | Cộng tồn đạt, ±vỏ, cập nhật giá vốn, ghi nhật ký | `nhat_ky_kho`, `ton_kho` |
| 7 | Hệ thống | Cập nhật PO một phần/đủ | PO |

### 5.2. Các số lượng bắt buộc phân biệt

| Trường | Ý nghĩa | Có cộng tồn? |
|---|---|---|
| `scheduledQty` | Lượng theo lịch/đặt | Không |
| `receivedQty` | Lượng thực tế NCC giao đến | Không |
| `acceptedQty` | Lượng đạt sau kiểm tra | **Có** (khi GRN xác nhận) |
| `rejectedQty` | Lượng lỗi bị từ chối | Không |
| `quarantinedQty` | Lượng cách ly/chờ quyết định | Không (tồn riêng) |
| `outstandingQty` | Lượng còn thiếu so với đặt | Không |

Ràng buộc: `receivedQty = acceptedQty + rejectedQty + quarantinedQty`; `outstandingQty = scheduledQty − acceptedQty`.

### 5.3. Ma trận xử lý tình huống

| Tình huống | Ghi nhận | Xử lý |
|---|---|---|
| Đủ, không lỗi | accepted = received | Xác nhận, cộng tồn |
| Thiếu | outstanding > 0, PO một phần | Lịch giao bù |
| Thừa | phần thừa vào cách ly/trả | Không cộng tồn, báo NCC |
| Lỗi (van, niêm phong) | rejected > 0 | Biên bản, yêu cầu đổi |
| Sai loại bình | rejected/cách ly | Đổi hoặc trả |
| Thiếu phiếu giao NCC | GRN vẫn lập | Đánh dấu “chờ chứng từ” |

### 5.4. Phiếu nhận hàng và biên bản chênh lệch
- Một PO → nhiều GRN; một GRN → nhiều dòng.
- Mỗi dòng lưu: loại bình, lượng theo lịch/thực nhận/đạt/lỗi/cách ly/thiếu, đơn giá, vỏ đổi trả, vỏ nợ thêm.
- Chênh lệch phải có biên bản hoặc ghi chú lý do.
- GRN đã `CONFIRMED` **không sửa trực tiếp**; sửa sai bằng điều chỉnh.

---

## 6. QUẢN LÝ KHO VÀ TỒN KHO

### 6.1. Phân loại tồn theo trạng thái

| Nhóm | Ý nghĩa |
|---|---|
| Tồn khả dụng | Hàng đạt chất lượng, sẵn bán |
| Hàng giữ cho đơn | Đã xác nhận đơn, chưa giao |
| Hàng trên shipper | Đã bàn giao, chưa giao khách |
| Hàng tại khách | Đã giao, chờ thu hồi vỏ (nếu có) |
| Hàng cách ly | Lỗi/chờ xử lý |
| Vỏ tốt | Vỏ rỗng dùng lại được |
| Vỏ hỏng | Chờ sửa/thanh lý |
| **Vỏ tạp** | Vỏ lạ, đếm số lượng, có giá quy đổi |

### 6.2. Công thức tồn

- **Tồn khả dụng** = tồn đạt tại kho − hàng đã giữ cho đơn.
- **Tồn vật lý** = tồn khả dụng + giữ đơn + trên shipper + cách ly.
- **Giá trị tồn** = Σ(số lượng × giá vốn bình quân).

### 6.3. Nhập, xuất, kiểm kê

| Nghiệp vụ | Luồng chuẩn | Kiểm soát bắt buộc |
|---|---|---|
| **Nhập kho** | GRN đã kiểm tra → duyệt → ghi sổ | Chỉ cộng lượng đạt; chống ghi 2 lần |
| **Xuất bán** | Đơn xác nhận → giữ hàng → picking → bàn giao → xác nhận giao → trừ tồn | Không xuất vượt tồn khả dụng |
| **Trả NCC** | Lập phiếu giao vỏ → trừ vỏ → giảm nợ | Không trả vượt nợ (trừ khi bán đứt) |
| **Kiểm kê** | Tạo phiếu → đếm thực tế → chốt → điều chỉnh | Phiếu đã chốt không sửa; điều chỉnh có log |
| **Điều chuyển** | (chưa dùng vì 1 kho) | — |

### 6.4. Cảnh báo tồn
- Mỗi loại bình có ngưỡng cảnh báo.
- Cảnh báo khi tồn khả dụng ≤ ngưỡng.
- Gợi ý đặt hàng dựa trên mức tiêu thụ gần đây (P2).

### 6.5. Nhật ký kho (bắt buộc)
Mỗi biến động tồn/vỏ phải ghi: loại giao dịch, chiều (+/−), số trước, số sau, mã tham chiếu chứng từ, người thực hiện, thời gian, ghi chú.
**Không có nhật ký = không được coi là đã ghi sổ.**

---

## 7. GIÁ MUA, GIÁ VỐN VÀ ĐỊNH GIÁ

### 7.1. Các khái niệm giá

| Khái niệm | Ý nghĩa |
|---|---|
| Giá mua NCC | Giá trên PO/hóa đơn NCC |
| Chi phí thu mua | Vận chuyển, bốc xếp… phân bổ vào giá vốn |
| **Giá vốn** | Giá bình quân gia quyền để tính lãi |
| Giá bán chung | Giá mặc định theo loại bình |
| Giá riêng khách | Giá thỏa thuận theo khách |
| Giá vỏ | Giá mua/bán/đặt cọc vỏ |

### 7.2. Phương pháp giá vốn (đã chốt)
**Bình quân gia quyền** cập nhật mỗi lần nhập:
`giá vốn mới = (giá trị tồn cũ + giá trị nhập) / (số lượng tồn cũ + số lượng nhập)`.
Khi xuất bán, ghi nhận giá vốn theo giá vốn hiện tại.

### 7.3. Phân bổ chi phí thu mua
Chi phí thu mua được cộng vào giá trị lô nhập trước khi tính lại giá vốn. Nếu chưa tách được, cộng vào chi phí kỳ (MVP).

### 7.4. Giá bán linh hoạt
- Không dùng một giá cứng cho mọi khách.
- Hỗ trợ: giá chung, giá theo nhóm, giá riêng khách.
- Giá được **snapshot** tại thời điểm xác nhận đơn; đổi giá sau đó không làm đổi đơn cũ.

### 7.5. Thứ tự xác định giá đề xuất
1. Giá riêng đang hiệu lực của khách.
2. Giá theo nhóm khách.
3. Giá chung theo loại bình.
4. Nếu dưới giá vốn/ngưỡng lợi nhuận → **cảnh báo**, cần người có quyền duyệt ngoại lệ.

### 7.6. Chốt giá và biên lợi nhuận
Khi đơn chuyển sang xác nhận, chốt giá và tính biên lợi nhuận dự kiến. Ngoại lệ giá thấp phải được ghi nhận người duyệt.

---

## 8. QUY TRÌNH BÁN HÀNG VÀ QUẢN LÝ ĐƠN

### 8.1. Kênh tiếp nhận
Website, điện thoại, nhân viên nhập, bán trực tiếp tại cửa hàng. Tất cả đi vào **cùng một mô hình đơn** và **cùng một đường giao**.

### 8.2. Luồng xử lý đơn

| Bước | Tác nhân | Thao tác | Hệ thống |
|---|---|---|---|
| 1 | Khách/Bán hàng | Tạo đơn / hỏi giá | `QUOTE_REQUESTED` hoặc `PENDING` |
| 2 | Bán hàng | Báo giá | `QUOTED` |
| 3 | Khách | Xác nhận | `PENDING` (giữ tồn) |
| 4 | Điều phối | Phân công shipper/chuyến | `ASSIGNED` |
| 5 | Shipper | Bắt đầu giao | `DELIVERING` |
| 6 | Shipper | Xác nhận giao + tiền + vỏ | `COMPLETED` / `PARTIALLY_DELIVERED` / `FAILED` |

### 8.3. Hủy và sửa đơn

| Thời điểm | Quy tắc |
|---|---|
| Chưa xác nhận | Sửa/hủy tự do theo quyền |
| Đã xác nhận, chưa giao | Hủy được, **nhả tồn đã giữ** |
| Đang giao | Không hủy; xử lý giao thất bại/hoàn hàng |
| Đã giao | Không hủy; lập chứng từ trả hàng/điều chỉnh |

### 8.4. Khách hàng có công nợ
- Có hạn mức công nợ và số dư.
- Vượt hạn mức → chặn hoặc cần duyệt.
- Công nợ tiền và công nợ vỏ là **hai sổ riêng**.

---

## 9. ĐIỀU PHỐI, XUẤT KHO VÀ GIAO HÀNG

### 9.1. Phân biệt các đối tượng

| Đối tượng | Định nghĩa | Quan hệ |
|---|---|---|
| Đơn bán (Sales Order) | Yêu cầu mua của khách | 1 đơn → nhiều lần giao |
| **Chuyến giao** (Delivery Trip) | Một ca/hành trình của shipper | 1 chuyến → nhiều phiếu giao/đơn |
| **Phiếu giao hàng cho khách** (Delivery Note) | Chứng từ giao cụ thể cho 1 đơn/lần giao | thuộc 1 đơn, có thể thuộc 1 chuyến |
| **Phiếu bàn giao shipper** (Handover) | Kho giao hàng + trách nhiệm cho shipper | theo chuyến |
| **Xác nhận giao hàng** (Delivery Confirmation) | Kết quả thực tế + COD + vỏ | theo lần giao |
| **Phiếu giao của NCC** | Chứng từ NCC giao gas cho cửa hàng | thuộc luồng mua hàng |

> **Quy ước:** “phiếu giao” một mình = phiếu giao của NCC. Giao cho khách luôn gọi đủ “phiếu giao hàng cho khách”.

### 9.2. Điều phối shipper
1. Chọn shipper theo khu vực, tải công việc, khả năng vận chuyển.
2. Tạo chuyến, gắn một hoặc nhiều đơn.
3. Gửi nhiệm vụ; lưu người phân công, thời gian, chuyến, đơn.
4. Shipper xác nhận nhận nhiệm vụ.

### 9.3. Kho chuẩn bị hàng (Picking)
Lấy hàng theo đơn, đối chiếu loại bình/số lượng, ghi nhận hàng giữ cho đơn. **Không trừ tồn** ở bước này (chỉ chuyển trạng thái giữ).

### 9.4. Bàn giao hàng cho shipper
- Lập phiếu bàn giao: shipper, chuyến, danh sách đơn, số lượng, vỏ giao kèm.
- Hàng chuyển từ kho khả dụng sang **trên shipper**.
- Shipper chịu trách nhiệm về hàng đã nhận.

### 9.5. Giao hàng thành công
Khi shipper xác nhận giao:
- Trừ tồn hàng đã giao (hoặc chuyển từ “trên shipper” sang đã bán).
- Cộng vỏ thu về (tốt/hỏng/lạ).
- Ghi COD/công nợ, ghi nhật ký kho.
- Chuyển đơn sang `COMPLETED` nếu đủ.

### 9.6. Giao một phần, thất bại
- Giao một phần: ghi lượng đã giao, phần còn lại giữ `PARTIALLY_DELIVERED`, giao bù.
- Thất bại: ghi lý do, **hàng hoàn về kho** (không tự coi là đã bán), đơn `FAILED` → điều phối lại.
- Giao thất bại **không đồng nghĩa** hoàn kho ngay; chỉ hoàn khi shipper bàn giao lại.

### 9.7. Hoàn hàng về kho
Lập phiếu hoàn, cộng lại tồn, ghi nhật ký, đóng phần giao thất bại.

### 9.8. Quy tắc vàng: một đường hoàn thành
**Chỉ xác nhận giao hàng** được trừ tồn, cộng vỏ, ghi COD/công nợ. Mọi thao tác “hoàn thành đơn” khác (kể cả admin) phải đi qua cùng một service hoặc bị chặn nếu chưa có xác nhận giao.

---

## 10. QUẢN LÝ BÌNH GAS VÀ VỎ BÌNH

### 10.1. Tách gas và vỏ

| Đối tượng | Bản chất |
|---|---|
| Gas (bình đầy) | Hàng hóa bán, tính doanh thu/giá vốn |
| Vỏ bình | Tài sản luân chuyển, tính công nợ/đặt cọc |

### 10.2. Luồng vỏ điển hình
`Kho → Shipper → Khách → Shipper → Kho`, kèm nhánh: khách mua đứt, khách bán lại, trả NCC, mua NCC.

### 10.3. Giao đổi bình
Ví dụ: giao 2 bình đầy, dự kiến thu 2 vỏ rỗng. Nếu khách chỉ trả 1 → ghi nợ vỏ khách 1. Nếu khách trả vỏ lạ → quy đổi tiền + cộng vỏ tạp.

### 10.4. Tiền vỏ và đặt cọc
Phân loại rõ:
- **Mua đứt vỏ**: chuyển quyền sở hữu, ghi doanh thu/chi phí.
- **Đặt cọc/mượn vỏ**: không phải doanh thu; theo dõi nghĩa vụ trả.
- **Bán lại vỏ cho khách**: doanh thu vỏ, giảm tồn vỏ.
- **Mua lại vỏ từ khách**: tăng tồn vỏ, chi tiền.

### 10.5. Vỏ tạp
Vỏ không thuộc loại công ty kinh doanh:
- Khách bù tiền theo giá quy đổi.
- Cộng dồn **số lượng** vào tồn `VO_TAP`.
- Có thể bán/thanh lý sau.

### 10.6. Công nợ vỏ
- **Với NCC**: phát sinh khi nhận gas mà chưa trả đủ vỏ; giảm khi trả vỏ; có thể mua/bán vỏ.
- **Với khách**: phát sinh khi cho mượn/đặt cọc; giảm khi khách trả.
- Mọi phát sinh ghi sổ; số dư luôn đối chiếu được từ lịch sử.

---

## 11. THANH TOÁN, COD, ĐỐI SOÁT

### 11.1. Bốn khái niệm tiền

| Khái niệm | Ý nghĩa |
|---|---|
| Số tiền phải thu | Giá trị đơn/khách phải trả |
| Số tiền đã thu | Khách/shipper đã thu |
| Tiền shipper đang giữ | COD chưa nộp quỹ |
| Tiền đã về quỹ | Đã có phiếu thu/đối soát |

### 11.2. Ghi nhận thanh toán
Mỗi lần khách trả → một bản ghi thanh toán (tiền mặt/chuyển khoản/COD), gắn đơn/khách.
Trạng thái: chưa trả, trả một phần, trả đủ, ghi nợ.

### 11.3. Đối soát tiền shipper cuối ca
1. Hệ thống tính COD dự kiến theo các đơn đã giao.
2. Shipper nộp tiền thực tế.
3. Ghi chênh lệch (nếu có), lập phiếu thu.
4. Chỉ khi đối soát xong mới coi tiền đã về quỹ.

### 11.4. Sổ quỹ
Ghi từng phiếu thu/chi theo thời điểm phát sinh, có mã chứng từ, người lập.

### 11.5. Công nợ
- **Khách**: tiền bán chưa thu + vỏ đang mượn.
- **NCC**: tiền hàng chưa trả + vỏ đang nợ.
- Hai loại tiền và vỏ tách riêng.

### 11.6. Quy trình cuối ngày
Đối soát COD → chốt quỹ → đối chiếu tồn/vỏ → khóa sổ ngày (P2).

---

## 12. DOANH THU, GIÁ VỐN, LỢI NHUẬN VÀ BÁO CÁO

### 12.1. Doanh thu và dòng tiền
- **Doanh thu** ghi khi giao hàng thành công (hoặc bán trực tiếp).
- **Dòng tiền** ghi khi thu tiền/nộp quỹ.
- Hai số này không nhất thiết bằng nhau trong kỳ.

### 12.2. Công thức quản trị
- Doanh thu = Σ giá bán × số lượng đã giao (+ doanh thu vỏ nếu bán đứt).
- Giá vốn = Σ giá vốn × số lượng đã xuất.
- Lợi nhuận gộp = Doanh thu − Giá vốn.
- Lợi nhuận ròng = Lợi nhuận gộp − Chi phí vận hành.
- Tồn kho = Σ số lượng × giá vốn bình quân.

### 12.3. Báo cáo
| Nhóm | Chỉ tiêu |
|---|---|
| Bán hàng | doanh thu ngày/tháng, số đơn, theo loại bình, theo shipper |
| Kho | tồn hiện tại, biến động, chênh lệch kiểm kê, cảnh báo |
| Mua hàng | PO đang giao, công nợ NCC, vỏ nợ NCC |
| Tài chính | COD đang giữ, đã nộp, công nợ khách, thu/chi |
| Lợi nhuận | doanh thu − giá vốn − chi phí |

### 12.4. Tách giá gas / vỏ / thuế / đặt cọc
Chi tiết đơn cần tách: giá gas, giá vỏ (nếu bán), thuế (nếu có), đặt cọc vỏ (không tính doanh thu).

---

## 13. TRẠNG THÁI NGHIỆP VỤ VÀ CHUYỂN TRẠNG THÁI

> Không dùng chung một trường trạng thái cho mọi đối tượng. Dưới đây là state machine chuẩn.

### 13.1. PO
`DRAFT → CONFIRMED → PARTIALLY_RECEIVED → RECEIVED → CLOSED`; nhánh `CANCELLED`.

### 13.2. Phiếu nhận hàng (GRN)
`DRAFT → INSPECTING → (PENDING_DISCREPANCY) → CONFIRMED`; nhánh `CANCELLED`.
Chỉ `CONFIRMED` mới ghi sổ kho, và ghi đúng một lần.

### 13.3. Đơn bán (SO)
`QUOTE_REQUESTED → QUOTED → PENDING → ASSIGNED → DELIVERING → COMPLETED`
Nhánh: `PARTIALLY_DELIVERED` (giao bù), `FAILED` (điều phối lại), `REJECTED`, `CANCELLED`.

### 13.4. Phiếu giao hàng cho khách
`DRAFT → HANDED_OVER → DELIVERING → DELIVERED / PARTIAL / FAILED → SETTLED / RETURNED`.

### 13.5. Chuyến giao
`CHO_PHAN_CONG → DA_PHAN_CONG → SHIPPER_XAC_NHAN → DANG_GIAO → KET_THUC`; nhánh `HUY`.

### 13.6. Kiểm kê
`DRAFT → IN_PROGRESS → COMPLETED`; nhánh `CANCELLED`. Phiếu đã `COMPLETED` không sửa.

### 13.7. Thanh toán / công nợ
`UNPAID → PARTIAL → PAID`; `DEBT` khi ghi nợ; đối soát COD: `PENDING → RECONCILED`.

---

## 14. MÔ HÌNH DỮ LIỆU VÀ KẾT NỐI MODULE

> Chi tiết bảng/cột xem `ERD_v2.md`. Dưới đây là quan hệ cốt lõi.

### 14.1. Nhóm bảng
| Nhóm | Bảng chính |
|---|---|
| Người dùng & khách | `nguoi_dung`, `khach_hang`, `thong_bao` |
| Mua hàng | `nha_cung_cap`, `mat_hang_ncc`, `don_nhap_hang`, `chi_tiet_don_nhap`, `phieu_nhan_hang`, `chi_tiet_phieu_nhan` |
| Kho | `ton_kho`, `nhat_ky_kho`, `phieu_kiem_ke`, `chi_tiet_kiem_ke` |
| Bán & giao | `don_dat_khach`, `chi_tiet_don_khach`, `chuyen_giao`, `ban_giao_shipper`, `bao_cao_giao_hang`, `chi_tiet_vo_thu_bao_cao` |
| Vỏ & tài chính | `giao_dich_vo_ncc`, `giao_dich_vo_khach`, `phieu_thu`, `phieu_chi`, `doi_soat_ca`, `chi_phi` |
| Hóa đơn | `hoa_don_ncc`, `chi_tiet_hoa_don_ncc` |
| Lương & cấu hình | `bang_luong_thang`, `cau_hinh_hoa_hong`, `cong_thuc_luong`, `cau_hinh_cua_hang` |

### 14.2. Quan hệ cốt lõi
- 1 PO → nhiều GRN; 1 GRN → nhiều dòng.
- 1 đơn → nhiều lần giao; 1 chuyến → nhiều phiếu giao.
- 1 lần giao → nhiều dòng vỏ thu.
- 1 khách → nhiều giao dịch vỏ; 1 NCC → nhiều giao dịch vỏ.

### 14.3. Bảng số dư và bảng lịch sử
- `ton_kho` / `khach_hang.so_vo_dang_no` là **số dư** (đọc nhanh).
- `nhat_ky_kho` / `giao_dich_vo_*` là **lịch sử** (nguồn chân lý).
- Số dư phải luôn tái tạo được từ lịch sử.

### 14.4. Quy tắc transaction & chống trùng
- Xác nhận GRN, xác nhận giao, kiểm kê: bọc trong **một transaction**.
- Dùng mã tham chiếu duy nhất (`GRN-xxxx`, `SO-xxxx`, `KK-xxxx`) để chống ghi 2 lần.
- Cập nhật tồn phải khoá dòng tồn (pessimistic lock) để tránh mất cập nhật.

---

## 15. QUY TẮC KIỂM SOÁT VÀ PHÂN QUYỀN

### 15.1. Danh mục quy tắc nghiệp vụ (BR)

| Mã | Quy tắc |
|---|---|
| BR-001 | Không cộng tồn nếu chưa có GRN `CONFIRMED` |
| BR-002 | Mỗi GRN chỉ ghi sổ kho một lần |
| BR-003 | `received = accepted + rejected + quarantined` |
| BR-004 | Hàng lỗi/cách ly không vào tồn khả dụng |
| BR-005 | Không xuất vượt tồn khả dụng |
| BR-006 | Chỉ xác nhận giao mới trừ tồn/cộng vỏ/ghi COD |
| BR-007 | Không sửa/xóa chứng từ đã ghi sổ; chỉ điều chỉnh |
| BR-008 | Mọi biến động tồn/vỏ phải có nhật ký |
| BR-009 | Trả vỏ NCC không vượt nợ, trừ khi bán đứt phần vượt |
| BR-010 | Vỏ lạ: bù tiền + cộng tồn vỏ tạp |
| BR-011 | Tiền COD chỉ vào quỹ khi có phiếu thu/đối soát |
| BR-012 | Doanh thu ghi khi giao, không ghi khi nhận đơn |
| BR-013 | Giá snapshot tại thời điểm xác nhận đơn |
| BR-014 | Giá dưới giá vốn/ngưỡng cần duyệt ngoại lệ |
| BR-015 | Hủy đơn đã giữ tồn phải nhả tồn |
| BR-016 | Công nợ tiền và công nợ vỏ tách riêng |
| BR-017 | Không xóa tài khoản Owner gốc |
| BR-018 | Hành động nhạy cảm phải ghi audit log |
| BR-019 | Backend kiểm tra permission, không tin UI |
| BR-020 | Một sự kiện chỉ ghi sổ một lần |

### 15.2. Phân quyền RBAC
Role-Based + permission + data scope như mục 2. Hỗ trợ 2 chế độ Đơn giản/Nâng cao.

### 15.3. Nhật ký kiểm toán
Lưu tối thiểu: tạo/sửa/hủy chứng từ, đổi giá, điều chỉnh kho, thay đổi quyền, đăng nhập thất bại.

### 15.4. Bảo mật
- Kiểm tra quyền ở mọi API.
- Không trả dữ liệu ngoài scope.
- Ghi log thay đổi nhạy cảm; không log mật khẩu/token.

---

## 16. TÌNH HUỐNG XUYÊN SUỐT

### 16.1. Đặt 100 bình, giao 2 đợt, có hàng lỗi và thiếu
1. Tạo PO 100 bình, xác nhận NCC.
2. Đợt 1: NCC giao 60 (phiếu giao NCC số 001). Kho kiểm: 56 đạt, 4 lỗi.
   → GRN-001: scheduled 60, received 60, accepted 56, rejected 4, outstanding 0.
   → Cộng tồn +56; 4 bình lỗi cách ly; PO `PARTIALLY_RECEIVED`, còn 44.
3. Đợt 2: NCC giao 35. GRN-002: accepted 35, outstanding 9.
   → Cộng tồn +35; tổng đạt 91; PO còn 9 chưa giao.
4. Kết luận: PO chưa `RECEIVED`; tồn khả dụng +91; 4 lỗi chờ đổi; 9 chưa giao.

### 16.2. Khách nhận một phần, chưa trả đủ tiền
- Đơn 3 bình, shipper giao 2, khách trả tiền 2, còn 1 giao sau.
- Xác nhận giao 1: trừ tồn 2, ghi thu 2, đơn `PARTIALLY_DELIVERED`.
- Giao bù 1: trừ tồn 1, đơn `COMPLETED`.

### 16.3. Giao thất bại và hoàn hàng
- Shipper nhận 2 bình, khách không nhận.
- Xác nhận thất bại → hàng về “trên shipper”; bàn giao lại kho → cộng tồn; đơn `FAILED`.

### 16.4. Khách trả vỏ lạ
- Giao 2 bình đầy, thu 1 vỏ đúng + 1 vỏ lạ.
- Ghi nợ vỏ đúng 1; vỏ lạ: thu tiền bù + cộng tồn `VO_TAP` 1.

---

## 17. KỊCH BẢN KIỂM THỬ NGHIỆP VỤ

| Mã | Kịch bản | Kỳ vọng |
|---|---|---|
| TC-01 | Tạo PO `RECEIVED` trực tiếp | Bị chặn / không cộng tồn |
| TC-02 | GRN xác nhận 2 lần | Chỉ cộng tồn 1 lần |
| TC-03 | Đơn 2 loại bình, chốt đơn | Vỏ cộng đúng 1 lần/loại, tiền không nhân đôi |
| TC-04 | Báo cáo giao trực tiếp | Tồn giảm, vỏ tăng, có nhật ký |
| TC-05 | Admin hoàn thành đơn không qua giao | Bị chặn |
| TC-06 | Giao vượt tồn khả dụng | Bị chặn |
| TC-07 | Trả vỏ NCC vượt nợ | Bị chặn hoặc bán đứt phần vượt |
| TC-08 | Kiểm kê chênh lệch | Điều chỉnh + nhật ký |
| TC-09 | 2 shipper chốt cùng lúc | Không mất cập nhật, tồn không âm |
| TC-10 | Khách trả vỏ lạ | Cộng vỏ tạp + tiền bù |
| TC-11 | Hủy đơn đã giữ tồn | Nhả tồn đúng |
| TC-12 | COD cuối ca lệch | Ghi chênh lệch, chưa về quỹ |

---

## 18. PHẠM VI TRIỂN KHAI VÀ LỘ TRÌNH

> Chi tiết task/ước lượng xem `PLAN_TONG_THE.md`.

| Giai đoạn | Phạm vi | Kết quả |
|---|---|---|
| **Phase 0** | Sửa lỗi P0 (cộng trùng vỏ, báo cáo giao, PO bypass, 2 đường hoàn thành, lock) | Số liệu đúng |
| **Phase 1** | Nhật ký kho | Truy vết đầy đủ |
| **Phase 2** | GRN + mua hàng nhiều đợt | Nhập kho chuẩn |
| **Phase 3** | Giao hàng + COD + đối soát | Bán/giao/tiền chuẩn |
| **Phase 4** | Vỏ + công nợ vỏ | Quản vỏ chặt |
| **Phase 5** | Hóa đơn + thuế | Kế toán |
| **Phase 6** | RBAC + hardening | Vận hành an toàn |

### 18.1. Không nên bỏ khỏi MVP
Phiếu nhận hàng; phân biệt đạt/lỗi/cách ly; nhật ký kho; một đường hoàn thành; công nợ vỏ; COD shipper giữ; kiểm kê có điều chỉnh.

---

## 19. QUYẾT ĐỊNH CÒN TREO

| # | Câu hỏi | Ảnh hưởng | Tạm thời |
|---|---|---|---|
| Q1 | Điều kiện **đóng PO** | trạng thái, báo cáo | Chờ thầy; MVP: đủ + đối soát/hóa đơn |
| Q2 | Giá vốn bình quân hay FIFO | lãi gộp | Bình quân (đã chốt) |
| Q3 | Phạm vi hóa đơn/thuế (lưu hay xuất tờ khai) | Phase 5 | Lưu + báo cáo cơ bản |
| Q4 | Vỏ hỏng sửa được hay chỉ thanh lý | tồn vỏ | Cách ly, thanh lý ghi chi phí |
| Q5 | Có cần chuyến giao ngay | Phase 3 | P1, làm sau |
| Q6 | Có hóa đơn điện tử không | Phase 5 | Chưa, làm sau |

---

## PHỤ LỤC A — ĐỐI CHIẾU NGHIỆP VỤ ↔ CODE HIỆN TẠI

| Nghiệp vụ (BPS v3) | Code hiện tại | Khoảng trống |
|---|---|---|
| PO nhiều trạng thái | `PurchaseOrderStatus` 4 trạng thái | Thiếu `PARTIALLY_RECEIVED`, `CLOSED` |
| Phiếu nhận hàng | — | Chưa có entity/GRN |
| Nhật ký kho | Bảng `nhat_ky_kho` trơ | Thiếu entity/repo/ghi log |
| Một đường hoàn thành | 2 đường (admin PATCH / shipper complete) | Cần hợp nhất |
| Báo cáo giao trực tiếp | Không đổi tồn | Cần bổ sung |
| Cộng vỏ khi chốt đơn | Vòng lặp lồng → cộng trùng | Cần sửa |
| Công nợ vỏ khách | — | Chưa có sổ |
| Vỏ tạp | — | Chưa có loại tồn |
| Chuyến giao / bàn giao | — | Chưa có |
| COD → quỹ | Chỉ có `paymentStatus` | Chưa có phiếu thu/đối soát |
| Hóa đơn NCC | — | Chưa có |
| RBAC linh hoạt | Role cứng | Chưa có permission/scope |

---

*Hết tài liệu BPS v3.0.*
