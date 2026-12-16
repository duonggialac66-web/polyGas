package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Chi tiết mặt hàng trong đợt giao NCC.
 */
@Entity
@Table(name = "chi_tiet_dot_giao_ncc")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"delivery"})
@EqualsAndHashCode(exclude = {"delivery"})
public class PurchaseOrderDeliveryItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dot_giao_id", nullable = false)
    private PurchaseOrderDelivery delivery;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id")
    private Inventory inventory;

    @Column(name = "ten_loai_gas", length = 100, columnDefinition = "NVARCHAR(100)")
    private String gasTypeName;

    @Column(name = "so_luong", nullable = false)
    private Integer quantity;
}
