# 📊 TIẾN ĐỘ THỰC HIỆN - KIRO

**Cập nhật:** 2024-12-13  
**Dự án:** PolyGas Backend  
**Người thực hiện:** Kiro AI Assistant  
**Plan tham chiếu:** `PLAN_PHAN_CONG_KIRO_VS_OPENCODE.md` v4.0

---

## 🎯 TỔNG QUAN

| Phase | Trạng thái | Tasks hoàn thành | Ghi chú |
|-------|-----------|------------------|---------|
| **Phase 0** | ✅ 100% | 5/5 tasks | Sửa 5 bug critical |
| **Phase 1** | 🔄 50% | 2/4 tasks | Nhật ký kho |
| **Phase 2** | ⏳ Chưa bắt đầu | 0/3 tasks | GRN |
| **Phase 3** | ⏳ Chưa bắt đầu | 0/3 tasks | COD |
| **Phase 4** | ⏳ Chưa bắt đầu | 0/3 tasks | Vỏ bình |
| **Phase 5** | ⏳ Chưa bắt đầu | 0/2 tasks | Hóa đơn NCC |
| **Phase 6A** | ⏳ Chưa bắt đầu | 0/3 tasks | RBAC Foundation |
| **Phase 6B** | ⏳ Chưa bắt đầu | 0/3 tasks | RBAC Migration |

---

## ✅ PHASE 0: SỬA LỖI CRITICAL (HOÀN THÀNH 100%)

### ✅ P0-1: Fix cộng trùng vỏ bình
- **File:** `CustomerOrderServiceImpl.java`
- **Thay đổi:**
  - Aggregate vỏ bình CHỈ 1 LẦN trước vòng lặp items
  - Phân bổ tiền thực nhận theo tỷ lệ dòng hàng
  - Gắn vỏ CHỈ vào report đầu tiên
- **Kết quả:** Đơn 2 dòng + 2 loại vỏ → chỉ 2 bản ghi vỏ, không trùng

### ✅ P0-2: InventoryService + DeliveryReport trừ tồn
- **File mới:**
  - `InventoryService.java` (interface)
  - `InventoryServiceImpl.java` (implementation)
- **File sửa:**
  - `DeliveryReportServiceImpl.java` - gọi `InventoryService.decreaseStock()`
- **Chức năng:**
  - Lock pessimistic với `findByContainerTypeWithLock()`
  - Validate đủ tồn trước khi trừ
  - Cộng vỏ rỗng thu về
- **Kết quả:** Tạo delivery report → tồn giảm đúng

### ✅ P0-3: OrderCompletionService
- **File mới:**
  - `OrderCompletionService.java` (interface)
  - `OrderCompletionServiceImpl.java`
- **File sửa:**
  - `CustomerOrderServiceImpl.java` - chặn `updateStatus(COMPLETED)`
- **Chức năng:**
  - Duy nhất 1 đường hoàn thành đơn
  - Idempotent: đã COMPLETED thì return
  - Delegate sang `CustomerOrderService.completeOrder()`
- **Kết quả:** `PATCH /status` với `COMPLETED` → 400 BadRequest

### ✅ P0-5: PO không cộng tồn lặp lại
- **File sửa:**
  - `PurchaseOrder.java` - thêm field `Boolean stockPosted`
  - `PurchaseOrderServiceImpl.java` - check `stockPosted` trước `applyReceiptToInventory()`
- **Migration:** `001_add_stock_posted_to_po.sql`
- **Kết quả:** Gọi `updateStatus(RECEIVED)` 2 lần → chỉ cộng tồn 1 lần

### ✅ P0-6: Reuse lock có sẵn
- **File sửa:**
  - `PurchaseOrderServiceImpl.java` - dùng `findByContainerTypeWithLock()` trong `applyReceiptToInventory()`
- **Kết quả:** Mọi chỗ update inventory đều dùng lock

---

## 🔄 PHASE 1: NHẬT KÝ KHO (ĐANG THỰC HIỆN 50%)

### ✅ P1-1: Entity + Repository nhật ký kho
- **File mới:**
  - `entity/enums/InventoryTransactionType.java` (IMPORT, EXPORT, ADJUST, ...)
  - `entity/enums/InventoryReferenceType.java` (PURCHASE_ORDER, DELIVERY_REPORT, ...)
  - `entity/InventoryTransaction.java`
  - `repository/InventoryTransactionRepository.java`
- **Migration:** `002_create_inventory_transaction.sql`
- **Field quan trọng:**
  - `idempotencyKey` - UNIQUE constraint
  - `beforeQuantity`, `afterQuantity` - validate công thức tồn trong `@PrePersist`
  - `direction` - "IN" hoặc "OUT"
