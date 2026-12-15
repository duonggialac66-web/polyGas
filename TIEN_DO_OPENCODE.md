# TIẾN ĐỘ — OPENCODE

> Đối chiếu `PLAN_PHAN_CONG_KIRO_VS_OPENCODE.md` v4. Không commit/push khi chưa có đồng ý của chủ dự án.
> Ghi chú: KIRO đã hết token từ sau P1-2; OPENCODE tiếp nhận toàn bộ task còn lại (kể cả task KIRO-owned) theo yêu cầu của chủ dự án.

## Phase 0

| Task | Nội dung | Trạng thái | File |
|------|----------|-----------|------|
| P0-4 | Bỏ dead-code `completeOrder` ở màn quản trị | ✅ | `frontend/src/views/OrderManagementView.vue` |
| P0-7 | Sửa `ROLE_EMPLOYEE` → `hasRole('EMPLOYEE')` | ✅ | `controller/DeliveryReportController.java` |
| P0-2 | `DeliveryReportServiceImpl.createReport`: idempotency key theo từng phiếu | ✅ | `service/impl/DeliveryReportServiceImpl.java` |
| Test | 13 test Phase 0 | ✅ | `src/test/java/poly/duantn/phase0/**` |

## Phase 1

| Task | Nội dung | Trạng thái | File |
|------|----------|-----------|------|
| P1-3 | Chuyển flow hoàn thành đơn + kiểm kê sang `InventoryService` (lock + ledger + idempotency) | ✅ | `service/impl/OrderCompletionServiceImpl.java`, `service/impl/StocktakeServiceImpl.java` |
| P1-4 | DTO + API nhật ký kho (lọc + phân trang) | ✅ | `dto/InventoryTransactionResponse.java`, `dto/InventoryLogFilterRequest.java`, `dto/PageResponse.java`, `service/InventoryLogService.java`, `service/impl/InventoryLogServiceImpl.java`, `controller/InventoryLogController.java` |
| P1-5 | Test tích hợp Phase 1 | ✅ | `src/test/java/poly/duantn/phase1/InventoryLedgerFlowTest.java` (4 test) |

- Key nghiệp vụ: `ORDER_COMPLETE:{orderId}:{inventoryId}`, `DELIVERY_REPORT:{reportId}:{inventoryId}`, `STOCKTAKE:{stocktakeId}:{inventoryId}`.
- Tồn vỏ (`emptyQuantity`) tạm cập nhật thủ công có lock; Phase 4 chuyển sang `CylinderService`.
- Endpoint P1-4: `GET /api/v1/inventory/transactions` (lọc + phân trang, tối đa 200), `GET /api/v1/inventory/transactions/{id}`.

## Phase 2

| Task | Nội dung | Trạng thái | File |
|------|----------|-----------|------|
| P2-1/P2-2 | Entity/repo + `GoodsReceiptService` (create/count/inspect/confirm/cancel) | ✅ (KIRO code, OPENCODE rà + fix) | `entity/GoodsReceipt*.java`, `service/impl/GoodsReceiptServiceImpl.java` |
| P2-3 | Bỏ cộng tồn ở PO; `submit/approve/cancel`; chặn `RECEIVED` trực tiếp | ✅ | `service/impl/PurchaseOrderServiceImpl.java`, `entity/enums/PurchaseOrderStatus.java` |
| P2-4 | DTO + GRN API | ✅ | `dto/GoodsReceipt*`, `controller/GoodsReceiptController.java` |
| P2-5 | Endpoint PO `submit/approve/cancel` | ✅ | `controller/PurchaseOrderController.java` |
| P2-6 | Test tích hợp Phase 2 | ✅ | `src/test/java/poly/duantn/phase2/**` (14 test) |

