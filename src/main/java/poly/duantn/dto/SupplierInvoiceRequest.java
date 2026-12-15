package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Phase 5 - P5-3: Yêu cầu tạo hóa đơn nhà cung cấp.
 *
 * <p>Nếu có {@code goodsReceiptId} và bỏ trống {@code items}, hệ thống tự dựng
 * dòng hóa đơn từ hàng tốt thực nhận của phiếu GRN. Truyền {@code items} để
 * xuất hóa đơn một phần hoặc điều chỉnh đơn giá.</p>
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierInvoiceRequest {

    @NotBlank(message = "Vui lòng nhập số hóa đơn")
    private String invoiceNumber;

    @NotNull(message = "Vui lòng chọn ngày hóa đơn")
    private LocalDate invoiceDate;

    /** Bắt buộc khi tạo hóa đơn không gắn GRN. */
    private UUID supplierId;

    private UUID goodsReceiptId;

    /** Thuế suất mặc định (%) áp cho dòng không khai báo riêng. */
    @DecimalMin(value = "0", message = "Thuế suất không được âm")
    private Double vatRate;

    private String note;

    @Valid
    @Builder.Default
    private List<Item> items = new ArrayList<>();

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Item {

        /** Dòng GRN nguồn (khuyến khích truyền khi xuất hóa đơn một phần). */
        private UUID goodsReceiptItemId;

        private UUID inventoryId;

        private String description;

        @NotNull(message = "Vui lòng nhập số lượng")
        @Min(value = 1, message = "Số lượng phải lớn hơn 0")
        private Integer quantity;

        @NotNull(message = "Vui lòng nhập đơn giá")
        @DecimalMin(value = "0", message = "Đơn giá không được âm")
        private Double unitPrice;

        /** Null thì dùng thuế suất mặc định của hóa đơn. */
        @DecimalMin(value = "0", message = "Thuế suất không được âm")
        private Double vatRate;

        private String note;
    }
}
