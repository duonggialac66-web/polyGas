package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.ChatTemplate;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ChatTemplateDto {

    private UUID id;
    private String title;
    private String keywords;
    private String content;
    private Boolean quickReply;
    private Integer displayOrder;
    private Boolean active;
    private LocalDateTime updatedAt;

    public static ChatTemplateDto fromEntity(ChatTemplate entity) {
        if (entity == null) {
            return null;
        }
        return ChatTemplateDto.builder()
                .id(entity.getId())
                .title(entity.getTitle())
                .keywords(entity.getKeywords())
                .content(entity.getContent())
                .quickReply(Boolean.TRUE.equals(entity.getQuickReply()))
                .displayOrder(entity.getDisplayOrder() != null ? entity.getDisplayOrder() : 0)
                .active(Boolean.TRUE.equals(entity.getActive()))
                .updatedAt(entity.getUpdatedAt())
                .build();
    }
}
