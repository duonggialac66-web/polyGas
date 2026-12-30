package poly.duantn.dto;

import jakarta.validation.constraints.Min;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.DeliveryResult;
import poly.duantn.entity.enums.PaymentStatus;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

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
     * Số tiền shipper ghi nhận đã thu từ khách hàng.
     * Giữ lại để tương thích ngược; khi có cashReceived/transferReceived thì hệ thống
     * tự tính lại actualReceived = tiền mặt + chuyển khoản (+ tiền bù vỏ lạ nếu có).
     */
    @Min(value = 0, message = "Số tiền thực nhận không được là số âm")
    @Builder.Default
    private Double actualReceived = 0.0;

    /**
     * Số tiền khách thực trả bằng tiền mặt (shipper đang giữ).
     */
    @Min(value = 0, message = "Số tiền thực nhận không được là số âm")
    private Double cashReceived;

    /**
     * Số tiền khách thực trả bằng chuyển khoản (theo biên lai).
     * Khi > 0 bắt buộc phải có receiptUrl và phiếu sẽ ở trạng thái TRANSFER chờ đối soát.
     */
    @Min(value = 0, message = "Số tiền thực nhận không được là số âm")
    private Double transferReceived;

    /**
     * Trạng thái thanh toán: PAID (đã thu), DEBT (ghi nợ), TRANSFER (chuyển khoản).
     * Khi gửi cashReceived/transferReceived, backend tự tính lại trạng thái theo số tiền thực nhận.
     * Với payload cũ không gửi 2 trường trên, bắt buộc phải chọn trạng thái.
     */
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
     * Kết quả giao. Nếu null → coi như giao đủ (DELIVERED).
     * Chỉ hỗ trợ DELIVERED (giao đủ) hoặc FAILED/RETURNED (giao thất bại / hoàn hàng).
     */
    private DeliveryResult deliveryResult;

    /**
     * Lý do giao thất bại / hoàn hàng. Bắt buộc khi deliveryResult = FAILED/RETURNED.
     */
    private String failureReason;

    /**
     * Chi tiết số lượng giao thực tế & hư hỏng theo từng dòng mặt hàng (tùy chọn).
     * Khi trống, hệ thống mặc định giao đủ 100% số lượng đặt.
     */
    @Builder.Default
    private List<DeliveryItemAdjustment> deliveryItems = new ArrayList<>();

    /**
     * Lý do giải trình khi giao thiếu hoặc hư hỏng trong quá trình giao.
     */
    private String incidentReason;

    /**
     * Ghi chú giao hàng của shipper
     */
    private String notes;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryItemAdjustment {
        private UUID inventoryId;
        @Min(value = 0, message = "Số lượng giao thực tế không được âm")
        private Integer deliveredQty;
        @Min(value = 0, message = "Số lượng hư hỏng khi giao không được âm")
        @Builder.Default
        private Integer damagedQty = 0;
    }
}
