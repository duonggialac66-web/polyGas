# Phase A — Luồng nghiệp vụ chuẩn PolyGas

> **Tài liệu mẹ:** `BPS_PolyGas_v3.md` là nguồn chân lý; file này là **phụ lục sơ đồ chi tiết** (swimlane + state machine) của BPS v3.
> **Trạng thái:** bản nháp thiết kế (chưa code). Nguồn: BPS v2 + các quyết định đã chốt với chủ dự án ngày 10/12/2026.
> **Cách xem:** mở bằng Markdown Preview (hỗ trợ Mermaid). Mỗi khối `mermaid` có thể dán sang <https://mermaid.live> để export ảnh.

---

## 0. Phạm vi đã chốt (nguồn chân lý)

| Chủ đề | Quyết định |
|---|---|
| Tổ chức | **1 công ty duy nhất**, **1 kho vật lý duy nhất** (mở rộng đa kho sau) |
| Vỏ | Quản lý **theo số lượng, theo loại bình** công ty kinh doanh |
| Vỏ lạ | Khách **bù tiền**, đồng thời **cộng dồn vào tồn "vỏ tạp"** (đếm được) |
| Sở hữu vỏ | Thuộc **chủ cửa hàng**; có mua/bán/đặt cọc/mượn theo trường hợp |
| Vỏ với khách | **Cả hai**: mua đứt và đặt cọc/mượn → cần **sổ công nợ vỏ khách** |
| Vỏ với NCC | **Cả hai chiều**: nhận gas kèm đổi/nợ vỏ, và trả/bán vỏ lại NCC |
| Giá vốn | Từ giá nhập NCC; **bình quân gia quyền**; cập nhật mỗi lần nhập, ghi nhận khi xuất |
| Hóa đơn/thuế | NCC xuất hóa đơn; lưu & liên kết; hướng tới kê khai thuế (phase sau) |
| Đóng PO | **Tạm hoãn** — chờ thầy hướng dẫn; MVP dùng quy tắc tạm ở mục 2.3 |

---

## 1. Thuật ngữ & bản đồ chứng từ (chống "trùng từ")

| Chứng từ (chuẩn dùng trong dự án) | Viết tắt | Chiều | Bảng dự kiến |
|---|---|---|---|
| Đơn mua hàng | PO | Cửa hàng → NCC | `don_nhap_hang` |
| **Phiếu giao của NCC** (số/ngày do NCC phát hành) | — | NCC → Cửa hàng | *lưu trên GRN* (`so_phieu_giao_ncc`) |
| **Phiếu nhận hàng** | GRN | NCC → Cửa hàng | `phieu_nhan_hang` + `chi_tiet_phieu_nhan` |
| **Phiếu nhập kho** (bút toán sổ kho) | — | Ghi sổ | `nhat_ky_kho` |
| Đơn bán hàng | SO | Khách → Cửa hàng | `don_dat_khach` |
| **Phiếu giao hàng cho khách** | Delivery Note | Cửa hàng → Khách | `bao_cao_giao_hang` |
| **Xác nhận giao hàng** (kết quả + COD + vỏ) | — | Cửa hàng → Khách | `bao_cao_giao_hang` (gộp MVP) |
| Chuyến giao | Trip | Kho → Shipper | `chuyen_giao` *(P1)* |
| Phiếu bàn giao shipper | Handover | Kho → Shipper | `ban_giao_shipper` *(P1)* |
| Phiếu giao vỏ cho NCC | — | Cửa hàng → NCC | `giao_dich_vo_ncc` |
| Sổ công nợ vỏ khách | — | Cửa hàng ↔ Khách | `giao_dich_vo_khach` |
| Phiếu thu / phiếu chi | — | Quỹ | `phieu_thu`, `phieu_chi` *(P1)* |
| Đối soát ca | Settlement | Shipper → Quỹ | `doi_soat_ca` *(P2)* |

> **Quy ước:** "phiếu giao" **một mình** luôn hiểu là **phiếu giao của NCC**. Giao cho khách luôn gọi đủ là **"phiếu giao hàng cho khách"**.

---

## 2. Luồng 1 — Mua hàng & Nhập kho (NCC → Kho)

### 2.1. Sơ đồ luồng

