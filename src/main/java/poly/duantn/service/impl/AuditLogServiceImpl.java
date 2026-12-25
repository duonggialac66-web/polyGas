package poly.duantn.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.Predicate;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.AuditLogResponse;
import poly.duantn.dto.PageResponse;
import poly.duantn.entity.AuditLog;
import poly.duantn.entity.User;
import poly.duantn.repository.AuditLogRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuditLogService;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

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
    private final UserRepository userRepository;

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
        Specification<AuditLog> specification = buildSpecification(
                null, null, actionCode, entityType, entityId, from, to);
        return auditLogRepository.findAll(specification,
                Sort.by(Sort.Direction.DESC, "occurredAt"));
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<AuditLogResponse> searchPaged(UUID actorUserId, String actorKeyword,
                                                      String actionCode, String entityType, UUID entityId,
                                                      LocalDateTime from, LocalDateTime to,
                                                      int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);

        List<UUID> matchingActorIds = null;
        if (actorKeyword != null && !actorKeyword.isBlank()) {
            String kw = actorKeyword.trim().toLowerCase(Locale.ROOT);
            if (userRepository == null) {
                return PageResponse.<AuditLogResponse>builder()
                        .content(List.of())
                        .page(safePage)
                        .size(safeSize)
                        .totalElements(0)
                        .totalPages(0)
                        .hasNext(false)
                        .hasPrevious(safePage > 0)
                        .build();
            }
            matchingActorIds = userRepository.findAll().stream()
                    .filter(u -> (u.getUsername() != null && u.getUsername().toLowerCase(Locale.ROOT).contains(kw))
                            || (u.getName() != null && u.getName().toLowerCase(Locale.ROOT).contains(kw)))
                    .map(User::getId)
                    .toList();
            if (matchingActorIds.isEmpty()) {
                return PageResponse.<AuditLogResponse>builder()
                        .content(List.of())
                        .page(safePage)
                        .size(safeSize)
                        .totalElements(0)
                        .totalPages(0)
                        .hasNext(false)
                        .hasPrevious(safePage > 0)
                        .build();
            }
        }

        Specification<AuditLog> specification = buildSpecification(
                actorUserId, matchingActorIds, actionCode, entityType, entityId, from, to);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "occurredAt"));
        Page<AuditLog> rawPage = auditLogRepository.findAll(specification, pageable);

        Map<UUID, User> actorMap = resolveActors(rawPage.getContent());
        List<AuditLogResponse> items = rawPage.getContent().stream()
                .map(entry -> AuditLogResponse.fromEntity(
                        entry,
                        entry.getActorUserId() != null ? actorMap.get(entry.getActorUserId()) : null))
                .toList();

        return PageResponse.<AuditLogResponse>builder()
                .content(items)
                .page(rawPage.getNumber())
                .size(rawPage.getSize())
                .totalElements(rawPage.getTotalElements())
                .totalPages(rawPage.getTotalPages())
                .hasNext(rawPage.hasNext())
                .hasPrevious(rawPage.hasPrevious())
                .build();
    }

    private Specification<AuditLog> buildSpecification(UUID actorUserId,
                                                       List<UUID> matchingActorIds,
                                                       String actionCode,
                                                       String entityType,
                                                       UUID entityId,
                                                       LocalDateTime from,
                                                       LocalDateTime to) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (actorUserId != null) {
                predicates.add(cb.equal(root.get("actorUserId"), actorUserId));
            }
            if (matchingActorIds != null && !matchingActorIds.isEmpty()) {
                predicates.add(root.get("actorUserId").in(matchingActorIds));
            }
            if (actionCode != null && !actionCode.isBlank()) {
                predicates.add(cb.like(
                        cb.lower(root.get("actionCode")),
                        "%" + actionCode.trim().toLowerCase(Locale.ROOT) + "%"));
            }
            if (entityType != null && !entityType.isBlank()) {
                predicates.add(cb.equal(
                        cb.lower(root.get("entityType")),
                        entityType.trim().toLowerCase(Locale.ROOT)));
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
    }

    private Map<UUID, User> resolveActors(List<AuditLog> entries) {
        if (userRepository == null || entries == null || entries.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<UUID> actorIds = entries.stream()
                .map(AuditLog::getActorUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        if (actorIds.isEmpty()) {
            return Collections.emptyMap();
        }
        return userRepository.findAllById(actorIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));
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
