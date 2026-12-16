package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.SupplierResponseType;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Phản hồi của NCC đối với đơn đặt hàng (xác nhận / từ chối / báo giá).
 * Lưu vết từng lần phản hồi để đối chiếu quá trình xử lý đơn.
 */
@Entity
@Table(name = "phan_hoi_ncc_don_nhap", indexes = {
        @Index(name = "IX_PhanHoiNCC_DonNhap", columnList = "don_nhap_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"purchaseOrder", "performedBy"})
@EqualsAndHashCode(exclude = {"purchaseOrder", "performedBy"})
public class PurchaseOrderSupplierResponse {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "don_nhap_id", nullable = false)
    private PurchaseOrder purchaseOrder;

    @Enumerated(EnumType.STRING)
    @Column(name = "loai_phan_hoi", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    private SupplierResponseType responseType;

    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String note;

    /** Tổng giá trị đơn tại thời điểm NCC phản hồi */
    @Column(name = "tong_tien")
    private Double totalAmount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_ghi_nhan_id")
    private User performedBy;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
