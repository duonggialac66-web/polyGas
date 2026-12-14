package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Nhật ký biến động tồn kho (bảng nhat_ky_kho).
 * Ghi lại mọi thay đổi tồn bình đầy / vỏ rỗng để đối soát trước - sau từng thao tác.
 */
@Entity
@Table(name = "nhat_ky_kho", indexes = {
        @Index(name = "IX_NhatKyKho_TonKho_NgayTao", columnList = "ton_kho_id, ngay_tao"),
        @Index(name = "IX_NhatKyKho_MaThamChieu", columnList = "ma_tham_chieu")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockLedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_thuc_hien_id", nullable = false)
    private User performedBy;

    @Column(name = "loai_giao_dich", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    private String transactionType;

    @Column(name = "chieu_ton", length = 10, columnDefinition = "NVARCHAR(10)")
    private String stockSide;

    @Column(name = "bien_dong", nullable = false)
    private Integer changeQty;

    @Column(name = "truoc_khi", nullable = false)
    private Integer beforeQty;

    @Column(name = "sau_khi", nullable = false)
    private Integer afterQty;

    @Column(name = "ma_tham_chieu", length = 100)
    private String referenceCode;

    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
