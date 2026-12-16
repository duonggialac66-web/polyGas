package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * RevenueRecord - Chi tiết từng giao dịch doanh thu/chi phí
 * Mỗi khi chốt ca, tạo đơn hàng, hoặc phát sinh giao dịch → tạo 1 record
 */
@Entity
@Table(name = "revenue_records", indexes = {
    @Index(name = "idx_record_date", columnList = "record_date"),
    @Index(name = "idx_employee", columnList = "employee_id"),
    @Index(name = "idx_source", columnList = "source_type, source_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RevenueRecord {

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "uuid2")
    @Column(columnDefinition = "BINARY(16)")
    private UUID id;

    @Column(name = "record_date", nullable = false)
    private LocalDate recordDate;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "employee_id")
    private User employee;

    @Column(name = "total_revenue", precision = 15, scale = 2, nullable = false)
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    @Column(name = "total_expenses", precision = 15, scale = 2, nullable = false)
    private BigDecimal totalExpenses = BigDecimal.ZERO;

    @Column(name = "net_revenue", precision = 15, scale = 2, nullable = false)
    private BigDecimal netRevenue = BigDecimal.ZERO;

    /**
     * Source type: CASH_SETTLEMENT, SALES_ORDER, OTHER
     */
    @Column(name = "source_type", length = 50, nullable = false)
    private String sourceType;

    @Column(name = "source_id", columnDefinition = "BINARY(16)")
    private UUID sourceId;

    @Column(name = "notes", columnDefinition = "TEXT")
    private String notes;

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
