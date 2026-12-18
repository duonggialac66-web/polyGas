package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.InventoryTransaction;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.InventoryTransactionRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Phase 0 - P0-2: InventoryService implementation (basic)
 * Phase 1 - P1-2: Thêm logging vào InventoryTransaction
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryServiceImpl implements InventoryService {
    
    private final InventoryRepository inventoryRepo;
    private final InventoryTransactionRepository transactionRepo;
    private final UserRepository userRepo;
    
    @Override
    @Transactional
    public InventoryTransaction decreaseStock(
            String containerType, 
            Integer quantity,
            InventoryTransactionType transactionType,
            InventoryReferenceType referenceType,
            String referenceId,
            String idempotencyKey,
            String note,
            UUID userId) {
        
        if (quantity == null || quantity <= 0) {
            throw new BadRequestException("Số lượng trừ tồn phải > 0");
        }
        
        // 1. ✅ Idempotency check
        if (transactionRepo.existsByIdempotencyKey(idempotencyKey)) {
            log.info("[Inventory] Giao dịch trùng key '{}', trả kết quả cũ", idempotencyKey);
            return transactionRepo.findByIdempotencyKey(idempotencyKey).orElseThrow();
        }
        
        // 2. ✅ Lock pessimistic
        Inventory inv = inventoryRepo.findByContainerTypeWithLock(containerType)
            .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "containerType", containerType));
        
        // 3. Validate tồn
        Integer currentFull = inv.getFullQuantity() != null ? inv.getFullQuantity() : 0;
        if (currentFull < quantity) {
            throw new BadRequestException(
                String.format("Không đủ tồn loại '%s': hiện có %d, cần %d", 
                    containerType, currentFull, quantity)
            );
        }
        
        // 4. Trừ tồn
        int beforeQty = currentFull;
        int afterQty = currentFull - quantity;
        inv.setFullQuantity(afterQty);
        inv.setUpdatedAt(LocalDateTime.now());
        inventoryRepo.save(inv);
        
        // 5. ✅ Ghi log transaction
        User user = userId != null ? userRepo.findById(userId).orElse(null) : null;
        
        InventoryTransaction tx = InventoryTransaction.builder()
            .inventory(inv)
            .containerType(containerType)
            .type(transactionType)
            .direction("OUT")
            .quantity(quantity)
            .beforeQuantity(beforeQty)
            .afterQuantity(afterQty)
            .referenceType(referenceType)
            .referenceId(referenceId)
            .idempotencyKey(idempotencyKey)
            .note(note)
            .performedBy(user)
            .build();
        
        InventoryTransaction saved = transactionRepo.save(tx);
        
        log.info("[Inventory] Trừ tồn: {} -{}, before={}, after={}, ref={}/{}", 
            containerType, quantity, beforeQty, afterQty, referenceType, referenceId);
        
        return saved;
    }
    
    @Override
    @Transactional
    public InventoryTransaction increaseStock(
            String containerType, 
            Integer quantity,
            InventoryTransactionType transactionType,
            InventoryReferenceType referenceType,
            String referenceId,
            String idempotencyKey,
            String note,
            UUID userId) {
        
        if (quantity == null || quantity <= 0) {
            throw new BadRequestException("Số lượng cộng tồn phải > 0");
        }
        
        // 1. Idempotency check
        if (transactionRepo.existsByIdempotencyKey(idempotencyKey)) {
            log.info("[Inventory] Giao dịch trùng key '{}', trả kết quả cũ", idempotencyKey);
            return transactionRepo.findByIdempotencyKey(idempotencyKey).orElseThrow();
        }
        
        // 2. Lock
        Inventory inv = inventoryRepo.findByContainerTypeWithLock(containerType)
            .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "containerType", containerType));
        
        // 3. Cộng tồn
        Integer currentFull = inv.getFullQuantity() != null ? inv.getFullQuantity() : 0;
        int beforeQty = currentFull;
        int afterQty = currentFull + quantity;
        inv.setFullQuantity(afterQty);
        inv.setUpdatedAt(LocalDateTime.now());
        inventoryRepo.save(inv);
        
        // 4. Ghi log
        User user = userId != null ? userRepo.findById(userId).orElse(null) : null;
        
        InventoryTransaction tx = InventoryTransaction.builder()
            .inventory(inv)
            .containerType(containerType)
            .type(transactionType)
            .direction("IN")
            .quantity(quantity)
            .beforeQuantity(beforeQty)
            .afterQuantity(afterQty)
            .referenceType(referenceType)
            .referenceId(referenceId)
            .idempotencyKey(idempotencyKey)
            .note(note)
            .performedBy(user)
            .build();
        
        InventoryTransaction saved = transactionRepo.save(tx);
        
        log.info("[Inventory] Cộng tồn: {} +{}, before={}, after={}, ref={}/{}", 
            containerType, quantity, beforeQty, afterQty, referenceType, referenceId);
        
        return saved;
    }

    @Override
    @Transactional
    public InventoryTransaction adjust(
            String containerType,
            Integer newQuantity,
            String reason,
            String idempotencyKey,
            UUID userId) {
        
        if (newQuantity == null || newQuantity < 0) {
            throw new BadRequestException("Tồn mới phải >= 0");
        }
        
        if (reason == null || reason.trim().isEmpty()) {
            throw new BadRequestException("Điều chỉnh tồn kho bắt buộc phải có lý do");
        }
        
        // Idempotency
        if (transactionRepo.existsByIdempotencyKey(idempotencyKey)) {
            return transactionRepo.findByIdempotencyKey(idempotencyKey).orElseThrow();
        }
        
        // Lock
        Inventory inv = inventoryRepo.findByContainerTypeWithLock(containerType)
            .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "containerType", containerType));
        
        int beforeQty = inv.getFullQuantity() != null ? inv.getFullQuantity() : 0;
        int afterQty = newQuantity;
        int diff = afterQty - beforeQty;
        
        if (diff == 0) {
            throw new BadRequestException("Tồn mới giống tồn hiện tại, không cần điều chỉnh");
        }
        
        inv.setFullQuantity(afterQty);
        inv.setUpdatedAt(LocalDateTime.now());
        inventoryRepo.save(inv);
        
        // Ghi log
        User user = userId != null ? userRepo.findById(userId).orElse(null) : null;
        
        InventoryTransaction tx = InventoryTransaction.builder()
            .inventory(inv)
            .containerType(containerType)
            .type(InventoryTransactionType.ADJUST)
            .direction(diff > 0 ? "IN" : "OUT")
            .quantity(Math.abs(diff))
            .beforeQuantity(beforeQty)
            .afterQuantity(afterQty)
            .referenceType(InventoryReferenceType.MANUAL)
            .referenceId("ADJUST-" + System.currentTimeMillis())
            .idempotencyKey(idempotencyKey)
            .note(reason)
            .performedBy(user)
            .build();
        
        InventoryTransaction saved = transactionRepo.save(tx);
        
        log.info("[Inventory] Điều chỉnh: {} {} -> {}, lý do: {}", 
            containerType, beforeQty, afterQty, reason);
        
        return saved;
    }
    
    @Override
    @Transactional
    public Inventory increaseEmptyQuantity(String containerType, Integer quantity, String note) {
        InventoryTransaction tx = increaseEmptyQuantity(
                containerType, quantity, InventoryTransactionType.IMPORT,
                InventoryReferenceType.MANUAL, "EMPTY-" + UUID.randomUUID(),
                "EMPTY:MANUAL:" + UUID.randomUUID(), note, null);
        return tx.getInventory();
    }

    @Override
    @Transactional
    public InventoryTransaction increaseEmptyQuantity(
            String containerType,
            Integer quantity,
            InventoryTransactionType transactionType,
            InventoryReferenceType referenceType,
            String referenceId,
            String idempotencyKey,
            String note,
            UUID userId) {
        if (quantity == null || quantity <= 0) {
            throw new BadRequestException("Số lượng cộng vỏ phải > 0");
        }
        String key = requireIdempotencyKey(idempotencyKey);
        if (transactionRepo.existsByIdempotencyKey(key)) {
            log.info("[Inventory] Giao dịch vỏ rỗng trùng key '{}', trả kết quả cũ", key);
            return transactionRepo.findByIdempotencyKey(key).orElseThrow();
        }
        Inventory inv = inventoryRepo.findByContainerTypeWithLock(containerType)
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "containerType", containerType));
        int before = inv.getEmptyQuantity() != null ? inv.getEmptyQuantity() : 0;
        int after = before + quantity;
        inv.setEmptyQuantity(after);
        inv.setUpdatedAt(LocalDateTime.now());
        inventoryRepo.save(inv);

        User user = userId != null ? userRepo.findById(userId).orElse(null) : null;
        InventoryTransaction tx = InventoryTransaction.builder()
                .inventory(inv)
                .containerType(containerType)
                .emptyShell(true)
                .type(transactionType)
                .direction("IN")
                .quantity(quantity)
                .beforeQuantity(before)
                .afterQuantity(after)
                .referenceType(referenceType)
                .referenceId(referenceId != null ? referenceId : "EMPTY-" + UUID.randomUUID())
                .idempotencyKey(key)
                .note(note)
                .performedBy(user)
                .build();
        InventoryTransaction saved = transactionRepo.save(tx);
        log.info("[Inventory] Cộng vỏ rỗng: {} +{}, before={}, after={}, ref={}/{}",
                containerType, quantity, before, after, referenceType, referenceId);
        return saved;
    }

    @Override
    @Transactional
    public Inventory decreaseEmptyQuantity(String containerType, Integer quantity, String note) {
        InventoryTransaction tx = decreaseEmptyQuantity(
                containerType, quantity, InventoryTransactionType.EXPORT,
                InventoryReferenceType.MANUAL, "EMPTY-" + UUID.randomUUID(),
                "EMPTY:MANUAL:" + UUID.randomUUID(), note, null);
        return tx.getInventory();
    }

    @Override
    @Transactional
    public InventoryTransaction decreaseEmptyQuantity(
            String containerType,
            Integer quantity,
            InventoryTransactionType transactionType,
            InventoryReferenceType referenceType,
            String referenceId,
            String idempotencyKey,
            String note,
            UUID userId) {
        if (quantity == null || quantity <= 0) {
            throw new BadRequestException("Số lượng trừ vỏ phải > 0");
        }
        String key = requireIdempotencyKey(idempotencyKey);
        if (transactionRepo.existsByIdempotencyKey(key)) {
            log.info("[Inventory] Giao dịch vỏ rỗng trùng key '{}', trả kết quả cũ", key);
            return transactionRepo.findByIdempotencyKey(key).orElseThrow();
        }
        Inventory inv = inventoryRepo.findByContainerTypeWithLock(containerType)
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "containerType", containerType));
        int before = inv.getEmptyQuantity() != null ? inv.getEmptyQuantity() : 0;
        if (before < quantity) {
            throw new BadRequestException(String.format(
                    "Không đủ vỏ rỗng loại '%s': hiện có %d, cần %d", containerType, before, quantity));
        }
        int after = before - quantity;
        inv.setEmptyQuantity(after);
        inv.setUpdatedAt(LocalDateTime.now());
        inventoryRepo.save(inv);

        User user = userId != null ? userRepo.findById(userId).orElse(null) : null;
        InventoryTransaction tx = InventoryTransaction.builder()
                .inventory(inv)
                .containerType(containerType)
                .emptyShell(true)
                .type(transactionType)
                .direction("OUT")
                .quantity(quantity)
                .beforeQuantity(before)
                .afterQuantity(after)
                .referenceType(referenceType)
                .referenceId(referenceId != null ? referenceId : "EMPTY-" + UUID.randomUUID())
                .idempotencyKey(key)
                .note(note)
                .performedBy(user)
                .build();
        InventoryTransaction saved = transactionRepo.save(tx);
        log.info("[Inventory] Trừ vỏ rỗng: {} -{}, before={}, after={}, ref={}/{}",
                containerType, quantity, before, after, referenceType, referenceId);
        return saved;
    }

    @Override
    @Transactional
    public Inventory adjustEmptyQuantity(String containerType, Integer newQuantity, String reason) {
        InventoryTransaction tx = adjustEmptyQuantity(
                containerType, newQuantity, reason, InventoryReferenceType.MANUAL,
                "EMPTY-" + UUID.randomUUID(), "EMPTY:MANUAL:" + UUID.randomUUID(), null);
        return tx.getInventory();
    }

    @Override
    @Transactional
    public InventoryTransaction adjustEmptyQuantity(
            String containerType,
            Integer newQuantity,
            String reason,
            InventoryReferenceType referenceType,
            String referenceId,
            String idempotencyKey,
            UUID userId) {
        if (newQuantity == null || newQuantity < 0) {
            throw new BadRequestException("Tồn vỏ rỗng mới phải >= 0");
        }
        if (reason == null || reason.trim().isEmpty()) {
            throw new BadRequestException("Điều chỉnh vỏ rỗng bắt buộc phải có lý do");
        }
        String key = requireIdempotencyKey(idempotencyKey);
        if (transactionRepo.existsByIdempotencyKey(key)) {
            log.info("[Inventory] Điều chỉnh vỏ rỗng trùng key '{}', trả kết quả cũ", key);
            return transactionRepo.findByIdempotencyKey(key).orElseThrow();
        }
        Inventory inv = inventoryRepo.findByContainerTypeWithLock(containerType)
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "containerType", containerType));
        int before = inv.getEmptyQuantity() != null ? inv.getEmptyQuantity() : 0;
        int diff = newQuantity - before;
        if (diff == 0) {
            throw new BadRequestException("Tồn vỏ rỗng mới giống tồn hiện tại, không cần điều chỉnh");
        }
        inv.setEmptyQuantity(newQuantity);
        inv.setUpdatedAt(LocalDateTime.now());
        inventoryRepo.save(inv);

        User user = userId != null ? userRepo.findById(userId).orElse(null) : null;
        InventoryTransaction tx = InventoryTransaction.builder()
                .inventory(inv)
                .containerType(containerType)
                .emptyShell(true)
                .type(InventoryTransactionType.ADJUST)
                .direction(diff > 0 ? "IN" : "OUT")
                .quantity(Math.abs(diff))
                .beforeQuantity(before)
                .afterQuantity(newQuantity)
                .referenceType(referenceType != null ? referenceType : InventoryReferenceType.MANUAL)
                .referenceId(referenceId != null ? referenceId : "EMPTY-" + UUID.randomUUID())
                .idempotencyKey(key)
                .note(reason)
                .performedBy(user)
                .build();
        InventoryTransaction saved = transactionRepo.save(tx);
        log.info("[Inventory] Điều chỉnh vỏ rỗng: {} {} -> {}, lý do: {}",
                containerType, before, newQuantity, reason);
        return saved;
    }

    private String requireIdempotencyKey(String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new BadRequestException("Thiếu idempotencyKey cho giao dịch kho");
        }
        return idempotencyKey.trim();
    }

    @Override
    @Transactional(readOnly = true)
    public Inventory getByContainerType(String containerType) {
        return inventoryRepo.findByContainerType(containerType)
            .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "containerType", containerType));
    }

    @Override
    @Transactional(readOnly = true)
    public List<InventoryTransaction> getHistory(String containerType, int limit) {
        return transactionRepo.findByContainerTypeOrderByCreatedAtDesc(
            containerType, 
            PageRequest.of(0, limit)
        ).getContent();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean verifyIntegrity(String containerType) {
        Inventory inv = getByContainerType(containerType);
        List<InventoryTransaction> allTxs = transactionRepo.findByContainerTypeOrderByCreatedAtDesc(containerType);

        boolean fullValid = verifyLedgerBalance(
                containerType, allTxs, false, inv.getFullQuantity() != null ? inv.getFullQuantity() : 0);
        boolean emptyValid = verifyLedgerBalance(
                containerType, allTxs, true, inv.getEmptyQuantity() != null ? inv.getEmptyQuantity() : 0);
        return fullValid && emptyValid;
    }

    /**
     * Kiểm tra cân đối sổ kho theo từng loại tồn (bình đầy / vỏ rỗng).
     * Danh sách rỗng trả về true (chưa có giao dịch để đối chiếu).
     */
    private boolean verifyLedgerBalance(
            String containerType,
            List<InventoryTransaction> allTxs,
            boolean emptyShell,
            int actualStock) {
        List<InventoryTransaction> txs = allTxs.stream()
                .filter(tx -> Boolean.TRUE.equals(tx.getEmptyShell()) == emptyShell)
                .toList();
        if (txs.isEmpty()) {
            return true;
        }
        InventoryTransaction firstTx = txs.get(txs.size() - 1);
        int calculatedStock = firstTx.getBeforeQuantity();
        for (InventoryTransaction tx : txs) {
            if ("IN".equals(tx.getDirection())) {
                calculatedStock += tx.getQuantity();
            } else {
                calculatedStock -= tx.getQuantity();
            }
        }
        boolean valid = calculatedStock == actualStock;
        if (!valid) {
            log.error("[Inventory] Integrity check FAILED for {} ({}): calculated={}, actual={}",
                    containerType, emptyShell ? "vỏ rỗng" : "bình đầy", calculatedStock, actualStock);
        }
        return valid;
    }
}
