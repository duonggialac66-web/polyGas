package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import poly.duantn.entity.enums.SupplierCylinderTransactionType;

/**
 * Yêu cầu ghi nhận giao dịch vỏ với NCC từ UI.
 * Chỉ chấp nhận RETURN / ADJUST; DEBT_IMPORT do hệ thống tự ghi khi nhận hàng.
 */
@Data
public class SupplierCylinderTransactionRequest {

    @NotNull(message = "Vui lòng chọn loại giao dịch")
    private SupplierCylinderTransactionType transactionType;

    /**
     * Số vỏ thay đổi: âm = giảm nợ (trả vỏ), dương = tăng nợ (điều chỉnh tăng)
     */
    @NotNull(message = "Vui lòng nhập số lượng vỏ")
    private Integer quantityChange;

    /** Loại bình/kho áp dụng cho giao dịch (tuỳ chọn — để cập nhật số dư nợ vỏ theo loại bình) */
    private String containerType;

    private String notes;
}
