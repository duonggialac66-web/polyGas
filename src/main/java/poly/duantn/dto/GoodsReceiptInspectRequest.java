package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.io.Serializable;
import java.util.List;
import java.util.UUID;

/**
 * Phase 2 - P2-4: Kết quả kiểm tra chất lượng từng dòng phiếu nhận hàng.
 * COUNTING → INSPECTED. Ràng buộc: good + damaged + returned = actualQuantity.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class GoodsReceiptInspectRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotEmpty(message = "Danh sách kiểm tra không được để trống")
    @Valid
    private List<Item> items;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class Item implements Serializable {

        private static final long serialVersionUID = 1L;

        @NotNull(message = "Dòng phiếu nhận hàng không được để trống")
        private UUID itemId;

        @NotNull(message = "Số lượng đạt không được để trống")
        @Min(value = 0, message = "Số lượng đạt không được âm")
        private Integer good;

        @NotNull(message = "Số lượng hỏng không được để trống")
        @Min(value = 0, message = "Số lượng hỏng không được âm")
        private Integer damaged;

        @NotNull(message = "Số lượng trả lại không được để trống")
        @Min(value = 0, message = "Số lượng trả lại không được âm")
        private Integer returned;

        /** Số lượng sai yêu cầu (sai loại bình / chủng loại) — tuỳ chọn, mặc định 0 */
        @Min(value = 0, message = "Số lượng sai yêu cầu không được âm")
        private Integer wrongType;

        /** Số vỏ đổi trả thực tế cho NCC theo dòng — tuỳ chọn, mặc định 0 */
        @Min(value = 0, message = "Số vỏ đổi trả không được âm")
        private Integer emptyExchanged;

        /** Số vỏ nợ phát sinh với NCC theo dòng — tuỳ chọn, hệ thống tự tính = max(0, đạt chuẩn - vỏ đổi trả) */
        @Min(value = 0, message = "Số vỏ nợ không được âm")
        private Integer emptyOwed;

        /**
         * Cách xử lý vỏ nợ: DEBT = ghi nợ vỏ NCC, BUY = mua vỏ (cộng tiền vào hóa đơn NCC).
         * Mặc định DEBT nếu bỏ trống.
         */
        private String emptyDisposition;

        /** Đơn giá mua vỏ (VNĐ/vỏ) khi emptyDisposition = BUY */
        @DecimalMin(value = "0", message = "Đơn giá mua vỏ không được âm")
        private Double emptyUnitPrice;

        /**
         * Lý do NCC giao thiếu (tuỳ chọn, ghi khi kiểm đếm phát hiện thiếu).
         * Khi có lý do thiếu, sau xác nhận nhập kho đơn đặt hàng sẽ tự động đóng.
         */
        private String shortageReason;
    }
}
