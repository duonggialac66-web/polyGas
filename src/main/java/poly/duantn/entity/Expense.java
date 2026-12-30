package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.ColumnDefault;
import poly.duantn.entity.enums.ExpenseStatus;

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "loai_chi_phi_id")
    private ExpenseCategory category;

    @Enumerated(EnumType.STRING)
    @ColumnDefault("'ACTIVE'")
    @Column(name = "trang_thai", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private ExpenseStatus status = ExpenseStatus.ACTIVE;

    @Column(name = "ly_do_huy", length = 500, columnDefinition = "NVARCHAR(500)")
    private String cancelReason;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_huy_id")
    private User cancelledBy;

    @Column(name = "ngay_huy")
    private LocalDateTime cancelledAt;

    @Column(name = "ngay_chi", nullable = false)
    private LocalDate expenseDate;

    @Column(name = "mo_ta", nullable = false, length = 500, columnDefinition = "NVARCHAR(500)")
    private String description;

    @Column(name = "so_tien", nullable = false)
    @Builder.Default
    private Double amount = 0.0;

    @Column(name = "ghi_chu", columnDefinition = "NVARCHAR(MAX)")
    private String notes;

    @Column(name = "anh_chung_tu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String receiptImageUrl;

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
        if (this.status == null) {
            this.status = ExpenseStatus.ACTIVE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}

