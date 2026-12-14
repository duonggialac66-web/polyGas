package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Entity bảng chi_tiet_ban_giao_shipper: Chi tiết số lượng bình gas bàn giao cho shipper theo từng loại bình.
 * Tồn kho bình đầy được trừ tại thời điểm lập phiếu bàn giao (hàng đã xuất khỏi kho).
 */
@Entity
@Table(name = "chi_tiet_ban_giao_shipper", indexes = {
        @Index(name = "IX_BanGiaoShipper_ChuyenGiao", columnList = "chuyen_giao_id"),
        @Index(name = "IX_BanGiaoShipper_TonKho", columnList = "ton_kho_id")
})
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"deliveryShift"})
@EqualsAndHashCode(exclude = {"deliveryShift"})
public class ShiftHandoverItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "chuyen_giao_id", nullable = false)
    private DeliveryShift deliveryShift;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    /**
     * Số lượng bình đầy bàn giao cho shipper
     */
    @Column(name = "so_luong_ban_giao", nullable = false)
    private Integer handoverQuantity;

    @PrePersist
    protected void onCreate() {
        if (this.handoverQuantity == null) {
            this.handoverQuantity = 0;
        }
    }
}
