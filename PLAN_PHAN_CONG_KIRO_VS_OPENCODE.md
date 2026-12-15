# 🎯 PLAN PHÂN CÔNG KIRO vs OPENCODE — v4.0 FINAL

**Dự án:** PolyGas — Hệ thống quản lý gas
**Phiên bản:** v4.0 FINAL (hợp nhất header + Phase 0 đã sửa + toàn bộ phase còn thiếu)
**Cập nhật:** 13/12/2026
**Căn cứ:**
- `docs/BPS_PolyGas_v3.md` — nghiệp vụ chuẩn
- `docs/PolyGas_BPS_Phan_quyen_linh_hoat_v2.docx` — RBAC/permission catalog
- `docs/ERD_v2.md`, `docs/PHASE_A_BUSINESS_FLOWS.md`
- `docs/ARCHITECTURAL_DECISIONS.md`
- Code thật trong `src/main/java/poly/duantn`

**Trạng thái:** ✅ Sẵn sàng thi công — còn 5 quyết định cần chốt ở §17.
**Thay thế:** `PLAN_V4_HEADER.md`, `PLAN_V4_PHASE_0.md` và bản header 179 dòng trước đó. Các file này chỉ giữ làm lịch sử, **không dùng để thi công**.

> **Đọc nhanh:** §1 quy tắc chia file → §3 lộ trình → **§18 bảng giao việc cuối cùng**.

---

## 0. TÓM TẮT 1 PHÚT

| Ai | Làm gì | Không làm gì |
|----|--------|--------------|
| **KIRO** | `entity/**`, `repository/**`, `service/**`, `config/DataInitializer.java`, `DuAnTnApplication.java`, `util/**` | Không sửa controller, dto, security, pom, properties |
| **OPENCODE** | `controller/**`, `dto/**`, `security/**`, `exception/**`, `config/**` (trừ DataInitializer), `aspect/**`, `pom.xml`, `application.properties`, `frontend/**` | Không sửa entity, repository, service, DataInitializer |
| **BẠN** | Chốt nghiệp vụ, UAT, merge `develop`, quyết định khi 2 bên bất đồng | Không code trực tiếp vào file của 2 bên |

**Quy trình 1 phase:**

```
OPENCODE chốt DTO/API contract
        ↓
KIRO implement entity → repository → service (trả đúng DTO contract)
        ↓
OPENCODE nối controller + permission + test API
        ↓
KIRO test service · OPENCODE test API
        ↓
Cross-review chéo → merge KIRO trước, OPENCODE sau
```

---

## 1. NGUYÊN TẮC PHÂN CÔNG

### 1.1. Ba quy tắc VÀNG

```
❌ KHÔNG BAO GIỜ 2 người cùng sửa 1 file trong cùng 1 phase
✅ Mỗi task có đúng 1 owner và 1 danh sách file được phép sửa
✅ Review chéo bắt buộc trước khi merge vào develop
```

Ngoại lệ duy nhất: **file dùng chung** ở §1.3. Muốn sửa file dùng chung phải:
1. Tạo task riêng, ghi rõ file + lý do.
2. Thông báo người kia trước khi bắt đầu.
3. Không gộp thay đổi file dùng chung vào PR của task khác.

### 1.2. Bảng ownership theo package (đường dẫn thật)

| Đường dẫn | Owner | Ghi chú |
|-----------|-------|---------|
| `src/main/java/poly/duantn/entity/**` | **KIRO** | Gồm `entity/enums/**` |
| `src/main/java/poly/duantn/repository/**` | **KIRO** | |
| `src/main/java/poly/duantn/service/**` | **KIRO** | Cả interface và `impl/**` |
| `src/main/java/poly/duantn/controller/**` | **OPENCODE** | |
| `src/main/java/poly/duantn/dto/**` | **OPENCODE** | |
| `src/main/java/poly/duantn/security/**` | **OPENCODE** | `JwtUtil`, filter, `SecurityConfig`, cookie |
| `src/main/java/poly/duantn/exception/**` | **OPENCODE** | |
| `src/main/java/poly/duantn/config/**` (trừ `DataInitializer.java`) | **OPENCODE** | `CorsConfig`, `WebMvcConfig`, `PasswordEncoderConfig` |
| `src/main/java/poly/duantn/aspect/**` | **OPENCODE** | Tạo mới ở Phase 6 |
| `src/main/java/poly/duantn/util/**` | **KIRO** | `NameHashUtil` |
| `frontend/**` | **OPENCODE** | Làm song song khi chờ KIRO |
| `src/test/java/poly/duantn/**` | **Chủ code** | Test file nào do người viết production class đó sở hữu; test tích hợp/API do OPENCODE sở hữu |

### 1.3. File dùng chung (bắt buộc khai báo task riêng)

| File | Owner | Ai được nhờ sửa | Task dự kiến |
|------|-------|-----------------|--------------|
| `pom.xml` | **OPENCODE** | OPENCODE | P6A-5 thêm `spring-boot-starter-aop` |
| `src/main/resources/application.properties` | **OPENCODE** | OPENCODE | P6A (cache/feature flag), P6B |
| `src/main/java/poly/duantn/config/DataInitializer.java` | **KIRO** | KIRO | P6A-3 seed role/permission + backfill |
| `src/main/java/poly/duantn/exception/GlobalExceptionHandler.java` | **OPENCODE** | OPENCODE | P6A-5 thêm handler 403 |
| `src/main/java/poly/duantn/security/SecurityConfig.java` | **OPENCODE** | OPENCODE | P6A-4/P6A-6 |
| `src/main/java/poly/duantn/DuAnTnApplication.java` | **KIRO** | KIRO | Chỉ sửa nếu thật cần |
| `src/main/java/poly/duantn/config/WebMvcConfig.java` | **OPENCODE** | OPENCODE | P6A-5 nếu dùng interceptor |

### 1.4. Contract-first (bắt buộc để 2 bên chạy song song)

Trước khi KIRO viết service, OPENCODE phải tạo **DTO skeleton** (đúng tên field, đúng kiểu) và **interface service** do KIRO chốt. Hai bên thống nhất trong PR description:

```java
// Ví dụ contract Phase 1 — OPENCODE tạo DTO, KIRO implement service
public interface InventoryService {
    Inventory increase(String containerType, int quantity,
                       InventoryTransactionType type, String refType, UUID refId,
                       String note, String idempotencyKey);
    Inventory decrease(String containerType, int quantity,
                       InventoryTransactionType type, String refType, UUID refId,
                       String note, String idempotencyKey);
    Inventory adjust(String containerType, int newQuantity,
                     String reason, String idempotencyKey);
}
```

Nếu DTO phải đổi giữa chừng: **OPENCODE sửa DTO trước**, báo KIRO, rồi KIRO mới sửa service. Không sửa ngược.

### 1.5. Branch / PR / merge

```
phase{N}/{owner}-{task-id}-{slug}

Ví dụ:
phase0/kiro-p0-1-shell-return
phase0/opencode-p0-4-complete-endpoint
phase1/kiro-p1-1-inventory-transaction
phase1/opencode-p1-4-inventory-log-api
```

- Mỗi task = 1 branch = 1 PR nhỏ.
- PR phải ghi: task ID, file đã sửa, cách test, ảnh hưởng frontend.
- **Merge order trong 1 phase:** KIRO merge trước → OPENCODE rebase → merge sau.
- Không merge khi chưa có cross-review (§14).
- Không commit/push nếu BẠN chưa đồng ý.

### 1.6. Definition of Done cho 1 task

- [ ] Code compile (`mvn -q -DskipTests package` hoặc IDE build).
- [ ] Có unit test cho logic mới (service: KIRO, controller: OPENCODE).
- [ ] Không sửa file ngoài danh sách cho phép.
- [ ] Không đổi tên field/endpoint cũ nếu chưa có task migration.
- [ ] Cập nhật `docs/` nếu thay đổi contract.
- [ ] PR có mô tả + cách test thủ công.
- [ ] Cross-review bởi người kia.

---

## 2. QUYẾT ĐỊNH KIẾN TRÚC ĐÃ CHỐT

### 2.1. Một kho — một tenant

- Schema `ton_kho` **không** có `warehouse_id`, `chi_nhanh_id`, `tenant_id`.
- Không tạo bảng `tenant`, `organization`, `warehouse`.
- Lý do: BPS v3 §1.4 và `docs/ARCHITECTURAL_DECISIONS.md` chốt 1 cửa hàng, 1 kho vật lý.
- Hệ quả: mọi nghiệp vụ kho dùng `Inventory.containerType` làm khóa nghiệp vụ.
- **Không** thêm trường `warehouse` vào `Inventory` trừ khi BẠN đổi quyết định.

### 2.2. OWNER

- Thêm `OWNER` vào enum `entity/enums/Role.java` (giữ nguyên `ADMIN`, `EMPLOYEE`, `CUSTOMER`).
- `OWNER` là role hệ thống, bảo vệ bằng guard ở service:
  1. Chỉ `OWNER` được cấp/thu role `OWNER`.
  2. Không được xóa/khóa/tước quyền `OWNER` cuối cùng (BR-024).
  3. `OWNER` không tự đổi role của chính mình.
- Sau backfill P6A-3:
  - User `admin` nhận `UserRole → OWNER` (RBAC). **Cột legacy `User.role` vẫn là `ADMIN`** để không vỡ JWT/login cũ.
  - `accountant` nhận `UserRole → ACCOUNTANT`; legacy vẫn `ADMIN`.
  - `shipper01/02` nhận `UserRole → SHIPPER`; legacy vẫn `EMPLOYEE`.
  - `customer01` giữ `Role.CUSTOMER`, **không** tạo `UserRole`.
- Từ Phase 6A, `PUT /users/{id}` **không** dùng để cấp quyền; cấp/thu quyền đi qua `/users/{id}/roles` (P6B-5).

### 2.3. Mô hình RBAC thống nhất

```
PermissionCode (enum, read-only catalog)
        ↑ gán vào
RoleDefinition (bảng vai_tro_he_thong)
        ↑ gán cho user qua
UserRole (bảng nguoi_dung_vai_tro, có validFrom/validTo, assignedBy)
        ↑ kèm
RolePermissionScope (bảng phạm vi dữ liệu theo từng permission — Phase 6B)
```

- **Không** tạo entity tên `Role` (trùng enum `entity.enums.Role`). Tên entity mới là `RoleDefinition`.
- **Không** cho Admin tự nhập permission code. Catalog là enum cố định; API chỉ đọc.
- `User.role` (cột `vai_tro`) giữ vai trò **legacy primary role**:
  - Dùng cho storefront, đăng ký khách, lọc nhân viên, báo cáo cũ.
  - **Không** dùng để cấp quyền API sau Phase 6A.
- Quyền hiệu lực = hợp của tất cả `RoleDefinition` đang active trong `UserRole` còn hiệu lực (BR-026).
- Permission catalog lấy theo `docs/PolyGas_BPS_Phan_quyen_linh_hoat_v2.docx` §15.4 (xem Phụ lục A).

### 2.4. Không đổi `PaymentStatus`

- `PaymentStatus` hiện có `PAID`, `DEBT`, `TRANSFER` — dùng cho `DeliveryReport`.
- **Không** thêm giá trị COD vào enum này.
- COD dùng enum mới `PaymentCollectionStatus`:
  `COLLECTED_BY_SHIPPER`, `SUBMITTED`, `RECONCILED`, `DISCREPANCY`.
- `CashSettlement` dùng enum mới `SettlementStatus`:
  `OPEN`, `PENDING_CONFIRM`, `CONFIRMED`, `REJECTED`.

