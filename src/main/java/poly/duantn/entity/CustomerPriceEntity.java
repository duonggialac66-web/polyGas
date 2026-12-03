package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity bảng customer_prices: Bảng giá bán riêng cho từng khách hàng theo loại bình gas
 */
@Entity
@Table(
    name = "customer_prices",
    uniqueConstraints = {
        @UniqueConstraint(name = "UK_CustomerPrices_Customer_Inventory", columnNames = {"customer_id", "inventory_id"})
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerPriceEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "inventory_id", nullable = false)
    private Inventory inventory;

    @Column(name = "current_price", nullable = false)
    @Builder.Default
    private Double currentPrice = 0.0;

    @Column(name = "previous_price")
    private Double previousPrice;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.updatedAt = LocalDateTime.now();
        if (this.currentPrice == null) {
            this.currentPrice = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
