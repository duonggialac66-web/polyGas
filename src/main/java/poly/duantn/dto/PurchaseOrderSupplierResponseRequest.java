package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.SupplierResponseType;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Yêu cầu ghi nhận phản hồi của Nhà cung cấp đối với đơn đặt hàng:
 * - CONFIRM: NCC xác nhận đơn (có thể kèm ngày giao dự kiến / chia đợt giao)
 * - REJECT: NCC từ chối đơn (bắt buộc có lý do)
 * - QUOTE: NCC báo giá lại một hoặc nhiều dòng hàng
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderSupplierResponseRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotNull(message = "Loại phản hồi NCC không được để trống")
    private SupplierResponseType responseType;

    @Size(max = 1000, message = "Ghi chú phản hồi NCC tối đa 1000 ký tự")
    private String note;

    /** Ngày giao hàng dự kiến NCC xác nhận (tuỳ chọn, dùng khi CONFIRM) */
    private LocalDate expectedDate;

    /** Báo giá lại theo từng dòng đơn hàng (dùng khi QUOTE) */
    @Valid
    @Builder.Default
    private List<QuoteItem> quoteItems = new ArrayList<>();

    /** Chia đợt giao hàng (tuỳ chọn, dùng khi CONFIRM) */
    @Valid
    @Builder.Default
    private List<DeliveryBatch> deliveries = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class QuoteItem implements Serializable {

        private static final long serialVersionUID = 1L;

        @NotNull(message = "Dòng hàng báo giá không được để trống")
        private UUID itemId;

        @NotNull(message = "Đơn giá báo giá không được để trống")
        @DecimalMin(value = "0.0", message = "Đơn giá báo giá không được âm")
        private Double unitPrice;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryBatch implements Serializable {

        private static final long serialVersionUID = 1L;

        private LocalDate expectedDate;

        @Size(max = 500, message = "Ghi chú đợt giao tối đa 500 ký tự")
        private String notes;

        @Valid
        @Builder.Default
        private List<DeliveryItem> items = new ArrayList<>();
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DeliveryItem implements Serializable {

        private static final long serialVersionUID = 1L;

        @NotNull(message = "Dòng hàng trong đợt giao không được để trống")
        private UUID itemId;

        @NotNull(message = "Số lượng giao trong đợt không được để trống")
        @Min(value = 1, message = "Số lượng giao trong đợt phải lớn hơn 0")
        private Integer quantity;
    }
}
