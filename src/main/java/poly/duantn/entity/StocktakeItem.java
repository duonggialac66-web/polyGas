package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Entity bảng chi_tiet_kiem_ke: Chi tiết đối chiếu tồn hệ thống vs thực tế theo từng loại bình
 */
@Entity
@Table(name = "chi_tiet_kiem_ke")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"stocktake"})
@EqualsAndHashCode(exclude = {"stocktake"})
public class StocktakeItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_kiem_ke_id", nullable = false)
    private Stocktake stocktake;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    @Column(name = "so_day_he_thong", nullable = false)
    @Builder.Default
    private Integer systemFullQty = 0;

    @Column(name = "so_day_thuc_te", nullable = false)
    @Builder.Default
    private Integer actualFullQty = 0;

    @Column(name = "so_vo_he_thong", nullable = false)
    @Builder.Default
    private Integer systemEmptyQty = 0;

    @Column(name = "so_vo_thuc_te", nullable = false)
    @Builder.Default
    private Integer actualEmptyQty = 0;

    @Column(name = "chenh_lech_day", nullable = false)
    @Builder.Default
    private Integer diffFull = 0;

    @Column(name = "chenh_lech_vo", nullable = false)
    @Builder.Default
    private Integer diffEmpty = 0;

    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String notes;

    /**
     * Tính chênh lệch bình đầy và vỏ rỗng (Thực tế - Hệ thống)
     */
    public void calculateDifferences() {
        int sysFull = this.systemFullQty != null ? this.systemFullQty : 0;
        int actFull = this.actualFullQty != null ? this.actualFullQty : 0;
        int sysEmpty = this.systemEmptyQty != null ? this.systemEmptyQty : 0;
        int actEmpty = this.actualEmptyQty != null ? this.actualEmptyQty : 0;

        this.systemFullQty = sysFull;
        this.actualFullQty = actFull;
        this.systemEmptyQty = sysEmpty;
        this.actualEmptyQty = actEmpty;
        this.diffFull = actFull - sysFull;
        this.diffEmpty = actEmpty - sysEmpty;
    }

    @PrePersist
    @PreUpdate
    protected void onSave() {
        calculateDifferences();
    }
}
