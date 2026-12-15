# PHASE 0: SỬA LỖI CRITICAL (3-4 ngày)

## 🎯 Mục tiêu
Sửa 5 bug đang làm sai số liệu:
1. ✅ Cộng trùng vỏ bình khi chốt đơn
2. ✅ Báo cáo giao không trừ tồn
3. ✅ Có 2 đường hoàn thành đơn
4. ✅ PO tự cộng tồn không qua GRN
5. ✅ Không có lock khi update tồn

---

## ⚡ P0-1: Fix cộng trùng vỏ bình

**📋 Owner: OPENCODE**

**Files:**
- `src/main/java/poly/duantn/service/impl/CustomerOrderServiceImpl.java`

**Vấn đề hiện tại:**
```java
// Vòng lặp lồng đang cộng vỏ nhiều lần
for (CustomerOrderItemEntity item : order.getOrderItems()) {
    for (EmptyBottleReturn bottle : item.getEmptyBottles()) {
        // Cộng vỏ ở đây → duplicated
    }
}
// Cộng lại ở chỗ khác trong completeOrder() → bug
```

**Root cause:**
- Logic cộng vỏ bị gọi nhiều lần
- Không có idempotency check

**Nhiệm vụ:**
- [ ] Tìm method `completeOrder()` hoặc `applyCompletionToInventory()`
- [ ] Sửa logic: **Mỗi loại bình CHỈ cộng 1 lần per đơn**
- [ ] Dùng `Map<String, Integer>` để aggregate trước khi insert DB:

```java
@Transactional
public void completeOrder(UUID orderId) {
    CustomerOrderEntity order = repo.findById(orderId).orElseThrow();
    
    // ✅ Aggregate cylinder returns ONCE
    Map<String, Integer> cylinderReturns = new HashMap<>();
    
    for (CustomerOrderItemEntity item : order.getOrderItems()) {
        // Giả sử item có EmptyBottleReturn
        for (EmptyBottleReturn bottle : item.getEmptyBottles()) {
            String cylinderType = bottle.getCylinderType();
            cylinderReturns.merge(cylinderType, bottle.getQuantity(), Integer::sum);
        }
    }
    
    // ✅ Insert vào DB CHỈ 1 LẦN per loại
    for (Map.Entry<String, Integer> entry : cylinderReturns.entrySet()) {
        String cylinderType = entry.getKey();
        Integer totalQty = entry.getValue();
        
        // Idempotency check
        boolean exists = cylinderTxRepo.existsByOrderIdAndCylinderType(
            orderId, cylinderType
        );
        if (!exists) {
            CylinderTransaction tx = new CylinderTransaction();
            tx.setOrderId(orderId);
            tx.setCylinderType(cylinderType);
            tx.setQuantity(totalQty);
            tx.setTransactionType("RETURN");
            cylinderTxRepo.save(tx);
            
            log.info("Cộng vỏ: {} +{}", cylinderType, totalQty);
        }
    }
}
```

**Test case:**
```java
// Setup: Đơn có 2 item
// - Item 1: 2 bình 12kg (trả 2 vỏ 12kg)
// - Item 2: 3 bình 45kg (trả 3 vỏ 45kg)

// Kỳ vọng: bảng giao_dich_vo_khach có ĐÚNG 2 dòng:
// 1. order_id=X, cylinder_type='12kg', quantity=2
// 2. order_id=X, cylinder_type='45kg', quantity=3

// ❌ KHÔNG ĐƯỢC: 5 dòng (mỗi bình 1 dòng)
```

**Branch:** `phase0/opencode-fix-duplicate-cylinder`

---

## ⚡ P0-2: Báo cáo giao không trừ tồn

### 📋 Owner: OPENCODE (Controller)

**Files:**
- `src/main/java/poly/duantn/controller/DeliveryReportController.java`

**Vấn đề:**
Hiện tại `POST /api/v1/shipper/delivery-reports` chỉ tạo báo cáo, **không trừ tồn kho**.

**Nhiệm vụ:**
- [ ] Sửa `POST /api/v1/shipper/delivery-reports`
- [ ] Sau khi tạo report, gọi `InventoryService.decreaseStock()`
- [ ] Thêm validation: Không được báo cáo khi tồn không đủ
- [ ] Catch exception `InsufficientStockException` → trả HTTP 409

