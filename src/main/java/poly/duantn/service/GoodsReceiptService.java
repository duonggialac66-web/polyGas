package poly.duantn.service;

import poly.duantn.entity.GoodsReceiptNote;
import poly.duantn.entity.enums.GoodsReceiptStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Phase 2 - P2-2: Service quản lý Phiếu nhận hàng (GRN)
 * 
 * Quy trình: DRAFT → COUNTING → INSPECTED → CONFIRMED
 * - createFromPurchaseOrder: Tạo phiếu từ PO
 * - count: Nhập số lượng thực nhận
 * - inspect: Phân loại good/damaged/wrongType/returned + vỏ đổi trả/vỏ nợ
 * - confirm: Cộng tồn hàng tốt qua InventoryService (idempotent), xử lý vỏ NCC
 * - cancel: Hủy phiếu
 */
public interface GoodsReceiptService {

    /**
     * Tạo phiếu nhận hàng từ đơn đặt hàng NCC
     * Status: DRAFT
     * 
     * @param purchaseOrderId ID đơn đặt hàng
     * @param username người tạo
     * @return GRN mới
     */
    GoodsReceiptNote createFromPurchaseOrder(UUID purchaseOrderId, String username);

    /**
     * Tạo phiếu nhận hàng từ Đơn đặt hàng NCC, gắn với một đợt giao NCC (nếu có chia đợt).
     * Khi deliveryId != null, số lượng đặt trên phiếu lấy theo đợt giao tương ứng.
     *
     * @param purchaseOrderId ID đơn đặt hàng
     * @param deliveryId ID đợt giao NCC (nullable)
     * @param username người tạo
     * @return GRN mới
     */
    GoodsReceiptNote createFromPurchaseOrder(UUID purchaseOrderId, UUID deliveryId, String username);

    /**
     * Nhập số lượng thực nhận (kiểm đếm)
     * DRAFT → COUNTING
     * 
     * @param receiptId ID phiếu nhận hàng
     * @param countData Map<inventoryId, actualQuantity>
     * @param username người kiểm đếm
     * @return GRN đã cập nhật
     */
    GoodsReceiptNote count(UUID receiptId, Map<UUID, Integer> countData, String username);

    /**
     * Kiểm tra chất lượng: phân loại good/damaged/wrongType/returned + emptyExchanged/emptyOwed
     * COUNTING → INSPECTED
     * 
     * @param receiptId ID phiếu nhận hàng
     * @param inspectionData Map<itemId, {good, damaged, wrongType, returned, emptyExchanged, emptyOwed}>
     * @param username người kiểm tra
     * @return GRN đã cập nhật
     */
    default GoodsReceiptNote inspect(UUID receiptId, Map<UUID, Map<String, Integer>> inspectionData, String username) {
        return inspect(receiptId, inspectionData, Map.of(), username);
    }

    /**
     * Kiểm tra chất lượng kèm lý do NCC giao thiếu theo từng dòng.
     * COUNTING → INSPECTED. Khi có lý do thiếu, sau xác nhận nhập kho đơn đặt hàng tự động đóng.
     *
     * @param receiptId ID phiếu nhận hàng
     * @param inspectionData Map<itemId, {good, damaged, wrongType, returned, emptyExchanged, emptyOwed}>
     * @param shortageReasons Map<itemId, lý do thiếu> (tuỳ chọn)
     * @param username người kiểm tra
     * @return GRN đã cập nhật
     */
    default GoodsReceiptNote inspect(UUID receiptId,
                                     Map<UUID, Map<String, Integer>> inspectionData,
                                     Map<UUID, String> shortageReasons,
                                     String username) {
        return inspect(receiptId, inspectionData, shortageReasons, Map.of(), Map.of(), username);
    }

    /**
     * Kiểm tra chất lượng đầy đủ: kèm lựa chọn xử lý vỏ nợ (ghi nợ NCC / mua vỏ) và đơn giá mua vỏ.
     * COUNTING → INSPECTED. Số vỏ nợ do hệ thống tự tính = max(0, hàng đạt chuẩn - vỏ đổi trả).
     *
     * @param receiptId ID phiếu nhận hàng
     * @param inspectionData Map<itemId, {good, damaged, wrongType, returned, emptyExchanged, emptyOwed}>
     * @param shortageReasons Map<itemId, lý do thiếu> (tuỳ chọn)
     * @param emptyDispositions Map<itemId, "DEBT" | "BUY"> (tuỳ chọn, mặc định DEBT)
     * @param emptyUnitPrices Map<itemId, đơn giá mua vỏ> (bắt buộc khi chọn BUY)
     * @param username người kiểm tra
     * @return GRN đã cập nhật
     */
    GoodsReceiptNote inspect(UUID receiptId,
                             Map<UUID, Map<String, Integer>> inspectionData,
                             Map<UUID, String> shortageReasons,
                             Map<UUID, String> emptyDispositions,
                             Map<UUID, Double> emptyUnitPrices,
                             String username);

    /**
     * Xác nhận nhận hàng: CHỈ BƯỚC NÀY cộng tồn kho
     * INSPECTED → CONFIRMED
     * Idempotent: cùng receiptId chỉ cộng tồn 1 lần
     * 
     * @param receiptId ID phiếu nhận hàng
     * @param username người xác nhận
     * @return GRN đã xác nhận
     */
    GoodsReceiptNote confirm(UUID receiptId, String username);

    /**
     * Hủy phiếu nhận hàng
     * Chỉ hủy được khi chưa CONFIRMED
     * 
     * @param receiptId ID phiếu nhận hàng
     * @param reason lý do hủy
     * @param username người hủy
     * @return GRN đã hủy
     */
    GoodsReceiptNote cancel(UUID receiptId, String reason, String username);

    /**
     * Lấy chi tiết phiếu nhận hàng
     */
    GoodsReceiptNote getById(UUID receiptId);

    /**
     * Lấy danh sách phiếu nhận hàng theo filter
     */
    List<GoodsReceiptNote> getAll(
        GoodsReceiptStatus status,
        UUID supplierId,
        UUID purchaseOrderId,
        LocalDate fromDate,
        LocalDate toDate
    );

    /**
     * Lấy danh sách phiếu chưa xác nhận (DRAFT, COUNTING, INSPECTED)
     */
    List<GoodsReceiptNote> getPendingReceipts();
}