### 2.5. Không dùng MapStruct

- Dùng mapper thủ công (`static fromEntity`, builder) như code hiện tại.
- Chỉ thêm MapStruct nếu có task riêng được BẠN duyệt + sửa `pom.xml`.

### 2.6. Bổ sung enum trạng thái (KIRO làm, OPENCODE đọc)

| Enum hiện tại | Giá trị hiện có | Bổ sung | Ghi chú |
|---------------|-----------------|---------|---------|
| `PurchaseOrderStatus` | `DRAFT`, `CONFIRMED`, `RECEIVED`, `CANCELLED` | `SUBMITTED`, `PARTIALLY_RECEIVED`, `CLOSED` | Giữ giá trị cũ để không vỡ dữ liệu |
| `CustomerOrderStatus` | `QUOTE_REQUESTED`, `QUOTED`, `PENDING`, `ASSIGNED`, `DELIVERING`, `COMPLETED`, `REJECTED`, `CANCELLED` | `CONFIRMED`, `PARTIALLY_DELIVERED` | Cập nhật `canTransitionTo()` |
| `Role` | `ADMIN`, `EMPLOYEE`, `CUSTOMER` | `OWNER` | Không bỏ giá trị cũ |

---

## 3. LỘ TRÌNH TỔNG QUAN

| Phase | Nội dung | Thời lượng | KIRO | OPENCODE | Phụ thuộc |
|-------|----------|-----------|------|----------|-----------|
| **0** | Sửa 5 bug critical | 4 ngày | 4 task | 3 task | — |
| **1** | Nhật ký kho + InventoryService | 6 ngày | 3 task | 2 task | Phase 0 |
| **2** | GRN + mua hàng nhiều đợt | 9 ngày | 3 task | 3 task | Phase 1 |
| **3** | Giao hàng + COD + đối soát | 10 ngày | 3 task | 3 task | Phase 1 |
| **4** | Vỏ bình + công nợ vỏ | 8 ngày | 3 task | 2 task | Phase 1, 3 |
| **5** | Hóa đơn NCC + thuế | 7 ngày | 2 task | 2 task | Phase 2 |
| **6A** | RBAC Foundation | 8 ngày | 3 task | 4 task | Phase 0 (khuyến nghị sớm) |
| **6B** | RBAC Advanced | 9 ngày | 3 task | 4 task | Phase 6A |
| | **Tổng** | **~61 ngày (~12–13 tuần)** | | | |

> **Khuyến nghị:** BPS §18 xem RBAC là nền MVP. Nếu muốn đúng BPS, chạy **Phase 6A ngay sau Phase 0**, trước Phase 1. Khi đó 34 annotation cũ được migrate sớm và mọi controller mới dùng permission ngay từ đầu. Lộ trình trên giữ thứ tự 0→6 để khớp `docs/PLAN_TONG_THE.md`; việc đổi thứ tự chỉ cần BẠN chốt.

---

## 4. PHASE 0 — SỬA 5 BUG CRITICAL (4 ngày)

**Mục tiêu:** chặn sai số liệu trước khi thêm tính năng. Không thêm entity mới ngoài `OrderCompletionService` (interface + impl).

### P0-1 — Fix cộng trùng vỏ + nhân bản tiền thực thu

- **Owner:** KIRO · **Ước lượng:** 1 ngày · **Branch:** `phase0/kiro-p0-1-shell-return`
- **File:** `service/impl/CustomerOrderServiceImpl.java`
- **Hiện trạng (đã kiểm chứng):**
  - `completeOrder()` lặp `order.getItems()`, bên trong lại lặp `request.getShellReturns()`.
  - Đơn 2 dòng hàng → danh sách vỏ được xử lý 2 lần, cộng kho 2 lần, tạo `DeliveryReportShellReturn` trùng.
  - `actualReceived` được gán **toàn bộ** cho **từng** `DeliveryReport` của từng dòng hàng → doanh thu/công nợ bị nhân bản theo số dòng.
- **Việc phải làm:**
  1. Xử lý `shellReturns` **một lần** ngoài vòng lặp item.
  2. Chỉ cộng `emptyQuantity` một lần cho mỗi `inventoryId`.
  3. Gắn toàn bộ `DeliveryReportShellReturn` vào **report đầu tiên**; các report sau để rỗng.
  4. Cộng tiền bù vỏ lạ **một lần**, sau đó phân bổ `actualReceived` theo tỷ lệ `lineTotal / orderTotal`; dòng cuối nhận phần dư để tổng khớp tuyệt đối.
  5. `emptyReturnedQty`/`damagedEmptyQty` chỉ ghi ở report đầu tiên.
- **Nghiệm thu:**
  - Đơn 2 dòng + 2 loại vỏ → chỉ 2 bản ghi vỏ, `emptyQuantity` tăng đúng 1 lần.
  - `sum(actualReceived của các report) == request.actualReceived + tổng tiền bù vỏ lạ` (nếu có).
  - Có unit test cho 1 dòng, 2 dòng, 2 dòng + vỏ lạ.

### P0-2 — Báo cáo giao hàng phải trừ tồn

- **Owner:** KIRO · **Ước lượng:** 1 ngày · **Branch:** `phase0/kiro-p0-2-delivery-stock`
- **File:** `service/impl/DeliveryReportServiceImpl.java`
- **Hiện trạng:** `createReport()` chỉ lưu `DeliveryReport`, **không** trừ `fullQuantity`, **không** cộng vỏ.
- **Việc phải làm:**
  1. Trong `@Transactional`: đọc `Inventory` theo `request.inventoryId` để lấy `containerType`, sau đó khóa bằng `findByContainerTypeWithLock(containerType)`. Không cập nhật trên entity đọc bằng `findById` thường.
  2. Kiểm tra đủ tồn; nếu thiếu → `BadRequestException` rõ loại bình + số lượng.
  3. Trừ `fullQuantity` theo `request.quantity`.
  4. Cộng `emptyQuantity` theo `request.emptyReturnedQty`.
  5. Ghi log `DeliveryReport` + biến động tồn (Phase 1 sẽ thay bằng `InventoryService`).
- **Nghiệm thu:** tạo report thành công → tồn giảm đúng; tạo report khi thiếu tồn → 400, không lưu report.
- **Lưu ý:** chưa xử lý idempotency ở Phase 0; Phase 1 bổ sung `idempotencyKey`.

### P0-3 — Một đường hoàn thành đơn duy nhất

- **Owner:** KIRO · **Ước lượng:** 1 ngày · **Branch:** `phase0/kiro-p0-3-order-completion`
- **File:**
  - `service/OrderCompletionService.java` (mới)
  - `service/impl/OrderCompletionServiceImpl.java` (mới)
  - `service/impl/CustomerOrderServiceImpl.java` (sửa)
- **Hiện trạng:** có 2 đường chốt đơn:
  1. `completeOrder()` — tạo report, trừ tồn, cộng vỏ, set `COMPLETED`.
  2. `updateStatus(..., COMPLETED)` — gọi `applyCompletionToInventory()`.
- **Việc phải làm:**
  1. Tạo `OrderCompletionService.complete(UUID orderId, CompleteOrderRequest request, String currentUsername)`.
  2. Chuyển toàn bộ logic `completeOrder()` sang impl mới.
  3. `CustomerOrderServiceImpl.completeOrder()` delegate sang `OrderCompletionService` (không giữ logic trùng).
  4. `updateStatus(COMPLETED)` **chặn** bằng `BadRequestException("Vui lòng dùng chức năng Hoàn thành giao hàng")`.
  5. Xóa/absorb `applyCompletionToInventory()`.
- **Nghiệm thu:** chỉ còn 1 nơi set `COMPLETED` + trừ tồn; gọi `PATCH /status` với `COMPLETED` trả 400.

### P0-4 — Nối controller + frontend sang đường hoàn thành mới

- **Owner:** OPENCODE · **Ước lượng:** 0,5 ngày · **Branch:** `phase0/opencode-p0-4-complete-endpoint`
- **File:**
  - `controller/CustomerOrderController.java`
  - `frontend/src/views/DeliveryReportsView.vue` (và màn hình shipper liên quan)
- **Việc phải làm:**
  1. `PUT /api/v1/customer-orders/{id}/complete` gọi `OrderCompletionService.complete(...)` (không gọi service cũ).
  2. Rà toàn bộ frontend đang gọi `PATCH /{id}/status` với `COMPLETED` → đổi sang `/complete`.
  3. Không đổi response DTO.
- **Nghiệm thu:** shipper hoàn thành đơn từ UI → đúng 1 report, tồn đúng; không còn call `status=COMPLETED`.

### P0-5 — PO không cộng tồn lặp lại

- **Owner:** KIRO · **Ước lượng:** 0,5 ngày · **Branch:** `phase0/kiro-p0-5-po-idempotent`
- **File:** `entity/PurchaseOrder.java`, `service/impl/PurchaseOrderServiceImpl.java`
- **Hiện trạng:** `updateStatus()` gọi `applyReceiptToInventory()` mỗi lần status = `RECEIVED`; gọi lại API có thể cộng tồn lần nữa.
- **Việc phải làm:**
  1. Thêm `Boolean stockPosted = false` vào `PurchaseOrder`.
  2. Chỉ `applyReceiptToInventory` khi `!stockPosted`; sau khi cộng set `stockPosted = true`.
  3. Nếu status đã `RECEIVED` và `stockPosted = true` → trả lỗi “PO đã nhập kho”.
- **Nghiệm thu:** gọi `updateStatus(RECEIVED)` 2 lần → tồn chỉ tăng 1 lần.
- **Ghi chú:** Phase 2 sẽ **bỏ hẳn** cộng tồn ở PO và chuyển sang GRN.

### P0-6 — Dùng lock có sẵn, không tạo method trùng

- **Owner:** KIRO · **Ước lượng:** 0,5 ngày · **Branch:** `phase0/kiro-p0-6-reuse-lock`
- **File:** `service/impl/CustomerOrderServiceImpl.java`, `service/impl/PurchaseOrderServiceImpl.java`, `service/impl/StocktakeServiceImpl.java`
- **Việc phải làm:**
  1. Dùng `InventoryRepository.findByContainerTypeWithLock(String)` đã có.
  2. Không thêm `findByContainerTypeForUpdate`.
  3. Mọi chỗ đọc-sửa-ghi `Inventory` phải nằm trong `@Transactional` và dùng lock.
- **Nghiệm thu:** không còn `findById` đơn thuần để cập nhật tồn; grep `findByContainerTypeForUpdate` = 0.