```java
@PostMapping
public ResponseEntity<?> createDeliveryReport(@RequestBody DeliveryReportRequest req) {
    // 1. Validate tồn kho
    Inventory inv = inventoryService.getByContainerType(req.getContainerType());
    if (inv.getFullQuantity() < req.getQuantity()) {
        throw new InsufficientStockException("Không đủ tồn để giao hàng");
    }
    
    // 2. Tạo delivery report
    DeliveryReport report = deliveryService.create(req);
    
    // 3. ✅ Trừ tồn kho
    inventoryService.decreaseStock(
        req.getContainerType(),
        req.getQuantity(),
        "DELIVERY",
        report.getId().toString(),
        currentUserId()
    );
    
    return ResponseEntity.ok(toDTO(report));
}
```

**Branch:** `phase0/opencode-delivery-decrease-stock`

---

### 📋 Owner: KIRO (Service)

**Files:**
- `src/main/java/poly/duantn/service/InventoryService.java` (interface)
- `src/main/java/poly/duantn/service/impl/InventoryServiceImpl.java` (implementation)

**Nhiệm vụ:**
- [ ] Tạo interface:

```java
package poly.duantn.service;

import java.util.UUID;

public interface InventoryService {
    /**
     * Trừ tồn kho (có lock pessimistic)
     * @param containerType Loại bình (12kg, 45kg, ...)
     * @param quantity Số lượng trừ
     * @param refType Loại tham chiếu (DELIVERY, SALE, ADJUSTMENT)
     * @param refId ID tham chiếu (deliveryReport.id, order.id, ...)
     * @param userId User thực hiện
     * @throws InsufficientStockException Khi tồn không đủ
     */
    void decreaseStock(String containerType, Integer quantity, 
        String refType, String refId, UUID userId);
    
    /**
     * Cộng tồn kho
     */
    void increaseStock(String containerType, Integer quantity, 
        String refType, String refId, UUID userId);
    
    /**
     * Lấy tồn kho theo loại bình
     */
    Inventory getByContainerType(String containerType);
}
```

- [ ] Implementation:

```java
package poly.duantn.service.impl;

@Service
@Slf4j
public class InventoryServiceImpl implements InventoryService {
    
    @Autowired
    private InventoryRepository inventoryRepo;
    
    @Override
    @Transactional
    public void decreaseStock(String containerType, Integer quantity, 
            String refType, String refId, UUID userId) {
        
        // 1. ✅ Lock pessimistic (P0-5 sẽ add method này)
        Inventory inv = inventoryRepo.findByContainerTypeForUpdate(containerType)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy loại bình: " + containerType));
        
        // 2. Validate tồn
        if (inv.getFullQuantity() < quantity) {
            throw new InsufficientStockException(
                String.format("Không đủ tồn: hiện có %d, cần %d", 
                    inv.getFullQuantity(), quantity)
            );
        }
        
        // 3. Trừ tồn
        inv.setFullQuantity(inv.getFullQuantity() - quantity);
        inventoryRepo.save(inv);
        
        log.info("[InventoryService] Trừ tồn: {} -{}, refType={}, refId={}", 
            containerType, quantity, refType, refId);
    }
    
    @Override
    @Transactional
    public void increaseStock(String containerType, Integer quantity, 
            String refType, String refId, UUID userId) {
        
        Inventory inv = inventoryRepo.findByContainerTypeForUpdate(containerType)
            .orElseThrow();
        
        inv.setFullQuantity(inv.getFullQuantity() + quantity);
        inventoryRepo.save(inv);
        
        log.info("[InventoryService] Cộng tồn: {} +{}, refType={}, refId={}", 
            containerType, quantity, refType, refId);
    }
    
    @Override
    public Inventory getByContainerType(String containerType) {
        return inventoryRepo.findByContainerType(containerType)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy loại bình"));
    }
}
```

**Branch:** `phase0/kiro-inventory-service`

---

## ⚡ P0-3: Hợp nhất 2 đường hoàn thành đơn

### 📋 Owner: KIRO (Service)

**Files:**
- `src/main/java/poly/duantn/service/OrderCompletionService.java` (interface mới)
- `src/main/java/poly/duantn/service/impl/OrderCompletionServiceImpl.java` (implementation mới)

**Vấn đề:**
Hiện có 2 cách hoàn thành đơn:
1. Shipper báo cáo giao hàng → auto complete
2. Admin thủ công PATCH `/api/orders/{id}/complete`

→ **Dễ sai số liệu, thiếu validation**

**Giải pháp: 1 SERVICE duy nhất**

