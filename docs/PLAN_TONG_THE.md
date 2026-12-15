# Plan tổng thể — PolyGas (từ nghiệp vụ → code)

> **Tài liệu mẹ:** `BPS_PolyGas_v3.md` (nghiệp vụ) · `ERD_v2.md` (dữ liệu) · `PHASE_A_BUSINESS_FLOWS.md` (sơ đồ).
> **Ngày lập:** 10/12/2026 · **Vai trò:** PO + PM · **Nguồn:** BPS v2, audit code, quyết định phạm vi đã chốt.
> **Quy ước ưu tiên:** `P0` = chặn/làm sai số liệu, phải sửa trước; `P1` = thiếu nghiệp vụ quan trọng; `P2` = hoàn thiện/kế toán; `P3` = mở rộng.
> **Định nghĩa hoàn thành (DoD):** `entity → repository → service → controller → view gọi API thật → seed → test` + `npm run build` + build backend trong IDE.

---

## 0. Baseline hiện tại (đã kiểm chứng)

**Đã có & dùng được:** PO + nhập kho cơ bản, đơn bán online, chốt đơn shipper, kiểm kê, công nợ vỏ NCC, cảnh báo tồn thấp, báo cáo doanh thu.

**Lỗi/ thiếu đang chặn (từ audit):**

| Mã | Vấn đề | Vị trí chính |
|---|---|---|
| B1 | Báo cáo giao gas tạo trực tiếp **không trừ tồn / không cộng vỏ** | `DeliveryReportServiceImpl.createReport` |
| B2 | Đơn nhiều dòng **cộng trùng vỏ + `actualReceived`** (vòng lặp lồng) | `CustomerOrderServiceImpl.completeOrder` |
| B3 | Tạo/sửa PO với `RECEIVED` **bỏ qua nhập kho** | `PurchaseOrderServiceImpl` create/update |
| B4 | **Hai đường hoàn thành đơn** cho kết quả kho khác nhau | `updateOrderStatus` vs `completeOrder` |
| B5 | **Không có nhật ký kho** dù bảng `nhat_ky_kho` tồn tại | toàn hệ thống |
| B6 | `balanceAfter` sổ vỏ NCC sai; `totalDebtReduction` cộng dồn lệch | `PurchaseOrderServiceImpl` |
| B7 | Không khoá bi quan khi cập nhật tồn → mất cập nhật | `InventoryRepository` |
| B8 | Nhập kho 2 request (sửa PO + đổi trạng thái) không atomic | `PurchaseOrderView.vue` |
| B9 | `shellReturns` chi tiết bị DTO bỏ mất | `DeliveryReportRequest` |
| B10 | API `updateStock` / `import-flexible` không tồn tại → 404 tiềm ẩn | `inventoryService.js` |

---

## 1. Lộ trình tổng thể

```mermaid
flowchart LR
    P0["Phase 0<br/>Sửa lỗi P0"] --> P1["Phase 1<br/>Nhật ký kho"]
    P1 --> P2["Phase 2<br/>GRN + Mua hàng"]
    P2 --> P3["Phase 3<br/>Giao hàng + COD"]
    P3 --> P4["Phase 4<br/>Vỏ + Công nợ"]
    P4 --> P5["Phase 5<br/>Hóa đơn + Thuế"]
    P5 --> P6["Phase 6<br/>RBAC + Hardening"]
```

---

## 2. Phase 0 — Sửa lỗi P0 (1–2 tuần)

| Task | Nội dung | File | Ước lượng |
|---|---|---|---|
| T0.1 | Tách xử lý vỏ/`actualReceived` ra khỏi vòng lặp item khi chốt đơn | `CustomerOrderServiceImpl` | 0.5d |
| T0.2 | Chỉ cho **một đường hoàn thành**: admin `PATCH COMPLETED` gọi chung service xác nhận giao, hoặc chặn nếu chưa có báo cáo | `CustomerOrderServiceImpl`, `CustomerOrderController` | 1d |
| T0.3 | Báo cáo giao trực tiếp: trừ tồn + cộng vỏ + tạo ledger (tạm) | `DeliveryReportServiceImpl` | 1d |
| T0.4 | Bổ sung `shellReturns` vào `DeliveryReportRequest`, map vào `chi_tiet_vo_thu_bao_cao` | `DeliveryReportRequest`, service, `DeliveryReportsView` | 1d |
| T0.5 | Chặn tạo/sửa PO set thẳng `RECEIVED`; chỉ `PATCH /status` mới nhập kho | `PurchaseOrderServiceImpl` | 0.5d |
| T0.6 | Sửa `balanceAfter` sổ vỏ NCC (tính tuần tự, không dùng biến cuối) | `PurchaseOrderServiceImpl`, `SupplierCylinderServiceImpl` | 1d |
| T0.7 | Thêm khoá bi quan `findByContainerTypeWithLock` vào mọi chỗ đổi tồn | 4 service liên quan | 1d |
| T0.8 | Gộp nhập kho thành 1 API/1 transaction (bỏ 2-request ở UI) | `PurchaseOrderController/Service`, view | 1.5d |
| T0.9 | Dọn dead code `updateStock` / `import-flexible` hoặc bổ sung endpoint đúng | `inventoryService.js` | 0.5d |

