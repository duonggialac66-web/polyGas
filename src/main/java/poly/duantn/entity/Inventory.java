package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "ton_kho")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Inventory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "loai_binh", nullable = false, unique = true, length = 100, columnDefinition = "NVARCHAR(100)")
    private String containerType;

    @Column(name = "so_binh_day", nullable = false)
    @Builder.Default
    private Integer fullQuantity = 0;

    @Column(name = "so_vo_rong", nullable = false)
    @Builder.Default
    private Integer emptyQuantity = 0;

    @Column(name = "nguong_canh_bao", nullable = false)
    @Builder.Default
    private Integer warningThreshold = 10;

    @Column(name = "gia_toi_thieu_mac_dinh", nullable = false)
    @Builder.Default
    private Double defaultMinPrice = 0.0;

    @Column(name = "gia_von")
    @Builder.Default
    private Double costPrice = 0.0;

    @Column(name = "mo_ta", length = 500, columnDefinition = "NVARCHAR(500)")
    private String description;

    @Column(name = "anh_minh_hoa", length = 500)
    private String imageUrl;

    @Column(name = "ngay_cap_nhat", nullable = false)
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
        if (this.costPrice == null) {
            this.costPrice = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
