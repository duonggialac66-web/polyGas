package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.*;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.*;
import poly.duantn.security.SensitiveDataMasker;
import poly.duantn.service.DashboardService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.*;

/**
 * Tính toán số liệu Dashboard trực tiếp từ SQL Server (loại bỏ hoàn toàn mock data),
 * vẫn áp dụng che dữ liệu nhạy cảm qua {@link SensitiveDataMasker}.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class DashboardServiceImpl implements DashboardService {

    private static final ZoneId VIETNAM_ZONE = ZoneId.of("Asia/Ho_Chi_Minh");

    private final CustomerOrderRepository customerOrderRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final CustomerRepository customerRepository;
    private final InventoryRepository inventoryRepository;
    private final ApprovalRequestRepository approvalRequestRepository;
    private final ExpenseRepository expenseRepository;
    private final SupplierInvoiceRepository supplierInvoiceRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getSummary(LocalDate startDate, LocalDate endDate) {
        DateRange range = resolveDateRange(startDate, endDate);
        PeriodSalesSnapshot sales = computePeriodSales(range.start(), range.end());

        int activeCustomers = countActiveCustomers();
        int lowStockItems = safeList(inventoryRepository.findLowStockInventories()).size();
        int pendingApprovals = safeList(
                approvalRequestRepository.findByStatusOrderByRequestedAtDesc(ApprovalStatus.PENDING)).size();

        boolean canViewCost = SensitiveDataMasker.currentUserHas(PermissionCode.COST_VIEW);
        boolean canViewProfit = SensitiveDataMasker.currentUserHas(PermissionCode.PROFIT_VIEW);

        Map<String, Object> financialData = new HashMap<>();
        financialData.put("totalCost", canViewCost ? toMoney(sales.totalCost()) : null);
        financialData.put("grossProfit", canViewProfit ? toMoney(sales.revenue() - sales.totalCost()) : null);
        financialData.put("maskedCost", !canViewCost);
        financialData.put("maskedProfit", !canViewProfit);

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalOrders", sales.totalOrders());
        summary.put("totalRevenue", toMoney(sales.revenue()));
        summary.put("activeCustomers", activeCustomers);
        summary.put("lowStockItems", lowStockItems);
        summary.put("pendingApprovals", pendingApprovals);
        summary.put("period", formatPeriod(range));
        summary.put("financial", financialData);

        // Bổ sung số liệu thực cho 2 thẻ ca trực & thực thu trên DashboardView
        summary.put("deliveryBillsCount", sales.deliveryBillsCount());
        summary.put("deliveredQuantity", sales.deliveredQuantity());
        summary.put("actualCollectedAmount", toMoney(sales.actualCollected()));
        summary.put("periodDebtAmount", toMoney(sales.periodDebt()));

        return summary;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<String, Object> getFinancial(LocalDate startDate, LocalDate endDate) {
        DateRange range = resolveDateRange(startDate, endDate);
        PeriodSalesSnapshot sales = computePeriodSales(range.start(), range.end());

        double operatingExpense = safeList(expenseRepository.findByExpenseDateBetween(range.start(), range.end()))
                .stream()
                .mapToDouble(e -> e.getAmount() != null ? e.getAmount() : 0.0)
                .sum();

        double netProfit = sales.revenue() - sales.totalCost() - operatingExpense;
        double cashBalance = computeCashBalanceUpTo(range.end());
        double accountsReceivable = computeAccountsReceivable();
        double accountsPayable = computeAccountsPayable();

        boolean canViewCost = SensitiveDataMasker.currentUserHas(PermissionCode.COST_VIEW);
        boolean canViewProfit = SensitiveDataMasker.currentUserHas(PermissionCode.PROFIT_VIEW);

        Map<String, Object> financial = new HashMap<>();
        financial.put("period", formatPeriod(range));
        financial.put("revenue", toMoney(sales.revenue()));
        financial.put("cogs", canViewCost ? toMoney(sales.totalCost()) : null);
        financial.put("maskedCost", !canViewCost);
        financial.put("operatingExpense", toMoney(operatingExpense));
        financial.put("netProfit", canViewProfit ? toMoney(netProfit) : null);
        financial.put("maskedProfit", !canViewProfit);
        financial.put("cashBalance", toMoney(cashBalance));
        financial.put("accountsReceivable", toMoney(accountsReceivable));
        financial.put("accountsPayable", toMoney(accountsPayable));

        return financial;
    }

    private DateRange resolveDateRange(LocalDate startDate, LocalDate endDate) {
        LocalDate today = LocalDate.now(VIETNAM_ZONE);
        LocalDate start = startDate != null ? startDate : (endDate != null ? endDate : today);
        LocalDate end = endDate != null ? endDate : (startDate != null ? startDate : today);
        if (end.isBefore(start)) {
            throw new BadRequestException("Khoảng ngày không hợp lệ: startDate phải trước hoặc bằng endDate");
        }
        return new DateRange(start, end);
    }

    private String formatPeriod(DateRange range) {
        if (range.start().equals(range.end())) {
            return range.start().toString();
        }
        return range.start() + " to " + range.end();
    }

    /**
     * Tính tổng hợp đơn hàng, doanh thu thực tế và giá vốn trong kỳ [start, end],
     * chống tính đúp giữa đơn online và phiếu giao gas liên kết.
     */
    private PeriodSalesSnapshot computePeriodSales(LocalDate start, LocalDate end) {
        LocalDateTime startTime = start.atStartOfDay();
        LocalDateTime endTime = end.atTime(LocalTime.MAX);

        List<CustomerOrderEntity> allOrders = safeList(customerOrderRepository.findAllByOrderByCreatedAtDesc());
        int totalOrders = 0;
        for (CustomerOrderEntity order : allOrders) {
            if (order.getStatus() == CustomerOrderStatus.CANCELLED) {
                continue;
            }
            if (isWithin(order.getCreatedAt(), startTime, endTime)) {
                totalOrders++;
            }
        }

        List<DeliveryReport> reportsInPeriod = safeList(
                deliveryReportRepository.findAllByReportDateBetweenWithDetails(start, end));
        Map<UUID, Double> poFallbackCostMap = buildPurchaseOrderFallbackCostMap();

        double revenue = 0.0;
        double totalCost = 0.0;
        double actualCollected = 0.0;
        double periodDebt = 0.0;
        int deliveryBillsCount = 0;
        int deliveredQuantity = 0;
        Set<UUID> reportedOrderIds = new HashSet<>();

        for (DeliveryReport report : reportsInPeriod) {
            if (isFailedDelivery(report)) {
                continue;
            }
            if (report.getCustomerOrderId() != null) {
                reportedOrderIds.add(report.getCustomerOrderId());
            }
            int qty = report.getQuantity() != null ? report.getQuantity() : 0;
            double total = reportTotal(report);
            double received = report.getActualReceived() != null ? report.getActualReceived() : 0.0;

            deliveryBillsCount++;
            deliveredQuantity += qty;
            revenue += total;
            actualCollected += received;
            if (total > received) {
                periodDebt += (total - received);
            }
            totalCost += qty * resolveUnitCost(report.getInventory(), poFallbackCostMap);
        }

        // Bổ sung đơn COMPLETED trong kỳ nếu chưa phát sinh DeliveryReport (tránh sót doanh thu/giá vốn)
        for (CustomerOrderEntity order : allOrders) {
            if (order.getStatus() != CustomerOrderStatus.COMPLETED) {
                continue;
            }
            if (order.getId() != null && reportedOrderIds.contains(order.getId())) {
                continue;
            }
            LocalDateTime completedAnchor = order.getUpdatedAt() != null ? order.getUpdatedAt() : order.getCreatedAt();
            if (!isWithin(completedAnchor, startTime, endTime)) {
                continue;
            }
            if (order.getId() != null && deliveryReportRepository.existsByCustomerOrderId(order.getId())) {
                continue;
            }
            double orderTotal = order.getTotalAmount() != null ? order.getTotalAmount() : 0.0;
            revenue += orderTotal;
            deliveryBillsCount++;
            if (order.getItems() != null) {
                for (CustomerOrderItemEntity item : order.getItems()) {
                    int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                    deliveredQuantity += qty;
                    totalCost += qty * resolveUnitCost(item.getInventory(), poFallbackCostMap);
                }
            }
        }

        return new PeriodSalesSnapshot(
                totalOrders, revenue, totalCost, deliveryBillsCount, deliveredQuantity, actualCollected, periodDebt);
    }

    private int countActiveCustomers() {
        int count = 0;
        for (Customer customer : safeList(customerRepository.findAll())) {
            User linked = customer.getUser();
            if (linked == null || linked.getStatus() == UserStatus.ACTIVE) {
                count++;
            }
        }
        return count;
    }

    /**
     * Quỹ tiền mặt lũy kế đến hết ngày endDate:
     * = Tổng thực thu từ phiếu giao hàng (bao gồm tiền giao & tiền thu nợ cộng vào actualReceived)
     *   - Tổng chi phí vận hành (chi_phi)
     *   - Tổng hóa đơn NCC đã thanh toán (hoa_don_ncc trạng thái PAID)
     */
    private double computeCashBalanceUpTo(LocalDate endDate) {
        double totalCollected = 0.0;
        for (DeliveryReport report : safeList(deliveryReportRepository.findAll())) {
            if (isFailedDelivery(report)) {
                continue;
            }
            LocalDate reportDate = report.getReportDate();
            if (reportDate == null || !reportDate.isAfter(endDate)) {
                totalCollected += report.getActualReceived() != null ? report.getActualReceived() : 0.0;
            }
        }

        double totalExpenses = 0.0;
        for (Expense expense : safeList(expenseRepository.findAll())) {
            LocalDate expDate = expense.getExpenseDate();
            if (expDate == null || !expDate.isAfter(endDate)) {
                totalExpenses += expense.getAmount() != null ? expense.getAmount() : 0.0;
            }
        }

        double totalPaidSupplierInvoices = 0.0;
        for (SupplierInvoice inv : safeList(supplierInvoiceRepository.findByStatus(SupplierInvoiceStatus.PAID))) {
            LocalDate paidAnchor = inv.getPaidAt() != null
                    ? inv.getPaidAt().toLocalDate()
                    : inv.getInvoiceDate();
            if (paidAnchor == null || !paidAnchor.isAfter(endDate)) {
                totalPaidSupplierInvoices += inv.getTotalAmount() != null ? inv.getTotalAmount() : 0.0;
            }
        }

        return totalCollected - totalExpenses - totalPaidSupplierInvoices;
    }

    /**
     * Tổng công nợ phải thu khách hàng (khớp DebtServiceImpl: DEBT + TRANSFER còn thiếu actualReceived).
     */
    private double computeAccountsReceivable() {
        List<DeliveryReport> reports = safeList(deliveryReportRepository.findByPaymentStatusIn(
                List.of(PaymentStatus.DEBT, PaymentStatus.TRANSFER)));
        double sum = 0.0;
        for (DeliveryReport report : reports) {
            if (isFailedDelivery(report)) {
                continue;
            }
            double total = reportTotal(report);
            double received = report.getActualReceived() != null ? report.getActualReceived() : 0.0;
            if (total > received) {
                sum += (total - received);
            }
        }
        return sum;
    }

    /**
     * Tổng công nợ phải trả NCC (khớp SupplierInvoiceServiceImpl: hóa đơn RECORDED chưa thanh toán).
     */
    private double computeAccountsPayable() {
        return safeList(supplierInvoiceRepository.findByStatus(SupplierInvoiceStatus.RECORDED)).stream()
                .mapToDouble(inv -> inv.getTotalAmount() != null ? inv.getTotalAmount() : 0.0)
                .sum();
    }

    private Map<UUID, Double> buildPurchaseOrderFallbackCostMap() {
        Map<UUID, Double> fallback = new HashMap<>();
        List<PurchaseOrder> receivedOrders = new ArrayList<>();
        receivedOrders.addAll(safeList(
                purchaseOrderRepository.findByStatusOrderByOrderDateDesc(PurchaseOrderStatus.RECEIVED)));
        receivedOrders.addAll(safeList(
                purchaseOrderRepository.findByStatusOrderByOrderDateDesc(PurchaseOrderStatus.PARTIALLY_RECEIVED)));

        for (PurchaseOrder po : receivedOrders) {
            if (po.getItems() == null) {
                continue;
            }
            for (PurchaseOrderItem item : po.getItems()) {
                if (item.getInventory() == null || item.getInventory().getId() == null) {
                    continue;
                }
                if (item.getUnitPrice() != null && item.getUnitPrice() > 0) {
                    fallback.putIfAbsent(item.getInventory().getId(), item.getUnitPrice());
                }
            }
        }
        return fallback;
    }

    private double resolveUnitCost(Inventory inventory, Map<UUID, Double> poFallbackCostMap) {
        if (inventory == null) {
            return 0.0;
        }
        if (inventory.getCostPrice() != null && inventory.getCostPrice() > 0) {
            return inventory.getCostPrice();
        }
        if (inventory.getId() != null) {
            return poFallbackCostMap.getOrDefault(inventory.getId(), 0.0);
        }
        return 0.0;
    }

    private boolean isFailedDelivery(DeliveryReport report) {
        DeliveryResult res = report.getDeliveryResult();
        return res == DeliveryResult.FAILED || res == DeliveryResult.RETURNED;
    }

    private double reportTotal(DeliveryReport report) {
        if (report.getTotal() != null) {
            return report.getTotal();
        }
        int qty = report.getQuantity() != null ? report.getQuantity() : 0;
        double unitPrice = report.getUnitPrice() != null ? report.getUnitPrice() : 0.0;
        return qty * unitPrice;
    }

    private boolean isWithin(LocalDateTime value, LocalDateTime startTime, LocalDateTime endTime) {
        return value != null && !value.isBefore(startTime) && !value.isAfter(endTime);
    }

    private BigDecimal toMoney(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP);
    }

    private <T> List<T> safeList(List<T> list) {
        return list != null ? list : Collections.emptyList();
    }

    private record DateRange(LocalDate start, LocalDate end) {
    }

    private record PeriodSalesSnapshot(
            int totalOrders,
            double revenue,
            double totalCost,
            int deliveryBillsCount,
            int deliveredQuantity,
            double actualCollected,
            double periodDebt
    ) {
    }
}