**DoD Phase 0:** chốt đơn 2 loại bình ra đúng số vỏ; báo cáo trực tiếp làm đổi tồn; PO không thể "nhập kho ma"; build pass.

---

## 3. Phase 1 — Nhật ký kho (1–2 tuần)

| Task | Nội dung | Ước lượng |
|---|---|---|
| T1.1 | Tạo `StockTransaction` entity + repository cho `nhat_ky_kho` | 1d |
| T1.2 | Service `StockLedgerService.record(...)` chuẩn hoá 1 điểm ghi log | 1d |
| T1.3 | Ghi log tại: nhập PO/GRN, chốt đơn, báo cáo trực tiếp, kiểm kê, trả NCC | 2d |
| T1.4 | API tra cứu nhật ký theo loại bình / khoảng ngày / mã tham chiếu | 1d |
| T1.5 | UI "Lịch sử biến động kho" trong `InventoryView` | 1.5d |
| T1.6 | Backfill: không cần log quá khứ; đánh dấu mốc bắt đầu | 0.5d |

**DoD:** mọi thay đổi `fullQuantity/emptyQuantity` đều có bản ghi `nhat_ky_kho` với `truoc_khi/sau_khi` khớp.

---

## 4. Phase 2 — Mua hàng & GRN (2–3 tuần)

| Task | Nội dung | Ước lượng |
|---|---|---|
| T2.1 | Thêm trạng thái PO `PARTIALLY_RECEIVED`, `CLOSED` + luật chuyển | 1d |
| T2.2 | Entity `PhieuNhanHang` + `ChiTietPhieuNhan` (GRN) | 1.5d |
| T2.3 | Service lập/duyệt GRN: kiểm đạt/lỗi/cách ly/thiếu, chống ghi sổ 2 lần | 2.5d |
| T2.4 | Nhập kho từ GRN: +đạt, ±vỏ, giá vốn bình quân, ghi ledger | 2d |
| T2.5 | Cập nhật PO theo tổng nhận; outstanding | 1d |
| T2.6 | UI GRN: form kiểm nhận, biên bản chênh lệch | 2.5d |
| T2.7 | Lưu số phiếu giao NCC + cảnh báo thiếu chứng từ | 0.5d |
| T2.8 | Backfill GRN cho PO `RECEIVED` cũ | 1d |

**DoD:** nhận 1 PO thành nhiều đợt; PO chỉ `RECEIVED` khi đủ; hàng lỗi không vào tồn khả dụng.

---

## 5. Phase 3 — Giao hàng, COD, đối soát (2–3 tuần)

| Task | Nội dung | Ước lượng |
|---|---|---|
| T3.1 | Thêm `PARTIALLY_DELIVERED`, `FAILED`; luật giao bù | 1d |
| T3.2 | Giữ tồn khi xác nhận đơn (`reservedQuantity`) + nhả khi hủy | 1.5d |
| T3.3 | Chuẩn hoá `bao_cao_giao_hang` (FK đơn thật, trạng thái giao, COD held) | 1.5d |
| T3.4 | Hợp nhất 2 đường hoàn thành còn lại (nếu Phase 0 chưa trọn) | 1d |
| T3.5 | Chuyến giao + bàn giao shipper (P1) | 2.5d |
| T3.6 | Phiếu thu/chi + đối soát ca (P1–P2) | 3d |
| T3.7 | UI: giao một phần / thất bại / hoàn hàng | 2d |

**DoD:** doanh thu ghi khi giao, dòng tiền ghi khi nộp; không lệch kho giữa 2 đường.

---

## 6. Phase 4 — Vỏ & Công nợ vỏ (2 tuần)

| Task | Nội dung | Ước lượng |
|---|---|---|
| T4.1 | Sổ `giao_dich_vo_khach` + service | 1.5d |
| T4.2 | Luồng khách mua đứt / đặt cọc / trả vỏ / bán lại | 2d |
| T4.3 | Loại tồn `VO_TAP` + quy đổi tiền vỏ lạ | 1d |
| T4.4 | Chuẩn hoá sổ vỏ NCC (2 chiều mua/bán/trả) | 1.5d |
| T4.5 | UI công nợ vỏ khách + đối chiếu NCC | 2d |
| T4.6 | Cảnh báo nợ vỏ quá hạn / quá ngưỡng | 1d |

