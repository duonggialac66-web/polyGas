package poly.duantn.service;

import poly.duantn.dto.CylinderDebtAlertResponse;
import poly.duantn.dto.EmployeePerformanceResponse;
import poly.duantn.dto.GrossProfitResponse;
import poly.duantn.dto.StockMovementResponse;

import java.time.LocalDate;

public interface ReportService {

    /**
     * T3.1: Báo cáo lợi nhuận gộp theo loại bình gas trong khoảng thời gian [from, to]
     */
    GrossProfitResponse getGrossProfit(LocalDate from, LocalDate to);

    /**
     * T3.2: Thống kê biến động xuất/nhập kho 12 tháng gần nhất theo chiều FULL / EMPTY
     */
    StockMovementResponse getStockMovement(String containerType, int months);

    /**
     * T3.3: Cảnh báo vỏ bình còn nợ của Nhà cung cấp & Khách hàng
     */
    CylinderDebtAlertResponse getCylinderDebts();

    /**
     * T3.4: Báo cáo tổng hợp hiệu suất theo nhân viên theo tháng (ADMIN xem tất cả, EMPLOYEE chỉ xem của mình)
     */
    EmployeePerformanceResponse getEmployeePerformance(String month, String currentUsername, boolean isAdmin);
}
