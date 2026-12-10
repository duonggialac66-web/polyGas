package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Entity bảng chi_tiet_vo_thu_bao_cao: Ghi nhận chi tiết vỏ thu về theo từng loại tồn kho
 * cho mỗi phiếu báo cáo giao gas. Shipper có thể giao bình loại A nhưng thu về vỏ loại B.
 * Trường hợp vỏ lạ (không có trong hệ thống): isForeign=true, inventory=null.
 */
@Entity
@Table(name = "chi_tiet_vo_thu_bao_cao")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DeliveryReportShellReturn {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Phiếu báo cáo giao gas mà dòng vỏ thu này thuộc về
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bao_cao_id", nullable = false)
    private DeliveryReport deliveryReport;

    /**
     * Loại tồn kho (loại bình) mà vỏ thu về thuộc về.
     * Null nếu là vỏ lạ (isForeign=true).
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id")
    private Inventory inventory;

    /**
     * Đánh dấu đây là vỏ lạ (không thuộc loại nào trong hệ thống)
     */
    @Column(name = "la_vo_la", nullable = false)
    @Builder.Default
    private Boolean isForeign = false;

    /**
     * Số tiền bù thêm thu từ khách cho vỏ lạ (do admin chỉ định).
     * Chỉ có giá trị khi isForeign=true.
     */
    @Column(name = "tien_bu_vo_la")
    @Builder.Default
    private Double extraAmount = 0.0;

    /**
     * Số lượng vỏ rỗng đạt chuẩn thu về của loại này
     */
    @Column(name = "so_vo_dat_chuan", nullable = false)
    @Builder.Default
    private Integer goodQuantity = 0;

    /**
     * Số lượng vỏ hỏng thu về của loại này
     */
    @Column(name = "so_vo_hu", nullable = false)
    @Builder.Default
    private Integer damagedQuantity = 0;

    @PrePersist
    protected void onCreate() {
        if (this.goodQuantity == null) this.goodQuantity = 0;
        if (this.damagedQuantity == null) this.damagedQuantity = 0;
        if (this.isForeign == null) this.isForeign = false;
        if (this.extraAmount == null) this.extraAmount = 0.0;
    }
}
