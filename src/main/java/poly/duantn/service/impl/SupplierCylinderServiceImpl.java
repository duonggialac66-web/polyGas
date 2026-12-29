package poly.duantn.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.SupplierCylinderBalanceResponse;
import poly.duantn.dto.SupplierCylinderSummaryResponse;
import poly.duantn.dto.SupplierCylinderTransactionRequest;
import poly.duantn.dto.SupplierCylinderTransactionResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.SupplierCylinderBalance;
import poly.duantn.entity.SupplierCylinderTransaction;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.SupplierCylinderTransactionType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.SupplierCylinderBalanceRepository;
import poly.duantn.repository.SupplierCylinderTransactionRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.InventoryService;
import poly.duantn.service.SupplierCylinderService;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cài đặt sổ công nợ vỏ bình với Nhà cung cấp.
 * Mọi thay đổi owedEmptyQty đều phải đi kèm một dòng trong supplier_cylinder_transactions
 * để luôn đối chiếu được số dư.
 */
@Service
@Slf4j
public class SupplierCylinderServiceImpl implements SupplierCylinderService {

    private static final int MAX_NOTE_LENGTH = 500;

    private final SupplierRepository supplierRepository;
    private final SupplierCylinderTransactionRepository transactionRepository;
    private final UserRepository userRepository;
    private final SupplierCylinderBalanceRepository balanceRepository;
    private final InventoryRepository inventoryRepository;
    private final InventoryService inventoryService;

    public SupplierCylinderServiceImpl(
            SupplierRepository supplierRepository,
            SupplierCylinderTransactionRepository transactionRepository,
            UserRepository userRepository,
            SupplierCylinderBalanceRepository balanceRepository,
            InventoryRepository inventoryRepository) {
        this(supplierRepository, transactionRepository, userRepository, balanceRepository, inventoryRepository, null);
    }

