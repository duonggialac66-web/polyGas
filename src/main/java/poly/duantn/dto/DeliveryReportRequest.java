package poly.duantn.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DeliveryReportRequest {

    @NotNull(message = "Ngày báo cáo không được để trống")
    private LocalDate reportDate;

    @NotNull(message = "Khách hàng không được để trống")
    private UUID customerId;

    private String customerName;

    @NotNull(message = "Loại bình không được để trống")
    private UUID inventoryId;

    @NotNull(message = "Số lượng không được để trống")
    private Integer quantity;

    private Integer emptyReturnedQty;

    @NotNull(message = "Đơn giá không được để trống")
    private Double unitPrice;

    private Double total;

    private String paymentStatus;

    private Double actualReceived;

    private String notes;

    private String receiptUrl;
}
