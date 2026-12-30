package poly.duantn.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryReportRequest {

    @NotNull(message = "Ngày báo cáo không được để trống")
    private LocalDate reportDate;

    /** Khách hàng có sẵn trong hệ thống. Có thể null nếu là khách vãng lai (nhập tay tên). */
    private UUID customerId;

    /** Tên khách hàng. Bắt buộc khi không chọn customerId (khách liên hệ trực tiếp). */
    private String customerName;

    @NotNull(message = "Loại bình không được để trống")
    private UUID inventoryId;

    @NotNull(message = "Số lượng không được để trống")
    @Min(value = 1, message = "Số lượng phải từ 1 trở lên")
    private Integer quantity;

    private Integer emptyReturnedQty;

    @NotNull(message = "Đơn giá không được để trống")
    @DecimalMin(value = "1000", inclusive = true, message = "Đơn giá phải từ 1.000đ trở lên")
    private Double unitPrice;

    private Double total;

    private String paymentStatus;

    @DecimalMin(value = "0", inclusive = true, message = "Số tiền thực nhận không được âm")
    private Double actualReceived;

    /** Số tiền khách trả bằng tiền mặt (tùy chọn; nếu gửi sẽ tự tính lại actualReceived/paymentStatus). */
    @DecimalMin(value = "0", inclusive = true, message = "Số tiền thực nhận không được âm")
    private Double cashReceived;

    /** Số tiền khách trả bằng chuyển khoản (tùy chọn; > 0 sẽ require receiptUrl và đánh dấu TRANSFER). */
    @DecimalMin(value = "0", inclusive = true, message = "Số tiền thực nhận không được âm")
    private Double transferReceived;

    private String notes;

    private String receiptUrl;

    /** Danh sách chi tiết vỏ thu về theo loại (hỗ trợ cả vỏ lạ + tiền bù giống hoàn thành đơn). */
    @Builder.Default
    private List<ShellReturnItem> shellReturns = new ArrayList<>();
}
