package poly.duantn.service;

import poly.duantn.dto.DashboardSummaryResponse;

import java.time.LocalDate;

public interface DashboardService {

    /**
     * T3.5: Tổng hợp số liệu thực cho màn hình Dashboard Admin
     */
    DashboardSummaryResponse getSummary(LocalDate date);
}
