package poly.duantn.service;

import java.time.LocalDate;
import java.util.Map;

/**
 * Dịch vụ tổng hợp số liệu thực tế từ SQL Server cho Dashboard điều hành & tài chính.
 */
public interface DashboardService {

    /**
     * Số liệu tổng hợp doanh nghiệp theo khoảng ngày (mặc định hôm nay theo giờ Việt Nam).
     */
    Map<String, Object> getSummary(LocalDate startDate, LocalDate endDate);

    /**
     * Số liệu tài chính (doanh thu, giá vốn, chi phí, lợi nhuận, quỹ tiền mặt, công nợ) theo khoảng ngày.
     */
    Map<String, Object> getFinancial(LocalDate startDate, LocalDate endDate);
}
