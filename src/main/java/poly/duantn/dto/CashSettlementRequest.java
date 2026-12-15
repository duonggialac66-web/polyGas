package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Phase 3 - P3-4: Yêu cầu mở phiếu đối soát ca cho shipper.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CashSettlementRequest {

    @NotNull(message = "Vui lòng chọn shipper cần đối soát")
    private UUID shipperId;

    /** Mặc định hôm nay nếu không truyền */
    private LocalDate settlementDate;

    private String note;
}
