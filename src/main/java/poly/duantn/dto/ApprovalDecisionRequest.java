package poly.duantn.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ApprovalDecisionRequest {
    @NotBlank(message = "Phải có ý kiến/phản hồi khi duyệt hoặc từ chối")
    private String comment;
}
