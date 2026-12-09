package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.StockLedgerSummaryResponse;
import poly.duantn.dto.StockTransactionResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.StockTransaction;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.StockQuantityType;
import poly.duantn.entity.enums.StockTransactionType;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.StockTransactionRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.StockTransactionService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cài đặt nhật ký kho. Bảng stock_transactions là nguồn sự thật cho mọi biến động
 * fullQuantity / emptyQuantity; số liệu đầu kỳ - cuối kỳ được suy ra từ tồn hiện tại
 * trừ đi các biến động phát sinh sau mốc thời gian.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class StockTransactionServiceImpl implements StockTransactionService {

    private static final int MAX_NOTE_LENGTH = 500;
    private static final int MAX_REFERENCE_LENGTH = 100;
    private static final int MAX_LEDGER_ROWS = 500;

    private final StockTransactionRepository stockTransactionRepository;
    private final InventoryRepository inventoryRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public void recordChange(Inventory inventory,
                             StockTransactionType transactionType,
                             StockQuantityType quantityType,
                             int quantityBefore,
                             int quantityAfter,
                             String referenceId,
                             String notes) {
        recordChange(inventory, null, transactionType, quantityType, quantityBefore, quantityAfter, referenceId, notes);
    }

    @Override
    @Transactional
    public void recordChange(Inventory inventory,
                             Supplier supplier,
                             StockTransactionType transactionType,
                             StockQuantityType quantityType,
                             int quantityBefore,
                             int quantityAfter,
                             String referenceId,
                             String notes) {
        if (inventory == null || inventory.getId() == null) {
            return;
        }
        if (quantityBefore == quantityAfter) {
            return;
        }

        User actor = resolveCurrentUser();
        if (actor == null) {
            // performed_by là NOT NULL ở bảng gốc: không xác định được người thực hiện thì bỏ qua nhật ký
            log.debug("Bỏ qua ghi nhật ký kho {} {} vì không xác định được người thực hiện",
                    transactionType, quantityType);
            return;
        }

        stockTransactionRepository.save(StockTransaction.builder()
                .inventory(inventory)
                .supplier(supplier)
                .performedBy(actor)
                .transactionType(transactionType)
                .quantityType(quantityType)
                .quantityChange(quantityAfter - quantityBefore)
                .quantityBefore(quantityBefore)
                .quantityAfter(quantityAfter)
                .referenceId(truncate(referenceId, MAX_REFERENCE_LENGTH))
                .notes(truncate(notes, MAX_NOTE_LENGTH))
                .build());
    }

    @Override
    public List<StockTransactionResponse> getLedger(UUID inventoryId,
                                                    StockTransactionType transactionType,
                                                    StockQuantityType quantityType,
                                                    LocalDate from,
                                                    LocalDate to,
                                                    String keyword) {
        List<StockTransaction> rows = (inventoryId != null)
                ? stockTransactionRepository.findByInventoryIdOrderByCreatedAtDesc(inventoryId)
                : stockTransactionRepository.findAllByOrderByCreatedAtDesc();

        LocalDateTime fromTs = from != null ? from.atStartOfDay() : null;
        LocalDateTime toTs = to != null ? to.atTime(LocalTime.MAX) : null;
        String kw = keyword != null ? keyword.trim().toLowerCase() : "";

        return rows.stream()
                .filter(t -> transactionType == null || t.getTransactionType() == transactionType)
                .filter(t -> quantityType == null || resolveQuantityType(t) == quantityType)
                .filter(t -> fromTs == null || (t.getCreatedAt() != null && !t.getCreatedAt().isBefore(fromTs)))
                .filter(t -> toTs == null || (t.getCreatedAt() != null && !t.getCreatedAt().isAfter(toTs)))
                .filter(t -> kw.isEmpty() || matchesKeyword(t, kw))
                .sorted((a, b) -> {
                    LocalDateTime t1 = a.getCreatedAt();
                    LocalDateTime t2 = b.getCreatedAt();
                    if (t1 == null && t2 == null) return 0;
                    if (t1 == null) return 1;
                    if (t2 == null) return -1;
                    return t2.compareTo(t1);
                })
                .limit(MAX_LEDGER_ROWS)
                .map(StockTransactionResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public List<StockLedgerSummaryResponse> getSummary(LocalDate from, LocalDate to) {
        LocalDate startDate = from != null ? from : LocalDate.now().withDayOfMonth(1);
        LocalDate endDate = to != null ? to : LocalDate.now();
        if (startDate.isAfter(endDate)) {
            LocalDate tmp = startDate;
            startDate = endDate;
            endDate = tmp;
        }

        LocalDateTime startTs = startDate.atStartOfDay();
        LocalDateTime endTs = endDate.atTime(LocalTime.MAX);

        List<Inventory> inventories = inventoryRepository.findAll();
        Map<UUID, List<StockTransaction>> grouped = stockTransactionRepository.findAll().stream()
                .filter(t -> t.getInventory() != null && t.getInventory().getId() != null)
                .collect(Collectors.groupingBy(t -> t.getInventory().getId()));

        List<StockLedgerSummaryResponse> result = new ArrayList<>();
        for (Inventory inv : inventories) {
            List<StockTransaction> txns = grouped.getOrDefault(inv.getId(), List.of());

            int currentFull = inv.getFullQuantity() != null ? inv.getFullQuantity() : 0;
            int currentEmpty = inv.getEmptyQuantity() != null ? inv.getEmptyQuantity() : 0;

            int fullChangeAfterStart = 0;
            int fullChangeAfterEnd = 0;
            int emptyChangeAfterStart = 0;
            int emptyChangeAfterEnd = 0;
            int fullIn = 0;
            int fullOut = 0;
            int emptyIn = 0;
            int emptyOut = 0;
            int count = 0;

            for (StockTransaction t : txns) {
                LocalDateTime ts = t.getCreatedAt();
                if (ts == null) {
                    continue;
                }
                int change = t.getQuantityChange() != null ? t.getQuantityChange() : 0;
                boolean isFull = resolveQuantityType(t) == StockQuantityType.FULL;

                if (!ts.isBefore(startTs)) {
                    if (isFull) {
                        fullChangeAfterStart += change;
                    } else {
                        emptyChangeAfterStart += change;
                    }
                }
                if (ts.isAfter(endTs)) {
                    if (isFull) {
                        fullChangeAfterEnd += change;
                    } else {
                        emptyChangeAfterEnd += change;
                    }
                }
                if (!ts.isBefore(startTs) && !ts.isAfter(endTs)) {
                    count++;
                    if (isFull) {
                        if (change > 0) {
                            fullIn += change;
                        } else {
                            fullOut += -change;
                        }
                    } else {
                        if (change > 0) {
                            emptyIn += change;
                        } else {
                            emptyOut += -change;
                        }
                    }
                }
            }

            result.add(StockLedgerSummaryResponse.builder()
                    .containerType(inv.getContainerType())
                    .fullOpening(currentFull - fullChangeAfterStart)
                    .fullIn(fullIn)
                    .fullOut(fullOut)
                    .fullClosing(currentFull - fullChangeAfterEnd)
                    .emptyOpening(currentEmpty - emptyChangeAfterStart)
                    .emptyIn(emptyIn)
                    .emptyOut(emptyOut)
                    .emptyClosing(currentEmpty - emptyChangeAfterEnd)
                    .transactionCount(count)
                    .from(startDate)
                    .to(endDate)
                    .build());
        }

        result.sort(Comparator.comparing((StockLedgerSummaryResponse r) ->
                r.getContainerType() != null ? r.getContainerType() : "", String.CASE_INSENSITIVE_ORDER));
        return result;
    }

    private StockQuantityType resolveQuantityType(StockTransaction txn) {
        return txn.getQuantityType() != null ? txn.getQuantityType() : StockQuantityType.FULL;
    }

    private boolean matchesKeyword(StockTransaction t, String kw) {
        return contains(t.getInventory() != null ? t.getInventory().getContainerType() : null, kw)
                || contains(t.getReferenceId(), kw)
                || contains(t.getNotes(), kw)
                || contains(t.getPerformedBy() != null ? t.getPerformedBy().getName() : null, kw)
                || contains(t.getPerformedBy() != null ? t.getPerformedBy().getUsername() : null, kw);
    }

    private boolean contains(String value, String kw) {
        return value != null && value.toLowerCase().contains(kw);
    }

    private User resolveCurrentUser() {
        try {
            Authentication auth = SecurityContextHolder.getContext().getAuthentication();
            if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
                User byUsername = userRepository.findByUsername(auth.getName()).orElse(null);
                if (byUsername != null) {
                    return byUsername;
                }
            }
        } catch (Exception ex) {
            log.debug("Không lấy được người thực hiện từ SecurityContext: {}", ex.getMessage());
        }
        // Job nền / seed dữ liệu không có SecurityContext: fallback để vẫn giữ được dấu vết
        try {
            return userRepository.findByUsername("admin")
                    .orElseGet(() -> userRepository.findAll().stream().findFirst().orElse(null));
        } catch (Exception ex) {
            log.debug("Không tìm được người thực hiện dự phòng: {}", ex.getMessage());
            return null;
        }
    }

    private String truncate(String value, int maxLength) {
        if (value == null) return null;
        String trimmed = value.trim();
        if (trimmed.isEmpty()) return null;
        return trimmed.length() > maxLength ? trimmed.substring(0, maxLength) : trimmed;
    }
}
