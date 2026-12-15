package poly.duantn.service.impl;

import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import poly.duantn.dto.InventoryLogFilterRequest;
import poly.duantn.dto.InventoryTransactionResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.InventoryTransaction;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.InventoryTransactionRepository;
import poly.duantn.service.InventoryLogService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Phase 1 - P1-4: Truy vấn nhật ký kho.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class InventoryLogServiceImpl implements InventoryLogService {

    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 200;

    private final InventoryTransactionRepository inventoryTransactionRepository;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<InventoryTransactionResponse> search(InventoryLogFilterRequest filter) {
        InventoryLogFilterRequest safeFilter = filter != null ? filter : new InventoryLogFilterRequest();

        if (safeFilter.getFrom() != null && safeFilter.getTo() != null
                && safeFilter.getFrom().isAfter(safeFilter.getTo())) {
            throw new BadRequestException("'from' không được lớn hơn 'to'");
        }

        int page = safeFilter.getPage() == null ? 0 : Math.max(safeFilter.getPage(), 0);
        int size = safeFilter.getSize() == null ? DEFAULT_PAGE_SIZE : safeFilter.getSize();
        size = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);

        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<InventoryTransaction> result = inventoryTransactionRepository
                .findAll(buildSpecification(safeFilter), pageable);

        log.info("[InventoryLog] Tra cứu containerType={}, type={}, from={}, to={} -> {} bản ghi",
                safeFilter.getContainerType(), safeFilter.getType(), safeFilter.getFrom(),
                safeFilter.getTo(), result.getTotalElements());

        return PageResponse.from(result.map(InventoryTransactionResponse::fromEntity));
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryTransactionResponse getById(UUID id) {
        InventoryTransaction tx = inventoryTransactionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Giao dịch kho", "id", id));
        return InventoryTransactionResponse.fromEntity(tx);
    }

    /**
     * Dựng điều kiện lọc động (không đưa tham số null vào SQL để tránh lỗi suy luận kiểu của SQL Server).
     */
    private Specification<InventoryTransaction> buildSpecification(InventoryLogFilterRequest filter) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (StringUtils.hasText(filter.getContainerType())) {
                predicates.add(cb.equal(root.get("containerType"), filter.getContainerType().trim()));
            }
            if (filter.getType() != null) {
                predicates.add(cb.equal(root.get("type"), filter.getType()));
            }
            if (filter.getFrom() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"),
                        filter.getFrom().atStartOfDay()));
            }
            if (filter.getTo() != null) {
                LocalDateTime endOfDay = filter.getTo().plusDays(1).atStartOfDay().minusNanos(1);
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), endOfDay));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
