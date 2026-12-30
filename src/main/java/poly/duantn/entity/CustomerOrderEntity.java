package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.CustomerOrderStatus;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entity bảng don_dat_khach: Đơn đặt gas trực tuyến của khách hàng
 */
@Entity
@Table(
    name = "don_dat_khach",
    indexes = {
        @Index(name = "IX_DonDatKhach_TrangThai", columnList = "trang_thai"),
        @Index(name = "IX_DonDatKhach_NhanVien", columnList = "nhan_vien_phan_cong_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"items"})
@EqualsAndHashCode(exclude = {"items"})
public class CustomerOrderEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ma_don", nullable = false, unique = true, length = 50, columnDefinition = "NVARCHAR(50)")
    private String orderCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private Customer customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nhan_vien_phan_cong_id")
    private User assignedEmployee;

    @Column(name = "dia_chi_giao", nullable = false, length = 500, columnDefinition = "NVARCHAR(500)")
    private String deliveryAddress;

    @Column(name = "vi_do")
    private Double latitude;

    @Column(name = "kinh_do")
    private Double longitude;

    @Column(name = "tong_tien", nullable = false)
    @Builder.Default
    private Double totalAmount = 0.0;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private CustomerOrderStatus status = CustomerOrderStatus.PENDING;

    @Column(name = "ly_do_huy", length = 500, columnDefinition = "NVARCHAR(500)")
    private String cancelReason;

    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_tao_id")
    private User createdBy;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_duyet_id")
    private User approvedBy;

    @Column(name = "ngay_duyet")
    private LocalDateTime approvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_phan_cong_id")
    private User assignedBy;

    @Column(name = "ngay_phan_cong")
    private LocalDateTime assignedAt;

    @Column(name = "ngay_nhan_giao")
    private LocalDateTime acceptedAt;

    @Column(name = "ngay_hoan_thanh")
    private LocalDateTime completedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_sua_cuoi_id")
    private User lastModifiedBy;

    @Column(name = "khu_vuc_noi_o", length = 120, columnDefinition = "NVARCHAR(120)")
    private String deliveryZone;

    @Column(name = "khoang_cach_km")
    private Double deliveryDistanceKm;

    @OneToMany(mappedBy = "customerOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<CustomerOrderItemEntity> items = new ArrayList<>();

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    /**
     * Helper thêm dòng sản phẩm vào đơn hàng và thiết lập liên kết hai chiều
     */
    public void addItem(CustomerOrderItemEntity item) {
        if (this.items == null) {
            this.items = new ArrayList<>();
        }
        item.setCustomerOrder(this);
        this.items.add(item);
    }

    /**
     * Tính lại tổng tiền đơn hàng từ danh sách chi tiết sản phẩm
     */
    public void recalculateTotalAmount() {
        if (this.items == null || this.items.isEmpty()) {
            this.totalAmount = 0.0;
            return;
        }
        this.totalAmount = this.items.stream()
                .mapToDouble(item -> item.getSubtotal() != null ? item.getSubtotal() : 0.0)
                .sum();
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
        if (this.status == null) {
            this.status = CustomerOrderStatus.PENDING;
        }
        if (this.totalAmount == null) {
            this.totalAmount = 0.0;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
