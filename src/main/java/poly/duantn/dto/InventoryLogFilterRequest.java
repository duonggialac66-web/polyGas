package poly.duantn.dto;

import lombok.*;
import org.springframework.format.annotation.DateTimeFormat;
import poly.duantn.entity.enums.InventoryTransactionType;

import java.io.Serializable;
import java.time.LocalDate;

/**
 * Phase 1 - P1-4: Bộ lọc cho API nhật ký kho.
 * Bind trực tiếp từ query string: ?containerType=&from=&to=&type=&page=&size=
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InventoryLogFilterRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /** Loại bình, ví dụ "Bình 12kg Đỏ" */
    private String containerType;

    /** Từ ngày (bao gồm), định dạng yyyy-MM-dd */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate from;

    /** Đến ngày (bao gồm), định dạng yyyy-MM-dd */
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate to;

    /** Loại giao dịch: IMPORT, EXPORT, ADJUST, RETURN_IN, RETURN_OUT, TRANSFER, STOCKTAKE */
    private InventoryTransactionType type;

    /** Trang hiện tại, bắt đầu từ 0 */
    @Builder.Default
    private Integer page = 0;

    /** Số phần tử mỗi trang (tối đa 200) */
    @Builder.Default
    private Integer size = 20;
}