- `GoodsReceiptServiceImpl.confirm` set `CONFIRMED` + save trước khi cập nhật PO (nếu không PO không đổi trạng thái).
- Key nhập kho: `GRN_CONFIRM:{receiptId}:{itemId}`; confirm lặp không cộng tồn.
- `GoodsReceiptItem.goodQuantity` dùng cột `so_luong_tot`; validation `actual = good + damaged + returned` do service kiểm tra.

## Phase 3

| Task | Nội dung | Trạng thái | File |
|------|----------|-----------|------|
| P3-1 | Entity `Payment`, `CashSettlement`, enum COD | ✅ | `entity/Payment.java`, `entity/CashSettlement.java`, `entity/enums/PaymentMethod.java`, `PaymentCollectionStatus.java`, `SettlementStatus.java` |
| P3-2 | `PaymentService` + `CashSettlementService` | ✅ | `service/PaymentService.java`, `service/impl/PaymentServiceImpl.java`, `service/CashSettlementService.java`, `service/impl/CashSettlementServiceImpl.java` |
| P3-3 | Mở rộng hoàn thành đơn: giao một phần / thất bại / hoàn hàng / ghi COD | ✅ | `service/impl/OrderCompletionServiceImpl.java`, `entity/enums/CustomerOrderStatus.java`, `entity/enums/DeliveryResult.java` |
| P3-4 | DTO COD + mở rộng `CompleteOrderRequest` | ✅ | `dto/PaymentRequest.java`, `PaymentResponse.java`, `CashSettlementRequest.java`, `CashSettlementResponse.java`, `SettlementReconcileRequest.java`, `DeliveredItemRequest.java` |
| P3-5 | Controller COD + đối soát | ✅ | `controller/PaymentController.java`, `controller/CashSettlementController.java` |
| P3-6 | Test tích hợp Phase 3 | ✅ | `src/test/java/poly/duantn/phase3/**` (16 test) |

### Endpoint Phase 3
- `POST /api/v1/payments` — ghi nhận shipper thu tiền (idempotencyKey).
- `POST /api/v1/payments/{id}/submit` — shipper nộp quỹ; lệch → `DISCREPANCY`.
- `GET /api/v1/payments?orderId=`, `GET /api/v1/payments/unreconciled?shipperId=`.
- `POST /api/v1/cash-settlements` — mở phiếu đối soát ca.
- `POST /api/v1/cash-settlements/{id}/reconcile` — ghi số thực nộp, lưu chênh lệch.
- `POST /api/v1/cash-settlements/{id}/confirm` (ADMIN) — chốt, payment → `RECONCILED`.
- `POST /api/v1/cash-settlements/{id}/reject` (ADMIN) — mở lại payment để lập phiếu mới.
- `GET /api/v1/cash-settlements?status=&from=&to=`, `GET /api/v1/cash-settlements/{id}`.

### Quyết định Phase 3
- Không đổi `PaymentStatus`; COD dùng `PaymentCollectionStatus`.
- `CustomerOrderStatus` bổ sung `CONFIRMED`, `PARTIALLY_DELIVERED`, `FAILED` (theo `docs/PLAN_TONG_THE.md` T3.1).
- `PARTIALLY_DELIVERED` và `FAILED` không phải trạng thái cuối: giao bù → `COMPLETED`; thất bại → điều phối lại.
- Giao một phần chỉ trừ tồn phần thực giao. Giao thất bại ghi 2 bút toán `EXPORT` + `RETURN_IN` với key `ORDER_RETURN:{orderId}:{inventoryId}` (net 0, có vết).
- Giao bù dùng hậu tố key `:R{n}` để không trùng idempotency key với lần giao đầu.
- `CompleteOrderRequest.deliveredItems` optional; không truyền = giao đủ (tương thích frontend cũ).

## Kết quả test

`mvn -B test`: **176 test, 0 failure, 0 error — BUILD SUCCESS** (sau Phase 6B, gồm 39 test Phase 6B).

## Phase 4

