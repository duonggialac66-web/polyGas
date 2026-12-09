package poly.duantn.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.ApiResponse;
import poly.duantn.dto.LatestImportPriceResponse;
import poly.duantn.dto.PurchaseReportResponse;
import poly.duantn.service.ReportService;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * REST Controller báo cáo nhập hàng & giá nhập tham chiếu (chỉ đọc)
 * Resource path: /api/v1/reports
 */
@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Slf4j
@PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
public class ReportController {

    private final ReportService reportService;

    /**
     * Báo cáo nhập hàng theo từng nhà cung cấp trong khoảng ngày
     * GET /api/v1/reports/purchases?from=&to=&supplierId=&includeUnreceived=
     */
    @GetMapping("/purchases")
    public ResponseEntity<ApiResponse<PurchaseReportResponse>> getPurchaseReport(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(required = false) UUID supplierId,
            @RequestParam(required = false, defaultValue = "false") boolean includeUnreceived
    ) {
        log.info("API GET /api/v1/reports/purchases - from={}, to={}, supplierId={}, includeUnreceived={}",
                from, to, supplierId, includeUnreceived);
        PurchaseReportResponse report = reportService.getPurchaseReport(from, to, supplierId, includeUnreceived);
        return ResponseEntity.ok(ApiResponse.ok(report, "Lấy báo cáo nhập hàng thành công"));
    }

    /**
     * Giá nhập gần nhất của mọi loại bình (đơn NCC đã nhập kho mới nhất)
     * GET /api/v1/reports/latest-import-prices
     */
    @GetMapping("/latest-import-prices")
    public ResponseEntity<ApiResponse<List<LatestImportPriceResponse>>> getLatestImportPrices() {
        log.info("API GET /api/v1/reports/latest-import-prices");
        return ResponseEntity.ok(ApiResponse.ok(
                reportService.getLatestImportPrices(),
                "Lấy giá nhập gần nhất thành công"));
    }
}
