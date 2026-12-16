# Bộ sơ đồ luồng hoạt động PolyGas

Thư mục này chứa **25 sơ đồ luồng hoạt động** của toàn bộ chức năng hệ thống PolyGas, đối chiếu trực tiếp từ mã nguồn backend (`controller`, `service`, `entity/enums`) và frontend (`router`, `views`, `services`) hiện có.

Mỗi sơ đồ gồm 3 file cùng tên:

- `.mmd` — mã nguồn Mermaid (có thể sửa và render lại).
- `.png` — ảnh raster độ phân giải 1.5x để xem/chèn vào tài liệu.
- `.svg` — ảnh vector sắc nét, phóng to không vỡ.

> Công cụ dựng ảnh: Mermaid 11.4.1 + puppeteer-core (Chrome headless). Nếu sửa `.mmd`, chạy lại script render để cập nhật `.png`/`.svg`.

## Danh mục sơ đồ

| # | File | Nội dung |
|---|------|----------|
| 00 | `00_tong_quan_he_thong` | Tổng quan kiến trúc: tác nhân (Guest/CUSTOMER/EMPLOYEE/ADMIN), cổng frontend, router guard theo vai trò và các nhóm chức năng nghiệp vụ. |
| 01 | `01_xac_thuc_va_ho_so` | Đăng ký khách hàng, đăng nhập/đăng xuất/khôi phục phiên (`GET /auth/me`), hồ sơ cá nhân, đổi mật khẩu, luồng Router Guard. |
| 02 | `02_thong_bao_va_gps` | Trung tâm thông báo (danh sách, số chưa đọc, đánh dấu đã đọc) và GPS shipper (cập nhật vị trí, bản đồ trực tuyến). |
| 03 | `03_nhan_su_vai_tro_audit` | Quản lý nhân sự, RBAC vai trò/quyền (`PermissionCode`, `vai_tro_quyen_pham_vi`), kiểm soát truy cập runtime, nhật ký kiểm toán. |
| 04 | `04_cua_hang_3d_va_gio_hang` | Cổng cửa hàng 3D công khai (`/shop`), chi tiết bình gas, giỏ hàng, đặt đơn online và cấu hình storefront của Admin. |
| 05 | `05_don_dat_gas_bao_gia` | Đặt gas → yêu cầu báo giá → Admin báo giá → khách xác nhận/từ chối → kiểm tra tồn kho → `PENDING`/`REJECTED`. |
| 06 | `06_dieu_phoi_phan_cong_huy` | Điều phối đơn tại `/orders`: báo giá, phân công/đổi shipper, hủy đơn có lý do, xóa đơn và các ràng buộc trạng thái. |
| 07 | `07_shipper_nhan_va_giao_hang` | Shipper nhận đơn (`accept`) và chốt giao (`complete`): giao đủ, giao một phần, thất bại/hoàn hàng, giao bù, tồn kho, COD, sổ vỏ. |
| 08 | `08_bao_cao_giao_gas_truc_tiep` | Shipper lập báo cáo giao gas trực tiếp: trừ tồn bình đầy, cộng vỏ rỗng thu về, ghi nhật ký kho và ảnh hưởng công nợ. |
| 09 | `09_cong_no_khach_va_thu_no` | Sổ nợ khách hàng (`/debts`) và thu nợ từng phần (`payDebt`), tự chuyển `PAID` khi thu đủ. |
| 10 | `10_cod_va_doi_soat_ca` | COD: ghi nhận tiền shipper thu (`recordCollection`), nộp quỹ (`submitToFund`), lập phiếu đối soát ca (OPEN → PENDING_CONFIRM → CONFIRMED/REJECTED), đối soát Payment. |
| 11 | `11_cong_no_vo_binh_khach` | Sổ công nợ vỏ bình khách: ghi GIVE_OUT/RETURN_IN, xử lý vỏ lạ (`FOREIGN` → `VO_TAP`), tăng tồn vỏ tốt, đối chiếu `reconcile` bằng bút toán ADJUST. |
| 12 | `12_kho_va_nhat_ky_bien_dong` | Quản lý kho, loại bình, cảnh báo tồn thấp; cơ chế `InventoryService` (khóa bi quan, idempotency) và nhật ký biến động kho theo loại tham chiếu. |
| 13 | `13_kiem_ke_kho` | Phiếu kiểm kê theo vòng đời DRAFT → IN_PROGRESS → COMPLETED/CANCELLED và cơ chế áp dụng tồn thực tế vào kho (adjust full, ghi đè empty). |
| 14 | `14_nha_cung_cap_va_vo_ncc` | Nhà cung cấp, mặt hàng cung ứng và sổ công nợ vỏ NCC: xem tổng hợp, lịch sử, số dư theo loại bình, ghi giao dịch RETURN/ADJUST; GRN confirm tự ghi vỏ đổi trả/nợ vỏ. |
| 15 | `15_don_mua_hang_po` | Đơn mua hàng NCC theo luồng mới: DRAFT → trình duyệt → duyệt nội bộ (vượt ngưỡng → Approval) → chờ NCC xác nhận → NCC CONFIRM/REJECT/QUOTE (báo giá lại, chia đợt, lưu lịch sử giá) → nhận hàng → đóng/hủy/xóa. |
| 16 | `16_phieu_nhan_hang_grn` | Phiếu nhận hàng GRN: tạo theo PO/đợt giao → count → inspect (Đạt/Hỏng/Sai YC/Trả lại + vỏ đổi/nợ) → confirm (cộng tồn hàng tốt, xử lý vỏ NCC, idempotent) → cập nhật đợt giao + trạng thái PO; cancel. |
| 17 | `17_hoa_don_ncc_va_cong_no` | Hóa đơn NCC: tạo từ GRN CONFIRMED (kể cả GRN theo đợt) hoặc nhập tay, chỉ tính hàng tốt, đối chiếu chênh lệch, ghi nhận công nợ phải trả (RECORDED), đánh dấu PAID, hủy. |
| 18 | `18_phe_duyet_vuot_nguong` | Phê duyệt vượt ngưỡng: `checkAndRequest` theo `ApprovalPolicy`, chống trùng, duyệt/từ chối có bình luận và hiện trạng tích hợp (chỉ PO đang nối). |
| 19 | `19_chi_phi_luong_hoa_hong` | Chi phí vận hành, cấu hình hoa hồng/công thức lương SpEL, nhập công – tính lương – chốt kỳ lương và hoa hồng cá nhân. |
| 20 | `20_dashboard_tai_chinh_bao_mat` | Dashboard điều hành & tài chính: quyền `DASHBOARD_VIEW`/`FINANCIAL_DASHBOARD_VIEW`, masking chi phí/lợi nhuận, xử lý lỗi 403. |
| 21 | `21_trang_thai_don_ban` | State machine đầy đủ của đơn bán (`CustomerOrderStatus`) kèm ghi chú ràng buộc `PATCH /status` vs `PUT /complete`. |
| 22 | `22_trang_thai_po` | State machine đơn mua hàng (`PurchaseOrderStatus`) theo luồng mới: duyệt lại khi QUOTE vượt ngưỡng, REJECTED terminal, bắt buộc nhập kho qua GRN và xác nhận NCC qua endpoint phản hồi. |
| 23 | `23_trang_thai_grn_hoa_don_doi_soat` | Vòng đời các chứng từ: GRN, đợt giao NCC, hóa đơn NCC, Payment COD, phiếu đối soát ca, phiếu kiểm kê kho. |
| 24 | `24_ma_tran_tac_dong_so` | Ma trận sự kiện nghiệp vụ → tác động lên tồn kho, vỏ NCC, nhật ký kho, phiếu giao, trạng thái PO/đợt giao, giá NCC, phê duyệt, công nợ, COD và thông báo. |