```java
package poly.duantn.service;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface OrderCompletionService {
    /**
     * Hoàn thành đơn hàng (DUY NHẤT 1 method)
     * 
     * Logic thực hiện:
     * 1. Lock order + inventory
     * 2. Trừ tồn kho + ghi log (nếu chưa trừ)
     * 3. Cộng vỏ bình trả lại
     * 4. Ghi COD (status = COLLECTED_BY_SHIPPER)
     * 5. Chuyển order → COMPLETED
     * 
     * @param orderId ID đơn hàng
     * @param performedBy User thực hiện (shipper hoặc admin)
     * @param cylinders Danh sách vỏ bình trả lại
     * @param codAmount Tiền COD thu được (null nếu đã thanh toán online)
     * @return OrderCompletionResult
     */
    OrderCompletionResult completeOrder(
        UUID orderId, 
        UUID performedBy,
        List<CylinderReturnData> cylinders,
        BigDecimal codAmount
    );
}
```

**DTO helper:**
```java
@Data
public class CylinderReturnData {
    private String cylinderType;  // "12kg", "45kg"
    private Integer quantity;
    private String condition;     // "GOOD", "DAMAGED", "FOREIGN"
}

@Data
public class OrderCompletionResult {
    private UUID orderId;
    private String orderCode;
    private LocalDateTime completedAt;
    private BigDecimal codAmount;
    private String message;
}
```

**Implementation:**
```java
@Service
@Slf4j
public class OrderCompletionServiceImpl implements OrderCompletionService {
    
    @Autowired private CustomerOrderRepository orderRepo;
    @Autowired private InventoryService inventoryService;
    @Autowired private CylinderService cylinderService;
    @Autowired private PaymentService paymentService;
    
    @Override
    @Transactional(isolation = Isolation.SERIALIZABLE)
    public OrderCompletionResult completeOrder(
            UUID orderId, 
            UUID performedBy,
            List<CylinderReturnData> cylinders,
            BigDecimal codAmount) {
        
        // 1. Lock order
        CustomerOrderEntity order = orderRepo.findByIdForUpdate(orderId)
            .orElseThrow(() -> new NotFoundException("Không tìm thấy đơn hàng"));
        
        if (order.getStatus() == CustomerOrderStatus.COMPLETED) {
            // Idempotent: Nếu đã hoàn thành rồi, return luôn
            return OrderCompletionResult.of(order);
        }
        
        // 2. Trừ tồn kho (nếu chưa trừ)
        for (CustomerOrderItemEntity item : order.getItems()) {
            inventoryService.decreaseStock(
                item.getInventory().getContainerType(),
                item.getQuantity(),
                "ORDER_COMPLETION",
                order.getOrderCode(),
                performedBy
            );
        }
        
        // 3. Cộng vỏ bình
        if (cylinders != null && !cylinders.isEmpty()) {
            cylinderService.recordReturns(orderId, cylinders, performedBy);
        }
        
        // 4. Ghi COD (nếu có)
        if (codAmount != null && codAmount.compareTo(BigDecimal.ZERO) > 0) {
            paymentService.recordCOD(orderId, codAmount, performedBy);
        }
        
        // 5. Chuyển status
        order.setStatus(CustomerOrderStatus.COMPLETED);
        order.setUpdatedAt(LocalDateTime.now());
        orderRepo.save(order);
        
        log.info("[OrderCompletion] Hoàn thành đơn: {} by user {}", 
            order.getOrderCode(), performedBy);
        
        return OrderCompletionResult.of(order);
    }
}
```

**Branch:** `phase0/kiro-unified-order-completion`

---

### 📋 Owner: OPENCODE (Controller)

**Files:**
- `src/main/java/poly/duantn/controller/DeliveryController.java`
- `src/main/java/poly/duantn/controller/AdminOrderController.java`

**Nhiệm vụ:**
- [ ] **Tìm TẤT CẢ chỗ gọi** `order.setStatus(COMPLETED)` hoặc `order.complete()`
- [ ] **Thay thế bằng:** `orderCompletionService.completeOrder()`
- [ ] **Xóa endpoint** `PATCH /api/orders/{id}/complete` (nếu có)
- [ ] Admin hoàn thành thủ công phải:
  - Qua service (không direct save)
  - Bắt buộc lý do (ghi vào notes)

