package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.DeliveryResult;
import poly.duantn.entity.enums.PaymentStatus;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO nhận dữ liệu khi shipper hoàn thành đơn hàng online.
 * Bao gồm thông tin thanh toán, thu vỏ và ghi chú giao hàng.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class CompleteOrderRequest {

    /**
     * Số tiền thực thu từ khách hàng
     */
    @Min(value = 0, message = "Số tiền thực nhận không được là số âm")
    @Builder.Default
    private Double actualReceived = 0.0;

    /**
     * Trạng thái thanh toán: PAID (đã thu), DEBT (ghi nợ), TRANSFER (chuyển khoản)
     */
    @NotNull(message = "Vui lòng chọn trạng thái thanh toán")
    private PaymentStatus paymentStatus;

    /**
     * Đường dẫn ảnh chụp biên lai chuyển khoản (bắt buộc khi paymentStatus = TRANSFER)
     */
    private String receiptUrl;

    /**
     * Danh sách vỏ thu về theo từng loại tồn kho.
     * Shipper có thể giao bình loại A nhưng thu về vỏ loại B.
     * Mỗi dòng ghi nhận: loại vỏ (inventoryId), số lượng đạt chuẩn, số lượng hỏng.
     * Nếu null hoặc empty → không thu vỏ nào.
     */
    @Builder.Default
    private List<ShellReturnItem> shellReturns = new ArrayList<>();

    /**
     * Phase 3 - P3-3/P3-4: Số lượng thực giao theo từng dòng hàng.
     * Nếu null hoặc rỗng → coi như giao đủ toàn bộ đơn (tương thích frontend cũ).
     */
    @Builder.Default
    private List<DeliveredItemRequest> deliveredItems = new ArrayList<>();

    /**
     * Phase 3 - P3-3: Kết quả giao. Nếu null sẽ tự suy ra từ deliveredItems:
     * đủ → DELIVERED, một phần → PARTIALLY_DELIVERED, không giao được → FAILED.
     */
    private DeliveryResult deliveryResult;

    /**
     * Lý do giao thất bại / hoàn hàng. Bắt buộc khi deliveryResult = FAILED/RETURNED.
     */
    private String failureReason;

    /**
     * Ghi chú giao hàng của shipper
     */
    private String notes;
}
