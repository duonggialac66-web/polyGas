package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Entity bảng document_change_logs: Nhật ký sửa/hủy/thao tác phiếu bắt buộc lý do
 */
@Entity
@Table(
    name = "document_change_logs",
    indexes = {
        @Index(name = "IX_DocumentChangeLogs_Type_Id", columnList = "document_type, document_id")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentChangeLog {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "performed_by", nullable = false)
    private User performedBy;

    @Column(name = "document_type", nullable = false, length = 50, columnDefinition = "NVARCHAR(50)")
    private String documentType;

    @Column(name = "document_id", nullable = false)
    private UUID documentId;

    @Column(name = "document_code", length = 100, columnDefinition = "NVARCHAR(100)")
    private String documentCode;

    @Column(name = "action_type", nullable = false, length = 20, columnDefinition = "NVARCHAR(20)")
    private String actionType;

    @Column(name = "reason", nullable = false, length = 1000, columnDefinition = "NVARCHAR(1000)")
    private String reason;

    @Column(name = "old_data_json", columnDefinition = "NVARCHAR(MAX)")
    private String oldDataJson;

    @Column(name = "new_data_json", columnDefinition = "NVARCHAR(MAX)")
    private String newDataJson;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }
}
