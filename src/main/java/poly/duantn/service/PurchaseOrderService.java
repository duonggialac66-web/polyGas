package poly.duantn.service;

import poly.duantn.dto.PurchaseOrderRequest;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.entity.enums.PurchaseOrderStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/**
 * Service quản lý Đơn đặt nhập hàng từ Nhà cung cấp (Purchase Orders)
 * Phase 2 - P2-3: Thêm submit/approve/cancel methods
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

    /**
     * Phase 2: Chặn RECEIVED/PARTIALLY_RECEIVED - phải qua GRN
     */
    PurchaseOrderResponse updateStatus(UUID id, PurchaseOrderStatus status);

    /**
     * Phase 2 - P2-3: Gửi đơn (DRAFT → SUBMITTED)
     */
    PurchaseOrderResponse submit(UUID id, String username);

    /**
     * Phase 2 - P2-3: Duyệt đơn (SUBMITTED → CONFIRMED)
     */
    PurchaseOrderResponse approve(UUID id, String username);

    /**
     * Phase 2 - P2-3: Hủy đơn với lý do
     */
    PurchaseOrderResponse cancelWithReason(UUID id, String reason, String username);

    void deletePurchaseOrder(UUID id);
}
