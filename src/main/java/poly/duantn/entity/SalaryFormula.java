package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "cong_thuc_luong")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SalaryFormula {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ten", nullable = false, columnDefinition = "NVARCHAR(255)")
    private String name;

    @Column(name = "bieu_thuc", nullable = false, length = 1000)
    private String formulaExpression;

    @Column(name = "hieu_luc", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column(name = "ngay_hieu_luc", nullable = false)
    private LocalDate effectiveDate;

    @Column(name = "mo_ta", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String description;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.isActive == null) {
            this.isActive = true;
        }
        if (this.effectiveDate == null) {
            this.effectiveDate = LocalDate.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}

