package poly.duantn.repository;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.InventoryTransaction;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Phase 1 - P1-1: Repository nhật ký kho
 */
@Repository
public interface InventoryTransactionRepository extends JpaRepository<InventoryTransaction, UUID>,
        JpaSpecificationExecutor<InventoryTransaction> {

    /**
     * Kiểm tra idempotency: giao dịch này đã ghi chưa?
     */
    boolean existsByIdempotencyKey(String idempotencyKey);

    /**
     * Lấy giao dịch theo idempotency key (để trả kết quả cũ)
     */
    Optional<InventoryTransaction> findByIdempotencyKey(String idempotencyKey);

    /**
     * Lịch sử giao dịch theo loại bình
     */
    List<InventoryTransaction> findByContainerTypeOrderByCreatedAtDesc(String containerType);

    /**
     * Lịch sử giao dịch theo loại bình (phân trang)
     */
    Page<InventoryTransaction> findByContainerTypeOrderByCreatedAtDesc(String containerType, Pageable pageable);

    /**
     * Lịch sử giao dịch theo chứng từ
     */
    List<InventoryTransaction> findByReferenceIdOrderByCreatedAtDesc(String referenceId);

    /**
     * Lịch sử giao dịch theo khoảng thời gian
     */
    @Query("SELECT t FROM InventoryTransaction t WHERE t.createdAt >= :from AND t.createdAt <= :to ORDER BY t.createdAt DESC")
    List<InventoryTransaction> findByDateRange(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    /**
     * Lịch sử giao dịch theo loại bình + khoảng thời gian
     */
    @Query("SELECT t FROM InventoryTransaction t WHERE t.containerType = :containerType " +
           "AND t.createdAt >= :from AND t.createdAt <= :to ORDER BY t.createdAt DESC")
    List<InventoryTransaction> findByContainerTypeAndDateRange(
        @Param("containerType") String containerType,
        @Param("from") LocalDateTime from,
        @Param("to") LocalDateTime to
    );
}
