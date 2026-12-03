package poly.duantn.service.impl;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.DocumentChangeLogResponse;
import poly.duantn.entity.DocumentChangeLog;
import poly.duantn.entity.User;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.DocumentChangeLogRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.DocumentChangeLogService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class DocumentChangeLogServiceImpl implements DocumentChangeLogService {

    private static final ObjectMapper FALLBACK_MAPPER = new ObjectMapper()
            .findAndRegisterModules()
            .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

    private final DocumentChangeLogRepository documentChangeLogRepository;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Override
    @Transactional
    public DocumentChangeLogResponse logChange(
            User performedBy,
            String documentType,
            UUID documentId,
            String documentCode,
            String actionType,
            String reason,
            Object oldData,
            Object newData
    ) {
        if (performedBy == null) {
            throw new BadRequestException("Không xác định được người thực hiện thao tác (performedBy)");
        }
        if (documentType == null || documentType.isBlank()) {
            throw new BadRequestException("Loại chứng từ (documentType) không được để trống");
        }
        if (documentId == null) {
            throw new BadRequestException("ID chứng từ (documentId) không được để trống");
        }
        if (actionType == null || actionType.isBlank()) {
            throw new BadRequestException("Loại hành động (actionType) không được để trống");
        }
        if (reason == null || reason.isBlank()) {
            throw new BadRequestException("Lý do thay đổi chứng từ (reason) không được để trống");
        }

        DocumentChangeLog entry = DocumentChangeLog.builder()
                .performedBy(performedBy)
                .documentType(documentType.trim().toUpperCase())
                .documentId(documentId)
                .documentCode(documentCode != null ? documentCode.trim() : null)
                .actionType(actionType.trim().toUpperCase())
                .reason(reason.trim())
                .oldDataJson(serializeToJson(oldData))
                .newDataJson(serializeToJson(newData))
                .build();

        DocumentChangeLog saved = documentChangeLogRepository.save(entry);
        log.info("Ghi nhật ký thay đổi chứng từ: type={}, code={}, action={}, by={}",
                saved.getDocumentType(), saved.getDocumentCode(), saved.getActionType(), performedBy.getUsername());
        return DocumentChangeLogResponse.fromEntity(saved);
    }

    @Override
    @Transactional
    public DocumentChangeLogResponse logChange(
            String performedByUsername,
            String documentType,
            UUID documentId,
            String documentCode,
            String actionType,
            String reason,
            Object oldData,
            Object newData
    ) {
        if (performedByUsername == null || performedByUsername.isBlank()) {
            throw new BadRequestException("Tên đăng nhập người thực hiện không được để trống");
        }
        User user = userRepository.findByUsername(performedByUsername.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "username", performedByUsername));
        return logChange(user, documentType, documentId, documentCode, actionType, reason, oldData, newData);
    }

    @Override
    @Transactional
    public DocumentChangeLogResponse logChange(
            UUID performedById,
            String documentType,
            UUID documentId,
            String documentCode,
            String actionType,
            String reason,
            Object oldData,
            Object newData
    ) {
        if (performedById == null) {
            throw new BadRequestException("ID người thực hiện không được để trống");
        }
        User user = userRepository.findById(performedById)
                .orElseThrow(() -> new ResourceNotFoundException("Người dùng", "id", performedById));
        return logChange(user, documentType, documentId, documentCode, actionType, reason, oldData, newData);
    }

    @Override
    public List<DocumentChangeLogResponse> getChangeLogs(
            String documentType,
            UUID documentId,
            String actionType,
            UUID performedById,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword
    ) {
        List<DocumentChangeLog> logs;
        String normalizedType = (documentType != null && !documentType.isBlank())
                ? documentType.trim().toUpperCase()
                : null;

        if (normalizedType != null && documentId != null) {
            logs = documentChangeLogRepository.findByDocumentTypeAndDocumentIdOrderByCreatedAtDesc(normalizedType, documentId);
        } else if (normalizedType != null) {
            logs = documentChangeLogRepository.findByDocumentTypeOrderByCreatedAtDesc(normalizedType);
        } else if (documentId != null) {
            logs = documentChangeLogRepository.findByDocumentIdOrderByCreatedAtDesc(documentId);
        } else if (performedById != null) {
            logs = documentChangeLogRepository.findByPerformedByIdOrderByCreatedAtDesc(performedById);
        } else {
            logs = documentChangeLogRepository.findAllByOrderByCreatedAtDesc();
        }

        if (actionType != null && !actionType.isBlank()) {
            String normalizedAction = actionType.trim().toUpperCase();
            logs = logs.stream()
                    .filter(l -> normalizedAction.equalsIgnoreCase(l.getActionType()))
                    .collect(Collectors.toList());
        }

        if (performedById != null) {
            logs = logs.stream()
                    .filter(l -> l.getPerformedBy() != null && performedById.equals(l.getPerformedBy().getId()))
                    .collect(Collectors.toList());
        }

        if (fromDate != null) {
            logs = logs.stream()
                    .filter(l -> l.getCreatedAt() != null && !l.getCreatedAt().toLocalDate().isBefore(fromDate))
                    .collect(Collectors.toList());
        }

        if (toDate != null) {
            logs = logs.stream()
                    .filter(l -> l.getCreatedAt() != null && !l.getCreatedAt().toLocalDate().isAfter(toDate))
                    .collect(Collectors.toList());
        }

        if (keyword != null && !keyword.isBlank()) {
            String kw = keyword.trim().toLowerCase();
            logs = logs.stream()
                    .filter(l -> containsIgnoreCase(l.getDocumentCode(), kw)
                            || containsIgnoreCase(l.getDocumentType(), kw)
                            || containsIgnoreCase(l.getActionType(), kw)
                            || containsIgnoreCase(l.getReason(), kw)
                            || (l.getPerformedBy() != null && (
                                containsIgnoreCase(l.getPerformedBy().getName(), kw)
                                || containsIgnoreCase(l.getPerformedBy().getUsername(), kw)
                            )))
                    .collect(Collectors.toList());
        }

        return logs.stream()
                .map(DocumentChangeLogResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    public DocumentChangeLogResponse getChangeLogById(UUID id) {
        DocumentChangeLog entry = documentChangeLogRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Nhật ký thay đổi", "id", id));
        return DocumentChangeLogResponse.fromEntity(entry);
    }

    @Override
    public List<DocumentChangeLogResponse> getChangeLogsByDocument(String documentType, UUID documentId) {
        if (documentType == null || documentType.isBlank()) {
            throw new BadRequestException("Loại chứng từ (documentType) không được để trống");
        }
        if (documentId == null) {
            throw new BadRequestException("ID chứng từ (documentId) không được để trống");
        }
        return documentChangeLogRepository
                .findByDocumentTypeAndDocumentIdOrderByCreatedAtDesc(documentType.trim().toUpperCase(), documentId)
                .stream()
                .map(DocumentChangeLogResponse::fromEntity)
                .collect(Collectors.toList());
    }

    private String serializeToJson(Object data) {
        if (data == null) {
            return null;
        }
        if (data instanceof String str) {
            return str;
        }
        ObjectMapper mapper = this.objectMapper != null ? this.objectMapper : FALLBACK_MAPPER;
        try {
            return mapper.writeValueAsString(data);
        } catch (JsonProcessingException ex) {
            log.warn("Không thể tuần tự hóa dữ liệu audit log sang JSON: {}", ex.getMessage());
            return String.valueOf(data);
        }
    }

    private boolean containsIgnoreCase(String value, String kw) {
        return value != null && value.toLowerCase().contains(kw);
    }
}
