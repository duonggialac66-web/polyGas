package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "chi_phi", indexes = {
    @Index(name = "IX_ChiPhi_NhanVien_NgayChi", columnList = "nhan_vien_id, ngay_chi")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_vien_id", nullable = false)
    private User employee;

    @Column(name = "ngay_chi", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "mo_ta", nullable = false, length = 500, columnDefinition = "NVARCHAR(500)")
    private String description;

    @Column(name = "so_tien", nullable = false)
    @Builder.Default
    private Double amount = 0.0;

    @Column(name = "ghi_chu", columnDefinition = "NVARCHAR(MAX)")
    private String notes;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.expenseDate == null) {
            this.expenseDate = LocalDate.now();
        }
        if (this.amount == null) {
            this.amount = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}

