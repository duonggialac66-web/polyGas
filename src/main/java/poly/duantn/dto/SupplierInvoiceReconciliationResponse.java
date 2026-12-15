package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

/**
 * Phase 5 - P5-3: Kết quả đối chiếu hóa đơn NCC với phiếu nhận hàng.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SupplierInvoiceReconciliationResponse {

    private UUID invoiceId;
    private UUID goodsReceiptId;
    private String goodsReceiptCode;

    /** Tổng tiền trước thuế theo đơn giá/khối lượng trên GRN. */
    private Double goodsReceiptAmount;

    /** Tổng tiền trước thuế trên hóa đơn. */
    private Double invoiceAmount;

    /** invoiceAmount - goodsReceiptAmount (dương: hóa đơn cao hơn GRN). */
    private Double difference;

    private boolean matched;
    private String message;
}