```mermaid
flowchart LR
    subgraph NCC["Nhà cung cấp"]
        A1["Nhận PO"]
        A2["Giao gas + phiếu giao NCC"]
        A3["Xuất hóa đơn"]
    end
    subgraph CH["Cửa hàng"]
        B1["Tạo PO (DRAFT)"]
        B2["Duyệt / gửi NCC (CONFIRMED)"]
        B3["Lập phiếu nhận hàng GRN"]
        B4["Kiểm đếm: đạt / lỗi / cách ly"]
        B5["Duyệt GRN (CONFIRMED)"]
        B6["Ghi sổ kho + giá vốn"]
        B7["Cập nhật PO: một phần / đủ"]
        B8["Lưu hóa đơn NCC"]
    end
    B1 --> B2 --> A1 --> A2 --> B3 --> B4 --> B5 --> B6 --> B7 --> B8
    A3 --> B8
```

### 2.2. Trạng thái chứng từ

**PO** — bổ sung `PARTIALLY_RECEIVED`, `CLOSED`:

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> CONFIRMED: duyệt / gửi NCC
    DRAFT --> CANCELLED
    CONFIRMED --> PARTIALLY_RECEIVED: GRN đạt một phần
    CONFIRMED --> RECEIVED: GRN đạt đủ trong 1 lần
    PARTIALLY_RECEIVED --> RECEIVED: các GRN cộng lại đủ
    RECEIVED --> CLOSED: đối soát / hóa đơn xong
    PARTIALLY_RECEIVED --> CANCELLED: hủy phần còn lại
    CONFIRMED --> CANCELLED
    RECEIVED --> [*]
    CLOSED --> [*]
    CANCELLED --> [*]
```

**GRN**:

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> INSPECTING: bắt đầu kiểm đếm
    INSPECTING --> PENDING_DISCREPANCY: có lỗi / thiếu / thừa
    INSPECTING --> CONFIRMED: khớp hoàn toàn
    PENDING_DISCREPANCY --> CONFIRMED: chốt đạt / lỗi / cách ly
    PENDING_DISCREPANCY --> CANCELLED
    CONFIRMED --> [*]: đã ghi sổ kho (1 lần)
    CANCELLED --> [*]
```

### 2.3. Quy tắc bắt buộc

1. **PO không tự cộng tồn.** Chỉ **GRN ở trạng thái `CONFIRMED`** mới ghi sổ kho, và **ghi đúng 1 lần** (idempotent theo `ma_tham_chieu`).
2. `receivedQty = acceptedQty + rejectedQty + quarantinedQty`.
3. `outstandingQty = scheduledQty − acceptedQty` (không âm).
4. **Không** cộng hàng `rejected`/`quarantined` vào tồn khả dụng; tách tồn cách ly.
5. PO chỉ được chuyển `RECEIVED` khi **tổng accepted của các GRN ≥ số đặt** (hoặc người duyệt chốt đóng thiếu).
6. Nhập kho làm thay đổi **3 sổ**: tồn (`ton_kho`), nhật ký (`nhat_ky_kho`), giá vốn (`costPrice` bình quân).
7. Vỏ khi nhập: `emptyExchangedQty` làm **giảm nợ vỏ NCC**; `emptyOwedQty` làm **tăng nợ vỏ NCC**; cả hai ghi `giao_dich_vo_ncc`.
8. **MVP – quy tắc đóng PO tạm:** `CLOSED` khi đã nhận đủ **và** đã lưu hóa đơn/đối soát. Nếu thầy chốt khác, chỉ đổi điều kiện chuyển trạng thái, không đổi mô hình.

### 2.4. Trường hợp ngoại lệ
- NCC giao thiếu → GRN ghi `outstandingQty`, PO sang `PARTIALLY_RECEIVED`, tạo lịch giao bù.
- NCC giao thừa → phần thừa vào `quarantinedQty`/trả lại, không cộng tồn.
- Hàng lỗi (van, niêm phong) → `rejectedQty`, biên bản chênh lệch, yêu cầu NCC đổi.
- Không có phiếu giao NCC → GRN vẫn lập nhưng đánh dấu "chờ chứng từ", cảnh báo.

---

## 3. Luồng 2 — Bán hàng & Giao gas (Khách → Shipper)

### 3.1. Sơ đồ luồng

```mermaid
flowchart LR
    subgraph KH["Khách hàng"]
        K1["Đặt gas / hỏi giá"]
        K2["Xác nhận báo giá"]
        K3["Nhận gas + trả tiền/vỏ"]
    end
    subgraph CH["Cửa hàng"]
        S1["Báo giá (QUOTED)"]
        S2["Xác nhận đơn (PENDING) — giữ tồn"]
        S3["Phân công shipper + chuyến (ASSIGNED)"]
        S4["Bàn giao hàng cho shipper"]
        S5["Ghi nhận hàng trên shipper"]
    end
    subgraph SH["Shipper"]
        D1["Nhận nhiệm vụ"]
        D2["Giao hàng (DELIVERING)"]
        D3["Xác nhận giao: đủ/một phần/thất bại + COD + vỏ"]
        D4["Nộp tiền cuối ca"]
    end
    K1 --> S1 --> K2 --> S2 --> S3 --> S4 --> S5 --> D1 --> D2 --> D3 --> K3
    D3 --> D4
```

