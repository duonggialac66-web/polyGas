package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.Customer;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.CylinderDebt;
import poly.duantn.entity.CylinderTransaction;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.DeliveryReportShellReturn;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.CylinderTransactionType;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.CylinderDebtRepository;
import poly.duantn.repository.CylinderTransactionRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.CylinderService;
import poly.duantn.service.InventoryService;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase 4 - P4-2: Sổ vỏ bình + công nợ vỏ.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CylinderServiceImpl implements CylinderService {

    public static final String FOREIGN_CYLINDER_TYPE = "VO_TAP";

    private final CylinderTransactionRepository transactionRepository;
    private final CylinderDebtRepository debtRepository;
    private final CustomerRepository customerRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final InventoryService inventoryService;

    @Override
    @Transactional
    public CylinderTransaction recordGiveOut(UUID customerId, UUID orderId, UUID inventoryId,
                                             String cylinderType, Integer quantity, Double amount,
                                             String username, String idempotencyKey) {
        return record(customerId, orderId, inventoryId, cylinderType, null,
                CylinderTransactionType.GIVE_OUT, quantity, amount, username, idempotencyKey, null);
    }

    @Override
    @Transactional
    public CylinderTransaction recordReturn(UUID customerId, UUID orderId, UUID inventoryId,
                                            String cylinderType, CylinderCondition condition,
                                            Integer quantity, Double amount,
                                            String username, String idempotencyKey) {
        if (condition == null) {
            throw new BadRequestException("Vui lòng chọn tình trạng vỏ thu về");
        }
        return record(customerId, orderId, inventoryId, cylinderType, condition,
                CylinderTransactionType.RETURN_IN, quantity, amount, username, idempotencyKey, null);
    }

    @Override
    @Transactional
    public CylinderTransaction recordAdjustment(UUID customerId, String cylinderType, Integer delta,
                                                String reason, String username) {
        if (delta == null || delta == 0) {
            throw new BadRequestException("Chênh lệch điều chỉnh công nợ vỏ phải khác 0");
        }
        String key = String.format("CYLINDER:ADJUST:%s:%s:%s", customerId, cylinderType,
                UUID.randomUUID());
        return record(customerId, null, null, cylinderType, null,
                CylinderTransactionType.ADJUST, delta, 0.0, username, key, reason);
    }

    private CylinderTransaction record(UUID customerId, UUID orderId, UUID inventoryId,
                                       String cylinderType, CylinderCondition condition,
                                       CylinderTransactionType type, Integer quantity, Double amount,
                                       String username, String idempotencyKey, String note) {
        if (customerId == null) {
            throw new BadRequestException("Vui lòng chọn khách hàng");
        }
        if (quantity == null || (type != CylinderTransactionType.ADJUST && quantity <= 0)) {
            throw new BadRequestException("Số lượng giao dịch vỏ phải > 0");
        }

        String key = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : String.format("CYLINDER:%s:%s:%s:%s:%s", customerId,
                    inventoryId != null ? inventoryId : cylinderType, type,
                    condition != null ? condition : "-", UUID.randomUUID());

        if (transactionRepository.existsByIdempotencyKey(key)) {
            log.info("[Cylinder] Giao dịch vỏ trùng key '{}', trả kết quả cũ", key);
            return transactionRepository.findByIdempotencyKey(key)
                    .orElseThrow(() -> new ResourceNotFoundException("Giao dịch vỏ", "idempotencyKey", key));
        }

        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Khách hàng", "id", customerId));
        CustomerOrderEntity order = orderId != null
                ? customerOrderRepository.findById(orderId).orElse(null)
                : null;
        Inventory inventory = inventoryId != null
                ? inventoryRepository.findById(inventoryId)
                    .orElseThrow(() -> new ResourceNotFoundException("Loại bình", "id", inventoryId))
                : null;

        String resolvedType = cylinderType;
        if ((resolvedType == null || resolvedType.isBlank()) && inventory != null) {
            resolvedType = inventory.getContainerType();
        }
        if (condition == CylinderCondition.FOREIGN) {
            resolvedType = FOREIGN_CYLINDER_TYPE;
            inventory = null;
        }
        if (resolvedType == null || resolvedType.isBlank()) {
            throw new BadRequestException("Vui lòng chọn loại bình cho giao dịch vỏ");
        }

        User actor = resolveUser(username);

        CylinderTransaction tx = CylinderTransaction.builder()
                .customer(customer)
                .customerOrder(order)
                .inventory(inventory)
                .cylinderType(resolvedType)
                .condition(condition)
                .type(type)
                .quantity(quantity)
                .amount(amount != null ? amount : 0.0)
                .recordedBy(actor)
                .transactionTime(LocalDateTime.now())
                .idempotencyKey(key)
                .note(note)
                .build();

        CylinderTransaction saved = transactionRepository.save(tx);

        // Vỏ tốt thu về cộng vào tồn vỏ rỗng theo loại bình (không phụ thuộc việc có chọn inventoryId).
        // Vỏ hỏng/vỏ lạ được ghi nhận riêng, không cộng vào tồn vỏ rỗng.
        if (type == CylinderTransactionType.RETURN_IN
                && condition == CylinderCondition.GOOD) {
            inventoryService.increaseEmptyQuantity(resolvedType, quantity,
                    "Thu vỏ tốt từ khách " + customer.getName());
        }

        // Vỏ lạ không làm giảm công nợ của loại bình chuẩn.
        if (type == CylinderTransactionType.GIVE_OUT
                || type == CylinderTransactionType.ADJUST
                || (condition != null && condition.affectsDebt())) {
            syncDebt(customerId, resolvedType);
        }

        log.info("[Cylinder] {} {} {} vỏ '{}'{} cho khách {} (key={})",
                type, quantity, condition != null ? "[" + condition + "]" : "",
                resolvedType, order != null ? " theo đơn " + order.getOrderCode() : "",
                customer.getName(), key);
        return saved;
    }

    @Override
    @Transactional
    public CylinderDebt syncDebt(UUID customerId, String cylinderType) {
        Customer customer = customerRepository.findById(customerId)
                .orElseThrow(() -> new ResourceNotFoundException("Khách hàng", "id", customerId));

        int debt = calculateDebt(customerId, cylinderType);
        CylinderDebt entity = debtRepository.findByCustomerIdAndCylinderType(customerId, cylinderType)
                .orElseGet(() -> CylinderDebt.builder()
                        .customer(customer)
                        .cylinderType(cylinderType)
                        .build());
        entity.setDebtQuantity(debt);
        entity.setLastUpdated(LocalDateTime.now());
        CylinderDebt saved = debtRepository.save(entity);
        syncCustomerOwedEmptyQty(customer, cylinderType, debt);
        return saved;
    }

    private void syncCustomerOwedEmptyQty(Customer customer, String updatedType, int updatedDebt) {
        if (customer == null || customer.getId() == null) {
            return;
        }
        List<CylinderDebt> customerDebts = debtRepository.findByCustomerId(customer.getId());
        int totalOwed = 0;
        boolean seenUpdatedType = false;
        for (CylinderDebt d : customerDebts) {
            if (FOREIGN_CYLINDER_TYPE.equals(d.getCylinderType())) {
                continue;
            }
            if (updatedType != null && updatedType.equals(d.getCylinderType())) {
                seenUpdatedType = true;
                totalOwed += Math.max(0, updatedDebt);
            } else if (d.getDebtQuantity() != null && d.getDebtQuantity() > 0) {
                totalOwed += d.getDebtQuantity();
            }
        }
        if (!seenUpdatedType && !FOREIGN_CYLINDER_TYPE.equals(updatedType) && updatedDebt > 0) {
            totalOwed += updatedDebt;
        }
        if (!Integer.valueOf(totalOwed).equals(customer.getOwedEmptyQty())) {
            customer.setOwedEmptyQty(totalOwed);
            customerRepository.save(customer);
        }
    }

    private int calculateDebt(UUID customerId, String cylinderType) {
        List<CylinderTransaction> history =
                transactionRepository.findByCustomerIdAndCylinderType(customerId, cylinderType);
        int debt = 0;
        for (CylinderTransaction tx : history) {
            if (tx.getQuantity() == null) {
                continue;
            }
            switch (tx.getType()) {
                case GIVE_OUT -> debt += tx.getQuantity();
                case RETURN_IN -> {
                    if (tx.getCondition() == null || tx.getCondition().affectsDebt()) {
                        debt -= tx.getQuantity();
                    }
                }
                case ADJUST -> debt += tx.getQuantity();
                case EXCHANGE -> { /* không thay đổi công nợ */ }
            }
        }
        return debt;
    }

    @Override
    @Transactional
    public CylinderDebt reconcile(UUID customerId, String cylinderType, Integer actualQuantity,
                                  String reason, String username) {
        if (actualQuantity == null || actualQuantity < 0) {
            throw new BadRequestException("Số lượng vỏ thực tế phải >= 0");
        }
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Đối chiếu công nợ vỏ bắt buộc phải có lý do");
        }
        if (cylinderType == null || cylinderType.isBlank()) {
            throw new BadRequestException("Vui lòng chọn loại bình cần đối chiếu");
        }

        int current = calculateDebt(customerId, cylinderType);
        int delta = actualQuantity - current;
        if (delta != 0) {
            recordAdjustment(customerId, cylinderType, delta,
                    "Đối chiếu công nợ vỏ: " + reason.trim(), username);
        } else {
            log.info("[Cylinder] Đối chiếu {} / {} khớp số dư {}", customerId, cylinderType, actualQuantity);
        }
        return syncDebt(customerId, cylinderType);
    }

    @Override
    @Transactional(readOnly = true)
    public List<CylinderDebt> getDebts(UUID customerId) {
        return customerId != null
                ? debtRepository.findByCustomerId(customerId)
                : debtRepository.findAllByOrderByLastUpdatedDesc();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CylinderTransaction> getTransactions(UUID customerId, CylinderTransactionType type) {
        if (customerId == null) {
            throw new BadRequestException("Vui lòng chọn khách hàng");
        }
        return type != null
                ? transactionRepository.findByCustomerIdAndTypeOrderByTransactionTimeDesc(customerId, type)
                : transactionRepository.findByCustomerIdOrderByTransactionTimeDesc(customerId);
    }

    @Override
    @Transactional
    public int backfillFromDeliveryReports() {
        Map<String, int[]> balances = new LinkedHashMap<>();
        Map<String, Customer> customers = new LinkedHashMap<>();

        List<DeliveryReport> reports = deliveryReportRepository.findAll();
        for (DeliveryReport report : reports) {
            if (report.getCustomer() == null || report.getInventory() == null) {
                continue;
            }
            UUID customerId = report.getCustomer().getId();
            String deliveredType = report.getInventory().getContainerType();
            int quantity = report.getQuantity() != null ? report.getQuantity() : 0;

            addBalance(balances, customerId, deliveredType, quantity, 0);
            customers.put(customerId + "|" + deliveredType, report.getCustomer());

            List<DeliveryReportShellReturn> shellReturns = report.getShellReturns();
            if (shellReturns != null && !shellReturns.isEmpty()) {
                for (DeliveryReportShellReturn shellReturn : shellReturns) {
                    if (Boolean.TRUE.equals(shellReturn.getIsForeign())
                            || shellReturn.getInventory() == null) {
                        continue;
                    }
                    int returned = (shellReturn.getGoodQuantity() != null ? shellReturn.getGoodQuantity() : 0)
                            + (shellReturn.getDamagedQuantity() != null ? shellReturn.getDamagedQuantity() : 0);
                    String returnType = shellReturn.getInventory().getContainerType();
                    addBalance(balances, customerId, returnType, 0, returned);
                    customers.put(customerId + "|" + returnType, report.getCustomer());
                }
            } else {
                int returned = (report.getEmptyReturnedQty() != null ? report.getEmptyReturnedQty() : 0)
                        + (report.getDamagedEmptyQty() != null ? report.getDamagedEmptyQty() : 0);
                addBalance(balances, customerId, deliveredType, 0, returned);
            }
        }

        int updated = 0;
        for (Map.Entry<String, int[]> entry : balances.entrySet()) {
            String[] parts = entry.getKey().split("\\|", 2);
            UUID customerId = UUID.fromString(parts[0]);
            String cylinderType = parts[1];
            int debt = Math.max(0, entry.getValue()[0] - entry.getValue()[1]);
            Customer customer = customers.get(entry.getKey());

            CylinderDebt entity = debtRepository
                    .findByCustomerIdAndCylinderType(customerId, cylinderType)
                    .orElse(null);
            // Chỉ backfill dòng còn thiếu; không ghi đè số dư đã đối chiếu thủ công.
            if (entity != null || debt == 0) {
                continue;
            }

            String key = String.format("CYLINDER:BACKFILL:%s:%s", customerId, cylinderType);
            if (!transactionRepository.existsByIdempotencyKey(key)) {
                // Ghi bút toán đầu kỳ để công nợ luôn đối chiếu được từ lịch sử.
                transactionRepository.save(CylinderTransaction.builder()
                        .customer(customer)
                        .cylinderType(cylinderType)
                        .type(CylinderTransactionType.ADJUST)
                        .quantity(debt)
                        .amount(0.0)
                        .transactionTime(LocalDateTime.now())
                        .idempotencyKey(key)
                        .note("Số dư công nợ vỏ đầu kỳ (backfill từ phiếu giao gas)")
                        .build());
                syncDebt(customerId, cylinderType);
                updated++;
            }
        }
        log.info("[Cylinder] Backfill công nợ vỏ từ {} phiếu giao gas, cập nhật {} dòng",
                reports.size(), updated);
        return updated;
    }

    private void addBalance(Map<String, int[]> balances, UUID customerId, String cylinderType,
                            int given, int returned) {
        if (cylinderType == null || cylinderType.isBlank()) {
            return;
        }
        balances.computeIfAbsent(customerId + "|" + cylinderType, k -> new int[2]);
        int[] value = balances.get(customerId + "|" + cylinderType);
        value[0] += given;
        value[1] += returned;
    }

    private User resolveUser(String username) {
        if (username == null || username.isBlank()) {
            return null;
        }
        return userRepository.findByUsername(username).orElse(null);
    }
}
