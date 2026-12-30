package poly.duantn.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.DailyRevenueSummary;
import poly.duantn.entity.MonthlyRevenueSummary;
import poly.duantn.entity.RevenueRecord;
import poly.duantn.entity.User;
import poly.duantn.repository.DailyRevenueSummaryRepository;
import poly.duantn.repository.MonthlyRevenueSummaryRepository;
import poly.duantn.repository.RevenueRecordRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Service xử lý việc ghi nhận và tổng hợp doanh thu/chi phí
 * Được gọi khi: Chốt ca nhân viên, Tạo đơn hàng, Thanh toán NCC, v.v.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class RevenueSummaryService {

    private final RevenueRecordRepository revenueRecordRepository;
    private final DailyRevenueSummaryRepository dailySummaryRepository;
    private final MonthlyRevenueSummaryRepository monthlySummaryRepository;

    /**
     * Record revenue from cash settlement (chốt ca nhân viên)
     * 
     * @param settlementDate Ngày chốt ca
     * @param employee Nhân viên
     * @param totalRevenue Tổng tiền thu
     * @param totalExpenses Tổng chi phí
     * @param settlementId ID của cash settlement
     * @param deliveryCount Số lượt giao hàng
     * @return RevenueRecord đã tạo
     */
    @Transactional
    public RevenueRecord recordCashSettlementRevenue(
            LocalDate settlementDate,
            User employee,
            BigDecimal totalRevenue,
            BigDecimal totalExpenses,
            UUID settlementId,
            Integer deliveryCount
    ) {
        log.info("Recording cash settlement revenue: date={}, employee={}, revenue={}, expenses={}", 
                 settlementDate, employee.getUsername(), totalRevenue, totalExpenses);

        if (settlementId != null) {
            java.util.List<RevenueRecord> existing = revenueRecordRepository
                    .findBySourceTypeAndSourceId("CASH_SETTLEMENT", settlementId);
            if (!existing.isEmpty()) {
                log.info("[Revenue] Phiếu đối soát {} đã được ghi nhận doanh thu trước đó (recordId={}), bỏ qua",
                        settlementId, existing.get(0).getId());
                return existing.get(0);
            }
        }

        // 1. Create revenue record
        BigDecimal netRevenue = totalRevenue.subtract(totalExpenses);
        
        RevenueRecord record = RevenueRecord.builder()
                .recordDate(settlementDate)
                .employee(employee)
                .totalRevenue(totalRevenue)
                .totalExpenses(totalExpenses)
                .netRevenue(netRevenue)
                .sourceType("CASH_SETTLEMENT")
                .sourceId(settlementId)
                .notes("Chốt ca nhân viên " + employee.getName())
                .build();
        
        revenueRecordRepository.save(record);

        // 2. Update daily summary
        updateDailySummary(settlementDate, totalRevenue, totalExpenses, netRevenue, deliveryCount, 1);

        // 3. Update monthly summary
        updateMonthlySummary(settlementDate, totalRevenue, totalExpenses, netRevenue, deliveryCount, 0);

        log.info("✅ Revenue recorded successfully: recordId={}", record.getId());
        return record;
    }

    /**
     * Update daily revenue summary
     */
    @Transactional
    public void updateDailySummary(
            LocalDate date,
            BigDecimal revenue,
            BigDecimal expenses,
            BigDecimal profit,
            Integer deliveries,
            Integer settlementsCount
    ) {
        DailyRevenueSummary summary = dailySummaryRepository.findBySummaryDate(date)
                .orElse(DailyRevenueSummary.builder()
                        .summaryDate(date)
                        .dailyRevenue(BigDecimal.ZERO)
                        .dailyExpenses(BigDecimal.ZERO)
                        .dailyProfit(BigDecimal.ZERO)
                        .cashSettlementsCount(0)
                        .totalDeliveries(0)
                        .totalOrders(0)
                        .build());

        // Add to existing values
        summary.setDailyRevenue(summary.getDailyRevenue().add(revenue));
        summary.setDailyExpenses(summary.getDailyExpenses().add(expenses));
        summary.setDailyProfit(summary.getDailyProfit().add(profit));
        summary.setCashSettlementsCount(summary.getCashSettlementsCount() + settlementsCount);
        summary.setTotalDeliveries(summary.getTotalDeliveries() + (deliveries != null ? deliveries : 0));

        dailySummaryRepository.save(summary);
        log.debug("Updated daily summary for {}: revenue={}, expenses={}, profit={}", 
                  date, summary.getDailyRevenue(), summary.getDailyExpenses(), summary.getDailyProfit());
    }

    /**
     * Update monthly revenue summary
     */
    @Transactional
    public void updateMonthlySummary(
            LocalDate date,
            BigDecimal revenue,
            BigDecimal expenses,
            BigDecimal profit,
            Integer deliveries,
            Integer orders
    ) {
        int year = date.getYear();
        int month = date.getMonthValue();

        MonthlyRevenueSummary summary = monthlySummaryRepository.findByYearAndMonth(year, month)
                .orElse(MonthlyRevenueSummary.builder()
                        .year(year)
                        .month(month)
                        .totalRevenue(BigDecimal.ZERO)
                        .revenueFromCash(BigDecimal.ZERO)
                        .revenueFromTransfer(BigDecimal.ZERO)
                        .revenueFromOther(BigDecimal.ZERO)
                        .totalExpenses(BigDecimal.ZERO)
                        .expenseEmployeeOperations(BigDecimal.ZERO)
                        .expenseSalaries(BigDecimal.ZERO)
                        .expenseSupplierPayments(BigDecimal.ZERO)
                        .expenseOtherCosts(BigDecimal.ZERO)
                        .grossProfit(BigDecimal.ZERO)
                        .netProfit(BigDecimal.ZERO)
                        .profitMargin(BigDecimal.ZERO)
                        .totalOrders(0)
                        .totalDeliveries(0)
                        .averageOrderValue(BigDecimal.ZERO)
                        .build());

        // Add to existing values
        summary.setTotalRevenue(summary.getTotalRevenue().add(revenue));
        summary.setRevenueFromCash(summary.getRevenueFromCash().add(revenue)); // Cash settlement
        
        summary.setTotalExpenses(summary.getTotalExpenses().add(expenses));
        summary.setExpenseEmployeeOperations(summary.getExpenseEmployeeOperations().add(expenses)); // Employee expenses
        
        summary.setGrossProfit(summary.getGrossProfit().add(profit));
        summary.setNetProfit(summary.getNetProfit().add(profit));
        
        summary.setTotalDeliveries(summary.getTotalDeliveries() + (deliveries != null ? deliveries : 0));
        summary.setTotalOrders(summary.getTotalOrders() + (orders != null ? orders : 0));

        // Calculate metrics
        summary.calculateProfitMargin();
        summary.calculateAverageOrderValue();

        monthlySummaryRepository.save(summary);
        log.info("✅ Updated monthly summary {}/{}: revenue={}, expenses={}, profit={}, margin={}%", 
                 year, month, summary.getTotalRevenue(), summary.getTotalExpenses(), 
                 summary.getNetProfit(), summary.getProfitMargin());
    }

    /**
     * Get monthly summary for dashboard
     */
    public MonthlyRevenueSummary getMonthlySummary(Integer year, Integer month) {
        return monthlySummaryRepository.findByYearAndMonth(year, month)
                .orElse(createEmptyMonthlySummary(year, month));
    }

    /**
     * Get daily summary for specific date
     */
    public DailyRevenueSummary getDailySummary(LocalDate date) {
        return dailySummaryRepository.findBySummaryDate(date)
                .orElse(createEmptyDailySummary(date));
    }

    private MonthlyRevenueSummary createEmptyMonthlySummary(Integer year, Integer month) {
        return MonthlyRevenueSummary.builder()
                .year(year)
                .month(month)
                .totalRevenue(BigDecimal.ZERO)
                .totalExpenses(BigDecimal.ZERO)
                .netProfit(BigDecimal.ZERO)
                .profitMargin(BigDecimal.ZERO)
                .totalOrders(0)
                .totalDeliveries(0)
                .averageOrderValue(BigDecimal.ZERO)
                .build();
    }

    private DailyRevenueSummary createEmptyDailySummary(LocalDate date) {
        return DailyRevenueSummary.builder()
                .summaryDate(date)
                .dailyRevenue(BigDecimal.ZERO)
                .dailyExpenses(BigDecimal.ZERO)
                .dailyProfit(BigDecimal.ZERO)
                .cashSettlementsCount(0)
                .totalDeliveries(0)
                .totalOrders(0)
                .build();
    }
}
