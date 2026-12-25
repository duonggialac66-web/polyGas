package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.UUID;

@Entity
@Table(name = "mau_tra_loi")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @Column(name = "tieu_de", nullable = false, columnDefinition = "NVARCHAR(150)")
    private String title;

    @Column(name = "tu_khoa", columnDefinition = "NVARCHAR(500)")
    private String keywords;

    @Column(name = "noi_dung", nullable = false, columnDefinition = "NVARCHAR(MAX)")
    private String content;

    @Column(name = "la_nut_nhanh", nullable = false)
    @Builder.Default
    private Boolean quickReply = true;

    @Column(name = "thu_tu", nullable = false)
    @Builder.Default
    private Integer displayOrder = 0;

    @Column(name = "hoat_dong", nullable = false)
    @Builder.Default
    private Boolean active = true;

    @Column(name = "cap_nhat_luc")
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        if (this.quickReply == null) {
            this.quickReply = true;
        }
        if (this.displayOrder == null) {
            this.displayOrder = 0;
        }
        if (this.active == null) {
            this.active = true;
        }
        if (this.updatedAt == null) {
            this.updatedAt = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now(ZoneId.of("Asia/Ho_Chi_Minh"));
    }
}
