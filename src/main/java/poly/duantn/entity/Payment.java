package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.PaymentCollectionStatus;
import poly.duantn.entity.enums.PaymentMethod;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phase 3 - P3-1: Entity Payment - Thanh toán từ khách hàng
 * Bảng: thanh_toan
 * 
 * KHÔNG SỬA PaymentStatus cũ (PAID/DEBT/TRANSFER) - đó là cho DeliveryReport
 * Dùng PaymentCollectionStatus mới cho COD tracking
 */
@Entity
@Table(
    name = "thanh_toan",
    indexes = {
        @Index(name = "IX_Payment_Order", columnList = "don_dat_id"),
        @Index(name = "IX_Payment_Customer", columnList = "khach_hang_id"),
        @Index(name = "IX_Payment_CollectedBy", columnList = "nguoi_thu_id"),
        @Index(name = "IX_Payment_CollectionStatus", columnList = "trang_thai_thu"),
        @Index(name = "IX_Payment_Settlement", columnList = "doi_soat_id")
    },
    uniqueConstraints = {
        @UniqueConstraint(name = "UK_Payment_IdempotencyKey", columnNames = "idempotency_key")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"customerOrder", "customer", "deliveryReport", "settlement"})
@EqualsAndHashCode(exclude = {"customerOrder", "customer", "deliveryReport", "settlement"})
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Đơn hàng khách (nullable nếu là giao lẻ trực tiếp qua DeliveryReport)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_dat_id")
    private CustomerOrderEntity customerOrder;

    /**
     * Khách hàng (nullable nếu là khách vãng lai giao lẻ)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id")
    private Customer customer;

    /**
     * Báo cáo giao hàng liên quan (nullable nếu thanh toán trước khi giao)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bao_cao_giao_hang_id")
    private DeliveryReport deliveryReport;

    /**
     * Số tiền thu
     */
    @Column(name = "so_tien", nullable = false)
    @Builder.Default
    private Double amount = 0.0;

    /**
     * Phương thức thanh toán
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "phuong_thuc", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private PaymentMethod method = PaymentMethod.CASH;

    /**
     * Trạng thái thu tiền COD
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_thu", nullable = false, length = 30, columnDefinition = "NVARCHAR(30)")
    @Builder.Default
    private PaymentCollectionStatus collectionStatus = PaymentCollectionStatus.COLLECTED_BY_SHIPPER;

    /**
     * Người thu tiền (thường là shipper)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_thu_id", nullable = false)
    private User collectedBy;

    /**
     * Thời điểm thu tiền
     */
    @Column(name = "thoi_gian_thu", nullable = false)
    @Builder.Default
    private LocalDateTime collectedAt = LocalDateTime.now();

    /**
     * Đối soát ca (nullable nếu chưa đối soát)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "doi_soat_id")
    private CashSettlement settlement;

    /**
     * Mã tham chiếu (số giao dịch chuyển khoản, mã thẻ, ...)
     */
    @Column(name = "ma_tham_chieu", length = 100, columnDefinition = "NVARCHAR(100)")
    private String referenceNumber;

    /**
     * Idempotency key - tránh tạo trùng giao dịch
     */
    @Column(name = "idempotency_key", nullable = false, unique = true, length = 200)
    private String idempotencyKey;

    /**
     * Ghi chú
     */
    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    /**
     * Thời điểm tạo bản ghi
     */
    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Thời điểm cập nhật cuối
     */
    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.collectedAt == null) {
            this.collectedAt = LocalDateTime.now();
        }
        if (this.amount == null) {
            this.amount = 0.0;
        }
        if (this.method == null) {
            this.method = PaymentMethod.CASH;
        }
        if (this.collectionStatus == null) {
            this.collectionStatus = PaymentCollectionStatus.COLLECTED_BY_SHIPPER;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
