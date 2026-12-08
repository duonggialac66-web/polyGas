package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.CylinderDebtAlertResponse;
import poly.duantn.dto.EmployeePerformanceResponse;
import poly.duantn.dto.GrossProfitResponse;
import poly.duantn.dto.StockMovementResponse;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.repository.CustomerRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.PurchaseOrderRepository;
import poly.duantn.repository.SupplierRepository;
import poly.duantn.service.ReportService;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class ReportServiceImpl implements ReportService {

    private static final DateTimeFormatter MONTH_KEY_FMT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter MONTH_LABEL_FMT = DateTimeFormatter.ofPattern("MM/yyyy");

    private final DeliveryReportRepository deliveryReportRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final CustomerRepository customerRepository;
    private final SupplierRepository supplierRepository;
    private final JdbcTemplate jdbcTemplate;

    @Override
    public GrossProfitResponse getGrossProfit(LocalDate from, LocalDate to) {
        LocalDate end = (to != null) ? to : LocalDate.now();
        LocalDate start = (from != null) ? from : end.withDayOfMonth(1);
        if (start.isAfter(end)) {
            LocalDate tmp = start;
            start = end;
            end = tmp;
        }

        List<DeliveryReport> reports = deliveryReportRepository.findByReportDateBetweenWithDetails(start, end);
        Map<UUID, Double> avgImportCostByInventory = buildFallbackImportCostMap();

        Map<UUID, SalesAccumulator> grouped = new LinkedHashMap<>();
        for (DeliveryReport r : reports) {
            if (r.getInventory() == null) {
                continue;
            }
            UUID invId = r.getInventory().getId();
            SalesAccumulator acc = grouped.computeIfAbsent(
                    invId,
                    id -> new SalesAccumulator(id, r.getInventory().getContainerType())
            );
            int qty = r.getQuantity() != null ? r.getQuantity() : 0;
            double rev = r.getTotal() != null ? r.getTotal() : 0.0;
            acc.quantitySold += qty;
            acc.revenue += rev;
        }

        List<GrossProfitResponse.GrossProfitItemDto> items = new ArrayList<>();
        int totalQty = 0;
        double totalRevenue = 0.0;
        double knownTotalCost = 0.0;
        double revenueWithKnownCost = 0.0;
        int missingCostCount = 0;
        int fallbackCostCount = 0;

        for (SalesAccumulator acc : grouped.values()) {
            totalQty += acc.quantitySold;
            totalRevenue += acc.revenue;

            double avgSell = acc.quantitySold > 0 ? acc.revenue / acc.quantitySold : 0.0;
            Double fallbackUnitCost = avgImportCostByInventory.get(acc.inventoryId);

            if (fallbackUnitCost == null) {
                missingCostCount++;
                items.add(GrossProfitResponse.GrossProfitItemDto.builder()
                        .inventoryId(acc.inventoryId)
                        .containerType(acc.containerType)
                        .quantitySold(acc.quantitySold)
                        .revenue(roundCurrency(acc.revenue))
                        .avgSellingPrice(roundCurrency(avgSell))
                        .unitCost(null)
                        .totalCost(null)
                        .grossProfit(null)
                        .marginPercent(null)
                        .costSource("MISSING")
                        .missingCost(true)
                        .warningMessage("Thiếu cost_price snapshot (chưa có T2.4) và chưa có phiếu nhập NCC (RECEIVED) — không tự đặt lãi = 0")
                        .build());
            } else {
                fallbackCostCount++;
                double itemCost = fallbackUnitCost * acc.quantitySold;
                double profit = acc.revenue - itemCost;
                double margin = acc.revenue > 0 ? (profit / acc.revenue) * 100.0 : 0.0;

                knownTotalCost += itemCost;
                revenueWithKnownCost += acc.revenue;

                items.add(GrossProfitResponse.GrossProfitItemDto.builder()
                        .inventoryId(acc.inventoryId)
                        .containerType(acc.containerType)
                        .quantitySold(acc.quantitySold)
                        .revenue(roundCurrency(acc.revenue))
                        .avgSellingPrice(roundCurrency(avgSell))
                        .unitCost(roundCurrency(fallbackUnitCost))
                        .totalCost(roundCurrency(itemCost))
                        .grossProfit(roundCurrency(profit))
                        .marginPercent(roundPercent(margin))
                        .costSource("FALLBACK_PO_AVG")
                        .missingCost(false)
                        .warningMessage("Đơn cũ trước T2.4: tạm tính giá vốn bình quân từ phiếu nhập NCC đã nhận")
                        .build());
            }
        }

        items.sort((a, b) -> {
            if (a.getGrossProfit() == null && b.getGrossProfit() == null) {
                return Double.compare(b.getRevenue(), a.getRevenue());
            }
            if (a.getGrossProfit() == null) return 1;
            if (b.getGrossProfit() == null) return -1;
            int cmp = Double.compare(b.getGrossProfit(), a.getGrossProfit());
            return cmp != 0 ? cmp : Double.compare(b.getRevenue(), a.getRevenue());
        });

        Double totalCostOut = fallbackCostCount > 0 ? roundCurrency(knownTotalCost) : null;
        Double totalProfitOut = fallbackCostCount > 0 ? roundCurrency(revenueWithKnownCost - knownTotalCost) : null;
        Double overallMarginOut = (totalProfitOut != null && revenueWithKnownCost > 0)
                ? roundPercent((totalProfitOut / revenueWithKnownCost) * 100.0)
                : null;

        String summaryWarning = null;
        if (missingCostCount > 0 && fallbackCostCount > 0) {
            summaryWarning = "Có " + missingCostCount + " loại bình chưa có giá nhập NCC nên chưa tính được lãi gộp; "
                    + fallbackCostCount + " loại bình còn lại đang tạm tính giá vốn bình quân từ phiếu nhập NCC (fallback trước T2.4).";
        } else if (missingCostCount > 0) {
            summaryWarning = "Tất cả " + missingCostCount + " loại bình phát sinh doanh thu kỳ này đều chưa có snapshot cost_price (T2.4) hoặc phiếu nhập NCC (RECEIVED) để tính giá vốn.";
        } else if (fallbackCostCount > 0) {
            summaryWarning = "Đơn giao gas hiện tại chưa có snapshot cost_price (chờ T2.4); hệ thống đang áp dụng quy tắc fallback theo giá nhập bình quân từ các phiếu nhập NCC đã nhận hàng.";
        }

        return GrossProfitResponse.builder()
                .fromDate(start)
                .toDate(end)
                .totalQuantity(totalQty)
                .totalRevenue(roundCurrency(totalRevenue))
                .totalCost(totalCostOut)
                .totalGrossProfit(totalProfitOut)
                .grossMarginPercent(overallMarginOut)
                .missingCostProductsCount(missingCostCount)
                .fallbackCostProductsCount(fallbackCostCount)
                .warningMessage(summaryWarning)
                .items(items)
                .build();
    }

    @Override
    public StockMovementResponse getStockMovement(String containerType, int months) {
        int clampedMonths = Math.max(1, Math.min(months, 24));
        String normalizedType = (containerType != null && !containerType.trim().isEmpty()
                && !"ALL".equalsIgnoreCase(containerType.trim()))
                ? containerType.trim()
                : null;

        YearMonth currentYm = YearMonth.now();
        YearMonth startYm = currentYm.minusMonths(clampedMonths - 1L);

        Map<String, StockMovementAccumulator> monthBuckets = new LinkedHashMap<>();
        for (int i = 0; i < clampedMonths; i++) {
            YearMonth ym = startYm.plusMonths(i);
            String key = ym.format(MONTH_KEY_FMT);
            monthBuckets.put(key, new StockMovementAccumulator(key, ym.format(MONTH_LABEL_FMT)));
        }

        boolean loadedFromStockTransactions = populateFromStockTransactionsIfAvailable(
                monthBuckets, startYm.atDay(1), normalizedType
        );

        String dataSource;
        String dataSourceNote;
        if (loadedFromStockTransactions) {
            dataSource = "STOCK_TRANSACTIONS";
            dataSourceNote = "Dữ liệu đọc trực tiếp từ sổ nhật ký kho (stock_transactions).";
        } else {
            dataSource = "DERIVED_FROM_ORDERS";
            dataSourceNote = "Bảng stock_transactions chưa có dữ liệu (T2.2 chưa chạy) — đang tổng hợp thực tế từ Phiếu nhập NCC (RECEIVED) và Phiếu giao gas.";
            populateFromOrdersAndDeliveries(monthBuckets, startYm.atDay(1), currentYm.atEndOfMonth(), normalizedType);
        }

        List<StockMovementResponse.StockMovementMonthDto> series = new ArrayList<>();
        for (StockMovementAccumulator acc : monthBuckets.values()) {
            series.add(StockMovementResponse.StockMovementMonthDto.builder()
                    .month(acc.monthKey)
                    .label(acc.label)
                    .inboundFull(acc.inboundFull)
                    .outboundFull(acc.outboundFull)
                    .inboundEmpty(acc.inboundEmpty)
                    .outboundEmpty(acc.outboundEmpty)
                    .build());
        }

        return StockMovementResponse.builder()
                .containerType(normalizedType != null ? normalizedType : "ALL")
                .months(clampedMonths)
                .unit("bình")
                .dataSource(dataSource)
                .dataSourceNote(dataSourceNote)
                .series(series)
                .build();
    }

    @Override
    public CylinderDebtAlertResponse getCylinderDebts() {
        LocalDate today = LocalDate.now();

        List<Supplier> owedSuppliers = supplierRepository.findByOwedEmptyQtyGreaterThanOrderByOwedEmptyQtyDesc(0);
        List<CylinderDebtAlertResponse.SupplierCylinderDebtItem> supplierItems = new ArrayList<>();
        int totalSupplierEmpty = 0;

        for (Supplier s : owedSuppliers) {
            int owed = s.getOwedEmptyQty() != null ? s.getOwedEmptyQty() : 0;
            totalSupplierEmpty += owed;

            List<PurchaseOrder> pos = purchaseOrderRepository.findBySupplierIdOrderByOrderDateDesc(s.getId());
            PurchaseOrder latestPo = pos.stream()
                    .filter(po -> po.getStatus() == PurchaseOrderStatus.RECEIVED)
                    .findFirst()
                    .orElse(pos.isEmpty() ? null : pos.get(0));

            LocalDate lastDate = latestPo != null ? latestPo.getOrderDate() : null;
            Long days = lastDate != null ? Math.max(0L, ChronoUnit.DAYS.between(lastDate, today)) : null;

            supplierItems.add(CylinderDebtAlertResponse.SupplierCylinderDebtItem.builder()
                    .supplierId(s.getId())
                    .supplierName(s.getName())
                    .phone(s.getPhone())
                    .owedEmptyQty(owed)
                    .lastOrderCode(latestPo != null ? latestPo.getOrderCode() : null)
                    .lastTransactionDate(lastDate)
                    .daysOutstanding(days)
                    .build());
        }

        List<Customer> owedCustomers = customerRepository.findByOwedEmptyQtyGreaterThanOrderByOwedEmptyQtyDesc(0);
        List<CylinderDebtAlertResponse.CustomerCylinderDebtItem> customerItems = new ArrayList<>();
        int totalCustomerEmpty = 0;

        for (Customer c : owedCustomers) {
            int owed = c.getOwedEmptyQty() != null ? c.getOwedEmptyQty() : 0;
            totalCustomerEmpty += owed;

            List<DeliveryReport> reports = deliveryReportRepository.findByCustomerIdWithDetails(c.getId());
            DeliveryReport latestReport = reports.isEmpty() ? null : reports.get(0);

            LocalDate refDate = null;
            if (latestReport != null) {
                refDate = latestReport.getCreatedAt() != null
                        ? latestReport.getCreatedAt().toLocalDate()
                        : latestReport.getReportDate();
            }
            Long days = refDate != null ? Math.max(0L, ChronoUnit.DAYS.between(refDate, today)) : null;

            customerItems.add(CylinderDebtAlertResponse.CustomerCylinderDebtItem.builder()
                    .customerId(c.getId())
                    .customerName(c.getName())
                    .phone(c.getPhone())
                    .customerTier(c.getCustomerTier())
                    .owedEmptyQty(owed)
                    .lastReportDate(latestReport != null ? latestReport.getReportDate() : null)
                    .lastTransactionAt(latestReport != null ? latestReport.getCreatedAt() : null)
                    .daysOutstanding(days)
                    .build());
        }

        return CylinderDebtAlertResponse.builder()
                .totalSupplierDebtsCount(supplierItems.size())
                .totalSupplierOwedEmpty(totalSupplierEmpty)
                .totalCustomerDebtsCount(customerItems.size())
                .totalCustomerOwedEmpty(totalCustomerEmpty)
                .supplierDebts(supplierItems)
                .customerDebts(customerItems)
                .build();
    }

    @Override
    public EmployeePerformanceResponse getEmployeePerformance(String month, String currentUsername, boolean isAdmin) {
        YearMonth ym = parseYearMonthOrCurrent(month);
        LocalDate fromDate = ym.atDay(1);
        LocalDate toDate = ym.atEndOfMonth();

        List<DeliveryReport> reports = deliveryReportRepository.findByReportDateBetweenWithDetails(fromDate, toDate);
        Map<UUID, EmployeeAccumulator> byEmployee = new LinkedHashMap<>();

        for (DeliveryReport r : reports) {
            User emp = r.getEmployee();
            if (emp == null) {
                continue;
            }
            if (!isAdmin && (currentUsername == null || !currentUsername.equals(emp.getUsername()))) {
                continue;
            }

            EmployeeAccumulator acc = byEmployee.computeIfAbsent(
                    emp.getId(),
                    id -> new EmployeeAccumulator(id, emp.getName(), emp.getUsername())
            );
            int qty = r.getQuantity() != null ? r.getQuantity() : 0;
            double total = r.getTotal() != null ? r.getTotal() : 0.0;
            double actual = r.getActualReceived() != null ? r.getActualReceived() : total;

            acc.deliveriesCount += 1;
            acc.totalCylinders += qty;
            acc.totalRevenue += total;
            acc.actualReceived += actual;
            if (r.getPaymentStatus() == PaymentStatus.DEBT) {
                acc.debtBillsCount += 1;
                acc.debtAmount += Math.max(0.0, total - actual);
            }
        }

        List<EmployeePerformanceResponse.EmployeePerformanceItem> employees = new ArrayList<>();
        int sumCylinders = 0;
        double sumRevenue = 0.0;
        int sumDebtBills = 0;

        for (EmployeeAccumulator acc : byEmployee.values()) {
            sumCylinders += acc.totalCylinders;
            sumRevenue += acc.totalRevenue;
            sumDebtBills += (int) acc.debtBillsCount;

            employees.add(EmployeePerformanceResponse.EmployeePerformanceItem.builder()
                    .employeeId(acc.employeeId)
                    .employeeName(acc.employeeName)
                    .username(acc.username)
                    .deliveriesCount(acc.deliveriesCount)
                    .totalCylinders(acc.totalCylinders)
                    .totalRevenue(roundCurrency(acc.totalRevenue))
                    .actualReceived(roundCurrency(acc.actualReceived))
                    .debtBillsCount(acc.debtBillsCount)
                    .debtAmount(roundCurrency(acc.debtAmount))
                    .commissionEarned(null)
                    .commissionStatus("Chưa có hoa hồng (chờ T4.1)")
                    .build());
        }

        employees.sort((a, b) -> {
            int cmp = Double.compare(b.getTotalRevenue(), a.getTotalRevenue());
            return cmp != 0 ? cmp : Integer.compare(b.getTotalCylinders(), a.getTotalCylinders());
        });

        return EmployeePerformanceResponse.builder()
                .month(ym.format(MONTH_KEY_FMT))
                .fromDate(fromDate)
                .toDate(toDate)
                .commissionAvailable(false)
                .commissionNote("Chưa có hoa hồng — chờ hoàn thiện công thức lương SpEL ở T4.1.")
                .totalCylinders(sumCylinders)
                .totalRevenue(roundCurrency(sumRevenue))
                .totalDebtBills(sumDebtBills)
                .employees(employees)
                .build();
    }

    private Map<UUID, Double> buildFallbackImportCostMap() {
        List<PurchaseOrder> receivedPOs = purchaseOrderRepository.findByStatusWithDetailsOrderByOrderDateDesc(
                PurchaseOrderStatus.RECEIVED
        );
        Map<UUID, double[]> costAccumulator = new HashMap<>();
        for (PurchaseOrder po : receivedPOs) {
            if (po.getItems() == null) continue;
            for (PurchaseOrderItem item : po.getItems()) {
                if (item.getInventory() == null) continue;
                double price = item.getUnitPrice() != null ? item.getUnitPrice() : 0.0;
                int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                if (price <= 0 || qty <= 0) continue;

                double[] pair = costAccumulator.computeIfAbsent(item.getInventory().getId(), k -> new double[2]);
                pair[0] += price * qty;
                pair[1] += qty;
            }
        }
        Map<UUID, Double> avgCostMap = new HashMap<>();
        for (Map.Entry<UUID, double[]> entry : costAccumulator.entrySet()) {
            double totalQty = entry.getValue()[1];
            if (totalQty > 0) {
                avgCostMap.put(entry.getKey(), entry.getValue()[0] / totalQty);
            }
        }
        return avgCostMap;
    }

    private boolean populateFromStockTransactionsIfAvailable(
            Map<String, StockMovementAccumulator> buckets,
            LocalDate startDate,
            String containerType
    ) {
        try {
            StringBuilder sql = new StringBuilder(
                    "SELECT FORMAT(st.created_at, 'yyyy-MM') AS ym, st.transaction_type, st.quantity_change, st.notes " +
                    "FROM stock_transactions st " +
                    "JOIN inventories i ON i.id = st.inventory_id " +
                    "WHERE st.created_at >= ?"
            );
            List<Object> params = new ArrayList<>();
            params.add(Timestamp.valueOf(startDate.atStartOfDay()));

            if (containerType != null) {
                sql.append(" AND LOWER(i.container_type) = LOWER(?)");
                params.add(containerType);
            }

            List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
            if (rows.isEmpty()) {
                return false;
            }

            for (Map<String, Object> row : rows) {
                String ym = Objects.toString(row.get("ym"), "");
                StockMovementAccumulator bucket = buckets.get(ym);
                if (bucket == null) continue;

                String type = Objects.toString(row.get("transaction_type"), "").toUpperCase();
                int change = row.get("quantity_change") instanceof Number n ? n.intValue() : 0;
                int absChange = Math.abs(change);

                if (type.contains("EMPTY")) {
                    if (type.contains("EXPORT") || type.contains("OUT") || change < 0) {
                        bucket.outboundEmpty += absChange;
                    } else {
                        bucket.inboundEmpty += absChange;
                    }
                } else {
                    if (type.contains("EXPORT") || type.contains("OUT") || type.contains("DELIVER") || change < 0) {
                        bucket.outboundFull += absChange;
                    } else {
                        bucket.inboundFull += absChange;
                    }
                }
            }
            return true;
        } catch (Exception ex) {
            log.debug("Không đọc được bảng stock_transactions (chuyển sang tổng hợp từ đơn): {}", ex.getMessage());
            return false;
        }
    }

    private void populateFromOrdersAndDeliveries(
            Map<String, StockMovementAccumulator> buckets,
            LocalDate startDate,
            LocalDate endDate,
            String containerType
    ) {
        List<PurchaseOrder> receivedPOs = purchaseOrderRepository.findByStatusWithDetailsOrderByOrderDateDesc(
                PurchaseOrderStatus.RECEIVED
        );
        for (PurchaseOrder po : receivedPOs) {
            LocalDate date = po.getOrderDate();
            if (date == null || date.isBefore(startDate) || date.isAfter(endDate) || po.getItems() == null) {
                continue;
            }
            StockMovementAccumulator bucket = buckets.get(YearMonth.from(date).format(MONTH_KEY_FMT));
            if (bucket == null) continue;

            for (PurchaseOrderItem item : po.getItems()) {
                if (item.getInventory() == null) continue;
                if (containerType != null && !containerType.equalsIgnoreCase(item.getInventory().getContainerType())) {
                    continue;
                }
                bucket.inboundFull += item.getQuantity() != null ? item.getQuantity() : 0;
                bucket.outboundEmpty += item.getEmptyExchangedQty() != null ? item.getEmptyExchangedQty() : 0;
            }
        }

        List<DeliveryReport> reports = deliveryReportRepository.findByReportDateBetweenWithDetails(startDate, endDate);
        for (DeliveryReport r : reports) {
            if (r.getReportDate() == null || r.getInventory() == null) continue;
            if (containerType != null && !containerType.equalsIgnoreCase(r.getInventory().getContainerType())) {
                continue;
            }
            StockMovementAccumulator bucket = buckets.get(YearMonth.from(r.getReportDate()).format(MONTH_KEY_FMT));
            if (bucket == null) continue;

            bucket.outboundFull += r.getQuantity() != null ? r.getQuantity() : 0;
            bucket.inboundEmpty += r.getEmptyReturnedQty() != null ? r.getEmptyReturnedQty() : 0;
        }
    }

    private YearMonth parseYearMonthOrCurrent(String month) {
        if (month == null || month.trim().isEmpty()) {
            return YearMonth.now();
        }
        try {
            return YearMonth.parse(month.trim(), MONTH_KEY_FMT);
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Định dạng tháng không hợp lệ (cần YYYY-MM, ví dụ: 2026-12)");
        }
    }

    private double roundCurrency(double val) {
        return Math.round(val);
    }

    private double roundPercent(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    private static class SalesAccumulator {
        final UUID inventoryId;
        final String containerType;
        int quantitySold;
        double revenue;

        SalesAccumulator(UUID inventoryId, String containerType) {
            this.inventoryId = inventoryId;
            this.containerType = containerType;
        }
    }

    private static class StockMovementAccumulator {
        final String monthKey;
        final String label;
        int inboundFull;
        int outboundFull;
        int inboundEmpty;
        int outboundEmpty;

        StockMovementAccumulator(String monthKey, String label) {
            this.monthKey = monthKey;
            this.label = label;
        }
    }

    private static class EmployeeAccumulator {
        final UUID employeeId;
        final String employeeName;
        final String username;
        long deliveriesCount;
        int totalCylinders;
        double totalRevenue;
        double actualReceived;
        long debtBillsCount;
        double debtAmount;

        EmployeeAccumulator(UUID employeeId, String employeeName, String username) {
            this.employeeId = employeeId;
            this.employeeName = employeeName;
            this.username = username;
        }
    }
}
