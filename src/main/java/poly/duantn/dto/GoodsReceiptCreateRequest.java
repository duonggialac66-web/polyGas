package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

/**
 * Phase 2 - P2-4: Tạo phiếu nhận hàng (GRN) từ đơn đặt hàng NCC.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoodsReceiptCreateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Đơn đặt hàng NCC không được để trống")
    private UUID purchaseOrderId;

    /** Đợt giao NCC tương ứng (tuỳ chọn — dùng khi NCC chia đợt giao) */
    private UUID deliveryId;
}
