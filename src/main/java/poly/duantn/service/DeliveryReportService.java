package poly.duantn.service;

import poly.duantn.dto.DeliveryReportRequest;
import poly.duantn.dto.DeliveryReportResponse;

import java.util.List;
import java.util.UUID;

public interface DeliveryReportService {

    /**
     * Tạo phiếu báo cáo giao gas mới
     */
    DeliveryReportResponse createReport(DeliveryReportRequest request, String employeeUsername);

    /**
     * Lấy danh sách báo cáo giao gas của nhân viên
     */
    List<DeliveryReportResponse> getMyReports(String employeeUsername);

    /**
     * Lấy chi tiết một báo cáo giao gas
     */
    DeliveryReportResponse getReportById(UUID reportId);

    /**
     * Admin: Lấy tất cả báo cáo giao gas với bộ lọc
     * @param employeeId ID nhân viên (null = tất cả)
     * @param reportDate Ngày cụ thể (ưu tiên)
     * @param fromDate Từ ngày (nếu không có reportDate)
     * @param toDate Đến ngày (nếu không có reportDate)
     */
    List<DeliveryReportResponse> getAllReportsFiltered(UUID employeeId, java.time.LocalDate reportDate, java.time.LocalDate fromDate, java.time.LocalDate toDate);

    /**
     * Lấy các phiếu giao gas theo mã đơn đặt hàng
     */
    List<DeliveryReportResponse> getReportsByOrder(UUID orderId);
}