**Ví dụ trong DeliveryController:**
```java
@PostMapping("/{orderId}/complete")
public ResponseEntity<?> completeDelivery(
        @PathVariable UUID orderId,
        @RequestBody CompleteDeliveryRequest req) {
    
    // ✅ Gọi unified service
    OrderCompletionResult result = orderCompletionService.completeOrder(
        orderId,
        currentUserId(),
        req.getCylinderReturns(),
        req.getCodAmount()
    );
    
    return ResponseEntity.ok(result);
}
```

**Ví dụ trong AdminOrderController:**
```java
@PostMapping("/{orderId}/manual-complete")
@PreAuthorize("hasRole('ADMIN')") // Tạm thời, Phase 6 sẽ thay
public ResponseEntity<?> manualComplete(
        @PathVariable UUID orderId,
        @RequestBody ManualCompleteRequest req) {
    
    if (req.getReason() == null || req.getReason().isBlank()) {
        throw new BadRequestException("Admin hoàn thành thủ công phải có lý do");
    }
    
    // ✅ Gọi unified service
    OrderCompletionResult result = orderCompletionService.completeOrder(
        orderId,
        currentUserId(),
        req.getCylinderReturns(),
        null // No COD for manual completion
    );
    
    // Ghi log lý do admin can thiệp
    auditLogService.log("MANUAL_ORDER_COMPLETE", orderId, req.getReason());
    
    return ResponseEntity.ok(result);
}
```

**Branch:** `phase0/opencode-remove-completion-shortcuts`

---

## ⚡ P0-4: PO không tự cộng tồn

### 📋 Owner: OPENCODE (Controller)

**Files:**
- `src/main/java/poly/duantn/controller/PurchaseOrderController.java`

**Vấn đề:**
Hiện tại `POST /api/purchase-orders/{id}/confirm` **TỰ ĐỘNG cộng tồn** → SAI.  
Theo BPS v3: **Tồn kho chỉ tăng qua GRN (Goods Receipt Note)**.

**Nhiệm vụ:**
- [ ] Sửa `POST /api/purchase-orders/{id}/confirm`
- [ ] CHỈ được đổi status PO sang `CONFIRMED`
- [ ] **KHÔNG** gọi `inventoryService.increaseStock()`
- [ ] Thêm comment: "Tồn kho sẽ tăng qua GRN ở Phase 2"

```java
@PostMapping("/{id}/confirm")
@PreAuthorize("hasRole('ADMIN')") // Tạm thời
public ResponseEntity<?> confirmPO(@PathVariable UUID id) {
    PurchaseOrder po = purchaseOrderService.confirmPurchaseOrder(id);
    
    // ✅ CHỈ đổi status, KHÔNG cộng tồn
    // Tồn kho sẽ tăng khi tạo GRN ở Phase 2
    
    return ResponseEntity.ok(toDTO(po));
}
```

**Branch:** `phase0/opencode-po-no-auto-stock`

---

### 📋 Owner: KIRO (Service)

**Files:**
- `src/main/java/poly/duantn/service/impl/PurchaseOrderServiceImpl.java`

**Nhiệm vụ:**
- [ ] Xóa logic cộng tồn trong `confirmPurchaseOrder()`
- [ ] CHỈ giữ:

```java
@Transactional
public PurchaseOrder confirmPurchaseOrder(UUID poId) {
    PurchaseOrder po = repo.findById(poId)
        .orElseThrow(() -> new NotFoundException("Không tìm thấy PO"));
    
    if (po.getStatus() == POStatus.CONFIRMED) {
        return po; // Idempotent
    }
    
    // ✅ CHỈ đổi status
    po.setStatus(POStatus.CONFIRMED);
    po.setConfirmedAt(LocalDateTime.now());
    
    // ❌ XÓA logic cộng tồn (nếu có)
    // for (POItem item : po.getItems()) {
    //     inventoryService.increaseStock(...); // ← XÓA đoạn này
    // }
    
    // TODO Phase 2: User phải tạo GRN để nhập kho
    
    return repo.save(po);
}
```

**Branch:** `phase0/kiro-po-remove-stock-logic`

---

## ⚡ P0-5: Thêm lock khi update tồn

### 📋 Owner: KIRO (Repository + Service)

**Files:**
- `src/main/java/poly/duantn/repository/InventoryRepository.java`
- `src/main/java/poly/duantn/service/impl/InventoryServiceImpl.java`

**Vấn đề:**
2 shipper giao hàng đồng thời → race condition → tồn sai.

**Giải pháp: Pessimistic Lock**

