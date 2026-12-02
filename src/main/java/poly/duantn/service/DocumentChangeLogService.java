package poly.duantn.service;

import poly.duantn.dto.DocumentChangeLogResponse;
import poly.duantn.entity.User;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Service quản lý nhật ký thay đổi chứng từ (Audit Log)
 * Cung cấp helper logChange dùng chung cho các module khác trong hệ thống
 */
public interface DocumentChangeLogService {

    /**
     * Helper ghi nhật ký thay đổi chứng từ (truyền đối tượng User)
     */
    DocumentChangeLogResponse logChange(
            User performedBy,
            String documentType,
            UUID documentId,
            String documentCode,
            String actionType,
            String reason,
            Object oldData,
            Object newData
    );

    /**
     * Helper ghi nhật ký thay đổi chứng từ (truyền username)
     */
    DocumentChangeLogResponse logChange(
            String performedByUsername,
            String documentType,
            UUID documentId,
            String documentCode,
            String actionType,
            String reason,
            Object oldData,
            Object newData
    );

    /**
     * Helper ghi nhật ký thay đổi chứng từ (truyền userId)
     */
    DocumentChangeLogResponse logChange(
            UUID performedById,
            String documentType,
            UUID documentId,
            String documentCode,
            String actionType,
            String reason,
            Object oldData,
            Object newData
    );

    /**
     * Tra cứu danh sách nhật ký thay đổi có hỗ trợ lọc đa tiêu chí
     */
    List<DocumentChangeLogResponse> getChangeLogs(
            String documentType,
            UUID documentId,
            String actionType,
            UUID performedById,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword
    );

    /**
     * Xem chi tiết một bản ghi nhật ký thay đổi
     */
    DocumentChangeLogResponse getChangeLogById(UUID id);

    /**
     * Lấy lịch sử thay đổi của một chứng từ cụ thể
     */
    List<DocumentChangeLogResponse> getChangeLogsByDocument(String documentType, UUID documentId);
}
