package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.LatestImportPriceResponse;
import poly.duantn.dto.PurchaseReportResponse;
import poly.duantn.dto.SupplierPurchaseSummaryResponse;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.PurchaseOrder;
import poly.duantn.entity.PurchaseOrderItem;
import poly.duantn.entity.Supplier;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.repository.PurchaseOrderRepository;
import poly.duantn.service.ReportService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Cài đặt báo cáo nhập hàng theo nhà cung cấp và giá nhập gần nhất.
 * Dữ liệu đọc từ purchase_orders + purchase_order_items (không cần bảng tổng hợp riêng
 * vì cửa hàng nhập gas hằng ngày, khối lượng đơn nhỏ).
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ReportServiceImpl implements ReportService {

    private static final Comparator<PurchaseOrder> NEWEST_FIRST = Comparator
            .comparing(PurchaseOrder::getOrderDate, Comparator.nullsLast(Comparator.<LocalDate>reverseOrder()))
            .thenComparing(PurchaseOrder::getCreatedAt,
                    Comparator.nullsLast(Comparator.<LocalDateTime>reverseOrder()));

    private final PurchaseOrderRepository purchaseOrderRepository;

    @Override
    @Transactional(readOnly = true)
    public PurchaseReportResponse getPurchaseReport(
            LocalDate from, LocalDate to, UUID supplierId, boolean includeUnreceived) {

        List<PurchaseOrder> orders = purchaseOrderRepository.findAll().stream()
                .filter(po -> po.getStatus() != null)
                .filter(po -> includeUnreceived
                        ? po.getStatus() != PurchaseOrderStatus.CANCELLED
                        : po.getStatus() == PurchaseOrderStatus.RECEIVED)
                .filter(po -> inRange(po.getOrderDate(), from, to))
                .filter(po -> supplierId == null
                        || (po.getSupplier() != null && supplierId.equals(po.getSupplier().getId())))
                .sorted(NEWEST_FIRST)
                .collect(Collectors.toList());

        Map<UUID, SupplierPurchaseSummaryResponse> bySupplier = new LinkedHashMap<>();
        int totalOrders = 0;
        int totalReceived = 0;
        int totalFull = 0;
        int totalExchanged = 0;
        int totalOwed = 0;
        double totalAmount = 0.0;

        for (PurchaseOrder po : orders) {
            Supplier supplier = po.getSupplier();
            UUID key = supplier != null && supplier.getId() != null
                    ? supplier.getId()
                    // Đơn hiếm khi thiếu NCC (NOT NULL ở DB) nhưng vẫn gom vào một nhóm để không mất số liệu
                    : new UUID(0L, 0L);

            SupplierPurchaseSummaryResponse row = bySupplier.get(key);
            if (row == null) {
                row = SupplierPurchaseSummaryResponse.builder()
                        .supplierId(supplier != null ? supplier.getId() : null)
                        .supplierName(supplier != null ? supplier.getName() : "Không xác định")
                        .supplierPhone(supplier != null ? supplier.getPhone() : null)
                        .orderCount(0)
                        .receivedOrderCount(0)
                        .fullQuantity(0)
                        .emptyExchangedQty(0)
                        .emptyOwedQty(0)
                        .totalAmount(0.0)
                        .build();
                bySupplier.put(key, row);
            }

            boolean received = po.getStatus() == PurchaseOrderStatus.RECEIVED;

            row.setOrderCount(row.getOrderCount() + 1);
            if (received) {
                row.setReceivedOrderCount(row.getReceivedOrderCount() + 1);
            }

            int orderFull = 0;
            int orderExchanged = 0;
            int orderOwed = 0;
            try {
                if (po.getItems() != null) {
                    for (PurchaseOrderItem item : po.getItems()) {
                        orderFull += item.getQuantity() != null ? item.getQuantity() : 0;
                        orderExchanged += item.getEmptyExchangedQty() != null ? item.getEmptyExchangedQty() : 0;
                        orderOwed += item.getEmptyOwedQty() != null ? item.getEmptyOwedQty() : 0;
                    }
                }
            } catch (Exception ex) {
                log.warn("Không đọc được mặt hàng của đơn {}: {}", po.getOrderCode(), ex.getMessage());
            }

            row.setFullQuantity(row.getFullQuantity() + orderFull);
            row.setEmptyExchangedQty(row.getEmptyExchangedQty() + orderExchanged);
            row.setEmptyOwedQty(row.getEmptyOwedQty() + orderOwed);

            double amount = po.getTotalAmount() != null ? po.getTotalAmount() : 0.0;
            row.setTotalAmount(row.getTotalAmount() + amount);

            if (po.getOrderDate() != null) {
                if (row.getFirstOrderDate() == null || po.getOrderDate().isBefore(row.getFirstOrderDate())) {
                    row.setFirstOrderDate(po.getOrderDate());
                }
                if (row.getLastOrderDate() == null || po.getOrderDate().isAfter(row.getLastOrderDate())) {
                    row.setLastOrderDate(po.getOrderDate());
                }
                if (received
                        && (row.getLastReceivedDate() == null || po.getOrderDate().isAfter(row.getLastReceivedDate()))) {
                    row.setLastReceivedDate(po.getOrderDate());
                }
            }

            totalOrders += 1;
            if (received) {
                totalReceived += 1;
            }
            totalFull += orderFull;
            totalExchanged += orderExchanged;
            totalOwed += orderOwed;
            totalAmount += amount;
        }

        List<SupplierPurchaseSummaryResponse> suppliers = new ArrayList<>(bySupplier.values());
        suppliers.sort(Comparator.comparing(
                SupplierPurchaseSummaryResponse::getTotalAmount,
                Comparator.nullsLast(Comparator.<Double>reverseOrder())));

        return PurchaseReportResponse.builder()
                .from(from)
                .to(to)
                .includeUnreceived(includeUnreceived)
                .supplierCount(suppliers.size())
                .orderCount(totalOrders)
                .receivedOrderCount(totalReceived)
                .fullQuantity(totalFull)
                .emptyExchangedQty(totalExchanged)
                .emptyOwedQty(totalOwed)
                .totalAmount(totalAmount)
                .suppliers(suppliers)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<LatestImportPriceResponse> getLatestImportPrices() {
        Map<UUID, LatestImportPriceResponse> result = new LinkedHashMap<>();

        // Đơn đã nhập kho, mới nhất trước → lần xuất hiện đầu tiên của mỗi loại bình là giá mới nhất
        for (PurchaseOrder po : receivedOrdersNewestFirst()) {
            try {
                if (po.getItems() == null) {
                    continue;
                }
                for (PurchaseOrderItem item : po.getItems()) {
                    Inventory inventory = item.getInventory();
                    if (inventory == null || inventory.getId() == null) {
                        continue;
                    }
                    if (result.containsKey(inventory.getId())) {
                        continue;
                    }
                    result.put(inventory.getId(), toLatestPrice(po, item, inventory));
                }
            } catch (Exception ex) {
                log.warn("Không đọc được mặt hàng của đơn {}: {}", po.getOrderCode(), ex.getMessage());
            }
        }

        return new ArrayList<>(result.values());
    }

    @Override
    @Transactional(readOnly = true)
    public LatestImportPriceResponse getLatestImportPrice(UUID inventoryId) {
        if (inventoryId == null) {
            return null;
        }
        for (PurchaseOrder po : receivedOrdersNewestFirst()) {
            try {
                if (po.getItems() == null) {
                    continue;
                }
                for (PurchaseOrderItem item : po.getItems()) {
                    Inventory inventory = item.getInventory();
                    if (inventory != null && inventoryId.equals(inventory.getId())) {
                        return toLatestPrice(po, item, inventory);
                    }
                }
            } catch (Exception ex) {
                log.warn("Không đọc được mặt hàng của đơn {}: {}", po.getOrderCode(), ex.getMessage());
            }
        }
        return null;
    }

    private List<PurchaseOrder> receivedOrdersNewestFirst() {
        return purchaseOrderRepository.findAll().stream()
                .filter(po -> po.getStatus() == PurchaseOrderStatus.RECEIVED)
                .sorted(NEWEST_FIRST)
                .collect(Collectors.toList());
    }

    private LatestImportPriceResponse toLatestPrice(PurchaseOrder po, PurchaseOrderItem item, Inventory inventory) {
        Supplier supplier = po.getSupplier();
        return LatestImportPriceResponse.builder()
                .inventoryId(inventory.getId())
                .containerType(inventory.getContainerType())
                .unitPrice(item.getUnitPrice() != null ? item.getUnitPrice() : 0.0)
                .supplierId(supplier != null ? supplier.getId() : null)
                .supplierName(supplier != null ? supplier.getName() : null)
                .purchaseOrderId(po.getId())
                .orderCode(po.getOrderCode())
                .orderDate(po.getOrderDate())
                .build();
    }

    private boolean inRange(LocalDate value, LocalDate from, LocalDate to) {
        if (value == null) {
            return from == null && to == null;
        }
        if (from != null && value.isBefore(from)) {
            return false;
        }
        return to == null || !value.isAfter(to);
    }
}
