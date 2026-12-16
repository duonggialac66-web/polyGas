package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "bang_luong_thang", uniqueConstraints = {
    @UniqueConstraint(name = "UK_BangLuong_NhanVien_Thang", columnNames = {"nhan_vien_id", "thang"})
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MonthlySalaryInput {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_vien_id", nullable = false)
    private User employee;

    /**
     * Khóa ngoại liên kết tới công thức SpEL được áp dụng để tính lương cho tháng này.
     * Đảm bảo tính minh bạch, lưu vết lịch sử (Audit Trail) khi công thức lương thay đổi theo năm.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cong_thuc_luong_id")
    private SalaryFormula salaryFormula;

    @Column(name = "thang", nullable = false, length = 7)
    private String month;

    @Column(name = "ngay_cong", nullable = false)
    @Builder.Default
    private Double workDays = 26.0;

    @Column(name = "he_so_tang_ca", nullable = false)
    @Builder.Default
    private Double overtime = 1.0;

    @Column(name = "thuong", nullable = false)
    @Builder.Default
    private Double bonus = 0.0;

    /**
     * Tổng tiền khấu trừ trong tháng (ví dụ: bù tiền COD thiếu khi đối soát ca).
     * Được trừ ra khỏi lương thực lĩnh: Thực lĩnh = Lương tính - Khấu trừ.
     */
    @Column(name = "khau_tru", nullable = false, columnDefinition = "float default 0")
    @Builder.Default
    private Double deduction = 0.0;

    @Column(name = "tong_hoa_hong", nullable = false)
    @Builder.Default
    private Double commissionTotal = 0.0;

    @Column(name = "luong_tinh", nullable = false)
    @Builder.Default
    private Double calculatedSalary = 0.0;

    @Column(name = "da_chot", nullable = false)
    @Builder.Default
    private Boolean isFinalized = false;

    @Column(name = "thoi_gian_chot")
    private LocalDateTime finalizedAt;

    @Column(name = "nguoi_chot", length = 100, columnDefinition = "NVARCHAR(100)")
    private String finalizedBy;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.updatedAt = LocalDateTime.now();
        if (this.workDays == null) {
            this.workDays = 26.0;
        }
        if (this.overtime == null) {
            this.overtime = 1.0;
        }
        if (this.bonus == null) {
            this.bonus = 0.0;
        }
        if (this.deduction == null) {
            this.deduction = 0.0;
        }
        if (this.commissionTotal == null) {
            this.commissionTotal = 0.0;
        }
        if (this.calculatedSalary == null) {
            this.calculatedSalary = 0.0;
        }
        if (this.isFinalized == null) {
            this.isFinalized = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}