### 3.2. Trạng thái chứng từ

**Đơn bán (SO)** — bổ sung `PARTIALLY_DELIVERED`, `FAILED`:

```mermaid
stateDiagram-v2
    [*] --> QUOTE_REQUESTED: khách hỏi giá
    [*] --> PENDING: khách đặt trực tiếp
    QUOTE_REQUESTED --> QUOTED: báo giá
    QUOTED --> PENDING: khách đồng ý
    QUOTED --> REJECTED: khách từ chối
    PENDING --> ASSIGNED: phân công shipper
    ASSIGNED --> DELIVERING: shipper bắt đầu
    DELIVERING --> COMPLETED: giao đủ + chốt tiền/vỏ
    DELIVERING --> PARTIALLY_DELIVERED: giao một phần
    DELIVERING --> FAILED: giao thất bại
    PARTIALLY_DELIVERED --> DELIVERING: giao bù
    PARTIALLY_DELIVERED --> COMPLETED: đã đủ
    FAILED --> ASSIGNED: điều phối lại
    QUOTE_REQUESTED --> CANCELLED
    QUOTED --> CANCELLED
    PENDING --> CANCELLED
    ASSIGNED --> CANCELLED
    COMPLETED --> [*]
    CANCELLED --> [*]
    REJECTED --> [*]
```

**Phiếu giao hàng cho khách** (MVP gộp phiếu giao + xác nhận):

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> HANDED_OVER: kho bàn giao shipper
    HANDED_OVER --> DELIVERING: đang vận chuyển
    DELIVERING --> DELIVERED: giao đủ
    DELIVERING --> PARTIAL: giao một phần
    DELIVERING --> FAILED: giao thất bại
    PARTIAL --> DELIVERED: giao bù đủ
    FAILED --> RETURNED: hoàn hàng về kho
    DELIVERED --> SETTLED: đối soát tiền/vỏ
    RETURNED --> [*]
    SETTLED --> [*]
```

### 3.3. Quy tắc bắt buộc

1. **Một đường hoàn thành duy nhất:** chỉ **xác nhận giao hàng** mới được:
   - trừ tồn bình đầy đã giao,
   - cộng vỏ thu về,
   - ghi COD / công nợ,
   - ghi `nhat_ky_kho`.
   Admin bấm "Hoàn thành" phải gọi **cùng một service** hoặc bị chặn nếu chưa có xác nhận giao.
2. **Giữ tồn (reserve) khi xác nhận đơn**: `available = fullQuantity − reservedQuantity`; không cho đặt vượt tồn khả dụng.
3. Bàn giao cho shipper: hàng chuyển từ *kho khả dụng* sang *trên shipper*; chưa trừ hẳn cho tới khi giao xong (hoặc trừ hẳn và hoàn lại nếu thất bại — chọn 1, MVP chọn **trừ khi xác nhận giao**).
4. Không cho xác nhận giao **vượt** số đã bàn giao.
5. Vỏ thu: phân loại **tốt / hỏng / lạ**; vỏ lạ → bù tiền + cộng `vỏ tạp`.
6. COD: `so_tien_shipper_giu` chỉ về quỹ khi có **phiếu thu/đối soát ca**; doanh thu ghi khi giao, dòng tiền ghi khi nộp.
7. Đơn giao một phần: phần còn lại giữ trạng thái `PARTIALLY_DELIVERED`, không đóng đơn.
8. Hủy đơn đã giữ tồn → **nhả reserve**; hủy sau khi đã giao → phải làm chứng từ trả hàng, không xóa.

### 3.4. Ngoại lệ
- Giao thất bại → hoàn hàng về kho, ghi lý do; đơn `FAILED` → điều phối lại.
- Khách không trả vỏ → ghi nợ vỏ khách (nếu đặt cọc/mượn) hoặc bán đứt vỏ.
- Thu tiền thiếu → phần thiếu vào công nợ khách.
- Shipper có thể thu các khoản nợ phát sinh từ phiếu giao do chính mình lập; quyền xem và thu nợ phải giới hạn theo shipper đó.
- Giao ngoài đơn online (bán trực tiếp tại cửa hàng): dùng **cùng** phiếu giao hàng, không có nhánh riêng.

---

## 4. Luồng 3 — Vỏ & Công nợ vỏ

### 4.1. Vỏ với NCC

```mermaid
flowchart LR
    P1["Nhập gas từ NCC"] --> Q1{"Đổi vỏ?"}
    Q1 -->|Có| R1["Trả vỏ rỗng NCC<br/>−vỏ tồn, −nợ vỏ"]
    Q1 -->|Trả thiếu| R2["Ghi nợ vỏ NCC<br/>+nợ vỏ"]
    Q1 -->|Trả thừa| R3["NCC nợ mình / mua đứt"]
    S1["Mua vỏ từ NCC"] --> R4["+vỏ tồn, +phải trả tiền vỏ"]
    S2["Bán/trả vỏ cho NCC"] --> R5["−vỏ tồn, +tiền hoặc −nợ"]
