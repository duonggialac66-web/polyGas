package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.GenericGenerator;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * MonthlyRevenueSummary - Tổng hợp doanh thu/chi phí/lợi nhuận theo tháng
 * Dùng cho Dashboard báo cáo tài chính doanh nghiệp
 */
@Entity
@Table(name = "monthly_revenue_summary", 
       uniqueConstraints = @UniqueConstraint(name = "unique_year_month", columnNames = {"year", "month"}),
       indexes = {
           @Index(name = "idx_year_month", columnList = "year, month"),
           @Index(name = "idx_year", columnList = "year")
       })
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlyRevenueSummary {

    @Id
    @GeneratedValue(generator = "uuid2")
    @GenericGenerator(name = "uuid2", strategy = "uuid2")
    @Column(columnDefinition = "BINARY(16)")
    private UUID id;

    @Column(name = "year", nullable = false)
    private Integer year;

    @Column(name = "month", nullable = false)
    private Integer month;

    // ===== Revenue Breakdown =====
    @Column(name = "total_revenue", precision = 15, scale = 2, nullable = false)
    private BigDecimal totalRevenue = BigDecimal.ZERO;

    @Column(name = "revenue_from_cash", precision = 15, scale = 2)
    private BigDecimal revenueFromCash = BigDecimal.ZERO;

    @Column(name = "revenue_from_transfer", precision = 15, scale = 2)
    private BigDecimal revenueFromTransfer = BigDecimal.ZERO;

    @Column(name = "revenue_from_other", precision = 15, scale = 2)
    private BigDecimal revenueFromOther = BigDecimal.ZERO;

    // ===== Expenses Breakdown =====
    @Column(name = "total_expenses", precision = 15, scale = 2, nullable = false)
    private BigDecimal totalExpenses = BigDecimal.ZERO;

    @Column(name = "expense_employee_operations", precision = 15, scale = 2)
    private BigDecimal expenseEmployeeOperations = BigDecimal.ZERO;

    @Column(name = "expense_salaries", precision = 15, scale = 2)
    private BigDecimal expenseSalaries = BigDecimal.ZERO;

    @Column(name = "expense_supplier_payments", precision = 15, scale = 2)
    private BigDecimal expenseSupplierPayments = BigDecimal.ZERO;

    @Column(name = "expense_other_costs", precision = 15, scale = 2)
    private BigDecimal expenseOtherCosts = BigDecimal.ZERO;

    // ===== Profit Calculations =====
    @Column(name = "gross_profit", precision = 15, scale = 2, nullable = false)
    private BigDecimal grossProfit = BigDecimal.ZERO;

    @Column(name = "net_profit", precision = 15, scale = 2, nullable = false)
    private BigDecimal netProfit = BigDecimal.ZERO;

    @Column(name = "profit_margin", precision = 5, scale = 2)
    private BigDecimal profitMargin = BigDecimal.ZERO;

    // ===== Statistics =====
    @Column(name = "total_orders")
    private Integer totalOrders = 0;

    @Column(name = "total_deliveries")
    private Integer totalDeliveries = 0;

    @Column(name = "average_order_value", precision = 15, scale = 2)
    private BigDecimal averageOrderValue = BigDecimal.ZERO;

    // ===== Metadata =====
    @Column(name = "last_updated_at")
    private LocalDateTime lastUpdatedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        lastUpdatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        lastUpdatedAt = LocalDateTime.now();
    }

    /**
     * Calculate profit margin percentage
     */
    public void calculateProfitMargin() {
        if (totalRevenue.compareTo(BigDecimal.ZERO) > 0) {
            profitMargin = netProfit.divide(totalRevenue, 4, java.math.RoundingMode.HALF_UP)
                                   .multiply(new BigDecimal("100"))
                                   .setScale(2, java.math.RoundingMode.HALF_UP);
        } else {
            profitMargin = BigDecimal.ZERO;
        }
    }

    /**
     * Calculate average order value
     */
    public void calculateAverageOrderValue() {
        if (totalOrders != null && totalOrders > 0) {
            averageOrderValue = totalRevenue.divide(new BigDecimal(totalOrders), 2, java.math.RoundingMode.HALF_UP);
        } else {
            averageOrderValue = BigDecimal.ZERO;
        }
    }
}
