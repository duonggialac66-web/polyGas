package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Lịch sử sửa đổi và xác nhận của đơn đặt gas (bảng lich_su_don_dat).
 * Lưu toàn bộ dấu vết: ai lập, ai duyệt, ai sửa, ai phân công, shipper nhận/từ chối/hoàn tất,
 * thu nợ và thời gian xác nhận thực tế trên hệ thống.
 */
@Entity
@Table(
        name = "lich_su_don_dat",
        indexes = {
                @Index(name = "IX_LichSuDonDat_DonDat", columnList = "don_dat_khach_id, thoi_gian_thuc_hien")
        }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CustomerOrderHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "don_dat_khach_id", nullable = false)
    private CustomerOrderEntity customerOrder;

    @Column(name = "hanh_dong", nullable = false, length = 60, columnDefinition = "NVARCHAR(60)")
    private String action;

    @Column(name = "trang_thai_cu", length = 30, columnDefinition = "NVARCHAR(30)")
    private String previousStatus;

    @Column(name = "trang_thai_moi", length = 30, columnDefinition = "NVARCHAR(30)")
    private String newStatus;

    @Column(name = "nguoi_thuc_hien_id")
    private UUID performedById;

    @Column(name = "ten_nguoi_thuc_hien", length = 255, columnDefinition = "NVARCHAR(255)")
    private String performedByName;

    @Column(name = "vai_tro_nguoi_thuc_hien", length = 50, columnDefinition = "NVARCHAR(50)")
    private String performedByRole;

    @Column(name = "thoi_gian_thuc_hien", nullable = false)
    private LocalDateTime occurredAt;

    @Column(name = "thoi_gian_xac_nhan")
    private LocalDateTime confirmedAt;

    @Column(name = "ly_do", length = 500, columnDefinition = "NVARCHAR(500)")
    private String reason;

    @Column(name = "du_lieu_cu_json", columnDefinition = "NVARCHAR(MAX)")
    private String oldDataJson;

    @Column(name = "du_lieu_moi_json", columnDefinition = "NVARCHAR(MAX)")
    private String newDataJson;

    @Column(name = "ghi_chu", length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String note;

    @PrePersist
    protected void onCreate() {
        if (this.occurredAt == null) {
            this.occurredAt = LocalDateTime.now();
        }
    }
}
