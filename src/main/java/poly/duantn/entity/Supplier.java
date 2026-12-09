package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "nha_cung_cap")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Supplier {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ten", nullable = false, length = 255, columnDefinition = "NVARCHAR(255)")
    private String name;

    @Column(name = "so_dien_thoai", length = 20, columnDefinition = "NVARCHAR(20)")
    private String phone;

    @Column(name = "dia_chi", length = 500, columnDefinition = "NVARCHAR(500)")
    private String address;

    @Column(name = "ma_so_thue", length = 50, columnDefinition = "NVARCHAR(50)")
    private String taxCode;

    @Column(name = "nguoi_lien_he", length = 255, columnDefinition = "NVARCHAR(255)")
    private String contactPerson;

    @Column(name = "no_vo", nullable = false)
    @Builder.Default
    private Integer owedEmptyQty = 0;

    @Column(name = "hieu_luc", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.owedEmptyQty == null) {
            this.owedEmptyQty = 0;
        }
        if (this.isActive == null) {
            this.isActive = true;
        }
    }
}
