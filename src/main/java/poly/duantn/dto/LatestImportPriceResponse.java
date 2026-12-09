package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Giá nhập gần nhất của một loại bình, lấy từ dòng chi tiết đơn NCC đã nhập kho (RECEIVED)
 * mới nhất. Dùng làm giá tham chiếu khi lập đơn đặt hàng và tính giá vốn.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LatestImportPriceResponse {

    private UUID inventoryId;
    private String containerType;

    private Double unitPrice;

    private UUID supplierId;
    private String supplierName;

    private UUID purchaseOrderId;
    private String orderCode;
    private LocalDate orderDate;
}
