package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.PurchaseOrderStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Entity bảng don_nhap_hang: Đơn đặt nhập hàng từ Nhà cung cấp
 */
@Entity
@Table(name = "don_nhap_hang")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"items", "supplierResponses", "deliveries"})
@EqualsAndHashCode(exclude = {"items", "supplierResponses", "deliveries"})
public class PurchaseOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ma_don", nullable = false, unique = true, length = 50, columnDefinition = "NVARCHAR(50)")
    private String orderCode;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nha_cung_cap_id", nullable = false)
    private Supplier supplier;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_tao_id", nullable = false)
    private User createdBy;

    @Column(name = "ngay_dat", nullable = false)
    private LocalDate orderDate;

    @Column(name = "ngay_mong")
    private LocalDate expectedDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private PurchaseOrderStatus status = PurchaseOrderStatus.DRAFT;

    @Column(name = "cho_phep_no_vo", nullable = false)
    @Builder.Default
    private Boolean allowEmptyDebt = false;

    @Column(name = "tong_tien", nullable = false)
    @Builder.Default
    private Double totalAmount = 0.0;

    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String notes;

    /**
     * ✅ P0-5: Flag đánh dấu PO đã cộng tồn kho (idempotency)
     * Tránh cộng tồn lặp lại khi gọi updateStatus(RECEIVED) nhiều lần
     */
    @Column(name = "da_nhap_kho", nullable = false, columnDefinition = "bit default 0")
    @Builder.Default
    private Boolean stockPosted = false;

    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PurchaseOrderItem> items = new ArrayList<>();

    /** Lịch sử phản hồi của NCC (xác nhận / từ chối / báo giá) */
    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PurchaseOrderSupplierResponse> supplierResponses = new ArrayList<>();

    /** Các đợt giao hàng NCC đã xác nhận (chia đợt) */
    @OneToMany(mappedBy = "purchaseOrder", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<PurchaseOrderDelivery> deliveries = new ArrayList<>();

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    /**
     * Helper thêm dòng mặt hàng nhập và thiết lập liên kết hai chiều
     */
    public void addItem(PurchaseOrderItem item) {
        if (this.items == null) {
            this.items = new ArrayList<>();
        }
        item.setPurchaseOrder(this);
        this.items.add(item);
    }

    /**
     * Tính lại tổng giá trị đơn nhập hàng từ danh sách chi tiết mặt hàng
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
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.orderDate == null) {
            this.orderDate = LocalDate.now();
        }
        if (this.status == null) {
            this.status = PurchaseOrderStatus.DRAFT;
        }
        if (this.allowEmptyDebt == null) {
            this.allowEmptyDebt = false;
        }
        if (this.totalAmount == null) {
            this.totalAmount = 0.0;
        }
    }
}