```

Quy tắc:
- Mọi phát sinh ghi `giao_dich_vo_ncc`; `so_du_sau` phải là số dư **luỹ kế đúng thứ tự** (sửa lỗi hiện tại gán cùng số dư cuối).
- Trả vỏ **không vượt** nợ, trừ khi chọn "bán đứt phần vượt" (có tiền).

### 4.2. Vỏ với khách

```mermaid
flowchart LR
    C1["Khách mua đứt vỏ"] --> D1["Bán vỏ: +doanh thu, −vỏ tồn"]
    C2["Khách đặt cọc / mượn vỏ"] --> D2["+công nợ vỏ khách, −vỏ tồn (giao)"]
    D2 --> D3["Khách trả vỏ: −công nợ, +vỏ tồn"]
    C3["Khách bán lại vỏ"] --> D4["Mua vỏ: +vỏ tồn, −tiền"]
    C4["Vỏ lạ"] --> D5["+vỏ tạp (số lượng), +tiền bù"]
```

Quy tắc:
- Có **một** sổ `giao_dich_vo_khach`; số dư nợ vỏ = tổng biến động.
- `khach_hang.so_vo_dang_no` chỉ là cache, luôn đối chiếu được từ sổ.
- Vỏ tạp có tồn riêng (`ton_kho` loại `VO_TAP`) và giá quy đổi riêng.

---

## 5. Ma trận sự kiện → tác động sổ

| Sự kiện | Tồn bình đầy | Vỏ | Nhật ký kho | Tiền/COD | Công nợ |
|---|---|---|---|---|---|
| GRN `CONFIRMED` | +accepted | ± đổi/nợ NCC | ✅ | giá vốn | nợ vỏ NCC |
| Xác nhận giao hàng | −đã giao | +thu về / −giao mượn | ✅ | +COD/công nợ | nợ khách |
| Trả vỏ NCC | — | −vỏ, −nợ | ✅ | ±tiền vỏ | nợ vỏ NCC |
| Bán/mua vỏ khách | — | ±vỏ | ✅ | ±tiền | nợ vỏ khách |
| Kiểm kê `COMPLETED` | ghi đè theo thực tế | ghi đè | ✅ (điều chỉnh) | — | — |
| Nộp tiền cuối ca | — | — | — | −shipper giữ, +quỹ | — |

---

## 6. Đối chiếu BPS ↔ hiện trạng ↔ việc cần làm

| Hạng mục BPS | Hiện trạng code | Việc cần làm |
|---|---|---|
| PO nhiều trạng thái | 4 trạng thái, không có một phần/đóng | Thêm `PARTIALLY_RECEIVED`, `CLOSED` |
| Phiếu nhận hàng GRN | ❌ gộp vào PO `RECEIVED` | Thêm entity + luồng duyệt |
| Phiếu nhập kho / sổ kho | ❌ bảng `nhat_ky_kho` trơ | Thêm entity/repo + ghi tại 4 điểm |
| Nhiều đợt giao | ❌ 1 `expectedDate` | Thêm lịch giao (P1) |
| Đơn bán giao nhiều lần | ❌ chỉ 1 lần | Thêm `PARTIALLY_DELIVERED` + giao bù |
| Phiếu giao cho khách | ~ `DeliveryReport` gộp | Chuẩn hóa, thêm FK đơn |
| Chuyến / bàn giao shipper | ❌ | P1 |
| COD shipper giữ → quỹ | ❌ | Phiếu thu + đối soát ca |
| Công nợ vỏ khách | ❌ | Sổ `giao_dich_vo_khach` |
| Vỏ tạp | ❌ | Loại tồn `VO_TAP` |
| Hóa đơn NCC / thuế | ❌ | P2 |
| RBAC linh hoạt | Role cứng ADMIN/EMPLOYEE/CUSTOMER | P3 |
