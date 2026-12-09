package poly.duantn.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * Tổng hợp tồn đầu kỳ / nhập / xuất / tồn cuối kỳ của một loại bình trong khoảng thời gian.
 * Số liệu tính từ hiện tại lùi về quá khứ (tồn cuối = tồn hiện tại - biến động sau mốc).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StockLedgerSummaryResponse {

    private String containerType;

    private Integer fullOpening;
    private Integer fullIn;
    private Integer fullOut;
    private Integer fullClosing;

    private Integer emptyOpening;
    private Integer emptyIn;
    private Integer emptyOut;
    private Integer emptyClosing;

    private Integer transactionCount;

    private LocalDate from;
    private LocalDate to;
}
