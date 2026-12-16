package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.RevenueRecord;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface RevenueRecordRepository extends JpaRepository<RevenueRecord, UUID> {

    /**
     * Find all revenue records by date
     */
    List<RevenueRecord> findByRecordDate(LocalDate recordDate);

    /**
     * Find revenue records by date range
     */
    List<RevenueRecord> findByRecordDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * Find revenue records by employee
     */
    List<RevenueRecord> findByEmployeeId(UUID employeeId);

    /**
     * Find revenue records by employee and date range
     */
    List<RevenueRecord> findByEmployeeIdAndRecordDateBetween(UUID employeeId, LocalDate startDate, LocalDate endDate);

    /**
     * Find revenue records by source
     */
    List<RevenueRecord> findBySourceTypeAndSourceId(String sourceType, UUID sourceId);

    /**
     * Calculate total revenue for date range
     */
    @Query("SELECT COALESCE(SUM(r.totalRevenue), 0) FROM RevenueRecord r " +
           "WHERE r.recordDate BETWEEN :startDate AND :endDate")
    java.math.BigDecimal sumTotalRevenueByDateRange(
        @Param("startDate") LocalDate startDate, 
        @Param("endDate") LocalDate endDate
    );

    /**
     * Calculate total expenses for date range
     */
    @Query("SELECT COALESCE(SUM(r.totalExpenses), 0) FROM RevenueRecord r " +
           "WHERE r.recordDate BETWEEN :startDate AND :endDate")
    java.math.BigDecimal sumTotalExpensesByDateRange(
        @Param("startDate") LocalDate startDate, 
        @Param("endDate") LocalDate endDate
    );
}
