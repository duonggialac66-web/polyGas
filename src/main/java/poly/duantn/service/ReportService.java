package poly.duantn.service;

import poly.duantn.dto.LatestImportPriceResponse;
import poly.duantn.dto.PurchaseReportResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Nghiệp vụ báo cáo nhập hàng từ nhà cung cấp và giá nhập tham chiếu.
 */
public interface ReportService {

    /**
     * Báo cáo nhập hàng theo từng nhà cung cấp trong khoảng ngày.
     *
     * @param from              ngày bắt đầu (null = không giới hạn)
     * @param to                ngày kết thúc (null = không giới hạn)
     * @param supplierId        lọc theo một nhà cung cấp (null = tất cả)
     * @param includeUnreceived true: tính cả đơn chưa nhập kho (bỏ đơn đã huỷ);
     *                          false: chỉ tính đơn đã nhập kho (RECEIVED)
     */
    PurchaseReportResponse getPurchaseReport(LocalDate from, LocalDate to, UUID supplierId, boolean includeUnreceived);

    /**
     * Giá nhập gần nhất của mọi loại bình đang có trong kho (null nếu chưa nhập lần nào).
     */
    List<LatestImportPriceResponse> getLatestImportPrices();

    /**
     * Giá nhập gần nhất của một loại bình; trả null nếu chưa có đơn NCC nào được nhập kho.
     */
    LatestImportPriceResponse getLatestImportPrice(UUID inventoryId);
}
