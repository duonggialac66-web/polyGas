# ERD v2 — Mô hình dữ liệu mục tiêu PolyGas

> **Tài liệu mẹ:** `BPS_PolyGas_v3.md` (nghiệp vụ) — ERD này là phần kỹ thuật tương ứng.
> **Trạng thái:** bản nháp thiết kế (chưa migration). Căn cứ: 21 entity hiện có + `database/init_schema_and_data.sql` + BPS v2 + quyết định phạm vi ngày 10/12/2026.
> **Nguyên tắc:** ưu tiên **tận dụng bảng hiện có**, chỉ thêm bảng khi nghiệp vụ bắt buộc; không phá dữ liệu đang chạy.
> **Xem:** dán khối `mermaid` sang <https://mermaid.live> để export.

## Chú giải

| Ký hiệu | Nghĩa |
|---|---|
| 🟢 | Bảng **đã có**, giữ nguyên |
| 🟡 | Bảng **đã có**, cần **thêm cột / đổi trạng thái** |
| 🔵 | Bảng **mới** |
| `(P1)` / `(P2)` | Ưu tiên triển khai — có thể hoãn |

---

## 1. Nhóm Mua hàng & Kho

```mermaid
erDiagram
    nha_cung_cap ||--o{ mat_hang_ncc : "cung cấp"
    nha_cung_cap ||--o{ don_nhap_hang : "nhận PO"
    don_nhap_hang ||--o{ chi_tiet_don_nhap : "gồm"
    ton_kho ||--o{ chi_tiet_don_nhap : "ánh xạ loại bình"

    don_nhap_hang ||--o{ phieu_nhan_hang : "giao nhiều đợt"
    phieu_nhan_hang ||--o{ chi_tiet_phieu_nhan : "gồm"
    ton_kho ||--o{ chi_tiet_phieu_nhan : "nhập vào"
    nguoi_dung ||--o{ phieu_nhan_hang : "người nhận"

    ton_kho ||--o{ nhat_ky_kho : "biến động"
    nguoi_dung ||--o{ nhat_ky_kho : "thực hiện"
    nha_cung_cap ||--o{ nhat_ky_kho : "nguồn nhập"

    nha_cung_cap ||--o{ giao_dich_vo_ncc : "đối chiếu vỏ"
    ton_kho ||--o{ giao_dich_vo_ncc : "vỏ"

    nha_cung_cap ||--o{ hoa_don_ncc : "xuất hóa đơn"
    hoa_don_ncc ||--o{ chi_tiet_hoa_don_ncc : "gồm"
    don_nhap_hang ||--o{ hoa_don_ncc : "tham chiếu"

    don_nhap_hang {
        uniqueidentifier id PK
        nvarchar ma_don UK
        uniqueidentifier nha_cung_cap_id FK
        varchar trang_thai "DRAFT|CONFIRMED|PARTIALLY_RECEIVED|RECEIVED|CLOSED|CANCELLED"
        date ngay_dat
        date ngay_du_kien
    }
    phieu_nhan_hang {
        uniqueidentifier id PK
        nvarchar ma_phieu UK
        uniqueidentifier don_nhap_hang_id FK
        uniqueidentifier nha_cung_cap_id FK
        nvarchar so_phieu_giao_ncc "số phiếu giao của NCC"
        date ngay_giao
        uniqueidentifier nguoi_nhan_id FK
        varchar trang_thai "DRAFT|INSPECTING|PENDING_DISCREPANCY|CONFIRMED|CANCELLED"
        nvarchar ghi_chu
        datetime2 ngay_tao
    }
    chi_tiet_phieu_nhan {
        uniqueidentifier id PK
        uniqueidentifier phieu_nhan_hang_id FK
        uniqueidentifier ton_kho_id FK
        int so_luong_theo_lich
        int so_luong_thuc_nhan
        int so_luong_dat
        int so_luong_loi
        int so_luong_cach_ly
        int so_luong_con_thieu
        float don_gia
        int vo_doi_tra
        int vo_no_them
    }
    nhat_ky_kho {
        uniqueidentifier id PK
        uniqueidentifier ton_kho_id FK
        uniqueidentifier lo_id FK "nullable"
        uniqueidentifier nha_cung_cap_id FK "nullable"
        uniqueidentifier nguoi_thuc_hien_id FK
        varchar loai_giao_dich "NHAP_PO|XUAT_BAN|TRA_NCC|DIEU_CHINH|KIEM_KE|HOAN_HANG"
        int chieu_ton "+1|-1"
        int bien_dong
        int truoc_khi
        int sau_khi
        nvarchar ma_tham_chieu
        nvarchar ghi_chu
        datetime2 ngay_tao
    }
    hoa_don_ncc {
        uniqueidentifier id PK
        uniqueidentifier nha_cung_cap_id FK
        uniqueidentifier don_nhap_hang_id FK "nullable"
        nvarchar so_hoa_don
        date ngay_hoa_don
        float tien_hang
        float tien_thue
        float tong_tien
        varchar trang_thai "DRAFT|RECORDED|PAID"
    }
```

