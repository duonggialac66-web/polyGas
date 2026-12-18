package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.FinancialReportResponse;
import poly.duantn.entity.ApprovalRequest;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.EmptyShellPurchase;
import poly.duantn.entity.Expense;
import poly.duantn.entity.SupplierInvoice;
import poly.duantn.entity.enums.ApprovalStatus;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.entity.enums.SupplierInvoiceStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.ApprovalRequestRepository;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.EmptyShellPurchaseRepository;
import poly.duantn.repository.ExpenseRepository;
import poly.duantn.repository.InventoryRepository;
import poly.duantn.repository.SupplierInvoiceRepository;
import poly.duantn.service.FinancialReportService;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Tính báo cáo tài chính từ dữ liệu thực tế:
 * <ul>
 *   <li>Doanh thu: tổng {@code total} của báo cáo giao gas trong kỳ; tách tiền mặt/chuyển khoản
 *       thực nhận (ưu tiên {@code cashReceived}/{@code transferReceived}, dữ liệu cũ fallback
 *       {@code actualReceived} theo {@code paymentStatus}).</li>
 *   <li>Chi phí: {@link Expense} (chi phí vận hành) + {@link EmptyShellPurchase} (mua vỏ rỗng)
 *       + {@link SupplierInvoice} RECORDED/PAID không gắn phiếu mua vỏ (mua khí NCC).
 *       Hóa đơn sinh từ phiếu mua vỏ bị loại khỏi phần hóa đơn để tránh tính trùng.</li>
 *   <li>Lợi nhuận gộp = doanh thu - giá vốn mua hàng; lợi nhuận ròng = doanh thu - tổng chi phí.</li>
 *   <li>Phải thu = phần thiếu của các báo cáo giao gas; phải trả = hóa đơn NCC RECORDED.</li>
 *   <li>Số dư tiền mặt ước tính = tiền thực thu các báo cáo giao - chi phí vận hành
 *       - tiền đã trả mua vỏ - hóa đơn NCC đã thanh toán (PAID).</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class FinancialReportServiceImpl implements FinancialReportService {

    private final DeliveryReportRepository deliveryReportRepository;
    private final ExpenseRepository expenseRepository;
    private final EmptyShellPurchaseRepository emptyShellPurchaseRepository;
    private final SupplierInvoiceRepository supplierInvoiceRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final InventoryRepository inventoryRepository;
    private final ApprovalRequestRepository approvalRequestRepository;

    @Override
    @Transactional(readOnly = true)
    public FinancialReportResponse buildReport(LocalDate startDate, LocalDate endDate) {
        if (startDate != null && endDate != null && startDate.isAfter(endDate)) {
            throw new BadRequestException("Ngày bắt đầu không được sau ngày kết thúc");
        }
        LocalDate from = startDate;
        LocalDate to = endDate;
        if (from != null && to == null) {
            to = from;
        }
        if (from == null && to != null) {
            from = to;
        }

        List<DeliveryReport> reports = safeList(deliveryReportRepository.findAll());
        List<Expense> expenses = safeList(expenseRepository.findAll());
        List<EmptyShellPurchase> purchases = safeList(emptyShellPurchaseRepository.findAll());
        List<SupplierInvoice> invoices = safeList(supplierInvoiceRepository.findAll());

        RangeTotals periodTotals = calculateRange(reports, expenses, purchases, invoices, from, to);
        RangeTotals allTimeTotals = calculateRange(reports, expenses, purchases, invoices, null, null);

        // Tháng tham chiếu: theo ngày kết thúc kỳ (hoặc ngày bắt đầu), mặc định tháng hiện tại
        LocalDate referenceDate = to != null ? to : (from != null ? from : LocalDate.now());
        YearMonth yearMonth = YearMonth.from(referenceDate);
        LocalDate monthStart = yearMonth.atDay(1);
        LocalDate monthEnd = yearMonth.atEndOfMonth();
        RangeTotals monthTotals = calculateRange(reports, expenses, purchases, invoices, monthStart, monthEnd);

        double periodCogs = round(periodTotals.shellCost + periodTotals.invoiceCost);
        double periodExpense = round(periodTotals.operatingExpense + periodCogs);
        double periodRevenue = round(periodTotals.revenue);
        double monthRevenue = round(monthTotals.revenue);
        double monthExpense = round(monthTotals.operatingExpense + monthTotals.shellCost + monthTotals.invoiceCost);

        // Công nợ & thanh toán toàn thời gian
        double accountsReceivable = round(allTimeTotals.receivable);
        double accountsPayable = 0.0;
        double paidInvoiceTotal = 0.0;
        for (SupplierInvoice invoice : invoices) {
            if (invoice == null || invoice.getStatus() == null) {
                continue;
            }
            double amount = val(invoice.getTotalAmount());
            if (invoice.getStatus() == SupplierInvoiceStatus.RECORDED) {
                accountsPayable += amount;
            } else if (invoice.getStatus() == SupplierInvoiceStatus.PAID) {
                paidInvoiceTotal += amount;
            }
        }
        double cashBalance = round(allTimeTotals.cash + allTimeTotals.transfer
                - allTimeTotals.operatingExpense - allTimeTotals.shellPaid - paidInvoiceTotal);

        OrderTotals orderTotals = calculateOrderTotals(customerOrderRepository.findAll(), from, to);
        int lowStockItems = safeList(inventoryRepository.findLowStockInventories()).size();
        long pendingApprovals = safeList(
                approvalRequestRepository.findByStatusOrderByRequestedAtDesc(ApprovalStatus.PENDING)).size();

        String period = from != null && to != null ? from + " to " + to : "ALL_TIME";

        return FinancialReportResponse.builder()
                .startDate(from)
                .endDate(to)
                .period(period)
                .monthLabel(yearMonth.toString())
                .totalOrders(orderTotals.totalOrders)
                .deliveryCount(periodTotals.count)
                .deliveredQuantity(periodTotals.quantity)
                .activeCustomers(orderTotals.activeCustomers)
                .lowStockItems(lowStockItems)
                .pendingApprovals(pendingApprovals)
                .totalRevenue(periodRevenue)
                .cashReceived(round(periodTotals.cash))
                .transferReceived(round(periodTotals.transfer))
                .periodReceivable(round(periodTotals.receivable))
                .operatingExpense(round(periodTotals.operatingExpense))
                .shellPurchaseCost(round(periodTotals.shellCost))
                .supplierInvoiceCost(round(periodTotals.invoiceCost))
                .cogs(periodCogs)
                .totalExpense(periodExpense)
                .grossProfit(round(periodRevenue - periodCogs))
                .netProfit(round(periodRevenue - periodExpense))
                .monthlyRevenue(monthRevenue)
                .monthlyExpense(monthExpense)
                .monthlyProfit(round(monthRevenue - monthExpense))
                .accountsReceivable(accountsReceivable)
                .accountsPayable(round(accountsPayable))
                .cashBalance(cashBalance)
                .build();
    }

    private RangeTotals calculateRange(List<DeliveryReport> reports,
                                       List<Expense> expenses,
                                       List<EmptyShellPurchase> purchases,
                                       List<SupplierInvoice> invoices,
                                       LocalDate from,
                                       LocalDate to) {
        RangeTotals totals = new RangeTotals();
        for (DeliveryReport report : reports) {
            if (report == null || !inRange(report.getReportDate(), from, to)) {
                continue;
            }
            double total = val(report.getTotal());
            double actual = val(report.getActualReceived());
            double cash;
            double transfer;
            if (report.getCashReceived() != null || report.getTransferReceived() != null) {
                cash = val(report.getCashReceived());
                transfer = val(report.getTransferReceived());
                if (report.getActualReceived() == null) {
                    actual = cash + transfer;
                }
            } else if (report.getPaymentStatus() == PaymentStatus.TRANSFER) {
                cash = 0.0;
                transfer = actual;
            } else {
                cash = actual;
                transfer = 0.0;
            }
            totals.revenue += total;
            totals.cash += cash;
            totals.transfer += transfer;
            totals.receivable += Math.max(0.0, total - actual);
            totals.count += 1;
            totals.quantity += report.getQuantity() != null ? report.getQuantity() : 0;
        }
        for (Expense expense : expenses) {
            if (expense == null || !inRange(expense.getExpenseDate(), from, to)) {
                continue;
            }
            totals.operatingExpense += val(expense.getAmount());
        }
        for (EmptyShellPurchase purchase : purchases) {
            if (purchase == null || !inRange(purchase.getPurchaseDate(), from, to)) {
                continue;
            }
            totals.shellCost += val(purchase.getTotalAmount());
            totals.shellPaid += val(purchase.getPaidAmount());
        }
        for (SupplierInvoice invoice : invoices) {
            if (invoice == null || !inRange(invoice.getInvoiceDate(), from, to)) {
                continue;
            }
            if (invoice.getStatus() != SupplierInvoiceStatus.RECORDED
                    && invoice.getStatus() != SupplierInvoiceStatus.PAID) {
                continue;
            }
            // Hóa đơn sinh từ phiếu mua vỏ đã được tính ở phieu_mua_vo -> bỏ qua tránh trùng
            if (invoice.getEmptyShellPurchase() != null) {
                continue;
            }
            totals.invoiceCost += val(invoice.getTotalAmount());
        }
        return totals;
    }

    private OrderTotals calculateOrderTotals(List<CustomerOrderEntity> orders,
                                             LocalDate from,
                                             LocalDate to) {
        long totalOrders = 0;
        Set<UUID> customerIds = new HashSet<>();
        if (orders != null) {
            for (CustomerOrderEntity order : orders) {
                if (order == null) {
                    continue;
                }
                LocalDate createdDate = order.getCreatedAt() != null
                        ? order.getCreatedAt().toLocalDate() : null;
                if (!inRange(createdDate, from, to)) {
                    continue;
                }
                totalOrders += 1;
                if (order.getCustomer() != null && order.getCustomer().getId() != null) {
                    customerIds.add(order.getCustomer().getId());
                }
            }
        }
        return new OrderTotals(totalOrders, customerIds.size());
    }

    private static boolean inRange(LocalDate date, LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return true;
        }
        if (date == null) {
            return false;
        }
        if (from != null && date.isBefore(from)) {
            return false;
        }
        return to == null || !date.isAfter(to);
    }

    private static double val(Double value) {
        return value != null ? value : 0.0;
    }

    private static double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static <T> List<T> safeList(List<T> list) {
        return list != null ? list : List.of();
    }

    private static final class RangeTotals {
        private double revenue;
        private double cash;
        private double transfer;
        private double receivable;
        private long count;
        private long quantity;
        private double operatingExpense;
        private double shellCost;
        private double shellPaid;
        private double invoiceCost;
    }

    private record OrderTotals(long totalOrders, long activeCustomers) {
    }
}
