package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.text.Normalizer;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.UUID;

/**
 * Danh mục loại chi phí vận hành (xăng xe, cầu đường, gửi xe, ...).
 * Bảng: loai_chi_phi
 *
 * <p>{@code normalizedName} là khóa chuẩn hóa (NFC + trim + gộp khoảng trắng +
 * lowercase) dùng để chống trùng tên không phân biệt hoa/thường và khoảng trắng thừa.</p>
 */
@Entity
@Table(
        name = "loai_chi_phi",
        uniqueConstraints = @UniqueConstraint(
                name = "UK_LoaiChiPhi_TenChuanHoa",
                columnNames = "ten_chuan_hoa"
        )
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ExpenseCategory {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "ten", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String name;

    @Column(name = "ten_chuan_hoa", nullable = false, length = 100, columnDefinition = "NVARCHAR(100)")
    private String normalizedName;

    @Column(name = "ngay_tao", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.name != null && (this.normalizedName == null || this.normalizedName.isBlank())) {
            this.normalizedName = buildKey(this.name);
        }
    }

    /**
     * Làm sạch tên hiển thị: chuẩn hóa Unicode NFC, cắt khoảng trắng đầu/cuối
     * và gộp nhiều khoảng trắng liên tiếp thành một khoảng trắng.
     */
    public static String cleanName(String raw) {
        if (raw == null) {
            return "";
        }
        String collapsed = raw.trim().replaceAll("\\s+", " ");
        return Normalizer.normalize(collapsed, Normalizer.Form.NFC);
    }

    /**
     * Khóa chống trùng: chuẩn hóa NFC + lowercase (Locale.ROOT).
     */
    public static String buildKey(String raw) {
        String cleaned = cleanName(raw);
        return Normalizer.normalize(cleaned, Normalizer.Form.NFC).toLowerCase(Locale.ROOT);
    }
}
