package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.DeliveryBatchStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Đợt giao hàng do NCC xác nhận cho một đơn đặt hàng.
 * Hỗ trợ NCC chia đơn thành nhiều đợt giao, mỗi đợt có ngày dự kiến và số lượng riêng.
 */
@Entity
@Table(name = "dot_giao_ncc", indexes = {
        @Index(name = "IX_DotGiaoNCC_DonNhap", columnList = "don_nhap_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"purchaseOrder", "items"})
@EqualsAndHashCode(exclude = {"purchaseOrder", "items"})
public class PurchaseOrderDelivery {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "don_nhap_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Column(name = "so_dot", nullable = false)
    private Integer batchNo;

    @Column(name = "ngay_du_kien")
    private LocalDate expectedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private DeliveryBatchStatus status = DeliveryBatchStatus.PENDING;

    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String notes;

    @OneToMany(mappedBy = "delivery", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PurchaseOrderDeliveryItem> items = new ArrayList<>();

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public void addItem(PurchaseOrderDeliveryItem item) {
        if (this.items == null) {
            this.items = new ArrayList<>();
        }
        item.setDelivery(this);
        this.items.add(item);
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = DeliveryBatchStatus.PENDING;
        }
    }
}
