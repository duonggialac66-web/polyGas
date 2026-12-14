package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.DeliveryShiftStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entity bảng chuyen_giao: Ca giao hàng (chuyến giao) của Shipper.
 * Gắn với phiếu bàn giao hàng hóa (chi_tiet_ban_giao_shipper) và danh sách đơn được phân công.
 */
@Entity
@Table(name = "chuyen_giao", indexes = {
        @Index(name = "IX_ChuyenGiao_Shipper", columnList = "shipper_id"),
        @Index(name = "IX_ChuyenGiao_TrangThai", columnList = "trang_thai"),
        @Index(name = "IX_ChuyenGiao_NgayGiao", columnList = "ngay_giao")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"handoverItems", "orders"})
@EqualsAndHashCode(exclude = {"handoverItems", "orders"})
public class DeliveryShift {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ma_chuyen", nullable = false, unique = true, length = 50, columnDefinition = "NVARCHAR(50)")
    private String code;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "shipper_id", nullable = false)
    private User shipper;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_tao_id")
    private User createdBy;

    @Column(name = "ngay_giao", nullable = false)
    private LocalDate deliveryDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 30, columnDefinition = "NVARCHAR(30)")
    @Builder.Default
    private DeliveryShiftStatus status = DeliveryShiftStatus.WAITING_CONFIRM;

    /**
     * Ghi chú của admin khi lập phiếu bàn giao
     */
    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String notes;

    /**
     * Ghi chú của shipper khi kết thúc ca và gửi báo cáo
     */
    @Column(name = "ghi_chu_bao_cao", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String reportNote;

    /**
     * Lý do admin yêu cầu điều chỉnh báo cáo
     */
    @Column(name = "ly_do_dieu_chinh", length = 500, columnDefinition = "NVARCHAR(500)")
    private String adjustmentReason;

    @Column(name = "xac_nhan_luc")
    private LocalDateTime confirmedAt;

    @Column(name = "gui_bao_cao_luc")
    private LocalDateTime reportedAt;

    @Column(name = "duyet_luc")
    private LocalDateTime approvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_duyet_id")
    private User approvedBy;

    @OneToMany(mappedBy = "deliveryShift", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ShiftHandoverItem> handoverItems = new ArrayList<>();

    @OneToMany(mappedBy = "deliveryShift")
    @Builder.Default
    private List<CustomerOrderEntity> orders = new ArrayList<>();

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    public void addHandoverItem(ShiftHandoverItem item) {
        if (this.handoverItems == null) {
            this.handoverItems = new ArrayList<>();
        }
        item.setDeliveryShift(this);
        this.handoverItems.add(item);
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = DeliveryShiftStatus.WAITING_CONFIRM;
        }
        if (this.deliveryDate == null) {
            this.deliveryDate = LocalDate.now();
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