    @Autowired
    public SupplierCylinderServiceImpl(
            SupplierRepository supplierRepository,
            SupplierCylinderTransactionRepository transactionRepository,
            UserRepository userRepository,
            SupplierCylinderBalanceRepository balanceRepository,
            InventoryRepository inventoryRepository,
            InventoryService inventoryService) {
        this.supplierRepository = supplierRepository;
        this.transactionRepository = transactionRepository;
        this.userRepository = userRepository;
        this.balanceRepository = balanceRepository;
        this.inventoryRepository = inventoryRepository;
        this.inventoryService = inventoryService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCylinderSummaryResponse> getSummary(String keyword) {
        String kw = keyword != null ? keyword.trim().toLowerCase() : "";

        // Nạp 1 lần toàn bộ giao dịch rồi gom theo NCC để tránh N+1 (số NCC của cửa hàng rất ít)
        Map<UUID, List<SupplierCylinderTransaction>> grouped = transactionRepository.findAll().stream()
                .filter(t -> t.getSupplier() != null && t.getSupplier().getId() != null)
                .collect(Collectors.groupingBy(t -> t.getSupplier().getId()));

        List<Supplier> suppliers = supplierRepository.findAll().stream()
                .filter(s -> kw.isEmpty()
                        || (s.getName() != null && s.getName().toLowerCase().contains(kw))
                        || (s.getPhone() != null && s.getPhone().toLowerCase().contains(kw))
                        || (s.getContactPerson() != null && s.getContactPerson().toLowerCase().contains(kw)))
                .collect(Collectors.toList());

        return suppliers.stream()
                .map(s -> {
                    List<SupplierCylinderTransaction> txns = grouped.getOrDefault(s.getId(), List.of());
                    SupplierCylinderTransaction last = txns.stream()
                            .filter(t -> t.getCreatedAt() != null)
                            .max(Comparator.comparing(SupplierCylinderTransaction::getCreatedAt))
                            .orElse(null);
                    return SupplierCylinderSummaryResponse.fromEntity(s, last, txns.size());
                })
                .sorted(Comparator
                        .comparingInt((SupplierCylinderSummaryResponse r) -> r.getOwedEmptyQty() != null ? r.getOwedEmptyQty() : 0)
                        .reversed()
                        .thenComparing(r -> r.getSupplierName() != null ? r.getSupplierName() : "", String.CASE_INSENSITIVE_ORDER))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCylinderTransactionResponse> getHistory(UUID supplierId) {
        if (!supplierRepository.existsById(supplierId)) {
            throw new ResourceNotFoundException("Nhà cung cấp", "id", supplierId);
        }
        return transactionRepository.findBySupplierIdOrderByCreatedAtDesc(supplierId).stream()
                .map(SupplierCylinderTransactionResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SupplierCylinderBalanceResponse> getBalances(UUID supplierId) {
        if (!supplierRepository.existsById(supplierId)) {
            throw new ResourceNotFoundException("Nhà cung cấp", "id", supplierId);
        }
        if (balanceRepository == null) {
            return List.of();
        }
        return balanceRepository.findBySupplierIdOrderByContainerTypeAsc(supplierId).stream()
                .map(SupplierCylinderBalanceResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SupplierCylinderTransactionResponse recordTransaction(UUID supplierId, SupplierCylinderTransactionRequest request) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new ResourceNotFoundException("Nhà cung cấp", "id", supplierId));

        SupplierCylinderTransactionType type = request.getTransactionType();
        if (type == null) {
            throw new BadRequestException("Vui lòng chọn loại giao dịch (trả vỏ hoặc điều chỉnh số dư)");
        }
        if (!type.isManualEntry()) {
            throw new BadRequestException("Giao dịch nợ vỏ khi nhập hàng do hệ thống tự ghi, không nhập tay");
        }

        Integer quantityChange = request.getQuantityChange();
        if (quantityChange == null || quantityChange == 0) {
            throw new BadRequestException("Số lượng vỏ phải khác 0");
        }
        if (type == SupplierCylinderTransactionType.RETURN && quantityChange > 0) {
            throw new BadRequestException("Trả vỏ phải là số âm (ví dụ -10) để giảm công nợ");
        }
        if (type == SupplierCylinderTransactionType.ADJUST
                && (request.getNotes() == null || request.getNotes().trim().length() < 3)) {
            throw new BadRequestException("Điều chỉnh số dư bắt buộc phải nhập lý do (tối thiểu 3 ký tự)");
        }

        int current = supplier.getOwedEmptyQty() != null ? supplier.getOwedEmptyQty() : 0;
        int newBalance = current + quantityChange;
        if (newBalance < 0) {
            if (type == SupplierCylinderTransactionType.RETURN) {
                throw new BadRequestException("Số vỏ trả vượt quá số đang nợ NCC (hiện đang nợ " + current + " vỏ)");
            }
            throw new BadRequestException("Số dư sau điều chỉnh không được âm (hiện đang nợ " + current + " vỏ)");
        }

        String requestedType = request.getContainerType() != null && !request.getContainerType().isBlank()
                ? request.getContainerType().trim()
                : null;
        Inventory inventory = (requestedType != null && inventoryRepository != null)
                ? inventoryRepository.findByContainerType(requestedType).orElse(null)
                : null;

        List<SupplierCylinderBalance> existingBalances = balanceRepository != null
                ? balanceRepository.findBySupplierIdOrderByContainerTypeAsc(supplierId)
                : List.of();
        int trackedTotal = existingBalances.stream()
                .mapToInt(b -> b.getOwedQty() != null ? b.getOwedQty() : 0)
                .sum();
        if (!existingBalances.isEmpty() && trackedTotal > 0 && requestedType == null && quantityChange < 0) {
            throw new BadRequestException("NCC đang theo dõi công nợ theo từng loại bình. Vui lòng chọn loại vỏ cần trả/giảm nợ");
        }

        if (requestedType != null) {
            boolean hasTrackedTypes = !existingBalances.isEmpty();
            if (hasTrackedTypes || quantityChange > 0) {
                adjustTypeBalance(supplier, inventory, requestedType, quantityChange, hasTrackedTypes);
            }
        }

        if (type == SupplierCylinderTransactionType.RETURN && inventory != null && inventoryService != null) {
            inventoryService.decreaseEmptyQuantity(
                    inventory.getContainerType(),
                    Math.abs(quantityChange),
                    "Trả vỏ cho NCC " + supplier.getName());
        }

        supplier.setOwedEmptyQty(newBalance);
        supplierRepository.save(supplier);

        SupplierCylinderTransaction saved = transactionRepository.save(SupplierCylinderTransaction.builder()
                .supplier(supplier)
                .inventory(inventory)
                .transactionType(type)
                .quantityChange(quantityChange)
                .balanceAfter(newBalance)
                .performedBy(resolveCurrentUser())
                .notes(truncate(request.getNotes()))
                .build());

        log.info("Ghi sổ vỏ NCC {}: {} {} (loại {}) → số dư {}",
                supplier.getName(), type, quantityChange, requestedType, newBalance);
        return SupplierCylinderTransactionResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public void recordDebtImport(Supplier supplier, PurchaseOrder purchaseOrder, Inventory inventory,
                                 int quantity, int balanceAfter, User performedBy) {
        if (supplier == null || quantity <= 0) {
            return;
        }

        if (inventory != null) {
            adjustTypeBalance(supplier, inventory, inventory.getContainerType(), quantity, false);
        }

        StringBuilder note = new StringBuilder("Nhập hàng");
        if (purchaseOrder != null && purchaseOrder.getOrderCode() != null) {
            note.append(" ").append(purchaseOrder.getOrderCode());
        }
        if (inventory != null && inventory.getContainerType() != null) {
            note.append(" · ").append(inventory.getContainerType().trim());
        }

        transactionRepository.save(SupplierCylinderTransaction.builder()
                .supplier(supplier)
                .inventory(inventory)
                .transactionType(SupplierCylinderTransactionType.DEBT_IMPORT)
                .quantityChange(quantity)
                .balanceAfter(balanceAfter)
                .purchaseOrder(purchaseOrder)
                .performedBy(performedBy != null ? performedBy : resolveCurrentUser())
                .notes(truncate(note.toString()))
                .build());
    }

    @Override
    @Transactional
    public void recordAdjustment(Supplier supplier, int quantityChange, String notes) {
        if (supplier == null || quantityChange == 0) {
            return;
        }

        transactionRepository.save(SupplierCylinderTransaction.builder()
                .supplier(supplier)
                .transactionType(SupplierCylinderTransactionType.ADJUST)
                .quantityChange(quantityChange)
                .balanceAfter(supplier.getOwedEmptyQty() != null ? supplier.getOwedEmptyQty() : 0)
                .performedBy(resolveCurrentUser())
                .notes(truncate(notes))
                .build());
    }

    @Override
    @Transactional
    public int repayEmptyDebtOnExchange(Supplier supplier, PurchaseOrder purchaseOrder, Inventory inventory,
                                        int returnedQuantity, User performedBy) {
        if (supplier == null || returnedQuantity <= 0) {
            return 0;
        }
        int supplierOwed = supplier.getOwedEmptyQty() != null ? supplier.getOwedEmptyQty() : 0;
        if (supplierOwed <= 0) {
            return 0;
        }

        String containerType = inventory != null && inventory.getContainerType() != null
                ? inventory.getContainerType().trim()
                : null;
        int availableDebt = supplierOwed;
        if (balanceRepository != null && containerType != null && !containerType.isBlank()) {
            var balanceOpt = balanceRepository.findBySupplierIdAndContainerType(supplier.getId(), containerType);
            if (balanceOpt.isPresent()) {
                int typeOwed = balanceOpt.get().getOwedQty() != null ? balanceOpt.get().getOwedQty() : 0;
                availableDebt = Math.min(supplierOwed, typeOwed);
            }
        }

        int repaid = Math.min(returnedQuantity, availableDebt);
        if (repaid <= 0) {
            return 0;
        }

        int newBalance = supplierOwed - repaid;
        supplier.setOwedEmptyQty(newBalance);
        supplierRepository.save(supplier);

        if (containerType != null && !containerType.isBlank()) {
            adjustTypeBalance(supplier, inventory, containerType, -repaid, false);
        }

        StringBuilder note = new StringBuilder("Trả vỏ đổi hàng");
        if (purchaseOrder != null && purchaseOrder.getOrderCode() != null) {
            note.append(" ").append(purchaseOrder.getOrderCode());
        }
        if (containerType != null) {
            note.append(" · ").append(containerType.trim());
        }

        transactionRepository.save(SupplierCylinderTransaction.builder()
                .supplier(supplier)
                .inventory(inventory)
                .transactionType(SupplierCylinderTransactionType.RETURN)
                .quantityChange(-repaid)
                .balanceAfter(newBalance)
                .purchaseOrder(purchaseOrder)
                .performedBy(performedBy != null ? performedBy : resolveCurrentUser())
                .notes(truncate(note.toString()))
                .build());

        log.info("Giảm nợ vỏ NCC {} qua đổi trả {}: -{} vỏ → còn nợ {}",
                supplier.getName(), containerType, repaid, newBalance);
        return repaid;
    }

    private void adjustTypeBalance(
            Supplier supplier,
            Inventory inventory,
            String containerType,
            int delta,
            boolean strictWhenNegative
    ) {
        if (balanceRepository == null || supplier == null || containerType == null || containerType.isBlank()) {
            return;
        }
        String normalizedType = containerType.trim();
        SupplierCylinderBalance balance = balanceRepository
                .findBySupplierIdAndContainerType(supplier.getId(), normalizedType)
                .orElseGet(() -> SupplierCylinderBalance.builder()
                        .supplier(supplier)
                        .inventory(inventory)
                        .containerType(normalizedType)
                        .owedQty(0)
                        .build());
        if (balance.getInventory() == null && inventory != null) {
            balance.setInventory(inventory);
        }
        int currentTypeQty = balance.getOwedQty() != null ? balance.getOwedQty() : 0;
        int nextTypeQty = currentTypeQty + delta;
        if (strictWhenNegative && nextTypeQty < 0) {
            throw new BadRequestException(
                    "Số vỏ trả/giảm cho loại '" + normalizedType + "' vượt quá số đang nợ (" + currentTypeQty + " vỏ)");
        }
        balance.setOwedQty(Math.max(0, nextTypeQty));
        balanceRepository.save(balance);
    }

    private User resolveCurrentUser() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
                return null;
            }
            return userRepository.findByUsername(auth.getName()).orElse(null);
        } catch (Exception ex) {
            log.debug("Không lấy được người thực hiện từ SecurityContext: {}", ex.getMessage());
            return null;
        }
    }

    private String truncate(String value) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        return trimmed.length() > MAX_NOTE_LENGTH ? trimmed.substring(0, MAX_NOTE_LENGTH) : trimmed;
    }
}
