package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

/**
 * Báo cáo nhập hàng theo nhà cung cấp trong khoảng thời gian.
 * Dùng cho tab "Nhập Hàng" của màn Đối Soát và kiểm tra giá nhập tham chiếu.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PurchaseReportResponse {

    private LocalDate from;
    private LocalDate to;

    /** true: tính cả đơn chưa nhập kho (trừ đơn đã huỷ) */
    private Boolean includeUnreceived;

    private Integer supplierCount;
    private Integer orderCount;
    private Integer receivedOrderCount;

    private Integer fullQuantity;
    private Integer emptyExchangedQty;
    private Integer emptyOwedQty;

    private Double totalAmount;

    private List<SupplierPurchaseSummaryResponse> suppliers;
}
