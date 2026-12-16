package poly.duantn.service;

import poly.duantn.dto.PurchaseOrderRequest;
import poly.duantn.dto.PurchaseOrderResponse;
import poly.duantn.dto.PurchaseOrderSupplierResponseRequest;
import poly.duantn.dto.SupplierPriceHistoryResponse;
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
     * Trình duyệt nội bộ đơn đặt hàng (DRAFT → SUBMITTED - Chờ duyệt nội bộ)
     */
    PurchaseOrderResponse submit(UUID id, String username);

    /**
     * Duyệt đơn nội bộ (SUBMITTED → AWAITING_SUPPLIER - Chờ NCC xác nhận).
     * Vượt ngưỡng sẽ tạo ApprovalRequest PENDING và chặn duyệt.
     */
    PurchaseOrderResponse approve(UUID id, String username);

    /**
     * Ghi nhận phản hồi từ Nhà cung cấp đối với đơn đang chờ NCC xác nhận:
     * - CONFIRM: NCC xác nhận đơn (+ chia đợt giao nếu có) → CONFIRMED
     * - REJECT: NCC từ chối đơn kèm lý do → REJECTED
     * - QUOTE: NCC báo giá lại → cập nhật đơn giá + lưu giá gần nhất NCC;
     *   nếu tổng mới vượt ngưỡng/giá trị đã duyệt thì quay lại SUBMITTED để duyệt lại,
     *   ngược lại giữ AWAITING_SUPPLIER
     */
    PurchaseOrderResponse recordSupplierResponse(UUID id, PurchaseOrderSupplierResponseRequest request, String username);

    /**
     * Lịch sử giá NCC theo nhà cung cấp (tuỳ chọn lọc theo loại bình/kho)
     */
    List<SupplierPriceHistoryResponse> getSupplierPriceHistory(UUID supplierId, UUID inventoryId);

    /**
     * Phase 2 - P2-3: Hủy đơn với lý do
     */
    PurchaseOrderResponse cancelWithReason(UUID id, String reason, String username);

    void deletePurchaseOrder(UUID id);
}