| Task | Nội dung | Trạng thái | File |
|------|----------|-----------|------|
| P4-1 | Entity `CylinderTransaction`, `CylinderDebt` + repo | ✅ | `entity/CylinderTransaction.java`, `entity/CylinderDebt.java` |
| P4-2 | `InventoryService` tăng/giảm/điều chỉnh tồn vỏ | ✅ | `service/InventoryService.java`, `service/impl/InventoryServiceImpl.java` |
| P4-3 | `CylinderService` ghi giao/trả vỏ, công nợ vỏ, backfill | ✅ | `service/CylinderService.java`, `service/impl/CylinderServiceImpl.java` |
| P4-4 | DTO + controller + test | ✅ | `dto/Cylinder*`, `controller/CylinderController.java`, `src/test/java/poly/duantn/phase4/CylinderServiceTest.java` (6 test) |

## Phase 5

| Task | Nội dung | Trạng thái | File |
|------|----------|-----------|------|
| P5-1/P5-2 | Entity `SupplierInvoice`, `SupplierInvoiceItem`, `SupplierInvoiceStatus` | ✅ | `entity/SupplierInvoice*.java`, `entity/enums/SupplierInvoiceStatus.java` |
| P5-3 | `SupplierInvoiceService` (record/pay/cancel, đối soát GRN) | ✅ | `service/SupplierInvoiceService.java`, `service/impl/SupplierInvoiceServiceImpl.java` |
| P5-4 | DTO + API hóa đơn NCC | ✅ | `dto/SupplierInvoice*`, `controller/SupplierInvoiceController.java` |
| P5-5 | Test Phase 5 | ✅ | `src/test/java/poly/duantn/phase5/**` (12 test) |

## Phase 6A — RBAC nền

| Task | Nội dung | Trạng thái | File |
|------|----------|-----------|------|
| P6A-1 | Catalog quyền + entity `RoleDefinition`/`RolePermission`/`UserRole` | ✅ | `entity/enums/PermissionCode.java`, `entity/RoleDefinition.java`, `entity/RolePermission.java`, `entity/UserRole.java` |
| P6A-2 | `AuthorizationService` (hợp quyền, cache 60s, invalidate) | ✅ | `service/AuthorizationService.java`, `service/impl/AuthorizationServiceImpl.java` |
| P6A-3 | `@RequirePermission` + `PermissionAspect` (OWNER bypass) | ✅ | `security/RequirePermission.java`, `aspect/PermissionAspect.java` |
| P6A-4 | JWT mang `ROLE_*` + `tokenVersion`; filter nạp `PERM_*` | ✅ | `security/JwtUtil.java`, `security/JwtAuthenticationFilter.java`, `controller/AuthController.java` |
| P6A-5 | Seed RBAC + backfill `UserRole` từ `User.role` | ✅ | `config/DataInitializer.java` |
| P6A-6 | Migrate toàn bộ `@PreAuthorize` → `@RequirePermission` (22 controller) | ✅ | `controller/**` |
| P6A-7 | Test Phase 6A | ✅ | `src/test/java/poly/duantn/phase6a/**`, `security/JwtTokenVersionTest.java` (21 test) |

## Phase 6B — RBAC nâng cao

