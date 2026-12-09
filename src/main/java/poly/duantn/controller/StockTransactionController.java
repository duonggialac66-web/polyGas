package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.StockLedgerSummaryResponse;
import poly.duantn.dto.StockTransactionResponse;
import poly.duantn.entity.enums.StockQuantityType;
import poly.duantn.entity.enums.StockTransactionType;
import poly.duantn.service.StockTransactionService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST Controller nhật ký kho (chỉ đọc): tra cứu biến động tồn bình đầy / vỏ rỗng
 * Resource path: /api/v1/stock-transactions
 */
@RestController
@RequestMapping("/api/v1/stock-transactions")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class StockTransactionController {

    private final StockTransactionService stockTransactionService;

    /**
     * Danh sách biến động kho (mới nhất trước), lọc theo loại bình, loại giao dịch,
     * chiều tồn kho, khoảng thời gian và từ khóa.
     * GET /api/v1/stock-transactions
     */
    @GetMapping
    public ResponseEntity<ApiResponse<List<StockTransactionResponse>>> getLedger(
            @RequestParam(required = false) UUID inventoryId,
            @RequestParam(required = false) StockTransactionType transactionType,
            @RequestParam(required = false) StockQuantityType quantityType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) String keyword
    ) {
        log.info("API GET /api/v1/stock-transactions - inventoryId={}, type={}, qtyType={}, from={}, to={}",
                inventoryId, transactionType, quantityType, from, to);
        List<StockTransactionResponse> rows = stockTransactionService.getLedger(
                inventoryId, transactionType, quantityType, from, to, keyword);
        return ResponseEntity.ok(ApiResponse.ok(rows, "Lấy nhật ký kho thành công"));
    }

    /**
     * Tổng hợp tồn đầu kỳ / nhập / xuất / tồn cuối kỳ theo từng loại bình
     * GET /api/v1/stock-transactions/summary?from=&to=
     */
    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<List<StockLedgerSummaryResponse>>> getSummary(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        log.info("API GET /api/v1/stock-transactions/summary - from={}, to={}", from, to);
        return ResponseEntity.ok(ApiResponse.ok(
                stockTransactionService.getSummary(from, to),
                "Lấy tổng hợp nhật ký kho thành công"));
    }
}
