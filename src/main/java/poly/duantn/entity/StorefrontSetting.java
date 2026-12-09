package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Cấu hình nội dung cổng khách hàng (key/value) — ADMIN sửa ở màn "Cấu hình cửa hàng".
 * Dùng cặp khóa/giá trị để thêm trường mới mà không phải đổi cấu trúc bảng.
 */
@Entity
@Table(name = "cau_hinh_cua_hang")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StorefrontSetting {

    @Id
    @Column(name = "khoa_cau_hinh", length = 100, nullable = false, updatable = false)
    private String settingKey;

    @Column(name = "gia_tri", columnDefinition = "NVARCHAR(MAX)")
    private String settingValue;

    @Column(name = "ngay_cap_nhat", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    @PreUpdate
    protected void onSave() {
        this.updatedAt = LocalDateTime.now();
    }
}
