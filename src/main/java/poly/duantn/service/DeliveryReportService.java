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
     * Lấy các phiếu giao gas theo mã đơn đặt hàng
     */
    List<DeliveryReportResponse> getReportsByOrder(UUID orderId);
}