```java
// InventoryRepository.java
package poly.duantn.repository;

import org.springframework.data.jpa.repository.*;
import poly.duantn.entity.Inventory;

import jakarta.persistence.LockModeType;
import java.util.Optional;
import java.util.UUID;

public interface InventoryRepository extends JpaRepository<Inventory, UUID> {
    
    Optional<Inventory> findByContainerType(String containerType);
    
    /**
     * ✅ Lock pessimistic khi update tồn kho
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Inventory i WHERE i.containerType = :containerType")
    Optional<Inventory> findByContainerTypeForUpdate(@Param("containerType") String containerType);
}
```

**Sửa InventoryServiceImpl:**
```java
@Override
@Transactional
public void decreaseStock(...) {
    // ✅ Dùng locked query
    Inventory inv = inventoryRepo.findByContainerTypeForUpdate(containerType)
        .orElseThrow();
    
    // ... validate & update
}
```

**Optional: Retry cho deadlock (nếu có Spring Retry)**
```java
@Retryable(
    value = PessimisticLockException.class,
    maxAttempts = 3,
    backoff = @Backoff(delay = 100)
)
@Transactional
public void decreaseStock(...) {
    // ...
}
```

**Branch:** `phase0/kiro-inventory-lock`

---

### 📋 Owner: OPENCODE (Exception handling)

**Files:**
- `src/main/java/poly/duantn/exception/GlobalExceptionHandler.java`

**Nhiệm vụ:**
- [ ] Thêm handler cho lock exception:

```java
@ExceptionHandler(PessimisticLockException.class)
public ResponseEntity<ApiResponse<Void>> handleLockException(PessimisticLockException ex) {
    log.warn("Pessimistic lock conflict: {}", ex.getMessage());
    
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(ApiResponse.error("Có người khác đang xử lý, vui lòng thử lại sau"));
}

@ExceptionHandler(CannotAcquireLockException.class)
public ResponseEntity<ApiResponse<Void>> handleCannotAcquireLock(CannotAcquireLockException ex) {
    log.warn("Cannot acquire lock: {}", ex.getMessage());
    
    return ResponseEntity.status(HttpStatus.CONFLICT)
        .body(ApiResponse.error("Hệ thống đang bận, vui lòng thử lại"));
}
```

**Branch:** `phase0/opencode-lock-exception`

---

## 🔄 MERGE PHASE 0

**Thứ tự merge (BẠN điều phối):**

```mermaid
graph TD
    A[phase0/kiro-inventory-lock] -->|merge 1| B[develop]
    C[phase0/opencode-lock-exception] -->|merge 2| B
    D[phase0/kiro-inventory-service] -->|merge 3| B
    E[phase0/opencode-delivery-decrease-stock] -->|merge 4| B
    F[phase0/opencode-fix-duplicate-cylinder] -->|merge 5| B
    G[phase0/kiro-unified-order-completion] -->|merge 6| B
    H[phase0/opencode-remove-completion-shortcuts] -->|merge 7| B
    I[phase0/kiro-po-remove-stock-logic] -->|merge 8| B
    J[phase0/opencode-po-no-auto-stock] -->|merge 9| B
```

1. Kiro: `inventory-lock` → `develop`
2. OpenCode: `lock-exception` → `develop`
3. Kiro: `inventory-service` → `develop`
4. OpenCode: `delivery-decrease-stock` → `develop`
5. OpenCode: `fix-duplicate-cylinder` → `develop`
6. Kiro: `unified-order-completion` → `develop`
7. OpenCode: `remove-completion-shortcuts` → `develop`
8. Kiro: `po-remove-stock-logic` → `develop`
9. OpenCode: `po-no-auto-stock` → `develop`

---

## ✅ CHECKPOINT PHASE 0

**Sau khi merge xong, test:**

- [ ] ✅ **PO không tự cộng tồn**: Confirm PO → tồn không đổi
- [ ] ✅ **Giao hàng → tồn giảm**: Tạo delivery report → tồn giảm đúng
- [ ] ✅ **Vỏ cộng đúng 1 lần**: Chốt đơn → `giao_dich_vo_khach` chỉ có N dòng (N = số loại bình)
- [ ] ✅ **Lock hoạt động**: 2 shipper giao đồng thời → không conflict data
- [ ] ✅ **1 service hoàn thành đơn**: Mọi completion đều qua `OrderCompletionService`

**Nếu tất cả pass → Sang Phase 1** 🎉

---

**Phiên bản:** v4.0  
**Tác giả:** Kiro  
**Status:** ✅ Ready for implementation