### P0-7 — Sửa annotation sai + regression test/smoke API

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase0/opencode-p0-7-tests`
- **File:**
  - `controller/DeliveryReportController.java`
  - `src/test/java/poly/duantn/phase0/**`
  - `scripts/smoke-phase0.ps1` (nếu có)
- **Việc phải làm:**
  1. Sửa `@PreAuthorize("hasAnyRole('EMPLOYEE', 'ROLE_EMPLOYEE')")` → `hasRole('EMPLOYEE')` (bug `hasAnyRole` tự thêm `ROLE_`).
  2. Viết test tích hợp: hoàn thành đơn 2 dòng, report lẻ, PO receive 2 lần, thiếu tồn.
  3. Tạo smoke script gọi API thật khi có DB.
- **Nghiệm thu:** test Phase 0 xanh; không còn annotation `ROLE_EMPLOYEE` lồng trong `hasAnyRole`.

### Merge Phase 0

```
1. KIRO: P0-1 → P0-2 → P0-3 → P0-5 → P0-6  → develop
2. OPENCODE rebase → P0-4 → P0-7 → develop
3. BẠN: UAT 5 kịch bản ở docs/PHASE_A_BUSINESS_FLOWS.md
```

**Checkpoint Phase 0:** build pass; 5 bug có test; không file conflict; frontend shipper hoàn thành đơn đúng.

---

## 5. PHASE 1 — NHẬT KÝ KHO + INVENTORYSERVICE (6 ngày)

### P1-1 — Entity/Repository nhật ký kho

- **Owner:** KIRO · **Ước lượng:** 1,5 ngày · **Branch:** `phase1/kiro-p1-1-inventory-transaction`
- **File mới:**
  - `entity/InventoryTransaction.java` → bảng `nhat_ky_kho`
  - `entity/enums/InventoryTransactionType.java` (`IMPORT`, `EXPORT`, `ADJUST`, `RETURN_IN`, `RETURN_OUT`, `TRANSFER`, `STOCKTAKE`)
  - `entity/enums/InventoryReferenceType.java` (`PURCHASE_ORDER`, `GOODS_RECEIPT`, `CUSTOMER_ORDER`, `DELIVERY_REPORT`, `STOCKTAKE`, `MANUAL`)
  - `repository/InventoryTransactionRepository.java`
- **Field tối thiểu:** `id`, `inventory`, `containerType` (snapshot), `type`, `direction` (`IN`/`OUT`), `quantity`, `beforeQuantity`, `afterQuantity`, `referenceType`, `referenceId`, `idempotencyKey` (unique), `note`, `performedBy`, `createdAt`.
- **Nghiệm thu:** unique index `(idempotencyKey)`; query theo `containerType`, `createdAt`, `referenceId`.

### P1-2 — InventoryService (lock + ledger + idempotency)

- **Owner:** KIRO · **Ước lượng:** 2 ngày · **Branch:** `phase1/kiro-p1-2-inventory-service`
- **File:** `service/InventoryService.java`, `service/impl/InventoryServiceImpl.java`
- **Contract:** xem §1.4.
- **Việc phải làm:**
  1. `increase/decrease/adjust` đều dùng `findByContainerTypeWithLock`.
  2. Mọi thay đổi ghi 1 `InventoryTransaction`.
  3. Nếu `idempotencyKey` đã tồn tại → trả kết quả cũ, không cộng/trừ lần 2.
  4. `decrease` ném lỗi nếu không đủ tồn.
  5. `adjust` bắt buộc `reason`, ghi `before/after`.
- **Nghiệm thu:** concurrent 10 request cùng key → chỉ 1 giao dịch; thiếu tồn → rollback toàn bộ.

### P1-3 — Chuyển các flow hiện tại sang InventoryService

- **Owner:** KIRO · **Ước lượng:** 1,5 ngày · **Branch:** `phase1/kiro-p1-3-refactor-flows`
- **File:**
  - `service/impl/CustomerOrderServiceImpl.java`
  - `service/impl/DeliveryReportServiceImpl.java`
  - `service/impl/PurchaseOrderServiceImpl.java`
  - `service/impl/StocktakeServiceImpl.java`
- **Việc phải làm:**
  1. Thay mọi `inventory.setFullQuantity(...)`, `setEmptyQuantity(...)` thủ công bằng `InventoryService`.
  2. Sinh `idempotencyKey` theo nghiệp vụ:
     - `ORDER_COMPLETE:{orderId}:{inventoryId}`
     - `DELIVERY_REPORT:{reportId}:{inventoryId}`
     - `PO_RECEIVE:{poId}:{inventoryId}`
     - `STOCKTAKE:{stocktakeId}:{inventoryId}`
  3. Không đổi chữ ký public của service cũ (tránh vỡ controller).
- **Nghiệm thu:** không còn chỗ nào tự set tồn ngoài `InventoryServiceImpl`.

### P1-4 — DTO + API nhật ký kho

- **Owner:** OPENCODE · **Ước lượng:** 1,5 ngày · **Branch:** `phase1/opencode-p1-4-inventory-log-api`
- **File mới:**
  - `dto/InventoryTransactionResponse.java`
  - `dto/InventoryLogFilterRequest.java`
  - `controller/InventoryLogController.java`
- **Endpoint:**
  - `GET /api/v1/inventory/transactions?containerType=&from=&to=&type=&page=&size=`
  - `GET /api/v1/inventory/transactions/{id}`
- **Việc phải làm:** map entity → DTO thủ công; phân trang; trả `ApiResponse`; thêm `@RequirePermission(INVENTORY_HISTORY_VIEW)` sau Phase 6A (tạm dùng `hasAnyRole('ADMIN','EMPLOYEE')`).
- **Nghiệm thu:** API trả đúng filter; không lộ entity trực tiếp.

### P1-5 — Test tích hợp Phase 1

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase1/opencode-p1-5-tests`
- **Việc phải làm:** test end-to-end: tạo report → có transaction; hoàn thành đơn 2 dòng → đúng 2 transaction; retry cùng key → không tăng; adjust → có before/after.
- **Nghiệm thu:** test xanh; log chứng từ đầy đủ.

---

## 6. PHASE 2 — GRN + MUA HÀNG NHIỀU ĐỢT (9 ngày)

### P2-1 — Entity/Repository GRN

- **Owner:** KIRO · **Ước lượng:** 2 ngày · **Branch:** `phase2/kiro-p2-1-grn-entity`
- **File mới:**
  - `entity/GoodsReceiptNote.java` → `phieu_nhan_hang`
  - `entity/GoodsReceiptItem.java` → `chi_tiet_phieu_nhan`
  - `entity/enums/GoodsReceiptStatus.java` (`DRAFT`, `COUNTING`, `INSPECTED`, `CONFIRMED`, `CANCELLED`)
  - `repository/GoodsReceiptNoteRepository.java`, `repository/GoodsReceiptItemRepository.java`
- **Field `GoodsReceiptNote`:** `id`, `receiptCode`, `purchaseOrder`, `supplier`, `receivedBy`, `confirmedBy`, `status`, `receivedAt`, `note`, `createdAt`.
- **Field `GoodsReceiptItem`:** `id`, `goodsReceipt`, `inventory`, `orderedQuantity`, `actualQuantity`, `goodQuantity`, `damagedQuantity`, `shortQuantity`, `extraQuantity`, `returnedQuantity`, `unitPrice`, `note`.
- **Nghiệm thu:** `receiptCode` unique; quan hệ với PO và `Inventory` đúng; không dùng entity `Product`.

### P2-2 — GoodsReceiptService

- **Owner:** KIRO · **Ước lượng:** 3 ngày · **Branch:** `phase2/kiro-p2-2-grn-service`
- **File:** `service/GoodsReceiptService.java`, `service/impl/GoodsReceiptServiceImpl.java`
- **Việc phải làm:**
  1. `createFromPurchaseOrder(poId, username)`.
  2. `count(receiptId, items)` — nhập số thực nhận.
  3. `inspect(receiptId, items)` — good/damaged/short/extra.
  4. `confirm(receiptId, username)` — **duy nhất** cộng tồn qua `InventoryService.increase(...)`, với key `GRN_CONFIRM:{receiptId}:{inventoryId}`.
  5. `cancel(receiptId, reason)`.
  6. Chênh lệch → trả `discrepancy` trong response, không tự cân.
- **Nghiệm thu:** confirm 2 lần không cộng tồn 2 lần; GRN không confirm thì tồn không đổi.

### P2-3 — Bỏ cộng tồn ở PO + chuyển trạng thái PO

- **Owner:** KIRO · **Ước lượng:** 1 ngày · **Branch:** `phase2/kiro-p2-3-po-transition`
- **File:** `service/impl/PurchaseOrderServiceImpl.java`, `service/PurchaseOrderService.java`, `entity/enums/PurchaseOrderStatus.java`
- **Việc phải làm:**
  1. Xóa `applyReceiptToInventory()` khỏi PO.
  2. `updateStatus(RECEIVED)` → chặn: “Phải nhận hàng qua phiếu nhập kho”.
  3. Thêm method `submit(id)`, `approve(id, username)`, `cancel(id, reason)`.
  4. Cập nhật `canTransitionTo` theo BPS §13.1.
  5. PO đã `RECEIVED` trước migration: tạo GRN “legacy” trong `DataInitializer` hoặc script SQL, đánh dấu `note = 'legacy'`.
- **Nghiệm thu:** PO không còn đường nào cộng tồn; trạng thái không nhảy cóc.

### P2-4 — DTO + Controller GRN

- **Owner:** OPENCODE · **Ước lượng:** 2 ngày · **Branch:** `phase2/opencode-p2-4-grn-api`
- **File mới:**
  - `dto/GoodsReceiptCreateRequest.java`, `GoodsReceiptCountRequest.java`, `GoodsReceiptInspectRequest.java`
  - `dto/GoodsReceiptResponse.java`, `GoodsReceiptItemResponse.java`
  - `controller/GoodsReceiptController.java`
- **Endpoint:**
  - `POST /api/v1/goods-receipts` (từ PO)
  - `PUT /api/v1/goods-receipts/{id}/count`
  - `PUT /api/v1/goods-receipts/{id}/inspect`
  - `POST /api/v1/goods-receipts/{id}/confirm`
  - `POST /api/v1/goods-receipts/{id}/cancel`
  - `GET /api/v1/goods-receipts`, `GET /api/v1/goods-receipts/{id}`
- **Việc phải làm:** validation số lượng; map DTO; tạm dùng role đến Phase 6A.

### P2-5 — Endpoint PO submit/approve/cancel

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase2/opencode-p2-5-po-api`
- **File:** `controller/PurchaseOrderController.java` (+ DTO nếu cần)
- **Việc phải làm:** thêm 3 endpoint mới; giữ `PATCH /{id}/status` cho trạng thái không phải `RECEIVED`; response giữ nguyên.

### P2-6 — Test tích hợp Phase 2

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase2/opencode-p2-6-tests`
- **Kịch bản:** PO 100 bình → GRN đợt 1 nhận 60 (thiếu 40) → tồn +60; đợt 2 nhận 40 → PO `PARTIALLY_RECEIVED` → `CLOSED`; confirm lặp → không cộng.

---

## 7. PHASE 3 — GIAO HÀNG + COD + ĐỐI SOÁT (10 ngày)

### P3-1 — Entity Payment + CashSettlement

- **Owner:** KIRO · **Ước lượng:** 2 ngày · **Branch:** `phase3/kiro-p3-1-payment-entity`
- **File mới:**
  - `entity/Payment.java` → `thanh_toan`
  - `entity/CashSettlement.java` → `doi_soat_ca`
  - `entity/enums/PaymentMethod.java` (`CASH`, `TRANSFER`, `CARD`)
  - `entity/enums/PaymentCollectionStatus.java` (`COLLECTED_BY_SHIPPER`, `SUBMITTED`, `RECONCILED`, `DISCREPANCY`)
  - `entity/enums/SettlementStatus.java` (`OPEN`, `PENDING_CONFIRM`, `CONFIRMED`, `REJECTED`)
  - `repository/PaymentRepository.java`, `repository/CashSettlementRepository.java`
- **Field `Payment`:** `id`, `customerOrder` (`CustomerOrderEntity`), `customer`, `deliveryReport`, `amount`, `method`, `collectionStatus`, `collectedBy`, `collectedAt`, `settlement`, `referenceNumber`, `idempotencyKey`, `note`.
- **Field `CashSettlement`:** `id`, `shipper`, `settlementDate`, `expectedAmount`, `collectedAmount`, `submittedAmount`, `difference`, `status`, `confirmedBy`, `confirmedAt`, `note`.
- **Nghiệm thu:** không sửa `PaymentStatus`; unique `Payment.idempotencyKey`.

### P3-2 — PaymentService + CashSettlementService

- **Owner:** KIRO · **Ước lượng:** 3 ngày · **Branch:** `phase3/kiro-p3-2-cod-service`
- **File:** `service/PaymentService.java`, `service/impl/PaymentServiceImpl.java`, `service/CashSettlementService.java`, `service/impl/CashSettlementServiceImpl.java`
- **Việc phải làm:**
  1. `recordCollection(orderId, amount, method, username, idempotencyKey)`.
  2. `submitToFund(paymentId, submittedAmount, username)`.
  3. `reconcile(settlementId, actualAmount, username)` — xử lý thiếu/thừa, tạo `difference`.
  4. `confirm(settlementId, username)` — chỉ người có quyền `COD_SETTLEMENT_CONFIRM`.
  5. Không xóa giao dịch đã xác nhận; sai thì tạo bút toán đảo (BR-018).
- **Nghiệm thu:** COD shipper giữ ≠ tiền đã về quỹ; chênh lệch âm/dương đều lưu vết.

### P3-3 — Mở rộng OrderCompletionService (giao một phần/thất bại/hoàn hàng)

- **Owner:** KIRO · **Ước lượng:** 2 ngày · **Branch:** `phase3/kiro-p3-3-completion-extend`
- **File:** `service/impl/OrderCompletionServiceImpl.java`, `service/OrderCompletionService.java`
- **Việc phải làm:**
  1. Thêm kết quả giao: `DELIVERED`, `PARTIALLY_DELIVERED`, `FAILED`, `RETURNED`.
  2. Nhận số lượng thực giao theo từng dòng; cập nhật `CustomerOrderStatus.PARTIALLY_DELIVERED`.
  3. Hàng giao thất bại → nhập lại kho qua `InventoryService.increase` với key `ORDER_RETURN:{orderId}:{inventoryId}`.
  4. Gọi `PaymentService.recordCollection` cho phần đã thu.
  5. Không tự tạo `Payment` nếu chưa có contract DTO từ OPENCODE.
- **Nghiệm thu:** giao 100, khách nhận 60 → đơn `PARTIALLY_DELIVERED`; tồn đúng; công nợ đúng 40.

### P3-4 — DTO cho COD + mở rộng CompleteOrderRequest

- **Owner:** OPENCODE · **Ước lượng:** 1,5 ngày · **Branch:** `phase3/opencode-p3-4-cod-dto`
- **File:**
  - `dto/CompleteOrderRequest.java` (thêm `deliveredItems`, `failureReason`)
  - `dto/PaymentRequest.java`, `PaymentResponse.java`
  - `dto/CashSettlementRequest.java`, `CashSettlementResponse.java`
  - `dto/SettlementReconcileRequest.java`
- **Việc phải làm:** giữ field cũ; chỉ thêm field optional để không vỡ frontend; validation rõ ràng.

### P3-5 — Controller COD + đối soát

- **Owner:** OPENCODE · **Ước lượng:** 2 ngày · **Branch:** `phase3/opencode-p3-5-cod-api`
- **File mới:** `controller/PaymentController.java`, `controller/CashSettlementController.java`; sửa `controller/CustomerOrderController.java`
- **Endpoint:**
  - `POST /api/v1/payments`
  - `POST /api/v1/payments/{id}/submit`
  - `POST /api/v1/cash-settlements`
  - `POST /api/v1/cash-settlements/{id}/reconcile`
  - `POST /api/v1/cash-settlements/{id}/confirm`
  - `GET /api/v1/cash-settlements`
- **Việc phải làm:** tạm dùng role; Phase 6A đổi sang `COD_*`, `PAYMENT_*`.

### P3-6 — Test tích hợp Phase 3

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase3/opencode-p3-6-tests`
- **Kịch bản:** thu đủ/thiếu/thừa; nộp quỹ thiếu; confirm 2 lần; giao một phần; giao thất bại hoàn kho.

---

## 8. PHASE 4 — VỎ BÌNH + CÔNG NỢ VỎ (8 ngày)

### P4-1 — Entity/Repository vỏ bình

- **Owner:** KIRO · **Ước lượng:** 2 ngày · **Branch:** `phase4/kiro-p4-1-cylinder-entity`
- **File mới:**
  - `entity/CylinderTransaction.java` → `giao_dich_vo`
  - `entity/CylinderDebt.java` → `cong_no_vo`
  - `entity/enums/CylinderCondition.java` (`GOOD`, `DAMAGED`, `FOREIGN`)
  - `entity/enums/CylinderTransactionType.java` (`GIVE_OUT`, `RETURN_IN`, `EXCHANGE`, `ADJUST`)
  - `repository/CylinderTransactionRepository.java`, `repository/CylinderDebtRepository.java`
- **Field `CylinderTransaction`:** `id`, `customer`, `customerOrder` (`CustomerOrderEntity`), `inventory`, `cylinderType`, `condition`, `type`, `quantity`, `amount`, `recordedBy`, `transactionTime`, `idempotencyKey`.
- **Field `CylinderDebt`:** `id`, `customer`, `cylinderType`, `debtQuantity`, `lastUpdated`; unique `(customerId, cylinderType)`.
- **Nghiệm thu:** vỏ lạ (`FOREIGN`) không gắn `Inventory`; mọi giao dịch có người ghi.

### P4-2 — CylinderService

- **Owner:** KIRO · **Ước lượng:** 2,5 ngày · **Branch:** `phase4/kiro-p4-2-cylinder-service`
- **File:** `service/CylinderService.java`, `service/impl/CylinderServiceImpl.java`
- **Việc phải làm:**
  1. `recordReturn(customerId, orderId, inventoryId, cylinderType, condition, quantity, amount, username, key)`.
  2. `recordGiveOut(...)`.
  3. `syncDebt(customerId, cylinderType)` — tính lại từ transaction, không cộng tay.
  4. `reconcile(customerId, cylinderType, actualQuantity, reason)`.
  5. Cập nhật `Inventory.emptyQuantity` qua `InventoryService` (không set trực tiếp).
- **Nghiệm thu:** công nợ vỏ = tổng giao ra − tổng thu về; sửa sai bằng bút toán điều chỉnh, không xóa.

### P4-3 — Hook vào hoàn thành đơn + backfill

- **Owner:** KIRO · **Ước lượng:** 1 ngày · **Branch:** `phase4/kiro-p4-3-completion-hook`
- **File:** `service/impl/OrderCompletionServiceImpl.java`, `config/DataInitializer.java`
- **Việc phải làm:**
  1. Khi hoàn thành đơn: gọi `CylinderService.recordGiveOut/recordReturn` theo `CompleteOrderRequest.shellReturns`.
  2. Backfill `CylinderDebt` từ `DeliveryReportShellReturn` lịch sử.
  3. Idempotency key `CYLINDER:{orderId}:{inventoryId}:{type}`.
- **Nghiệm thu:** đơn cũ có vỏ → công nợ hiển thị đúng sau backfill.

### P4-4 — DTO + API vỏ bình

- **Owner:** OPENCODE · **Ước lượng:** 2 ngày · **Branch:** `phase4/opencode-p4-4-cylinder-api`
- **File mới:** `dto/CylinderTransactionRequest.java`, `CylinderTransactionResponse.java`, `CylinderDebtResponse.java`, `controller/CylinderController.java`
- **Endpoint:**
  - `GET /api/v1/cylinders/debts?customerId=`
  - `GET /api/v1/cylinders/transactions?customerId=&type=`
  - `POST /api/v1/cylinders/transactions`
  - `POST /api/v1/cylinders/reconcile`

### P4-5 — Test tích hợp Phase 4

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase4/opencode-p4-5-tests`
- **Kịch bản:** giao 10 vỏ → nợ 10; thu 6 tốt + 2 hỏng → nợ 2 (hoặc theo quyết định BPS); vỏ lạ có tiền bù; reconcile.

---

## 9. PHASE 5 — HÓA ĐƠN NCC + THUẾ (7 ngày)

### P5-1 — Entity/Repository hóa đơn NCC

- **Owner:** KIRO · **Ước lượng:** 2 ngày · **Branch:** `phase5/kiro-p5-1-invoice-entity`
- **File mới:** `entity/SupplierInvoice.java`, `entity/SupplierInvoiceItem.java`, `entity/enums/SupplierInvoiceStatus.java` (`DRAFT`, `RECORDED`, `PAID`, `CANCELLED`), repository tương ứng.
- **Field chính:** `invoiceNumber`, `invoiceDate`, `supplier`, `goodsReceipt`, `subtotal`, `vatAmount`, `totalAmount`, `status`, `note`.
- **Nghiệm thu:** 1 GRN có thể có nhiều hóa đơn; không sửa GRN đã confirm.

### P5-2 — SupplierInvoiceService

- **Owner:** KIRO · **Ước lượng:** 2,5 ngày · **Branch:** `phase5/kiro-p5-2-invoice-service`
- **File:** `service/SupplierInvoiceService.java`, `service/impl/SupplierInvoiceServiceImpl.java`
- **Việc phải làm:** tạo từ GRN; tính VAT; ghi công nợ phải trả; đối chiếu hóa đơn vs GRN; hủy bằng trạng thái, không xóa.
- **Nghiệm thu:** tổng hóa đơn khớp GRN hoặc có chênh lệch + lý do.

### P5-3 — DTO + Controller hóa đơn

- **Owner:** OPENCODE · **Ước lượng:** 1,5 ngày · **Branch:** `phase5/opencode-p5-3-invoice-api`
- **File mới:** `dto/SupplierInvoiceRequest.java`, `SupplierInvoiceResponse.java`, `controller/SupplierInvoiceController.java`
- **Endpoint:** CRUD cơ bản + `POST /{id}/record`, `POST /{id}/cancel`.

### P5-4 — Test tích hợp Phase 5

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase5/opencode-p5-4-tests`
- **Kịch bản:** GRN 100 bình → hóa đơn 100 + VAT; hủy hóa đơn → công nợ giảm; hóa đơn lệch GRN → cảnh báo.

---

## 10. PHASE 6A — RBAC FOUNDATION (8 ngày)

**Mục tiêu:** permission code thay role name; load quyền từ DB; migrate toàn bộ annotation cũ.

### P6A-1 — PermissionCode + RoleDefinition + UserRole

- **Owner:** KIRO · **Ước lượng:** 2,5 ngày · **Branch:** `phase6a/kiro-p6a-1-rbac-entity`
- **File mới:**
  - `entity/enums/PermissionCode.java` — catalog Phụ lục A
  - `entity/RoleDefinition.java` → `vai_tro_he_thong`
  - `entity/RolePermission.java` → `vai_tro_quyen`
  - `entity/UserRole.java` → `nguoi_dung_vai_tro`
  - `repository/RoleDefinitionRepository.java`, `RolePermissionRepository.java`, `UserRoleRepository.java`
- **Field `RoleDefinition`:** `id`, `code` (`OWNER`, `ADMIN`, `ACCOUNTANT`, `WAREHOUSE`, `SALES`, `DISPATCHER`, `SHIPPER`, `EMPLOYEE`, `CUSTOMER`), `name`, `description`, `systemRole` (bool), `protectedRole` (bool), `active`.
- **Field `RolePermission`:** `id`, `role`, `permissionCode` (enum, lưu `EnumType.STRING`), `createdAt`; unique `(roleId, permissionCode)`.
- **Field `UserRole`:** `id`, `user`, `role`, `validFrom`, `validTo`, `assignedBy`, `assignedAt`, `revokedBy`, `revokedAt`; index `(userId, roleId)`.
- **Nghiệm thu:** không tạo entity tên `Role`; không có bảng `permissions` cho phép CRUD.

### P6A-2 — AuthorizationService + cache

- **Owner:** KIRO · **Ước lượng:** 2 ngày · **Branch:** `phase6a/kiro-p6a-2-authorization-service`
- **File:** `service/AuthorizationService.java`, `service/impl/AuthorizationServiceImpl.java`
- **Contract:**
```java
Set<PermissionCode> getPermissions(UUID userId);
boolean has(UUID userId, PermissionCode code);
Set<String> getAuthorityStrings(UUID userId); // trả về "ROLE_X" và "PERM_CODE"
void invalidate(UUID userId);
```
- **Việc phải làm:**
  1. Hợp quyền từ tất cả `UserRole` còn hiệu lực (`validFrom <= now`, `validTo null hoặc >= now`, `revokedAt null`).
  2. Cache trong `ConcurrentHashMap<UUID, CachedPermissions>`; TTL ngắn (60s) + `invalidate` khi đổi role.
  3. Không dùng thư viện cache ngoài (không sửa `pom.xml`).
- **Nghiệm thu:** user 2 role → hợp quyền; thu hồi role → `invalidate` → request sau mất quyền.

### P6A-3 — Seed/backfill + OWNER + tokenVersion

- **Owner:** KIRO · **Ước lượng:** 1,5 ngày · **Branch:** `phase6a/kiro-p6a-3-seed`
- **File:** `config/DataInitializer.java`, `entity/User.java`, `entity/enums/Role.java`, `service/UserService.java` (+ impl nếu cần)
- **Việc phải làm:**
  1. Thêm `Role.OWNER`.
  2. Thêm `Integer tokenVersion = 0` vào `User`.
  3. Seed 9 `RoleDefinition` + permission mặc định (theo Phụ lục B).
  4. Backfill `UserRole` (giữ nguyên `User.role` legacy):
     - `admin` → `OWNER`
     - các `ADMIN` còn lại → `ADMIN`
     - `accountant` → `ACCOUNTANT`
     - `shipper01`, `shipper02` → `SHIPPER`
     - `EMPLOYEE` còn lại → `EMPLOYEE` (role legacy, quyền hạn chế)
     - `CUSTOMER` → không tạo `UserRole` (dùng self-service)
  5. Chọn OWNER: user `admin`; nếu không có, chọn ADMIN có `createdAt` sớm nhất + log cảnh báo.
  6. Thêm `UserService.revokeSessions(UUID userId)` → tăng `tokenVersion`.
  7. `DataInitializer` phải chạy lại được nhiều lần (idempotent).
- **Nghiệm thu:** khởi động 2 lần không nhân đôi role; `admin` đăng nhập vẫn được; `customer01` vẫn vào storefront; 3 tài khoản mẫu nhận đúng `UserRole`.

### P6A-4 — JWT filter load quyền từ DB + tokenVersion

- **Owner:** OPENCODE · **Ước lượng:** 1,5 ngày · **Branch:** `phase6a/opencode-p6a-4-jwt`
- **File:** `security/JwtAuthenticationFilter.java`, `security/JwtUtil.java`, `controller/AuthController.java`
- **Việc phải làm:**
  1. Giữ principal là `UserDetails` (username) — **không** đổi sang UUID để không vỡ `Authentication` hiện tại.
  2. Authorities = role cũ từ token (backward compat) + `PERM_*` lấy từ `AuthorizationService`.
  3. Kiểm tra `tokenVersion` claim (nếu có) vs `user.getTokenVersion()`; lệch → từ chối.
  4. `JwtUtil.generateToken(UserDetails)` chỉ đưa các authority bắt đầu bằng `ROLE_` vào claim `roles` (không nhét `PERM_*` vào token).
  5. `AuthController` thêm claim `tokenVersion` khi đăng nhập.
- **Nghiệm thu:** đổi role → token cũ bị từ chối (hoặc mất quyền ngay ở request kế tiếp); token không phình.

### P6A-5 — `@RequirePermission` + aspect

- **Owner:** OPENCODE · **Ước lượng:** 1,5 ngày · **Branch:** `phase6a/opencode-p6a-5-permission-aspect`
- **File mới:** `security/RequirePermission.java`, `aspect/PermissionAspect.java`; sửa `pom.xml` (thêm `spring-boot-starter-aop`), `exception/GlobalExceptionHandler.java` (handler `AccessDeniedException` → 403).
- **Việc phải làm:**
  1. Annotation nhận `PermissionCode[]` + `Logical` (`AND`/`OR`).
  2. Aspect lấy username từ `SecurityContext`, gọi `AuthorizationService.has`.
  3. Thiếu quyền → `AccessDeniedException` → JSON 403 thống nhất.
- **Nghiệm thu:** gọi endpoint thiếu quyền → 403; đủ quyền → 200; không Silent Fail.

### P6A-6 — Migrate 34 `@PreAuthorize` + controller chưa có annotation

- **Owner:** OPENCODE · **Ước lượng:** 2,5 ngày · **Branch:** `phase6a/opencode-p6a-6-migrate`
- **File:** 15 controller đang có `@PreAuthorize` + `CustomerOrderController`, `AuthController`, `NotificationController`, `PublicCatalogController` (rà lại).
- **Bảng thay thế chính:**

| Controller | Quyền thay thế |
|------------|----------------|
| `CustomerController` | `CUSTOMER_VIEW` (GET), `CUSTOMER_CREATE` (POST), `CUSTOMER_UPDATE` (PUT), `USER_DISABLE` (toggle account) |
| `UserController` | `USER_VIEW`, `USER_CREATE`, `USER_UPDATE`, `USER_DISABLE` |
| `SupplierController` | `SUPPLIER_VIEW`, `SUPPLIER_CREATE`, `SUPPLIER_UPDATE` (bỏ class-level) |
| `SupplierItemController` | `SUPPLIER_VIEW`, `SUPPLIER_UPDATE` |
| `SupplierCylinderController` | `CYLINDER_MOVEMENT_VIEW`, `CYLINDER_MOVEMENT_RECORD` |
| `PurchaseOrderController` | `PURCHASE_ORDER_VIEW`, `PURCHASE_ORDER_CREATE`, `PURCHASE_ORDER_UPDATE`, `PURCHASE_ORDER_SUBMIT`, `PURCHASE_ORDER_APPROVE`, `PURCHASE_ORDER_CANCEL` |
| `InventoryController` | `INVENTORY_VIEW`, `PRODUCT_CREATE`, `PRODUCT_UPDATE`, `PRODUCT_DEACTIVATE` |
| `StocktakeController` | `STOCKTAKE_CREATE`, `STOCKTAKE_COUNT`, `INVENTORY_ADJUST_APPROVE`, `INVENTORY_VIEW` |
| `ExpenseController` | `EXPENSE_MANAGE`, `CASH_TRANSACTION_CREATE` |
| `DebtController` | `RECEIVABLE_VIEW`, `PAYMENT_RECORD` |
| `SalaryController` | `SALARY_VIEW`, `SALARY_MANAGE` (bổ sung catalog) |
| `DeliveryReportController` | `DELIVERY_REPORT_VIEW`, `DRIVER_OWN_DELIVERIES_VIEW`, `DELIVERY_RESULT_UPDATE` |
| `EmployeeLocationController` | `EMPLOYEE_LOCATION_UPDATE`, `EMPLOYEE_LOCATION_VIEW` |
| `StorefrontController` | `STOREFRONT_SETTING_MANAGE` |
| `FileUploadController` | `FILE_UPLOAD` |
| `CustomerOrderController` | `SALES_ORDER_CREATE/VIEW/UPDATE/CONFIRM/CANCEL`, `DRIVER_OWN_DELIVERIES_VIEW` |

- **Việc phải làm:**
  1. Thay từng `@PreAuthorize` bằng `@RequirePermission`.
  2. Sửa `AuthController.isAdmin()` và `EmployeeLocationController.isAdmin()` — không so sánh chuỗi `"ADMIN"`, dùng permission.
  3. `UserController`: guard `OWNER` (không cho tự hạ quyền OWNER, không khóa OWNER cuối).
  4. Giữ `@PreAuthorize` cho endpoint public nếu cần; không để cả 2 cơ chế trên cùng endpoint.
- **Nghiệm thu:** `grep -r "hasRole\|hasAnyRole" src/main/java` còn 0 (trừ test); ma trận quyền Phụ lục B pass.

### P6A-7 — Security matrix test

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase6a/opencode-p6a-7-security-tests`
- **Việc phải làm:** test theo vai trò mẫu: OWNER, ADMIN, ACCOUNTANT, WAREHOUSE, SALES, DISPATCHER, SHIPPER, CUSTOMER; test 403/200; test tokenVersion.

---

## 11. PHASE 6B — RBAC ADVANCED (9 ngày)

### P6B-1 — Data Scope

- **Owner:** KIRO · **Ước lượng:** 2,5 ngày · **Branch:** `phase6b/kiro-p6b-1-data-scope`
- **File mới:**
  - `entity/enums/DataScope.java` (`STORE_ALL`, `BRANCH_ASSIGNED`, `WAREHOUSE_ASSIGNED`, `ASSIGNED_RECORDS`, `OWN_CREATED`, `CUSTOMER_PORTFOLIO`)
  - `entity/RolePermissionScope.java` → `vai_tro_quyen_pham_vi`
  - `service/DataScopeService.java`, `service/impl/DataScopeServiceImpl.java`
- **Việc phải làm:**
  1. Gắn scope theo **từng permission** (không theo role).
  2. `DataScopeService.currentScope(permission)` trả scope hiệu lực.
  3. Áp vào query: shipper chỉ thấy đơn `assignedEmployee = currentUser`; sales chỉ thấy khách trong portfolio.
  4. Chặn đổi `orderId`/`customerId` trên request nếu ngoài scope (BR-028, AUTH-03).
  5. Bổ sung nguồn portfolio: thêm `Customer.salesOwner` (nullable) **hoặc** bảng `customer_portfolio` — chốt với BẠN trước khi code.
- **Nghiệm thu:** shipper A không đọc/sửa được đơn shipper B dù biết ID; test 2 user cùng role khác scope.

### P6B-2 — AuditLog entity + service

- **Owner:** KIRO · **Ước lượng:** 2 ngày · **Branch:** `phase6b/kiro-p6b-2-audit`
- **File mới:** `entity/AuditLog.java` → `nhat_ky_kiem_toan`, `repository/AuditLogRepository.java`, `service/AuditLogService.java`, `service/impl/AuditLogServiceImpl.java`
- **Field:** `actorUserId`, `actionCode`, `entityType`, `entityId`, `beforeJson`, `afterJson`, `reason`, `occurredAt`, `source`, `correlationId`.
- **Nghiệm thu:** ghi được trước/sau; không cho sửa/xóa log qua API.

### P6B-3 — Audit aspect

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase6b/opencode-p6b-3-audit-aspect`
- **File mới:** `aspect/AuditAspect.java`, annotation `@Audit(action = "...", entity = "...")`; gắn vào controller/service nhạy cảm (PO, GRN, tồn, giá, COD, role).
- **Nghiệm thu:** thao tác nhạy cảm → có bản ghi audit; lỗi không làm hỏng transaction chính.

### P6B-4 — ApprovalPolicy + ApprovalRequest

- **Owner:** KIRO · **Ước lượng:** 2,5 ngày · **Branch:** `phase6b/kiro-p6b-4-approval`
- **File mới:** `entity/ApprovalPolicy.java`, `entity/ApprovalRequest.java`, `entity/enums/ApprovalStatus.java`, `entity/enums/ApprovalType.java`, `service/ApprovalService.java`, `service/impl/ApprovalServiceImpl.java`
- **Việc phải làm:** hạn mức theo loại (PO, điều chỉnh tồn, giá ngoại lệ, hoàn tiền, COD lệch); không hard-code ngưỡng; duyệt/từ chối theo cấp.
- **Nghiệm thu:** vượt ngưỡng → tạo request `PENDING`; duyệt xong mới thực thi.

### P6B-5 — API quản trị role/permission/user-role

- **Owner:** OPENCODE · **Ước lượng:** 2,5 ngày · **Branch:** `phase6b/opencode-p6b-5-role-api`
- **File mới:** `controller/RoleController.java`, `controller/PermissionCatalogController.java`, `dto/RoleRequest.java`, `RoleResponse.java`, `RolePermissionRequest.java`, `UserRoleRequest.java`
- **Endpoint:**
  - `GET /api/v1/roles`, `POST /api/v1/roles`, `PUT /api/v1/roles/{id}`
  - `GET /api/v1/permissions` (read-only)
  - `POST /api/v1/users/{id}/roles`, `DELETE /api/v1/users/{id}/roles/{roleId}`
- **Việc phải làm:**
  1. Gán/thu role có `validFrom/validTo`, `reason`.
  2. Guard OWNER cuối (BR-024), không xóa role còn user (BR-029).
  3. Gọi `UserService.revokeSessions(userId)` + `AuthorizationService.invalidate` khi đổi quyền.
- **Nghiệm thu:** thu hồi quyền → request sau mất quyền; không thể xóa OWNER cuối.

### P6B-6 — Masking dữ liệu nhạy cảm

- **Owner:** OPENCODE · **Ước lượng:** 1 ngày · **Branch:** `phase6b/opencode-p6b-6-masking`
- **File:** `security/SensitiveDataMasker.java` (mới), `dto/InventoryResponse.java`, các response báo cáo tài chính.
- **Việc phải làm:** nếu thiếu `COST_VIEW` → `costPrice = null`; thiếu `PROFIT_VIEW` → ẩn lợi nhuận; thiếu `FINANCIAL_DASHBOARD_VIEW` → ẩn dashboard tài chính.
- **Nghiệm thu:** shipper gọi API tồn kho không thấy `costPrice`.

### P6B-7 — Test + checklist bảo mật

- **Owner:** OPENCODE · **Ước lượng:** 1,5 ngày · **Branch:** `phase6b/opencode-p6b-7-tests`
- **Việc phải làm:** test data scope, audit, approval, masking; chạy checklist BPS Phụ lục D.

---

## 12. TIMELINE & KHỐI LƯỢNG

| Phase | Ngày | KIRO (ngày) | OPENCODE (ngày) | Ghi chú |
|-------|------|-------------|-----------------|---------|
| 0 | 4 | 4,0 | 1,5 | OPENCODE chờ P0-3 để nối P0-4 |
| 1 | 6 | 5,0 | 2,5 | Contract DTO làm trước 1 ngày |
| 2 | 9 | 6,0 | 4,0 | |
| 3 | 10 | 7,0 | 4,5 | Phase 3 có thể chạy song song Phase 2 nếu có 2 backend |
| 4 | 8 | 5,5 | 3,0 | |
| 5 | 7 | 4,5 | 2,5 | |
| 6A | 8 | 6,0 | 6,5 | Nên chạy sớm sau Phase 0 |
| 6B | 9 | 7,0 | 6,0 | |
| **Tổng** | **61** | **45,0** | **30,5** | ~12–13 tuần |

> OPENCODE có ~30 ngày backend; thời gian còn lại làm **frontend song song** (nhật ký kho, GRN, COD, vỏ, hóa đơn, màn hình phân quyền) và hỗ trợ UAT.

---

## 13. MERGE ORDER & CHECKPOINT

```
Phase 0:  KIRO (P0-1,2,3,5,6) → OPENCODE (P0-4,7) → UAT
Phase 1:  OPENCODE DTO (P1-4 skeleton) → KIRO (P1-1,2,3) → OPENCODE (P1-4,5) → merge
Phase 2:  KIRO (P2-1,2,3) → OPENCODE (P2-4,5,6) → merge
Phase 3:  OPENCODE DTO (P3-4 skeleton) → KIRO (P3-1,2,3) → OPENCODE (P3-5,6) → merge
Phase 4:  KIRO (P4-1,2,3) → OPENCODE (P4-4,5) → merge
Phase 5:  KIRO (P5-1,2) → OPENCODE (P5-3,4) → merge
Phase 6A: KIRO (P6A-1,2,3) → OPENCODE (P6A-4,5) → OPENCODE (P6A-6,7) → merge
Phase 6B: KIRO (P6B-1,2,4) → OPENCODE (P6B-3,5,6,7) → merge
```

**Checkpoint sau mỗi phase (BẠN chủ trì):**
1. Build pass.
2. Test phase xanh.
3. Không file conflict (`git diff --name-only` đối chiếu bảng ownership).
4. Demo 1 kịch bản nghiệp vụ thật.
5. Chốt merge `develop`.

---

## 14. CROSS-REVIEW

| Người review | Review gì | Khi nào |
|--------------|-----------|---------|
| **KIRO review OPENCODE** | Controller mỏng, DTO không lộ entity, permission đúng, lỗi 400/403 rõ, không gọi repository trực tiếp | Trước merge mỗi phase |
| **OPENCODE review KIRO** | Transaction, lock, idempotency, ledger đầy đủ, không set tồn tay, enum/transition đúng | Trước merge mỗi phase |

**Checklist review:**
- [ ] Không có business logic trong controller.
- [ ] Không có `@Transactional` thiếu lock ở chỗ đọc-sửa-ghi tồn.
- [ ] Mọi thay đổi tồn/tiền có idempotency key.
- [ ] Không hard-code role name trong service.
- [ ] Không trả entity trực tiếp ra API.
- [ ] Không đổi `PaymentStatus` cũ.
- [ ] Có test cho happy path + 1 case lỗi.

---

## 15. CHECKLIST HOÀN TẤT TOÀN DỰ ÁN

**Nghiệp vụ:**
- [ ] PO không tự cộng tồn; mọi nhập kho qua GRN.
- [ ] Mọi biến động tồn có nhật ký + người thực hiện.
- [ ] Chỉ 1 đường hoàn thành đơn.
- [ ] COD shipper giữ ≠ tiền đã về quỹ.
- [ ] Vỏ bình có công nợ riêng, không trộn tồn gas.
- [ ] Hóa đơn NCC liên kết GRN.
- [ ] RBAC theo permission + data scope, không dùng role name.

**Kỹ thuật:**
- [ ] Không file conflict giữa KIRO và OPENCODE.
- [ ] Pessimistic lock cho mọi cập nhật tồn.
- [ ] Idempotency cho GRN confirm, hoàn thành đơn, thanh toán, đối soát.
- [ ] Audit log cho thao tác nhạy cảm.
- [ ] Coverage service >= 70%.
- [ ] API doc/Postman collection đầy đủ.

**Bảo mật:**
- [ ] 0 `hasRole`/`hasAnyRole` trong controller.
- [ ] Token cũ mất hiệu lực khi thu hồi quyền.
- [ ] OWNER cuối không thể bị xóa/khóa.
- [ ] Shipper không đọc được dữ liệu shipper khác.
- [ ] `costPrice`/`profit` bị mask nếu thiếu quyền.

---

## 16. RỦI RO & CÁCH CHẶN

| Rủi ro | Mức | Cách chặn |
|--------|-----|-----------|
| Sửa nhầm file của người kia | Cao | Bảng ownership §1.2 + review diff trước merge |
| Phase 0 chặn `PATCH /status=COMPLETED` làm vỡ UI | Trung bình | P0-4 rà frontend cùng phase |
| PO `RECEIVED` cũ không có GRN | Trung bình | Backfill GRN legacy ở P2-3 |
| `User.role` và `UserRole` lệch nhau | Cao | P6A-3 backfill 1 lần + test đăng nhập 9 vai trò |
| Token cũ vẫn dùng được sau thu hồi | Cao | `tokenVersion` + test P6A-7 |
| `@RequirePermission` không chạy | Cao | Test 403 ở P6A-7; không merge nếu chỉ có annotation |
| Nhiều kho phát sinh sau này | Thấp | Đã chốt 1 kho; nếu đổi, tạo task riêng |
| Frontend và backend lệch DTO | Trung bình | Contract-first §1.4 |

---

## 17. QUYẾT ĐỊNH CẦN CHỐT (trước khi code)

| # | Câu hỏi | Mặc định đề xuất | Ảnh hưởng |
|---|---------|------------------|-----------|
| Q1 | Một kho hay nhiều kho? | **Một kho** (đã chốt trong `ARCHITECTURAL_DECISIONS.md`) | Inventory, GRN, báo cáo |
| Q2 | Multi-tenant thật hay 1 cửa hàng? | **1 cửa hàng** | Không thêm `tenant_id` |
| Q3 | `OWNER` là role riêng hay Admin có cờ? | **Role riêng** (`Role.OWNER` + `RoleDefinition` protected) | P6A-3, UserController |
| Q4 | `EMPLOYEE` giữ hay đổi thành `SHIPPER`? | **Giữ `EMPLOYEE`** trong enum legacy; role RBAC mới là `SHIPPER` | Login, DataInitializer |
| Q5 | Khách hàng có vào RBAC nhân viên không? | **Không** — chỉ self-service trên dữ liệu của mình | P6B-1, storefront |

Nếu BẠN đổi mặc định nào, ghi rõ vào PR/issue trước khi bắt đầu phase liên quan.

---

## 18. BẢNG GIAO VIỆC CUỐI CÙNG (nguồn sự thật duy nhất)

> Cột **File chính** chỉ liệt kê file trọng yếu; file chi tiết xem section tương ứng.
> `K` = KIRO · `O` = OPENCODE.

| ID | Việc | Owner | File chính | Phụ thuộc | Ngày |
|----|------|-------|-----------|-----------|------|
| **P0-1** | Fix cộng trùng vỏ + phân bổ `actualReceived` | K | `service/impl/CustomerOrderServiceImpl.java` | — | 1,0 |
| **P0-2** | Report lẻ phải trừ tồn + cộng vỏ | K | `service/impl/DeliveryReportServiceImpl.java` | — | 1,0 |
| **P0-3** | Tạo `OrderCompletionService`, bỏ đường chốt thứ 2 | K | `service/OrderCompletionService.java`, `impl/OrderCompletionServiceImpl.java` | P0-1 | 1,0 |
| **P0-4** | Nối controller + frontend sang `/complete` | O | `controller/CustomerOrderController.java`, `frontend/src/views/DeliveryReportsView.vue` | P0-3 | 0,5 |
| **P0-5** | PO chỉ cộng tồn 1 lần (`stockPosted`) | K | `entity/PurchaseOrder.java`, `service/impl/PurchaseOrderServiceImpl.java` | — | 0,5 |
| **P0-6** | Dùng `findByContainerTypeWithLock`, bỏ method trùng | K | 3 service impl | — | 0,5 |
| **P0-7** | Sửa `ROLE_EMPLOYEE` + regression test | O | `controller/DeliveryReportController.java`, `src/test/.../phase0/**` | P0-1..6 | 1,0 |
| **P1-1** | Entity/Repository `InventoryTransaction` | K | `entity/InventoryTransaction.java`, `entity/enums/InventoryTransactionType.java`, `repository/InventoryTransactionRepository.java` | P0 | 1,5 |
| **P1-2** | `InventoryService` (lock + ledger + idempotency) | K | `service/InventoryService.java`, `impl/InventoryServiceImpl.java` | P1-1 | 2,0 |
| **P1-3** | Refactor 4 flow sang `InventoryService` | K | `CustomerOrderServiceImpl`, `DeliveryReportServiceImpl`, `PurchaseOrderServiceImpl`, `StocktakeServiceImpl` | P1-2 | 1,5 |
| **P1-4** | DTO + API nhật ký kho | O | `dto/InventoryTransactionResponse.java`, `dto/InventoryLogFilterRequest.java`, `controller/InventoryLogController.java` | P1-2 | 1,5 |
| **P1-5** | Test tích hợp Phase 1 | O | `src/test/.../phase1/**` | P1-3, P1-4 | 1,0 |
| **P2-1** | Entity/Repository GRN | K | `entity/GoodsReceiptNote.java`, `GoodsReceiptItem.java`, `entity/enums/GoodsReceiptStatus.java`, repository | P1 | 2,0 |
| **P2-2** | `GoodsReceiptService` (create/count/inspect/confirm/cancel) | K | `service/GoodsReceiptService.java`, `impl/GoodsReceiptServiceImpl.java` | P2-1 | 3,0 |
| **P2-3** | Bỏ cộng tồn ở PO + transition + backfill GRN legacy | K | `service/impl/PurchaseOrderServiceImpl.java`, `entity/enums/PurchaseOrderStatus.java`, `config/DataInitializer.java` | P2-2 | 1,0 |
| **P2-4** | DTO + Controller GRN | O | `dto/GoodsReceipt*.java`, `controller/GoodsReceiptController.java` | P2-2 | 2,0 |
| **P2-5** | Endpoint PO submit/approve/cancel | O | `controller/PurchaseOrderController.java` | P2-3 | 1,0 |
| **P2-6** | Test tích hợp Phase 2 | O | `src/test/.../phase2/**` | P2-4, P2-5 | 1,0 |
| **P3-1** | Entity `Payment` + `CashSettlement` + enum | K | `entity/Payment.java`, `CashSettlement.java`, `entity/enums/PaymentMethod.java`, `PaymentCollectionStatus.java`, `SettlementStatus.java` | — | 2,0 |
| **P3-2** | `PaymentService` + `CashSettlementService` | K | `service/PaymentService.java`, `CashSettlementService.java` + impl | P3-1 | 3,0 |
| **P3-3** | Mở rộng completion: giao một phần/thất bại/hoàn hàng | K | `service/impl/OrderCompletionServiceImpl.java` | P3-2 | 2,0 |
| **P3-4** | DTO COD + mở rộng `CompleteOrderRequest` | O | `dto/CompleteOrderRequest.java`, `Payment*`, `CashSettlement*` | P3-1 | 1,5 |
| **P3-5** | Controller Payment/CashSettlement + wiring | O | `controller/PaymentController.java`, `CashSettlementController.java`, `CustomerOrderController.java` | P3-2, P3-4 | 2,0 |
| **P3-6** | Test tích hợp Phase 3 | O | `src/test/.../phase3/**` | P3-5 | 1,0 |
| **P4-1** | Entity/Repository vỏ bình | K | `entity/CylinderTransaction.java`, `CylinderDebt.java`, enum + repo | P1 | 2,0 |
| **P4-2** | `CylinderService` (return/give-out/debt/reconcile) | K | `service/CylinderService.java`, `impl/CylinderServiceImpl.java` | P4-1 | 2,5 |
| **P4-3** | Hook completion + backfill công nợ vỏ | K | `service/impl/OrderCompletionServiceImpl.java`, `config/DataInitializer.java` | P4-2 | 1,0 |
| **P4-4** | DTO + API vỏ bình | O | `dto/Cylinder*.java`, `controller/CylinderController.java` | P4-2 | 2,0 |
| **P4-5** | Test tích hợp Phase 4 | O | `src/test/.../phase4/**` | P4-4 | 1,0 |
| **P5-1** | Entity/Repository hóa đơn NCC | K | `entity/SupplierInvoice.java`, `SupplierInvoiceItem.java`, `entity/enums/SupplierInvoiceStatus.java` | P2 | 2,0 |
| **P5-2** | `SupplierInvoiceService` (VAT, công nợ, đối chiếu) | K | `service/SupplierInvoiceService.java`, `impl/SupplierInvoiceServiceImpl.java` | P5-1 | 2,5 |
| **P5-3** | DTO + Controller hóa đơn | O | `dto/SupplierInvoice*.java`, `controller/SupplierInvoiceController.java` | P5-2 | 1,5 |
| **P5-4** | Test tích hợp Phase 5 | O | `src/test/.../phase5/**` | P5-3 | 1,0 |
| **P6A-1** | `PermissionCode` + `RoleDefinition` + `UserRole` + repo | K | `entity/enums/PermissionCode.java`, `entity/RoleDefinition.java`, `RolePermission.java`, `UserRole.java` | P0 | 2,5 |
| **P6A-2** | `AuthorizationService` + cache + invalidate | K | `service/AuthorizationService.java`, `impl/AuthorizationServiceImpl.java` | P6A-1 | 2,0 |
| **P6A-3** | Seed/backfill role + `Role.OWNER` + `tokenVersion` | K | `config/DataInitializer.java`, `entity/User.java`, `entity/enums/Role.java` | P6A-1, P6A-2 | 1,5 |
| **P6A-4** | JWT filter load quyền DB + tokenVersion | O | `security/JwtAuthenticationFilter.java`, `security/JwtUtil.java`, `controller/AuthController.java` | P6A-2, P6A-3 | 1,5 |
| **P6A-5** | `@RequirePermission` + aspect + 403 handler | O | `security/RequirePermission.java`, `aspect/PermissionAspect.java`, `pom.xml`, `exception/GlobalExceptionHandler.java` | P6A-2 | 1,5 |
| **P6A-6** | Migrate 34 annotation + controller thiếu | O | 15 controller + `CustomerOrderController`, `AuthController` | P6A-4, P6A-5 | 2,5 |
| **P6A-7** | Security matrix test | O | `src/test/.../phase6a/**` | P6A-6 | 1,0 |
| **P6B-1** | Data Scope + enforcement | K | `entity/enums/DataScope.java`, `entity/RolePermissionScope.java`, `service/DataScopeService.java` + impl | P6A | 2,5 |
| **P6B-2** | `AuditLog` entity + service | K | `entity/AuditLog.java`, `repository/AuditLogRepository.java`, `service/AuditLogService.java` + impl | P6A | 2,0 |
| **P6B-3** | Audit aspect + annotation | O | `aspect/AuditAspect.java`, annotation `@Audit` | P6B-2 | 1,0 |
| **P6B-4** | `ApprovalPolicy` + `ApprovalRequest` + service | K | `entity/ApprovalPolicy.java`, `ApprovalRequest.java`, `service/ApprovalService.java` + impl | P6A | 2,5 |
| **P6B-5** | API role/permission/user-role + guard OWNER | O | `controller/RoleController.java`, `PermissionCatalogController.java`, `dto/Role*`, `UserRole*` | P6A-2 | 2,5 |
| **P6B-6** | Masking `costPrice`/`profit` | O | `security/SensitiveDataMasker.java`, `dto/InventoryResponse.java` | P6A-6 | 1,0 |
| **P6B-7** | Test + checklist bảo mật | O | `src/test/.../phase6b/**` | P6B-1..6 | 1,5 |

### 18.1. Bảng ký xác nhận phân công

| Nội dung | KIRO | OPENCODE | BẠN (merge/UAT) |
|----------|------|----------|------------------|
| Đã đọc và đồng ý bảng §18 | ☐ | ☐ | ☐ |
| Đã chốt 5 quyết định §17 | ☐ | ☐ | ☐ |
| Phase 0 bắt đầu | ☐ | ☐ | ☐ |
| Phase 0 merge | ☐ | ☐ | ☐ |
| Phase 1 merge | ☐ | ☐ | ☐ |
| Phase 2 merge | ☐ | ☐ | ☐ |
| Phase 3 merge | ☐ | ☐ | ☐ |
| Phase 4 merge | ☐ | ☐ | ☐ |
| Phase 5 merge | ☐ | ☐ | ☐ |
| Phase 6A merge | ☐ | ☐ | ☐ |
| Phase 6B merge | ☐ | ☐ | ☐ |

---

## 19. CHANGELOG

### v4.0 FINAL — 13/12/2026

**Sửa lỗi so với header v4 rút gọn:**
1. Hợp nhất 3 file rời (`PLAN_V4_HEADER.md`, `PLAN_V4_PHASE_0.md`, header 179 dòng) thành 1 plan duy nhất.
2. Sửa Phase 0 theo code thật:
   - `EmptyBottleReturn`/`getEmptyBottles()` → không tồn tại; bug thật là `shellReturns` lồng trong vòng lặp item + `actualReceived` bị nhân bản.
   - `currentUserId()` → không tồn tại; trừ tồn đưa vào `DeliveryReportServiceImpl`.
   - `confirmPurchaseOrder()` → không tồn tại; dùng `updateStatus` + `stockPosted`.
   - `findByContainerTypeForUpdate()` → dùng `findByContainerTypeWithLock`.
   - `DeliveryController`/`AdminOrderController` → không tồn tại; endpoint thật là `PUT /api/v1/customer-orders/{id}/complete`.
3. Bỏ dependency vào class chưa tồn tại (`CylinderService`, `PaymentService`, `CylinderTransaction`, `AuditLogService`, `OrderCompletionResult`) khỏi Phase 0.
4. Tách owner Phase 0 rõ: service/bug → KIRO; controller/frontend/test → OPENCODE.
5. Sửa `ACCOUNTANT` role ảo → permission `COD_SETTLEMENT_CONFIRM`.
6. Sửa `tokenProvider` → `JwtUtil`; giữ principal `UserDetails`.
7. `Role` entity → `RoleDefinition`.
8. Bổ sung `@RequirePermission` aspect + `spring-boot-starter-aop`.
9. Bổ sung DataScope, AuditLog, Approval, Masking, tokenVersion.
10. Bổ sung permission catalog ~90 mã + bảng map 15 controller.
11. Tách Phase 6 → 6A (nền) / 6B (nâng cao).
12. Ngày sửa `2024` → `2026`; căn cứ ghi đúng file trong repo.

### v1.0 — bản gốc

- Xem `PLAN_PHAN_CONG_KIRO_VS_OPENCODE.v1.bak.md`.

---

## 20. GHI CHÚ CUỐI

- Plan này **không thay đổi code**. Mọi thay đổi code bắt đầu từ Phase 0 sau khi BẠN chốt §17.
- `PLAN_V4_HEADER.md` và `PLAN_V4_PHASE_0.md` là bản nháp cũ; có thể xóa sau khi BẠN xác nhận.
- Nếu có mâu thuẫn giữa plan này và code thật, **code thật thắng** — cập nhật plan trước khi làm.
- Không commit/push cho đến khi BẠN đồng ý.

---

# PHỤ LỤC A — PERMISSION CATALOG

> Nguồn: `docs/PolyGas_BPS_Phan_quyen_linh_hoat_v2.docx` §15.4 + mã đặc thù của dự án PolyGas.
> Catalog là **enum cố định** trong `entity/enums/PermissionCode.java`. Admin chỉ được gán, **không được tạo mã mới**.

| Module | Permission code |
|--------|-----------------|
| Dashboard | `DASHBOARD_VIEW`, `FINANCIAL_DASHBOARD_VIEW` |
| Users | `USER_VIEW`, `USER_CREATE`, `USER_UPDATE`, `USER_DISABLE` |
| Roles | `ROLE_VIEW`, `ROLE_CREATE`, `ROLE_UPDATE`, `ROLE_ASSIGN`, `PERMISSION_CATALOG_VIEW` |
| Approvals | `APPROVAL_POLICY_VIEW`, `APPROVAL_POLICY_MANAGE`, `APPROVAL_TASK_VIEW`, `APPROVAL_DECISION_SUBMIT` |
| Products | `PRODUCT_VIEW`, `PRODUCT_CREATE`, `PRODUCT_UPDATE`, `PRODUCT_DEACTIVATE` |
| Suppliers | `SUPPLIER_VIEW`, `SUPPLIER_CREATE`, `SUPPLIER_UPDATE`, `SUPPLIER_PAYABLE_VIEW`, `SUPPLIER_PAYMENT_RECORD` |
| Purchasing | `PURCHASE_REQUEST_CREATE`, `PURCHASE_REQUEST_VIEW`, `PURCHASE_ORDER_CREATE`, `PURCHASE_ORDER_UPDATE`, `PURCHASE_ORDER_SUBMIT`, `PURCHASE_ORDER_APPROVE`, `PURCHASE_ORDER_CANCEL`, `DELIVERY_SCHEDULE_MANAGE` |
| Receiving | `GOODS_RECEIPT_CREATE`, `GOODS_RECEIPT_COUNT`, `GOODS_RECEIPT_INSPECT`, `GOODS_RECEIPT_CONFIRM`, `RECEIPT_DISCREPANCY_MANAGE`, `SUPPLIER_RETURN_APPROVE` |
| Inventory | `INVENTORY_VIEW`, `INVENTORY_HISTORY_VIEW`, `INVENTORY_TRANSFER_CREATE`, `INVENTORY_TRANSFER_CONFIRM`, `STOCKTAKE_CREATE`, `STOCKTAKE_COUNT`, `INVENTORY_ADJUST_REQUEST`, `INVENTORY_ADJUST_APPROVE` |
| Pricing | `PRICE_LIST_VIEW`, `PRICE_LIST_UPDATE`, `CUSTOMER_PRICE_VIEW`, `CUSTOMER_PRICE_CREATE`, `CUSTOMER_PRICE_UPDATE`, `PRICE_EXCEPTION_REQUEST`, `PRICE_EXCEPTION_APPROVE`, `COST_VIEW`, `MARGIN_ALERT_CONFIGURE` |
| Customers | `CUSTOMER_VIEW`, `CUSTOMER_CREATE`, `CUSTOMER_UPDATE`, `CUSTOMER_CREDIT_VIEW`, `CUSTOMER_CREDIT_UPDATE` |
| Sales | `SALES_ORDER_CREATE`, `SALES_ORDER_VIEW`, `SALES_ORDER_UPDATE`, `SALES_ORDER_CONFIRM`, `SALES_ORDER_CANCEL`, `SALES_RETURN_CREATE`, `SALES_RETURN_APPROVE` |
| Delivery | `DELIVERY_ASSIGN`, `DELIVERY_TRIP_CREATE`, `DELIVERY_TRIP_UPDATE`, `DRIVER_HANDOVER_CONFIRM`, `DELIVERY_RESULT_UPDATE`, `DELIVERY_RETURN_RECEIVE`, `DRIVER_OWN_DELIVERIES_VIEW` |
| Cylinders | `CYLINDER_MOVEMENT_VIEW`, `CYLINDER_MOVEMENT_RECORD`, `CYLINDER_RECONCILE`, `CYLINDER_ADJUST_APPROVE` |
| Payments | `PAYMENT_RECORD`, `PAYMENT_VERIFY`, `COD_VIEW`, `COD_RECONCILE`, `COD_SETTLEMENT_CONFIRM`, `CASH_TRANSACTION_CREATE`, `CASH_TRANSACTION_APPROVE`, `BANK_TRANSACTION_VIEW`, `BANK_TRANSACTION_RECONCILE` |
| Finance | `REVENUE_VIEW`, `COGS_VIEW`, `PROFIT_VIEW`, `RECEIVABLE_VIEW`, `PAYABLE_VIEW`, `EXPENSE_MANAGE` |
| Reports | `INVENTORY_REPORT_VIEW`, `SALES_REPORT_VIEW`, `DELIVERY_REPORT_VIEW`, `FINANCE_REPORT_VIEW` |
| Audit | `AUDIT_LOG_VIEW`, `AUDIT_LOG_EXPORT` |
| HR / vận hành (đặc thù dự án) | `SALARY_VIEW`, `SALARY_MANAGE`, `EMPLOYEE_LOCATION_VIEW`, `EMPLOYEE_LOCATION_UPDATE`, `STOREFRONT_SETTING_MANAGE`, `FILE_UPLOAD` |

**Quy ước lưu DB:** `RolePermission.permissionCode` dùng `@Enumerated(EnumType.STRING)` — lưu đúng tên enum, không lưu ordinal. Đổi tên mã sau khi đã gán role = phải migration dữ liệu, nên **chốt catalog trước Phase 6A**.

**Quy ước authority:** filter thêm authority `PERM_<CODE>` (ví dụ `PERM_COD_SETTLEMENT_CONFIRM`) để có thể dùng `hasAuthority` khi cần; `@RequirePermission` gọi thẳng `AuthorizationService.has(...)`.

---

# PHỤ LỤC B — ROLE MẶC ĐỊNH & MA TRẬN QUYỀN

> Đây là **template**, không phải cấu hình bắt buộc. Admin được tạo role mới từ catalog; quyền nhạy cảm phải cấp riêng.

| Role code | Tên | Quyền mặc định |
|-----------|-----|----------------|
| `OWNER` | Chủ cửa hàng | **Toàn bộ catalog** + `ROLE_ASSIGN` + `AUDIT_LOG_VIEW/EXPORT`; được cấp/thu `OWNER` |
| `ADMIN` | Quản trị | Toàn bộ catalog **trừ** quyền cấp/thu `OWNER` (guard ở service) |
| `ACCOUNTANT` | Kế toán | `PAYMENT_*`, `COD_*`, `CASH_TRANSACTION_*`, `BANK_TRANSACTION_*`, `RECEIVABLE_VIEW`, `PAYABLE_VIEW`, `REVENUE_VIEW`, `COGS_VIEW`, `PROFIT_VIEW`, `FINANCE_REPORT_VIEW`, `EXPENSE_MANAGE`, `SUPPLIER_PAYABLE_VIEW`, `SUPPLIER_PAYMENT_RECORD`, `PURCHASE_ORDER_VIEW`, `APPROVAL_TASK_VIEW`, `APPROVAL_DECISION_SUBMIT`, `SALARY_VIEW` |
| `WAREHOUSE` | Thủ kho | `INVENTORY_VIEW`, `INVENTORY_HISTORY_VIEW`, `INVENTORY_TRANSFER_*`, `STOCKTAKE_CREATE`, `STOCKTAKE_COUNT`, `INVENTORY_ADJUST_REQUEST`, `GOODS_RECEIPT_*`, `RECEIPT_DISCREPANCY_MANAGE`, `SUPPLIER_RETURN_APPROVE`, `SUPPLIER_VIEW`, `PURCHASE_REQUEST_VIEW`, `PURCHASE_ORDER_VIEW`, `DELIVERY_SCHEDULE_MANAGE`, `CYLINDER_MOVEMENT_VIEW`, `CYLINDER_MOVEMENT_RECORD`, `CYLINDER_RECONCILE`, `PRODUCT_VIEW` |
| `SALES` | Bán hàng | `CUSTOMER_VIEW`, `CUSTOMER_CREATE`, `CUSTOMER_UPDATE`, `CUSTOMER_CREDIT_VIEW`, `SALES_ORDER_CREATE`, `SALES_ORDER_VIEW`, `SALES_ORDER_UPDATE`, `SALES_ORDER_CONFIRM`, `SALES_ORDER_CANCEL`, `SALES_RETURN_CREATE`, `PRICE_LIST_VIEW`, `CUSTOMER_PRICE_VIEW`, `CUSTOMER_PRICE_CREATE`, `CUSTOMER_PRICE_UPDATE`, `PRICE_EXCEPTION_REQUEST`, `PRODUCT_VIEW`, `INVENTORY_VIEW`, `SALES_REPORT_VIEW` |
| `DISPATCHER` | Điều phối | `SALES_ORDER_VIEW`, `DELIVERY_ASSIGN`, `DELIVERY_TRIP_CREATE`, `DELIVERY_TRIP_UPDATE`, `DRIVER_HANDOVER_CONFIRM`, `DELIVERY_RESULT_UPDATE`, `DELIVERY_RETURN_RECEIVE`, `INVENTORY_VIEW`, `CUSTOMER_VIEW`, `CYLINDER_MOVEMENT_VIEW`, `DELIVERY_REPORT_VIEW` |
| `SHIPPER` | Giao hàng | `DRIVER_OWN_DELIVERIES_VIEW`, `DELIVERY_RESULT_UPDATE`, `DRIVER_HANDOVER_CONFIRM`, `PAYMENT_RECORD`, `COD_VIEW`, `CYLINDER_MOVEMENT_RECORD`, `DELIVERY_REPORT_VIEW`, `CUSTOMER_VIEW`, `PRODUCT_VIEW`, `INVENTORY_VIEW` **(scope `ASSIGNED_RECORDS`)** |
| `EMPLOYEE` | Nhân viên chung (legacy) | `DASHBOARD_VIEW`, `CUSTOMER_VIEW`, `PRODUCT_VIEW`, `INVENTORY_VIEW`, `SALES_ORDER_CREATE`, `SALES_ORDER_VIEW`, `DELIVERY_REPORT_VIEW`, `CYLINDER_MOVEMENT_VIEW`, `FILE_UPLOAD` |
| `CUSTOMER` | Khách hàng | **Không dùng cho nhân viên.** Chỉ self-service: đơn của mình, hồ sơ của mình, công nợ của mình; không vào catalog nhân viên |

**Data scope mặc định (Phase 6B):**

| Role | Permission nhạy cảm | Scope |
|------|---------------------|-------|
| `SHIPPER` | `DRIVER_OWN_DELIVERIES_VIEW`, `DELIVERY_RESULT_UPDATE`, `PAYMENT_RECORD`, `COD_VIEW`, `CUSTOMER_VIEW` | `ASSIGNED_RECORDS` |
| `SALES` | `CUSTOMER_VIEW`, `SALES_ORDER_VIEW` | `CUSTOMER_PORTFOLIO` + `OWN_CREATED` |
| `WAREHOUSE` | `INVENTORY_VIEW`, `INVENTORY_HISTORY_VIEW` | `STORE_ALL` (1 kho; `WAREHOUSE_ASSIGNED` để dành nếu mở multi-warehouse) |
| `EMPLOYEE` | `CUSTOMER_VIEW`, `SALES_ORDER_VIEW` | `OWN_CREATED` |
| `OWNER` / `ADMIN` | tất cả | `STORE_ALL` |
| `CUSTOMER` | self-service | `OWN_CREATED` |

**Quy tắc kiểm tra:** request hợp lệ phải thỏa **cả** permission **và** data scope (BR-022). Ví dụ SHIPPER có `DELIVERY_RESULT_UPDATE` nhưng chỉ được cập nhật đơn thuộc chuyến được phân công; không được đổi `orderId` trên request để cập nhật đơn shipper khác (BR-028).
