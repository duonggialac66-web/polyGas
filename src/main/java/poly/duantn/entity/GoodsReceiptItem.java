package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.util.UUID;

/**
 * Phase 2 - P2-1: Chi tiết phiếu nhận hàng
 * Bảng: chi_tiet_phieu_nhan
 */
@Entity
@Table(name = "chi_tiet_phieu_nhan")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoodsReceiptItem {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    /**
     * Phiếu nhận hàng cha
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "phieu_nhan_id", nullable = false)
    private GoodsReceiptNote goodsReceiptNote;

    /**
     * Loại bình (inventory)
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ton_kho_id", nullable = false)
    private Inventory inventory;

    /**
     * Số lượng đã đặt (từ PO)
     */
    @Column(name = "so_luong_dat", nullable = false)
    @Builder.Default
    private Integer orderedQuantity = 0;

    /**
     * Số lượng thực nhận (kiểm đếm)
     */
    @Column(name = "so_luong_thuc_nhan", nullable = false)
    @Builder.Default
    private Integer actualQuantity = 0;

    /**
     * Số lượng đạt chuẩn (sau kiểm tra)
     */
    @Column(name = "so_luong_tot", nullable = false)
    @Builder.Default
    private Integer goodQuantity = 0;

    /**
     * Số lượng hỏng
     */
    @Column(name = "so_luong_hong", nullable = false)
    @Builder.Default
    private Integer damagedQuantity = 0;

    /**
     * Số lượng sai yêu cầu (sai loại bình / sai chủng loại)
     */
    @Column(name = "so_luong_sai_yeu_cau")
    @Builder.Default
    private Integer wrongTypeQuantity = 0;

    /**
     * Số lượng thiếu (ordered - actual nếu actual < ordered)
     */
    @Column(name = "so_luong_thieu", nullable = false)
    @Builder.Default
    private Integer shortQuantity = 0;

    /**
     * Số lượng thừa (actual - ordered nếu actual > ordered)
     */
    @Column(name = "so_luong_thua", nullable = false)
    @Builder.Default
    private Integer extraQuantity = 0;

    /**
     * Lý do NCC giao thiếu (ghi nhận khi lập phiếu kiểm kê phát hiện thiếu).
     * Có lý do thiếu ⇒ hệ thống tự động đóng đơn đặt hàng sau khi xác nhận nhập kho.
     */
    @Column(name = "ly_do_thieu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String shortageReason;

    /**
     * Số lượng trả lại NCC (hướng xử lý của hàng hỏng / sai yêu cầu, không cộng song song vào thực giao)
     */
    @Column(name = "so_luong_tra_lai", nullable = false)
    @Builder.Default
    private Integer returnedQuantity = 0;

    /**
     * Số vỏ đổi trả thực tế cho NCC (hàng vỏ rỗng kho trả lại, trừ tồn vỏ rỗng)
     */
    @Column(name = "vo_doi_tra")
    @Builder.Default
    private Integer emptyExchangedQuantity = 0;

    /**
     * Số vỏ nợ phát sinh với NCC theo loại bình này
     */
    @Column(name = "vo_no")
    @Builder.Default
    private Integer emptyOwedQuantity = 0;

    /**
     * Cách xử lý số vỏ nợ phát sinh: DEBT (ghi nợ vỏ NCC) hoặc BUY (mua vỏ, cộng tiền vào hóa đơn NCC).
     */
    @Column(name = "xu_ly_vo_no", length = 20, columnDefinition = "NVARCHAR(20)")
    private String emptyDisposition;

    /**
     * Đơn giá mua vỏ (VNĐ/vỏ) khi emptyDisposition = BUY.
     */
    @Column(name = "don_gia_mua_vo")
    private Double emptyPurchaseUnitPrice;

    /**
     * Đơn giá nhập
     */
    @Column(name = "don_gia", nullable = false)
    @Builder.Default
    private Double unitPrice = 0.0;

    /**
     * Ghi chú (lý do hỏng, thiếu, thừa, ...)
     */
    @Column(name = "ghi_chu", length = 500, columnDefinition = "NVARCHAR(500)")
    private String note;

    /**
     * Tính thiếu/thừa so với số đặt.
     * Ràng buộc actual = good + damaged + wrongType được GoodsReceiptService kiểm tra ở bước inspect
     * (returned là hướng xử lý, không cộng vào thực giao; không chặn ở bước count vì lúc đó các số còn 0).
     */
    @PrePersist
    @PreUpdate
    protected void validate() {
        if (wrongTypeQuantity == null) {
            wrongTypeQuantity = 0;
        }
        if (emptyExchangedQuantity == null) {
            emptyExchangedQuantity = 0;
        }
        if (emptyOwedQuantity == null) {
            emptyOwedQuantity = 0;
        }
        if (emptyDisposition == null || emptyDisposition.isBlank()) {
            emptyDisposition = emptyOwedQuantity > 0 ? "DEBT" : null;
        }
        if (!"BUY".equalsIgnoreCase(emptyDisposition)) {
            emptyDisposition = emptyOwedQuantity > 0 ? "DEBT" : null;
            emptyPurchaseUnitPrice = null;
        }
        int actual = actualQuantity != null ? actualQuantity : 0;
        // Tính thiếu/thừa
        int ordered = orderedQuantity != null ? orderedQuantity : 0;
        if (actual < ordered) {
            shortQuantity = ordered - actual;
            extraQuantity = 0;
        } else if (actual > ordered) {
            shortQuantity = 0;
            extraQuantity = actual - ordered;
        } else {
            shortQuantity = 0;
            extraQuantity = 0;
        }
    }
}
