package poly.duantn.entity;

import jakarta.persistence.*;
import lombok.*;
import poly.duantn.entity.enums.ChatConversationMode;
import poly.duantn.entity.enums.ChatConversationStatus;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "cuoc_tro_chuyen")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatConversation {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "khach_hang_id", nullable = false)
    private User customer;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cskh_id")
    private User staff;

    @Enumerated(EnumType.STRING)
    @Column(name = "che_do", nullable = false, length = 20)
    @Builder.Default
    private ChatConversationMode mode = ChatConversationMode.BOT;

    @Enumerated(EnumType.STRING)
    @Column(name = "trang_thai", nullable = false, length = 20)
    @Builder.Default
    private ChatConversationStatus status = ChatConversationStatus.OPEN;

    @Column(name = "last_customer_message_at")
    private LocalDateTime lastCustomerMessageAt;

    @Column(name = "da_gui_tb_cho", nullable = false)
    @Builder.Default
    private Boolean waitingNoticeSent = false;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.mode == null) {
            this.mode = ChatConversationMode.BOT;
        }
        if (this.status == null) {
            this.status = ChatConversationStatus.OPEN;
        }
        if (this.waitingNoticeSent == null) {
            this.waitingNoticeSent = false;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
