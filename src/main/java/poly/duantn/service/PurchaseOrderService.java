package poly.duantn.service;

import poly.duantn.dto.PurchaseOrderRequest;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.entity.enums.PurchaseOrderStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Service quản lý Đơn đặt nhập hàng từ Nhà cung cấp (Purchase Orders)
 */
public interface PurchaseOrderService {

    List<PurchaseOrderResponse> getAllPurchaseOrders(
            PurchaseOrderStatus status,
            UUID supplierId,
            LocalDate fromDate,
            LocalDate toDate,
            String keyword
    );

    PurchaseOrderResponse getPurchaseOrderById(UUID id);

    PurchaseOrderResponse createPurchaseOrder(PurchaseOrderRequest request, String currentUsername);

    PurchaseOrderResponse updatePurchaseOrder(UUID id, PurchaseOrderRequest request, String currentUsername);

    PurchaseOrderResponse updateStatus(UUID id, PurchaseOrderStatus status);

    void deletePurchaseOrder(UUID id);
}