> 🟡 `don_nhap_hang`: thêm giá trị trạng thái `PARTIALLY_RECEIVED`, `CLOSED` (cột đã có).
> 🟡 `giao_dich_vo_ncc`: sửa cách tính `so_du_sau` (hiện gán sai), thêm loại `MUA_VO`, `BAN_VO`.

---

## 2. Nhóm Bán hàng & Giao hàng

```mermaid
erDiagram
    khach_hang ||--o{ don_dat_khach : "đặt"
    don_dat_khach ||--o{ chi_tiet_don_khach : "gồm"
    ton_kho ||--o{ chi_tiet_don_khach : "loại bình"
    nguoi_dung ||--o{ don_dat_khach : "shipper phụ trách"

    nguoi_dung ||--o{ chuyen_giao : "lái chuyến"
    chuyen_giao ||--o{ bao_cao_giao_hang : "chứa"
    don_dat_khach ||--o{ bao_cao_giao_hang : "giao nhiều lần"
    bao_cao_giao_hang ||--o{ chi_tiet_vo_thu_bao_cao : "vỏ thu"

    chuyen_giao ||--o{ ban_giao_shipper : "bàn giao"
    nguoi_dung ||--o{ doi_soat_ca : "nộp tiền"

    don_dat_khach {
        uniqueidentifier id PK
        nvarchar ma_don UK
        uniqueidentifier khach_hang_id FK
        uniqueidentifier nhan_vien_phan_cong_id FK
        varchar trang_thai "…|PARTIALLY_DELIVERED|FAILED|…"
        float tong_tien
    }
    chuyen_giao {
        uniqueidentifier id PK
        nvarchar ma_chuyen UK
        uniqueidentifier shipper_id FK
        date ngay_giao
        varchar trang_thai "CHO_PHAN_CONG|DA_PHAN_CONG|SHIPPER_XAC_NHAN|DANG_GIAO|KET_THUC|HUY"
    }
    bao_cao_giao_hang {
        uniqueidentifier id PK
        uniqueidentifier don_dat_khach_id FK "nâng từ UUID mềm"
        uniqueidentifier chuyen_giao_id FK "nullable"
        uniqueidentifier nhan_vien_id FK
        uniqueidentifier ton_kho_id FK
        int so_luong_giao
        int so_luong_giao_du
        int so_luong_that_bai
        varchar trang_thai_giao "DELIVERED|PARTIAL|FAILED"
        float so_tien_shipper_giu
        boolean da_nop_quy
        varchar trang_thai_thanh_toan
    }
    chi_tiet_vo_thu_bao_cao {
        uniqueidentifier id PK
        uniqueidentifier bao_cao_giao_hang_id FK
        uniqueidentifier ton_kho_id FK
        int so_luong
        int so_luong_hong
        int so_luong_la
        float tien_bu_vo_la
    }
    doi_soat_ca {
        uniqueidentifier id PK
        uniqueidentifier shipper_id FK
        date ngay
        float tien_cod_du_kien
        float tien_cod_thuc_nop
        float chenh_lech
        varchar trang_thai "DRAFT|CONFIRMED"
    }
```

> 🟡 `bao_cao_giao_hang`: thêm `chuyen_giao_id`, `trang_thai_giao`, `so_tien_shipper_giu`, `da_nop_quy`; đổi `customer_order_id` thành **FK thật**.
> 🟡 `chi_tiet_vo_thu_bao_cao`: thêm `so_luong_hong`, `so_luong_la`, `tien_bu_vo_la`.
> 🟡 `don_dat_khach`: thêm `PARTIALLY_DELIVERED`, `FAILED` vào enum.

---

## 3. Nhóm Vỏ khách & Tài chính

