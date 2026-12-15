package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.enums.SettlementStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Phase 3 - P3-1: Repository cho CashSettlement
 */
@Repository
public interface CashSettlementRepository extends JpaRepository<CashSettlement, UUID> {

    /**
     * Lấy danh sách đối soát theo shipper
     */
    @Query("SELECT s FROM CashSettlement s WHERE s.shipper.id = :shipperId ORDER BY s.settlementDate DESC")
    List<CashSettlement> findByShipperId(@Param("shipperId") UUID shipperId);

    /**
     * Lấy danh sách đối soát theo trạng thái
     */
    List<CashSettlement> findByStatus(SettlementStatus status);

    /**
     * Lấy đối soát của shipper trong ngày
     */
    @Query("SELECT s FROM CashSettlement s WHERE s.shipper.id = :shipperId AND s.settlementDate = :date")
    Optional<CashSettlement> findByShipperIdAndDate(@Param("shipperId") UUID shipperId, @Param("date") LocalDate date);

    /**
     * Lấy đối soát đang mở (OPEN) của shipper
     */
    @Query("SELECT s FROM CashSettlement s WHERE s.shipper.id = :shipperId AND s.status = 'OPEN'")
    Optional<CashSettlement> findOpenSettlementByShipperId(@Param("shipperId") UUID shipperId);

    /**
     * Lấy danh sách đối soát trong khoảng thời gian
     */
    @Query("SELECT s FROM CashSettlement s WHERE s.settlementDate BETWEEN :fromDate AND :toDate ORDER BY s.settlementDate DESC")
    List<CashSettlement> findBySettlementDateBetween(@Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    /**
     * Đếm số đối soát chờ xác nhận
     */
    @Query("SELECT COUNT(s) FROM CashSettlement s WHERE s.status = 'PENDING_CONFIRM'")
    long countPendingSettlements();

    /**
     * Lấy danh sách đối soát có chênh lệch
     */
    @Query("SELECT s FROM CashSettlement s WHERE s.difference != 0 AND s.status != 'REJECTED' ORDER BY s.settlementDate DESC")
    List<CashSettlement> findSettlementsWithDiscrepancy();
}
