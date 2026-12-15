package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.Payment;
import poly.duantn.entity.enums.PaymentCollectionStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Phase 3 - P3-1: Repository cho Payment
 */
@Repository
public interface PaymentRepository extends JpaRepository<Payment, UUID> {

    /**
     * Tìm Payment theo idempotencyKey (để check trùng)
     */
    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    /**
     * Kiểm tra idempotencyKey đã tồn tại
     */
    boolean existsByIdempotencyKey(String idempotencyKey);

    /**
     * Lấy danh sách payment theo đơn hàng
     */
    @Query("SELECT p FROM Payment p WHERE p.customerOrder.id = :orderId ORDER BY p.collectedAt DESC")
    List<Payment> findByCustomerOrderId(@Param("orderId") UUID orderId);

    /**
     * Lấy danh sách payment theo khách hàng
     */
    @Query("SELECT p FROM Payment p WHERE p.customer.id = :customerId ORDER BY p.collectedAt DESC")
    List<Payment> findByCustomerId(@Param("customerId") UUID customerId);

    /**
     * Lấy danh sách payment theo shipper
     */
    @Query("SELECT p FROM Payment p WHERE p.collectedBy.id = :shipperId ORDER BY p.collectedAt DESC")
    List<Payment> findByCollectedById(@Param("shipperId") UUID shipperId);

    /**
     * Lấy danh sách payment theo đối soát ca
     */
    @Query("SELECT p FROM Payment p WHERE p.settlement.id = :settlementId ORDER BY p.collectedAt ASC")
    List<Payment> findBySettlementId(@Param("settlementId") UUID settlementId);

    /**
     * Lấy payment chưa đối soát của shipper
     */
    @Query("SELECT p FROM Payment p WHERE p.collectedBy.id = :shipperId " +
           "AND p.settlement IS NULL " +
           "AND p.collectionStatus <> 'RECONCILED' " +
           "ORDER BY p.collectedAt ASC")
    List<Payment> findUnreconciledByShipperId(@Param("shipperId") UUID shipperId);

    /**
     * Lấy payment trong khoảng thời gian
     */
    @Query("SELECT p FROM Payment p WHERE p.collectedAt BETWEEN :fromDate AND :toDate ORDER BY p.collectedAt DESC")
    List<Payment> findByCollectedAtBetween(@Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate);

    /**
     * Tính tổng số tiền thu trong khoảng thời gian
     */
    @Query("SELECT COALESCE(SUM(p.amount), 0.0) FROM Payment p " +
           "WHERE p.collectedAt BETWEEN :fromDate AND :toDate " +
           "AND p.collectionStatus != 'DISCREPANCY'")
    Double sumAmountByDateRange(@Param("fromDate") LocalDateTime fromDate, @Param("toDate") LocalDateTime toDate);

    /**
     * Tính tổng tiền thu của shipper trong ngày
     */
    @Query("SELECT COALESCE(SUM(p.amount), 0.0) FROM Payment p " +
           "WHERE p.collectedBy.id = :shipperId " +
           "AND CAST(p.collectedAt AS date) = :date")
    Double sumAmountByShipperAndDate(@Param("shipperId") UUID shipperId, @Param("date") LocalDateTime date);
}