```mermaid
erDiagram
    khach_hang ||--o{ giao_dich_vo_khach : "sổ vỏ"
    ton_kho ||--o{ giao_dich_vo_khach : "loại vỏ"
    nguoi_dung ||--o{ phieu_thu : "lập"
    nguoi_dung ||--o{ phieu_chi : "lập"
    khach_hang ||--o{ phieu_thu : "thu công nợ"
    doi_soat_ca ||--o{ phieu_thu : "kết chuyển"

    giao_dich_vo_khach {
        uniqueidentifier id PK
        uniqueidentifier khach_hang_id FK
        uniqueidentifier ton_kho_id FK
        varchar loai_giao_dich "MUA_VO|BAN_LAI_VO|DAT_COC|TRA_VO|DOI_VO_LA"
        int bien_dong
        int so_du_sau
        float so_tien
        nvarchar ma_tham_chieu
        nvarchar ghi_chu
        datetime2 ngay_tao
    }
    phieu_thu {
        uniqueidentifier id PK
        nvarchar ma_phieu UK
        uniqueidentifier khach_hang_id FK "nullable"
        uniqueidentifier nhan_vien_id FK
        float so_tien
        varchar loai "COD|THU_NO|KHAC"
        nvarchar ma_tham_chieu
        datetime2 ngay_tao
    }
    phieu_chi {
        uniqueidentifier id PK
        nvarchar ma_phieu UK
        uniqueidentifier nha_cung_cap_id FK "nullable"
        uniqueidentifier nhan_vien_id FK
        float so_tien
        varchar loai "TRA_NCC|MUA_VO|KHAC"
        nvarchar ma_tham_chieu
        datetime2 ngay_tao
    }
```

> 🟡 `khach_hang`: thêm `so_vo_dang_no` (cache), `so_du_cong_no` (cache).
> 🔵 `ton_kho` dùng thêm dòng `container_type = 'VO_TAP'` cho vỏ tạp (không thêm bảng).

---

## 4. Danh sách thay đổi so với DB hiện tại

| # | Bảng | Loại | Thay đổi | Ưu tiên |
|---|---|---|---|---|
| 1 | `don_nhap_hang` | 🟡 | Thêm trạng thái `PARTIALLY_RECEIVED`, `CLOSED` | P0 |
| 2 | `phieu_nhan_hang` | 🔵 | Bảng mới (GRN header) | P0 |
| 3 | `chi_tiet_phieu_nhan` | 🔵 | Bảng mới (GRN lines) | P0 |
| 4 | `nhat_ky_kho` | 🔵 (đã có SQL) | Thêm entity/repo, bắt đầu ghi | P0 |
| 5 | `ton_kho` | 🟡 | Thêm `so_luong_giu`, `so_luong_hong`, `gia_vo` | P0 |
| 6 | `bao_cao_giao_hang` | 🟡 | `chuyen_giao_id`, `trang_thai_giao`, `so_tien_shipper_giu`, `da_nop_quy`, FK đơn thật | P0 |
| 7 | `chi_tiet_vo_thu_bao_cao` | 🟡 | Thêm `so_luong_hong`, `so_luong_la`, `tien_bu_vo_la` | P1 |
| 8 | `giao_dich_vo_khach` | 🔵 | Sổ công nợ vỏ khách | P1 |
| 9 | `khach_hang` | 🟡 | `so_vo_dang_no`, `so_du_cong_no` | P1 |
| 10 | `chuyen_giao` | 🔵 | Chuyến giao | P1 |
| 11 | `ban_giao_shipper` | 🔵 | Bàn giao kho → shipper | P1 |
| 12 | `phieu_thu` / `phieu_chi` | 🔵 | Quỹ thu/chi | P1 |
| 13 | `doi_soat_ca` | 🔵 | Đối soát ca shipper | P2 |
| 14 | `hoa_don_ncc` / `chi_tiet_hoa_don_ncc` | 🔵 | Hóa đơn + thuế | P2 |
| 15 | `don_dat_khach` | 🟡 | Trạng thái `PARTIALLY_DELIVERED`, `FAILED` | P0 |
| 16 | `giao_dich_vo_ncc` | 🟡 | Sửa `so_du_sau`, thêm loại giao dịch | P0 |

**Quy mô:** hiện 22 bảng → mục tiêu **32 bảng** (thêm 10; trong đó 6 bảng P0–P1 là bắt buộc, 4 bảng P1–P2 có thể hoãn).

---

## 5. DBML cho các bảng mới (P0)

