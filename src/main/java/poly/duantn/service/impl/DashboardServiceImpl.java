package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.DashboardSummaryResponse;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Expense;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.ExpenseRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.service.DashboardService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final CustomerOrderRepository customerOrderRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final ExpenseRepository expenseRepository;
    private final InventoryRepository inventoryRepository;

    @Override
    public DashboardSummaryResponse getSummary(LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        YearMonth targetMonth = YearMonth.from(targetDate);
        LocalDate monthStart = targetMonth.atDay(1);
        LocalDate monthEnd = targetMonth.atEndOfMonth();

        // 1. Doanh thu tháng hiện tại (từ delivery_reports + đơn đặt gas COMPLETED chưa có phiếu giao gắn kèm)
        List<DeliveryReport> monthReports = deliveryReportRepository.findByReportDateBetweenWithDetails(monthStart, monthEnd);
        double monthlyRevenue = 0.0;
        Set<UUID> linkedOrderIds = new HashSet<>();
        for (DeliveryReport r : monthReports) {
            monthlyRevenue += r.getTotal() != null ? r.getTotal() : 0.0;
            if (r.getCustomerOrderId() != null) {
                linkedOrderIds.add(r.getCustomerOrderId());
            }
        }

        List<CustomerOrderEntity> completedOrders = customerOrderRepository.findByStatusWithDetails(CustomerOrderStatus.COMPLETED);
        LocalDateTime monthStartDt = monthStart.atStartOfDay();
        LocalDateTime monthEndDt = monthEnd.plusDays(1).atStartOfDay();
        for (CustomerOrderEntity order : completedOrders) {
            if (order.getCreatedAt() == null) continue;
            if (!order.getCreatedAt().isBefore(monthStartDt) && order.getCreatedAt().isBefore(monthEndDt)) {
                if (!linkedOrderIds.contains(order.getId())) {
                    monthlyRevenue += order.getTotalAmount() != null ? order.getTotalAmount() : 0.0;
                }
            }
        }

        // 2. Số liệu giao gas & chi phí của ngày làm việc
        List<DeliveryReport> todayReports = deliveryReportRepository.findAllByReportDateWithDetails(targetDate);
        long todayDeliveriesCount = todayReports.size();
        int todayCylinders = 0;
        double todayRevenue = 0.0;
        double todayCollectedCash = 0.0;
        for (DeliveryReport r : todayReports) {
            todayCylinders += r.getQuantity() != null ? r.getQuantity() : 0;
            double total = r.getTotal() != null ? r.getTotal() : 0.0;
            todayRevenue += total;
            double received = r.getActualReceived() != null ? r.getActualReceived() : total;
            if (r.getPaymentStatus() == PaymentStatus.PAID || received > 0) {
                todayCollectedCash += received;
            }
        }

        List<Expense> todayExpensesList = expenseRepository.findByExpenseDateBetween(targetDate, targetDate);
        double todayExpenses = todayExpensesList.stream()
                .mapToDouble(e -> e.getAmount() != null ? e.getAmount() : 0.0)
                .sum();

        // 3. Số đơn khách hàng đặt trong ngày
        LocalDateTime dayStart = targetDate.atStartOfDay();
        LocalDateTime dayEnd = targetDate.plusDays(1).atStartOfDay().minusNanos(1);
        long todayOrdersCount = customerOrderRepository.countByCreatedAtBetween(dayStart, dayEnd);

        // 4. Tổng nợ chưa thu toàn hệ thống (khớp Sổ Nợ DebtService)
        List<DeliveryReport> debtReports = deliveryReportRepository.findByPaymentStatusWithDetails(PaymentStatus.DEBT);
        long uncollectedDebtCount = 0;
        double uncollectedDebtAmount = 0.0;
        for (DeliveryReport r : debtReports) {
            double total = r.getTotal() != null ? r.getTotal() : 0.0;
            double actual = r.getActualReceived() != null ? r.getActualReceived() : 0.0;
            double remain = Math.max(0.0, total - actual);
            if (remain > 0) {
                uncollectedDebtCount++;
                uncollectedDebtAmount += remain;
            }
        }

        // 5. Danh sách bình sắp hết (fullQuantity <= warningThreshold)
        List<Inventory> allInventories = inventoryRepository.findAll();
        List<DashboardSummaryResponse.LowStockItemDto> lowStockItems = new ArrayList<>();
        for (Inventory inv : allInventories) {
            int full = inv.getFullQuantity() != null ? inv.getFullQuantity() : 0;
            int threshold = inv.getWarningThreshold() != null ? inv.getWarningThreshold() : 0;
            if (full <= threshold) {
                lowStockItems.add(DashboardSummaryResponse.LowStockItemDto.builder()
                        .inventoryId(inv.getId())
                        .containerType(inv.getContainerType())
                        .fullQuantity(full)
                        .emptyQuantity(inv.getEmptyQuantity() != null ? inv.getEmptyQuantity() : 0)
                        .warningThreshold(threshold)
                        .build());
            }
        }
        lowStockItems.sort(Comparator.comparingInt(i -> i.getFullQuantity() - i.getWarningThreshold()));

        return DashboardSummaryResponse.builder()
                .date(targetDate)
                .month(targetMonth.format(MONTH_FMT))
                .monthlyRevenue((double) Math.round(monthlyRevenue))
                .todayRevenue((double) Math.round(todayRevenue))
                .todayCollectedCash((double) Math.round(todayCollectedCash))
                .todayExpenses((double) Math.round(todayExpenses))
                .todayOrdersCount(todayOrdersCount)
                .todayDeliveriesCount(todayDeliveriesCount)
                .todayDeliveredCylinders(todayCylinders)
                .uncollectedDebtAmount((double) Math.round(uncollectedDebtAmount))
                .uncollectedDebtCount(uncollectedDebtCount)
                .lowStockCount(lowStockItems.size())
                .lowStockItems(lowStockItems)
                .build();
    }
}
