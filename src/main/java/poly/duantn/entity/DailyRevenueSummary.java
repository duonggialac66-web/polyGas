package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * DailyRevenueSummary - Tổng hợp doanh thu theo ngày
 * Được cập nhật tự động khi có giao dịch mới trong ngày
 */
@Entity
@Table(name = "daily_revenue_summary", indexes = {
    @Index(name = "idx_date", columnList = "summary_date")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DailyRevenueSummary {

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "uuid2")
    @Column(columnDefinition = "BINARY(16)")
    private UUID id;

    @Column(name = "summary_date", nullable = false, unique = true)
    private LocalDate summaryDate;

    @Column(name = "daily_revenue", precision = 15, scale = 2, nullable = false)
    private BigDecimal dailyRevenue = BigDecimal.ZERO;

    @Column(name = "daily_expenses", precision = 15, scale = 2, nullable = false)
    private BigDecimal dailyExpenses = BigDecimal.ZERO;

    @Column(name = "daily_profit", precision = 15, scale = 2, nullable = false)
    private BigDecimal dailyProfit = BigDecimal.ZERO;

    @Column(name = "cash_settlements_count")
    private Integer cashSettlementsCount = 0;

    @Column(name = "total_deliveries")
    private Integer totalDeliveries = 0;

    @Column(name = "total_orders")
    private Integer totalOrders = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
