# CROSS-REVIEW — OPENCODE review KIRO (Phase 0 + Phase 1 P1-1/P1-2)

> Theo `PLAN_PHAN_CONG_KIRO_VS_OPENCODE.md` §14: OPENCODE review transaction, lock, idempotency, ledger đầy đủ, không set tồn tay, enum/transition đúng.
> Thời điểm review: 2026-12-12, sau khi chạy `mvn test` (59 test xanh) trên working tree hiện tại.

## 1. Kết quả đạt

| Hạng mục | Trạng thái | Ghi chú |
|----------|-----------|---------|
| P0-1 Một đường hoàn thành đơn | ✅ | `OrderCompletionService.complete(...)`; `updateOrderStatus(COMPLETED)` bị chặn bằng `BadRequestException`, có test |
| P0-2 Delivery report trừ tồn | ✅ | Trừ tồn + cộng vỏ có lock; idempotency key đã sửa theo từng phiếu (mục 2.1) |
| P0-5 PO chỉ cộng tồn 1 lần | ✅ | `stockPosted` + guard; terminal check đứng trước nên lần 2 bị chặn |
| P0-6 Lock khi cập nhật tồn | ✅ | `findByContainerTypeWithLock` dùng ở PO, stocktake, inventory service |
| P1-1 Entity/repo nhật ký kho | ✅ | Unique `idempotency_key`, 3 index, `@PrePersist` kiểm tra công thức tồn |
| P1-2 InventoryService | ⚠️ | Lock + ledger + adjust có lý do; còn 2 điểm cần sửa (mục 2.2, 2.3) |
| Không set tồn tay ngoài InventoryServiceImpl | ⚠️ | Sau P1-3 mới đạt; hiện PO/stocktake/order completion vẫn tự set (đúng lộ trình) |

## 2. Phát hiện cần xử lý

### 2.1. ĐÃ SỬA — Idempotency key của delivery report trùng giữa các phiếu
`service/impl/DeliveryReportServiceImpl.java:54-68`

```java
String idempotencyKey = String.format("DELIVERY_REPORT:pending:%s:OUT", inventory.getId());
```

- Lỗi cũ: key chỉ phụ thuộc `inventoryId`, **không phụ thuộc phiếu**. Phiếu thứ 2 trở đi cho cùng loại bình sẽ bị `existsByIdempotencyKey` coi là trùng → **không trừ tồn** nhưng vẫn lưu report → sai lệch tồn thực tế.
- `referenceId = "pending"` nên `nhat_ky_kho` không truy vết được về phiếu nào.
- **Đã sửa (OPENCODE, 2026-12-12):** sinh trước `reportId = UUID.randomUUID()`, key =
  `DELIVERY_REPORT:{reportId}:{inventoryId}:OUT`, `referenceId = reportId`, và set `report.id = reportId` trước khi `save`.
  Trừ tồn chạy trước khi lưu phiếu nên thiếu tồn → không tạo report (cùng transaction).
- Đã thêm test `createReport_secondReportUsesDifferentIdempotencyKey` (2 phiếu cùng loại bình → 2 key khác nhau).
- **KIRO lưu ý:** khi refactor P1-3 phải giữ key theo `reportId`, không quay lại key theo `inventoryId`/`"pending"`.

### 2.2. Nên sửa — Race giữa check idempotency và insert
`service/impl/InventoryServiceImpl.java` (`decreaseStock`/`increaseStock`/`adjust`): `existsByIdempotencyKey` chạy trước khi insert. Hai request đồng thời cùng key → request sau vi phạm unique constraint và trả 500 thay vì trả transaction cũ. Đề xuất: bắt `DataIntegrityViolationException` (hoặc `saveAndFlush`) rồi `findByIdempotencyKey(...)` trả kết quả cũ.

### 2.3. Nhỏ — `getHistory(containerType, limit)` chưa chặn `limit`
`limit <= 0` gây `IllegalArgumentException` từ `PageRequest`; `limit` quá lớn không bị giới hạn. Nên clamp 1..200 và validate `containerType` khác rỗng.

### 2.4. Nhỏ — `adjust()` sinh `referenceId` bằng `System.currentTimeMillis()`
`InventoryServiceImpl.java:215`: `referenceId` không ổn định giữa các lần retry (chỉ `idempotencyKey` ổn định). Nên cho caller truyền `referenceId` hoặc dùng chính `idempotencyKey` để tra cứu.

### 2.5. Thông tin — Repo nhật ký kho có thêm `JpaSpecificationExecutor`
OPENCODE đã thêm `JpaSpecificationExecutor<InventoryTransaction>` vào `repository/InventoryTransactionRepository.java` (thay đổi additive, không tạo method trùng) để P1-4 lọc động `containerType/type/from/to` mà không đưa tham số null vào SQL Server. KIRO lưu ý khi chỉnh file này.

## 3. Việc còn lại của Phase 1

- **P1-3 (KIRO):** refactor 4 flow sang `InventoryService`. Lưu ý giữ idempotency key delivery report theo `reportId` (mục 2.1). Sau P1-3, test P1-5 "hoàn thành đơn 2 dòng → 2 transaction" mới viết được.
- **P1-4 (OPENCODE):** ✅ đã xong (xem `TIEN_DO_OPENCODE.md`).
- **P1-5 (OPENCODE):** chờ P1-3.

