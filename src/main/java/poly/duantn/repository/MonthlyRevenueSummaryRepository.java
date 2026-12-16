package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.MonthlyRevenueSummary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface MonthlyRevenueSummaryRepository extends JpaRepository<MonthlyRevenueSummary, UUID> {

    /**
     * Find summary by year and month
     */
    Optional<MonthlyRevenueSummary> findByYearAndMonth(Integer year, Integer month);

    /**
     * Find summaries by year
     */
    List<MonthlyRevenueSummary> findByYearOrderByMonthAsc(Integer year);

    /**
     * Find latest N months
     */
    @Query("SELECT m FROM MonthlyRevenueSummary m " +
           "ORDER BY m.year DESC, m.month DESC")
    List<MonthlyRevenueSummary> findLatestMonths(@Param("limit") int limit);

    /**
     * Find summaries within year/month range
     */
    @Query("SELECT m FROM MonthlyRevenueSummary m " +
           "WHERE (m.year > :startYear) OR (m.year = :startYear AND m.month >= :startMonth) " +
           "AND (m.year < :endYear) OR (m.year = :endYear AND m.month <= :endMonth) " +
           "ORDER BY m.year DESC, m.month DESC")
    List<MonthlyRevenueSummary> findByYearMonthRange(
        @Param("startYear") Integer startYear,
        @Param("startMonth") Integer startMonth,
        @Param("endYear") Integer endYear,
        @Param("endMonth") Integer endMonth
    );

    /**
     * Check if summary exists for year/month
     */
    boolean existsByYearAndMonth(Integer year, Integer month);
}
