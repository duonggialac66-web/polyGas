package poly.duantn.service;

import poly.duantn.dto.FinancialReportResponse;

import java.time.LocalDate;

/**
 * Báo cáo tài chính tổng hợp tính từ dữ liệu nghiệp vụ thực tế.
 */
public interface FinancialReportService {

    /**
     * Tổng hợp doanh thu/chi phí/lợi nhuận theo kỳ và theo tháng,
     * kèm công nợ phải thu/phải trả và số dư tiền mặt ước tính.
     *
     * @param startDate ngày bắt đầu kỳ (null = toàn bộ thời gian)
     * @param endDate   ngày kết thúc kỳ (null = toàn bộ thời gian)
     */
    FinancialReportResponse buildReport(LocalDate startDate, LocalDate endDate);
}