## 4. Cập nhật sau Phase 1–6B (OPENCODE tự làm toàn bộ)

KIRO hết token; OPENCODE tiếp nhận các task còn lại. Kết quả rà soát:

| Hạng mục | Trạng thái | Ghi chú |
|----------|-----------|---------|
| P1-3 chuyển flow sang `InventoryService` | ✅ | Hoàn thành đơn dùng `decreaseStock`; kiểm kê dùng `adjust`; tồn vỏ chuyển Phase 4 |
| P1-5 test tích hợp | ✅ | `phase1/InventoryLedgerFlowTest`: report → ledger, 2 dòng → 2 key, retry idempotent, adjust before/after |
| Phase 2 GRN + PO | ✅ | Confirm GRN 1 lần, PO không cộng tồn, chặn `updateStatus(RECEIVED)` |
| Phase 3 COD + đối soát | ✅ | `Payment`/`CashSettlement`; giao một phần/thất bại/hoàn hàng; confirm 2 lần bị chặn |
| Phase 4 vỏ bình | ✅ | `CylinderService` ghi GIVE_OUT/RETURN_IN/ADJUST; công nợ vỏ = Σ giao − Σ trả + Σ điều chỉnh; backfill idempotent |
| Phase 5 hóa đơn NCC | ✅ | `DRAFT → RECORDED → PAID`; RECORDED là công nợ phải trả; đối soát GRN; unique `(supplierId, invoiceNumber)` |
| Phase 6A RBAC | ✅ | `PermissionCode`, `RoleDefinition`/`RolePermission`/`UserRole`, `@RequirePermission`, tokenVersion, 22 controller migrate |
| Phase 6B data scope | ✅ | `vai_tro_quyen_pham_vi` + `customer_portfolio`; shipper chỉ thấy đơn được phân công; sales chỉ thấy khách trong portfolio |
| Phase 6B audit | ✅ | `nhat_ky_kiem_toan` bất biến; `@Audit` trên PO/GRN/tồn/kiểm kê/COD/hóa đơn/vai trò; ghi `REQUIRES_NEW` |
| Phase 6B approval | ✅ | Ngưỡng lưu DB `chinh_sach_phe_duyet`; yêu cầu `yeu_cau_phe_duyet`; PO vượt ngưỡng bị chặn tới khi duyệt |
| Phase 6B role API | ✅ | Role/permission/user-role; guard OWNER cuối; revokeSessions + invalidate cache |
| Phase 6B masking | ✅ | Ẩn `costPrice`/`totalCost`/`totalProfit` theo `COST_VIEW`/`PROFIT_VIEW` |
| Test toàn bộ | ✅ | `mvn -B test`: 176 test, 0 failure, 0 error |

### Điểm cần review khi có người thứ hai
1. `DeliveryReport.deliveryResult/failureReason` là cột mới (nullable, default `DELIVERED`) — chạy với `ddl-auto=update`.
2. `CustomerOrderStatus` thêm `CONFIRMED/PARTIALLY_DELIVERED/FAILED`; luồng cũ `QUOTED → PENDING` vẫn giữ.
3. Giao thất bại ghi cặp bút toán `EXPORT` + `RETURN_IN` (net 0) để có vết `ORDER_RETURN`; nếu muốn chỉ ghi 1 bút toán hoàn kho thì cần đổi test `OrderCompletionPartialDeliveryTest`.
4. `Payment.idempotencyKey` sinh tự động khi client không truyền (theo đơn + số tiền + timestamp); API khuyến khích client truyền key.
5. `CashSettlementServiceImpl.reject` mở lại payment (`settlement = null`) để lập phiếu mới; payment đã `RECONCILED` không bị đụng.
6. **P6B-1:** scope được gắn theo từng quyền (`vai_tro_quyen_pham_vi`). Quyền không có dòng cấu hình mặc định `STORE_ALL` — muốn siết chặt phải seed đủ dòng cho mọi vai trò.
7. **P6B-4:** `ApprovalPolicy.thresholdAmount` là `Double`; hiện chỉ tích hợp chặn `PurchaseOrderServiceImpl.approve`. Các loại khác (`INVENTORY_ADJUSTMENT`, `PRICE_EXCEPTION`, `COD_RECONCILIATION_DISCREPANCY`, `SUPPLIER_PAYMENT`) đã có chính sách + API nhưng chưa gọi `checkAndRequest` trong luồng tương ứng — cần nối tiếp khi nghiệp vụ chốt cách xử lý.
8. **P6B-5:** `UserRole` thêm cột `ly_do` (nullable). Gán/thu vai trò gọi `revokeSessions` nên người dùng phải đăng nhập lại.
9. **P6B-6:** chưa có `DashboardController` phía backend; quyền `FINANCIAL_DASHBOARD_VIEW` hiện dùng để frontend ẩn menu. Nếu thêm API dashboard tài chính sau này phải gắn quyền này ở controller.


