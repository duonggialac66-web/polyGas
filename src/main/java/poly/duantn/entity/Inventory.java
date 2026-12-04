package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "inventories")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "container_type", nullable = false, unique = true, length = 100, columnDefinition = "NVARCHAR(100)")
    private String containerType;

    @Column(name = "full_quantity", nullable = false)
    @Builder.Default
    private Integer fullQuantity = 0;

    @Column(name = "empty_quantity", nullable = false)
    @Builder.Default
    private Integer emptyQuantity = 0;

    @Column(name = "warning_threshold", nullable = false)
    @Builder.Default
    private Integer warningThreshold = 10;

    /**
     * Giá tham khảo thấp nhất áp dụng cho khách hàng gọi gas lần đầu
     */
    @Column(name = "default_min_price", nullable = false, columnDefinition = "FLOAT DEFAULT 0")
    @Builder.Default
    private Double defaultMinPrice = 0.0;

    @Column(name = "description", length = 500, columnDefinition = "NVARCHAR(500)")
    private String description;

    @Column(name = "image_url", length = 500)
    private String imageUrl;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.updatedAt = LocalDateTime.now();
        if (this.fullQuantity == null) {
            this.fullQuantity = 0;
        }
        if (this.emptyQuantity == null) {
            this.emptyQuantity = 0;
        }
        if (this.warningThreshold == null) {
            this.warningThreshold = 10;
        }
        if (this.defaultMinPrice == null) {
            this.defaultMinPrice = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}

