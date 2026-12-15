package poly.duantn.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.AuditLog;
import poly.duantn.repository.AuditLogRepository;
import poly.duantn.service.AuditLogService;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Phase 6B - P6B-2: Triển khai {@link AuditLogService}.
 *
 * <p>Ghi log trong transaction riêng ({@code REQUIRES_NEW}) để log của thao tác
 * thất bại vẫn được giữ, đồng thời lỗi ghi log không rollback nghiệp vụ chính.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class AuditLogServiceImpl implements AuditLogService {

    private final AuditLogRepository auditLogRepository;
    private final ObjectMapper objectMapper;

    @Override
    public void record(String actionCode, String entityType, UUID entityId,
                       Object before, Object after, String reason, String source) {
        recordForActor(null, actionCode, entityType, entityId, before, after, reason, source);
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordForActor(UUID actorUserId, String actionCode, String entityType, UUID entityId,
                               Object before, Object after, String reason, String source) {
        try {
            AuditLog entry = AuditLog.builder()
                    .actorUserId(actorUserId)
                    .actionCode(actionCode)
                    .entityType(entityType)
                    .entityId(entityId)
                    .beforeJson(toJson(before))
                    .afterJson(toJson(after))
                    .reason(reason)
                    .source(source != null ? source : "API")
                    .correlationId(resolveCorrelationId())
                    .occurredAt(LocalDateTime.now())
                    .build();
            auditLogRepository.save(entry);
        } catch (Exception ex) {
            // Audit không được làm hỏng nghiệp vụ chính.
            log.warn("Không ghi được audit {} {}: {}", actionCode, entityId, ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<AuditLog> search(String actionCode, String entityType, UUID entityId,
                                 LocalDateTime from, LocalDateTime to) {
        Specification<AuditLog> specification = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (actionCode != null && !actionCode.isBlank()) {
                predicates.add(cb.equal(root.get("actionCode"), actionCode));
            }
            if (entityType != null && !entityType.isBlank()) {
                predicates.add(cb.equal(root.get("entityType"), entityType));
            }
            if (entityId != null) {
                predicates.add(cb.equal(root.get("entityId"), entityId));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"), from));
            }
            if (to != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("occurredAt"), to));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
        return auditLogRepository.findAll(specification,
                Sort.by(Sort.Direction.DESC, "occurredAt"));
    }

    private String toJson(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            log.debug("Không serialize được dữ liệu audit: {}", ex.getMessage());
            return null;
        }
    }

    private String resolveCorrelationId() {
        String correlationId = MDC.get("correlationId");
        return correlationId != null && !correlationId.isBlank() ? correlationId : null;
    }
}
