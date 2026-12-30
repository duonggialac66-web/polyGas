package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.SettlementStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Phase 3 - P3-1: Entity CashSettlement - Đối soát ca shipper
 * Bảng: doi_soat_ca
 */
@Entity
@Table(
    name = "doi_soat_ca",
    indexes = {
        @Index(name = "IX_CashSettlement_Shipper", columnList = "shipper_id"),
        @Index(name = "IX_CashSettlement_Date", columnList = "ngay_doi_soat"),
        @Index(name = "IX_CashSettlement_Status", columnList = "trang_thai")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"payments"})
@EqualsAndHashCode(exclude = {"payments"})
public class CashSettlement {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Shipper được đối soát
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shipper_id", nullable = false)
    private User shipper;

    /**
     * Ngày đối soát
     */
    @Column(name = "ngay_doi_soat", nullable = false)
    private LocalDate settlementDate;

    /**
     * Số tiền dự kiến (tính từ hệ thống)
     */
    @Column(name = "so_tien_du_kien", nullable = false)
    @Builder.Default
    private Double expectedAmount = 0.0;

    /**
     * Số tiền shipper đã thu (tự báo cáo)
     */
    @Column(name = "so_tien_da_thu", nullable = false)
    @Builder.Default
    private Double collectedAmount = 0.0;

    /**
     * Số tiền shipper nộp quỹ
     */
    @Column(name = "so_tien_nop", nullable = false)
    @Builder.Default
    private Double submittedAmount = 0.0;

    /**
     * Số đơn giao hàng trong ca (mới - cho shift closing)
     */
    @Column(name = "so_don_giao")
    private Integer deliveryCount;

    /**
     * Tổng tiền thu được trong ca (chỉ tiền mặt thực thu - cho shift closing)
     */
    @Column(name = "tong_tien_thu")
    private Double totalCollected;

    /**
     * Tổng tiền chuyển khoản trong ca (đối chiếu riêng, không tính vào tiền mặt phải nộp)
     */
    @Column(name = "tong_chuyen_khoan")
    private Double totalTransfer;

    /**
     * Tổng chi phí phát sinh trong ca (mới - cho shift closing)
     */
    @Column(name = "tong_chi_phi")
    private Double totalExpenses;

    /**
     * Chênh lệch (submittedAmount - expectedAmount)
     * Dương: thừa, Âm: thiếu
     */
    @Column(name = "chenh_lech", nullable = false)
    @Builder.Default
    private Double difference = 0.0;

    /**
     * Trạng thái đối soát
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private SettlementStatus status = SettlementStatus.OPEN;

    /**
     * Người xác nhận (kế toán/quản lý)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_xac_nhan_id")
    private User confirmedBy;

    /**
     * Thời điểm xác nhận
     */
    @Column(name = "thoi_gian_xac_nhan")
    private LocalDateTime confirmedAt;

    /**
     * Ghi chú (lý do chênh lệch, xử lý, ...)
     */
    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String note;

    /**
     * Danh sách Payment thuộc ca này
     */
    @OneToMany(mappedBy = "settlement", cascade = CascadeType.ALL)
    @Builder.Default
    private List<Payment> payments = new ArrayList<>();

    /**
     * Thời điểm tạo
     */
    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Thời điểm cập nhật cuối
     */
    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Helper: Tính lại chênh lệch
     */
    public void recalculateDifference() {
        this.difference = this.submittedAmount - this.expectedAmount;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.settlementDate == null) {
            this.settlementDate = LocalDate.now();
        }
        if (this.expectedAmount == null) {
            this.expectedAmount = 0.0;
        }
        if (this.collectedAmount == null) {
            this.collectedAmount = 0.0;
        }
        if (this.submittedAmount == null) {
            this.submittedAmount = 0.0;
        }
        if (this.status == null) {
            this.status = SettlementStatus.OPEN;
        }
        recalculateDifference();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        recalculateDifference();
    }
}
