package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "khach_hang", indexes = {
        @Index(name = "IX_KhachHang_BamTen", columnList = "bam_ten", unique = true)
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Customer {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_dung_id")
    private User user;

    @Column(name = "ten", nullable = false, columnDefinition = "NVARCHAR(255)")
    private String name;

    @Column(name = "so_dien_thoai", length = 20)
    private String phone;

    @Column(name = "dia_chi", length = 500, columnDefinition = "NVARCHAR(500)")
    private String address;

    @Column(name = "vi_do")
    private Double latitude;

    @Column(name = "kinh_do")
    private Double longitude;

    @Column(name = "hang_khach", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private String customerTier = "LE";

    @Column(name = "no_vo", nullable = false)
    @Builder.Default
    private Integer owedEmptyQty = 0;

    @Column(name = "so_ngay_nap_tb")
    private Integer avgRefillDays;

    @Column(name = "lan_dat_cuoi")
    private LocalDate lastOrderDate;

    @Column(name = "ghi_chu", columnDefinition = "NVARCHAR(MAX)")
    private String notes;

    @Column(name = "bam_ten", length = 255, unique = true)
    private String nameHash;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.customerTier == null || this.customerTier.isBlank()) {
            this.customerTier = "LE";
        }
        if (this.owedEmptyQty == null) {
            this.owedEmptyQty = 0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