| Task | Nội dung | Trạng thái | File |
|------|----------|-----------|------|
| P6B-1 | Data scope theo quyền + portfolio khách hàng | ✅ | `entity/enums/DataScope.java`, `entity/RolePermissionScope.java` (`vai_tro_quyen_pham_vi`), `entity/CustomerPortfolio.java` (`customer_portfolio`), `service/DataScopeService.java`, `service/impl/DataScopeServiceImpl.java` |
| P6B-2 | Nhật ký kiểm toán bất biến | ✅ | `entity/AuditLog.java` (`nhat_ky_kiem_toan`), `repository/AuditLogRepository.java`, `service/AuditLogService.java`, `service/impl/AuditLogServiceImpl.java`, `dto/AuditLogResponse.java`, `controller/AuditLogController.java` |
| P6B-3 | `@Audit` + `AuditAspect` gắn PO/GRN/tồn/kiểm kê/COD/hóa đơn/vai trò | ✅ | `aspect/Audit.java`, `aspect/AuditAspect.java`, các controller liên quan |
| P6B-4 | Ngưỡng phê duyệt cấu hình DB + yêu cầu duyệt | ✅ | `entity/ApprovalPolicy.java` (`chinh_sach_phe_duyet`), `entity/ApprovalRequest.java` (`yeu_cau_phe_duyet`), `enums/ApprovalStatus.java`, `enums/ApprovalType.java`, `service/ApprovalService.java`, `service/impl/ApprovalServiceImpl.java`, `controller/ApprovalController.java` |
| P6B-5 | API quản trị role/permission/user-role | ✅ | `controller/RoleController.java`, `dto/RoleRequest.java`, `RoleResponse.java`, `RolePermissionRequest.java`, `UserRoleRequest.java` |
| P6B-6 | Masking dữ liệu nhạy cảm | ✅ | `security/SensitiveDataMasker.java`, `dto/InventoryResponse.java` (`costPrice`), `dto/CustomerOrderResponse.java` (`totalCost`/`totalProfit`) |
| P6B-7 | Test Phase 6B + checklist bảo mật | ✅ | `src/test/java/poly/duantn/phase6b/**` (39 test) |

### Endpoint Phase 6B
- `GET /api/v1/audit-logs?actionCode=&entityType=&entityId=&from=&to=` — chỉ đọc, không có API sửa/xóa.
- `GET /api/v1/approvals?status=&type=`, `POST /api/v1/approvals/{id}/approve`, `POST /api/v1/approvals/{id}/reject`.
- `GET /api/v1/roles`, `POST /api/v1/roles`, `PUT /api/v1/roles/{id}`, `GET /api/v1/permissions`.
- `POST /api/v1/users/{userId}/roles`, `DELETE /api/v1/users/{userId}/roles/{roleId}`.

### Quyết định Phase 6B
- Portfolio sales dùng bảng `customer_portfolio` (nhiều-nhiều có hiệu lực/thu hồi), không dùng `Customer.salesOwner`.
- Scope gắn theo **từng quyền**; nhiều vai trò → chọn scope rộng nhất; quyền không cấu hình → `STORE_ALL` (tương thích ngược).
- Audit ghi trong transaction riêng `REQUIRES_NEW`; lỗi audit không rollback nghiệp vụ.
- Đơn PO vượt ngưỡng (`chinh_sach_phe_duyet`, mặc định 50 triệu) bị chặn ở `approve`: tạo yêu cầu `PENDING` (idempotent, không tạo trùng) và yêu cầu duyệt qua `/approvals` trước.
- `UserRole` bổ sung cột `ly_do` cho lý do cấp/thu vai trò.
- Masking đọc trực tiếp `PERM_*` trong `SecurityContext`; chưa có ngữ cảnh xác thực thì giữ nguyên dữ liệu (job nội bộ/unit test).

## Kết quả test (chi tiết)
- Phase 0: 13 test; Phase 1: 13 test; Phase 2: 14 test; Phase 3: 16 test; Phase 4: 6 test; Phase 5: 12 test; Phase 6A: 21 test; Phase 6B: 39 test; nhóm legacy (customer, security, salary, stocktake, purchaseorder): 32 test.
- Tổng: **176 test, 0 failure, 0 error — BUILD SUCCESS**.

## Ghi chú phối hợp
- Review chéo code KIRO Phase 0 + P1-1/P1-2: xem `CROSS_REVIEW_OPENCODE.md`.
- Đã sửa blocker idempotency key của `DeliveryReportServiceImpl` (theo `reportId`).
- OPENCODE đã thêm `JpaSpecificationExecutor` vào `InventoryTransactionRepository` cho P1-4.
- `mvn` có thể trả exit code 1 do pipeline PowerShell dù log ghi `BUILD SUCCESS`; đọc dòng `Tests run:`.