```dbml
Table phieu_nhan_hang {
  id uniqueidentifier [pk]
  ma_phieu nvarchar(50) [not null, unique]
  don_nhap_hang_id uniqueidentifier [not null, ref: > don_nhap_hang.id]
  nha_cung_cap_id uniqueidentifier [not null, ref: > nha_cung_cap.id]
  so_phieu_giao_ncc nvarchar(100) [null]
  ngay_giao date [not null]
  nguoi_nhan_id uniqueidentifier [not null, ref: > nguoi_dung.id]
  trang_thai varchar(30) [not null, note: 'DRAFT|INSPECTING|PENDING_DISCREPANCY|CONFIRMED|CANCELLED']
  ghi_chu nvarchar(500) [null]
  ngay_tao datetime2 [not null]
}

Table chi_tiet_phieu_nhan {
  id uniqueidentifier [pk]
  phieu_nhan_hang_id uniqueidentifier [not null, ref: > phieu_nhan_hang.id]
  ton_kho_id uniqueidentifier [not null, ref: > ton_kho.id]
  so_luong_theo_lich int [not null]
  so_luong_thuc_nhan int [not null]
  so_luong_dat int [not null]
  so_luong_loi int [not null, default: 0]
  so_luong_cach_ly int [not null, default: 0]
  so_luong_con_thieu int [not null, default: 0]
  don_gia float [not null]
  vo_doi_tra int [not null, default: 0]
  vo_no_them int [not null, default: 0]
}

Table nhat_ky_kho {
  id uniqueidentifier [pk]
  ton_kho_id uniqueidentifier [not null, ref: > ton_kho.id]
  nha_cung_cap_id uniqueidentifier [null, ref: > nha_cung_cap.id]
  nguoi_thuc_hien_id uniqueidentifier [not null, ref: > nguoi_dung.id]
  loai_giao_dich varchar(20) [not null]
  chieu_ton int [not null, note: '1 nhập, -1 xuất']
  bien_dong int [not null]
  truoc_khi int [not null]
  sau_khi int [not null]
  ma_tham_chieu nvarchar(100) [null, note: 'vd GRN-0001 / SO-0007 / KK-0003']
  ghi_chu nvarchar(500) [null]
  ngay_tao datetime2 [not null]
  indexes {
    (ton_kho_id, ngay_tao)
    ma_tham_chieu
  }
}

Table giao_dich_vo_khach {
  id uniqueidentifier [pk]
  khach_hang_id uniqueidentifier [not null, ref: > khach_hang.id]
  ton_kho_id uniqueidentifier [not null, ref: > ton_kho.id]
  loai_giao_dich varchar(20) [not null, note: 'MUA_VO|BAN_LAI_VO|DAT_COC|TRA_VO|DOI_VO_LA']
  bien_dong int [not null]
  so_du_sau int [not null]
  so_tien float [not null, default: 0]
  ma_tham_chieu nvarchar(100) [null]
  ghi_chu nvarchar(500) [null]
  ngay_tao datetime2 [not null]
  indexes {
    (khach_hang_id, ngay_tao)
  }
}
```

---

## 6. Thứ tự migration (không phá dữ liệu)

1. **Bổ sung cột nullable** vào bảng hiện có (`ton_kho`, `khach_hang`, `bao_cao_giao_hang`, `chi_tiet_vo_thu_bao_cao`) — không ảnh hưởng code cũ.
2. **Tạo `nhat_ky_kho` entity** trỏ bảng đã có trong SQL; bật ghi log ở các luồng hiện tại (nhập PO, chốt đơn, kiểm kê).
3. **Tạo `phieu_nhan_hang` + `chi_tiet_phieu_nhan`** và backfill: mỗi PO đang `RECEIVED` sinh 1 GRN `CONFIRMED` tương ứng (để lịch sử không bị "trống chứng từ").
4. **Tạo `giao_dich_vo_khach`**, backfill dư nợ vỏ khách từ dữ liệu hiện có (nếu có).
5. **P1**: `chuyen_giao`, `ban_giao_shipper`, `phieu_thu`, `phieu_chi`.
6. **P2**: `doi_soat_ca`, `hoa_don_ncc`, `chi_tiet_hoa_don_ncc`.

> Mọi bảng mới phải cập nhật **cả** entity JPA (`ddl-auto=update`) **và** `database/init_schema_and_data.sql` theo quy ước ROADMAP mục 0.5.