**DoD:** số dư vỏ khách/NCC luôn khớp sổ; vỏ tạp đếm được và có giá trị tiền.

---

## 7. Phase 5 — Hóa đơn & Thuế (2 tuần, P2)

| Task | Nội dung | Ước lượng |
|---|---|---|
| T5.1 | Entity `HoaDonNCC` + chi tiết, gắn PO/GRN | 1.5d |
| T5.2 | Nhập số/ngày hóa đơn, tiền hàng, VAT | 1d |
| T5.3 | Đối chiếu hóa đơn ↔ GRN ↔ thanh toán NCC | 1.5d |
| T5.4 | Báo cáo thuế đầu vào cơ bản (kê khai) | 2d |
| T5.5 | UI hóa đơn NCC | 2d |

> **Chờ chốt:** phạm vi kê khai thuế (chỉ lưu hay xuất tờ khai), có hóa đơn điện tử không.

---

## 8. Phase 6 — RBAC & Hardening (2 tuần, P2–P3)

| Task | Nội dung | Ước lượng |
|---|---|---|
| T6.1 | Permission code + data scope thay role cứng | 3d |
| T6.2 | Audit log thao tác nhạy cảm (không xóa vết) | 1.5d |
| T6.3 | Index/constraint bổ sung (FK thật, unique, check ≥ 0) | 1d |
| T6.4 | Test tích hợp 3 luồng chính + test concurrency | 2d |
| T6.5 | Rà UI/UX theo `frontend/.agents/skills` | 2d |

---

## 9. Tổng hợp & thứ tự thực thi

| Phase | Nội dung | Ước lượng | Phụ thuộc |
|---|---|---|---|
| 0 | Sửa lỗi P0 | ~8 ngày | — |
| 1 | Nhật ký kho | ~7 ngày | Phase 0 |
| 2 | GRN + Mua hàng | ~12 ngày | Phase 1 |
| 3 | Giao hàng + COD | ~12 ngày | Phase 1 |
| 4 | Vỏ + Công nợ | ~9 ngày | Phase 1, 3 |
| 5 | Hóa đơn + Thuế | ~8 ngày | Phase 2 |
| 6 | RBAC + Hardening | ~10 ngày | tất cả |

**Đề xuất chạy song song:** Phase 2 và Phase 3 có thể làm song song sau Phase 1 (1 dev mỗi nhánh, khác file).

---

## 10. Quyết định còn treo (cần chốt)

| # | Câu hỏi | Ảnh hưởng | Tạm thời |
|---|---|---|---|
| Q1 | Điều kiện **đóng PO** | trạng thái, báo cáo | Chờ thầy; MVP: đủ + đối soát/hóa đơn |
| Q2 | Giá vốn **bình quân gia quyền** hay FIFO | `costPrice`, lãi gộp | Bình quân (đang dùng) |
| Q3 | Phạm vi **hóa đơn/thuế** (lưu hay xuất tờ khai) | Phase 5 | Lưu + báo cáo cơ bản |
| Q4 | Vỏ hư hỏng có **sửa được** hay chỉ cách ly/thanh lý | tồn vỏ | Cách ly, thanh lý ghi chi phí |
| Q5 | Có cần **chuyến giao** ngay không | Phase 3 | P1, làm sau khi ổn định |

---

## 11. Rủi ro & kiểm soát

| Rủi ro | Mức | Kiểm soát |
|---|---|---|
| Sửa P0 làm vỡ dữ liệu cũ | Cao | migration nullable, backfill, test trên DB copy |
| Hai đường hoàn thành tái phát | Cao | gom về 1 service, viết test chặn |
| Thiếu nhật ký → không truy vết | Cao | Phase 1 làm trước Phase 2/3 |
| Concurrency khi 2 shipper chốt | Trung bình | pessimistic lock + test |
| Phạm vi thuế phình to | Trung bình | chốt Q3 trước Phase 5 |
| Lệch giữa SQL script và JPA | Trung bình | quy ước ROADMAP mục 0.5 |

---

## 12. Việc làm ngay (next)

1. Chốt Q1 (đóng PO) với thầy nếu có thể.
2. Bắt đầu **Phase 0** — ưu tiên `T0.1` (cộng trùng vỏ) và `T0.3/T0.4` (báo cáo giao trực tiếp), vì đúng mạch màn hình đang làm dở.
3. Sau Phase 0 mới mở Phase 1 (nhật ký kho) — đây là nền cho mọi báo cáo sau này.
