package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

/**
 * Tổng hợp nhập hàng của một nhà cung cấp trong kỳ báo cáo.
 * Số liệu lấy từ đơn đặt hàng NCC (mặc định chỉ tính đơn đã nhập kho - RECEIVED).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierPurchaseSummaryResponse {

    private UUID supplierId;
    private String supplierName;
    private String supplierPhone;

    /** Số đơn được tính trong kỳ */
    private Integer orderCount;
    /** Số đơn đã nhập kho (RECEIVED) trong kỳ */
    private Integer receivedOrderCount;

    /** Tổng bình đầy đã nhập */
    private Integer fullQuantity;
    /** Tổng vỏ đổi trả cho NCC */
    private Integer emptyExchangedQty;
    /** Tổng vỏ phát sinh nợ NCC */
    private Integer emptyOwedQty;

    private Double totalAmount;

    private LocalDate firstOrderDate;
    private LocalDate lastOrderDate;
    private LocalDate lastReceivedDate;
}