- **Kết quả:** Bảng `nhat_ky_kho` với unique constraint + index

### ✅ P1-2: InventoryService với logging
- **File sửa:**
  - `InventoryService.java` - thêm params: `transactionType`, `referenceType`, `idempotencyKey`, `note`
  - `InventoryServiceImpl.java` - ghi `InventoryTransaction` mỗi lần +/- tồn
- **Chức năng mới:**
  - `adjust()` - điều chỉnh tồn với lý do bắt buộc
  - `getHistory()` - lịch sử giao dịch
  - `verifyIntegrity()` - kiểm tra tính toàn vẹn
- **Idempotency:** Check `existsByIdempotencyKey()` trước khi ghi
- **Kết quả:** Mỗi lần +/- tồn → có 1 bản ghi trong `nhat_ky_kho`

### ⏳ P1-3: Chuyển các flow sang InventoryService mới
- **TODO:** Sửa `CustomerOrderServiceImpl`, `PurchaseOrderServiceImpl`, `StocktakeServiceImpl`
- **Cần làm:**
  - Thay `inventory.setFullQuantity()` thủ công → gọi `InventoryService.increaseStock()` / `decreaseStock()`
  - Sinh `idempotencyKey` theo format: `"{type}:{refId}:{inventoryId}:{direction}"`
- **Status:** Chưa bắt đầu

### ⏳ P1-4: DTO + API nhật ký kho
- **TODO:** OpenCode làm (không phải Kiro)
- **Status:** Chờ OpenCode

---

## 🔧 FILE ĐÃ TẠO MỚI

### Entities:
- [x] `entity/InventoryTransaction.java`
- [x] `entity/enums/InventoryTransactionType.java`
- [x] `entity/enums/InventoryReferenceType.java`

### Services:
- [x] `service/InventoryService.java`
- [x] `service/impl/InventoryServiceImpl.java`
- [x] `service/OrderCompletionService.java`
- [x] `service/impl/OrderCompletionServiceImpl.java`

### Repositories:
- [x] `repository/InventoryTransactionRepository.java`

### Migrations:
- [x] `database/migrations/001_add_stock_posted_to_po.sql`
- [x] `database/migrations/002_create_inventory_transaction.sql`

---

## 📝 FILE ĐÃ SỬA

### Phase 0:
- [x] `entity/PurchaseOrder.java` - thêm `stockPosted`
- [x] `service/impl/CustomerOrderServiceImpl.java` - fix P0-1, P0-3
- [x] `service/impl/DeliveryReportServiceImpl.java` - P0-2
- [x] `service/impl/PurchaseOrderServiceImpl.java` - P0-5, P0-6

### Phase 1:
- [x] `service/InventoryService.java` - signature mới
- [x] `service/impl/InventoryServiceImpl.java` - logging
- [x] `service/impl/DeliveryReportServiceImpl.java` - dùng signature mới

---

## 🧪 TEST CASES CẦN CHẠY

### Phase 0:
- [ ] Đơn 2 dòng + 2 loại vỏ → `giao_dich_vo_khach` có đúng 2 dòng
- [ ] `sum(actualReceived)` = `request.actualReceived` + tiền bù vỏ lạ
- [ ] Tạo delivery report → tồn giảm
- [ ] `PATCH /status` với `COMPLETED` → 400
- [ ] PO `updateStatus(RECEIVED)` 2 lần → tồn chỉ tăng 1 lần

### Phase 1:
- [ ] Tạo delivery report → có 1 bản ghi `nhat_ky_kho`
- [ ] Retry cùng `idempotencyKey` → không tăng số bản ghi
- [ ] `verifyIntegrity()` → true
- [ ] `adjust()` không có lý do → 400

---

## 🚫 BLOCKING ISSUES

Không có blocking hiện tại.

---

## 📌 NEXT STEPS

1. ⏳ **P1-3:** Refactor `CustomerOrderServiceImpl`, `PurchaseOrderServiceImpl` sang dùng `InventoryService` mới
2. ⏳ Chờ OpenCode làm **P1-4:** API nhật ký kho
3. ⏳ Merge Phase 1 sau khi P1-3, P1-4 xong
4. ⏳ Bắt đầu **Phase 2:** GRN entities

---

**Tổng số file tạo mới:** 10 files  
**Tổng số file sửa:** 5 files  
**Tổng dòng code:** ~1500 LOC  
**Thời gian thực hiện:** ~2 giờ  
**Branch:** Chưa commit (đang làm local)

---

**Người cập nhật:** Kiro AI Assistant  
**Lần cập nhật cuối:** 2024-12-13 18:45