## Lưu ý phạm vi & hiện trạng mã nguồn

- Sơ đồ phản ánh đúng code hiện tại (nhánh `updateUI2/Lac`), bao gồm cả các giới hạn cố ý giữ nguyên:
  - Approval chỉ chặn chính thức ở luồng PO (`PurchaseOrderServiceImpl.approve`, ngưỡng 50 triệu); 4 loại còn lại mới có enum/chính sách, chưa nối vào nghiệp vụ.
  - GRN confirm đã tự ghi sổ vỏ NCC: `emptyExchanged` trừ tồn vỏ rỗng và trả nợ cũ (nếu vượt số bình tốt nhận vào), `emptyOwed` cộng `Supplier.owedEmptyQty`, `SupplierCylinderBalance` theo loại bình và `SupplierCylinderTransaction` DEBT_IMPORT.
  - Luồng PO dùng các bảng mới `phan_hoi_ncc_don_nhap`, `dot_giao_ncc`, `chi_tiet_dot_giao_ncc`, `lich_su_gia_ncc`, `so_du_vo_ncc`; giá NCC gần nhất lưu tại `SupplierItem.lastPriceUpdatedAt`.
  - `DashboardController` trả bộ chỉ tiêu tổng hợp mẫu; quyền và masking chi phí/lợi nhuận đã hoạt động.
- Mọi endpoint trong sơ đồ là endpoint thật của 28 controller trong `src/main/java/poly/duantn/controller/`.
