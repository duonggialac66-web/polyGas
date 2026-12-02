package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.StocktakeStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entity bảng stocktakes: Phiếu kiểm kê kho định kỳ
 */
@Entity
@Table(name = "stocktakes")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"items"})
@EqualsAndHashCode(exclude = {"items"})
public class Stocktake {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "stocktake_code", nullable = false, unique = true, length = 50, columnDefinition = "NVARCHAR(50)")
    private String stocktakeCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by", nullable = false)
    private User createdBy;

    @Column(name = "stocktake_date", nullable = false)
    private LocalDate stocktakeDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private StocktakeStatus status = StocktakeStatus.DRAFT;

    @Column(name = "notes", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String notes;

    @OneToMany(mappedBy = "stocktake", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<StocktakeItem> items = new ArrayList<>();

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Helper thêm dòng chi tiết kiểm kê và thiết lập liên kết hai chiều
     */
    public void addItem(StocktakeItem item) {
        if (this.items == null) {
            this.items = new ArrayList<>();
        }
        item.setStocktake(this);
        this.items.add(item);
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        if (this.stocktakeDate == null) {
            this.stocktakeDate = LocalDate.now();
        }
        if (this.status == null) {
            this.status = StocktakeStatus.DRAFT;
        }
    }
}
