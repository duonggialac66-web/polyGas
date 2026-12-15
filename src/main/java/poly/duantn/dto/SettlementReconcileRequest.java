package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Phase 3 - P3-4: Yêu cầu đối soát số tiền thực nộp của shipper.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SettlementReconcileRequest {

    /** Số tiền shipper thực nộp quỹ */
    @NotNull(message = "Vui lòng nhập số tiền thực nộp")
    @Min(value = 0, message = "Số tiền thực nộp không được là số âm")
    private Double actualAmount;

    /** Lý do chênh lệch (bắt buộc khi lệch) */
    private String reason;
}
