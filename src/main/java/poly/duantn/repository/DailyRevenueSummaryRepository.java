package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.DailyRevenueSummary;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface DailyRevenueSummaryRepository extends JpaRepository<DailyRevenueSummary, UUID> {

    /**
     * Find summary by date
     */
    Optional<DailyRevenueSummary> findBySummaryDate(LocalDate summaryDate);

    /**
     * Find summaries by date range
     */
    List<DailyRevenueSummary> findBySummaryDateBetweenOrderBySummaryDateAsc(LocalDate startDate, LocalDate endDate);

    /**
     * Check if summary exists for date
     */
    boolean existsBySummaryDate(LocalDate summaryDate);
}
