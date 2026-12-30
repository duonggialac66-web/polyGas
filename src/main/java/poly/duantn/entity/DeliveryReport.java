package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.DeliveryResult;
import poly.duantn.entity.enums.PaymentStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "bao_cao_giao_hang", indexes = {
        @Index(name = "IX_BaoCaoGH_NhanVien_NgayGiao", columnList = "nhan_vien_id, ngay_giao"),
        @Index(name = "IX_BaoCaoGH_TrangThaiTT", columnList = "trang_thai_thanh_toan"),
        @Index(name = "IX_BaoCaoGH_TonKho", columnList = "ton_kho_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryReport {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Khóa ngoại liên kết tới nhân viên lập đơn giao gas
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_vien_id", nullable = false)
    private User employee;

    @Column(name = "ngay_giao", nullable = false)
    private LocalDate reportDate;

    /**
     * Khóa ngoại liên kết tới khách hàng (cho phép null nếu là khách vãng lai)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id")
    private Customer customer;

    @Column(name = "ten_khach", nullable = false, columnDefinition = "NVARCHAR(255)")
    private String customerName;

    /**
     * Khóa ngoại chuẩn liên kết trực tiếp tới loại bình gas trong kho
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    /**
     * Khóa ngoại liên kết tới đơn đặt hàng online của khách (nullable nếu giao lẻ
     * trực tiếp)
     * TODO: Sau khi Nhật Anh merge CustomerOrder.java, chuyển trường này
     * thành @ManyToOne CustomerOrder
     */
    @Column(name = "don_khach_id")
    private UUID customerOrderId;

    @Column(name = "so_luong", nullable = false)
    private Integer quantity;

    /**
     * Số vỏ rỗng đạt chuẩn thu về khi shipper giao hàng
     */
    @Column(name = "vo_tra_lai", nullable = false)
    @Builder.Default
    private Integer emptyReturnedQty = 0;

    /**
     * Số vỏ hỏng thu về khi shipper giao hàng (không cộng vào vỏ đạt chuẩn)
     */
    @Column(name = "vo_hu", nullable = false)
    @Builder.Default
    private Integer damagedEmptyQty = 0;

    @Column(name = "don_gia", nullable = false)
    @Builder.Default
    private Double unitPrice = 0.0;

    @Column(name = "tong_tien", nullable = false)
    @Builder.Default
    private Double total = 0.0;

    @Column(name = "thuc_nhan", nullable = false)
    @Builder.Default
    private Double actualReceived = 0.0;

    /**
     * Số tiền khách trả bằng tiền mặt trong lần giao này (shipper đang giữ).
     * Null trên dữ liệu cũ; khi đọc sẽ suy ra từ actualReceived/paymentStatus.
     */
    @Column(name = "tien_mat_thuc_nhan")
    private Double cashReceived;

    /**
     * Số tiền khách báo đã chuyển khoản trong lần giao này (theo biên lai, chờ admin đối soát).
     * Null trên dữ liệu cũ; khi đọc sẽ suy ra từ actualReceived/paymentStatus.
     */
    @Column(name = "chuyen_khoan_thuc_nhan")
    private Double transferReceived;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai_thanh_toan", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private PaymentStatus paymentStatus = PaymentStatus.PAID;

    @Column(name = "ghi_chu", columnDefinition = "NVARCHAR(MAX)")
    private String notes;

    @Column(name = "duong_dan_bien_lai", length = 500)
    private String receiptUrl;

    /**
     * Phase 3 - P3-3: Kết quả giao của lần xác nhận này.
     * Null trên dữ liệu cũ được hiểu là {@link DeliveryResult#DELIVERED}.
     */
    @Enumerated(EnumType.STRING)
    @Column(name = "ket_qua_giao", length = 30, columnDefinition = "NVARCHAR(30)")
    @Builder.Default
    private DeliveryResult deliveryResult = DeliveryResult.DELIVERED;

    /**
     * Lý do giao thất bại / hoàn hàng (nullable).
     */
    @Column(name = "ly_do_that_bai", length = 500, columnDefinition = "NVARCHAR(500)")
    private String failureReason;

    /**
     * Số lượng đặt ban đầu trên đơn (để đối chiếu giao đủ / giao thiếu / hư hỏng).
     */
    @Column(name = "so_luong_dat")
    private Integer orderedQuantity;

    /**
     * Số lượng bình giao thành công thực tế cho khách.
     */
    @Column(name = "so_luong_giao_thuc_te")
    private Integer deliveredQuantity;

    /**
     * Số lượng bình bị hư hỏng trong quá trình giao hàng.
     */
    @Column(name = "so_luong_hu_hong_giao", nullable = false)
    @Builder.Default
    private Integer damagedDeliveryQty = 0;

    /**
     * Số lượng bình giao thiếu so với đơn đặt.
     */
    @Column(name = "so_luong_thieu", nullable = false)
    @Builder.Default
    private Integer shortageQty = 0;

    /**
     * Lý do giải trình khi giao thiếu hoặc hư hỏng bình.
     */
    @Column(name = "ly_do_su_co", length = 500, columnDefinition = "NVARCHAR(500)")
    private String incidentReason;

    /**
     * Nhân sự xác nhận/chịu trách nhiệm báo cáo kết quả giao & sự cố.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_chiu_trach_nhiem_id")
    private User responsibleUser;

    /**
     * Thời điểm xác nhận hoàn tất / sự cố trên hệ thống.
     */
    @Column(name = "thoi_gian_xac_nhan_giao")
    private LocalDateTime confirmedAt;

    /**
     * Danh sách chi tiết vỏ thu về theo từng loại tồn kho.
     * Một phiếu giao gas có thể thu nhiều loại vỏ khác nhau.
     */
    @OneToMany(mappedBy = "deliveryReport", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<DeliveryReportShellReturn> shellReturns = new ArrayList<>();

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.reportDate == null) {
            this.reportDate = LocalDate.now();
        }
        if (this.unitPrice == null) {
            this.unitPrice = 0.0;
        }
        if (this.total == null) {
            this.total = (this.quantity != null ? this.quantity : 0) * this.unitPrice;
        }
        if (this.actualReceived == null) {
            this.actualReceived = 0.0;
        }
        if (this.emptyReturnedQty == null) {
            this.emptyReturnedQty = 0;
        }
        if (this.damagedEmptyQty == null) {
            this.damagedEmptyQty = 0;
        }
        if (this.damagedDeliveryQty == null) {
            this.damagedDeliveryQty = 0;
        }
        if (this.shortageQty == null) {
            this.shortageQty = 0;
        }
        if (this.confirmedAt == null) {
            this.confirmedAt = LocalDateTime.now();
        }
        if (this.paymentStatus == null) {
            this.paymentStatus = (this.actualReceived >= this.total) ? PaymentStatus.PAID : PaymentStatus.DEBT;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
        if (this.unitPrice != null && this.quantity != null) {
            this.total = this.quantity * this.unitPrice;
        }
    }
}
