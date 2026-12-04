package poly.duantn.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import poly.duantn.entity.enums.PurchaseOrderStatus;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * DTO nhận dữ liệu tạo mới / cập nhật đơn đặt nhập hàng NCC
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseOrderRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    @Size(max = 50, message = "Mã đơn đặt hàng NCC tối đa 50 ký tự")
    private String orderCode;

    @NotNull(message = "Nhà cung cấp không được để trống")
    private UUID supplierId;

    /**
     * ID người lập đơn (nếu null sẽ tự lấy từ tài khoản đang đăng nhập)
     */
    private UUID createdById;

    private LocalDate orderDate;

    private LocalDate expectedDate;

    private PurchaseOrderStatus status;

    @Builder.Default
    private Boolean allowEmptyDebt = false;

    @Size(max = 1000, message = "Ghi chú đơn đặt hàng tối đa 1000 ký tự")
    private String notes;

    @NotEmpty(message = "Đơn đặt hàng phải có ít nhất 1 mặt hàng")
    @Valid
    @Builder.Default
    private List<PurchaseOrderItemRequest> items = new ArrayList<>();
}
