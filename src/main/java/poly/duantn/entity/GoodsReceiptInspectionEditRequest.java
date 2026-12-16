package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.InspectionEditStatus;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Yêu cầu sửa kết quả kiểm nhận của phiếu nhận hàng (GRN) sau khi đã INSPECTED.
 * Bảng: yeu_cau_sua_kiem_nhan
 *
 * <p>Luồng: nhân viên gửi lý do → quản trị duyệt/từ chối → nhân viên kiểm nhận lại.
 * Khi kiểm nhận lại thành công, yêu cầu chuyển USED và lưu snapshot trước/sau
 * để hiển thị nhật ký ngay trên phiếu.</p>
 */
@Entity
@Table(
        name = "yeu_cau_sua_kiem_nhan",
        indexes = {
                @Index(name = "IX_YeuCauSuaKiemNhan_Phieu", columnList = "phieu_nhan_id"),
                @Index(name = "IX_YeuCauSuaKiemNhan_TrangThai", columnList = "trang_thai"),
                @Index(name = "IX_YeuCauSuaKiemNhan_NguoiYeuCau", columnList = "nguoi_yeu_cau_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@ToString(exclude = {"goodsReceipt", "requestedBy", "reviewedBy"})
@EqualsAndHashCode(exclude = {"goodsReceipt", "requestedBy", "reviewedBy"})
public class GoodsReceiptInspectionEditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "phieu_nhan_id", nullable = false)
    private GoodsReceiptNote goodsReceipt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "nguoi_yeu_cau_id", nullable = false)
    private User requestedBy;

    @Column(name = "ly_do", nullable = false, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    @Builder.Default
    private InspectionEditStatus status = InspectionEditStatus.PENDING;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "nguoi_duyet_id")
    private User reviewedBy;

    @Column(name = "phan_hoi_duyet", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String reviewNote;

    /** Snapshot dễ đọc của kết quả kiểm nhận trước khi sửa. */
    @Column(name = "du_lieu_truoc", columnDefinition = "NVARCHAR(MAX)")
    private String beforeSummary;

    /** Snapshot dễ đọc của kết quả kiểm nhận sau khi sửa. */
    @Column(name = "du_lieu_sau", columnDefinition = "NVARCHAR(MAX)")
    private String afterSummary;

    @Column(name = "thoi_diem_yeu_cau", nullable = false, updatable = false)
    private LocalDateTime requestedAt;

    @Column(name = "thoi_diem_duyet")
    private LocalDateTime reviewedAt;

    @Column(name = "thoi_diem_su_dung")
    private LocalDateTime usedAt;

    @PrePersist
    protected void onCreate() {
        if (this.requestedAt == null) {
            this.requestedAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = InspectionEditStatus.PENDING;
        }
    }
}
