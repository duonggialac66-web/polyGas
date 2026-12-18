package poly.duantn.service;

import poly.duantn.entity.Inventory;
import poly.duantn.entity.InventoryTransaction;
import poly.duantn.entity.enums.InventoryReferenceType;
import poly.duantn.entity.enums.InventoryTransactionType;

import java.util.List;
import java.util.UUID;

/**
 * Service quản lý tồn kho với lock pessimistic và idempotency
 * Phase 0 - P0-2 (cơ bản)
 * Phase 1 - P1-2 (thêm logging)
 */
public interface InventoryService {

    /**
     * Trừ tồn kho (có lock pessimistic + ghi log)
     * @param containerType Loại bình (12kg, 45kg, ...)
     * @param quantity Số lượng trừ
     * @param transactionType Loại giao dịch (EXPORT, RETURN_OUT, ...)
     * @param referenceType Loại chứng từ (DELIVERY_REPORT, CUSTOMER_ORDER, ...)
     * @param referenceId Mã chứng từ
     * @param idempotencyKey Key unique để tránh trùng lặp
     * @param note Ghi chú
     * @param userId User thực hiện
     * @return InventoryTransaction đã tạo (hoặc transaction cũ nếu idempotent)
     * @throws poly.duantn.exception.BadRequestException Khi tồn không đủ
     */
    InventoryTransaction decreaseStock(
        String containerType, 
        Integer quantity,
        InventoryTransactionType transactionType,
        InventoryReferenceType referenceType,
        String referenceId,
        String idempotencyKey,
        String note,
        UUID userId
    );
    
    /**
     * Cộng tồn kho (có lock pessimistic + ghi log)
     */
    InventoryTransaction increaseStock(
        String containerType, 
        Integer quantity,
        InventoryTransactionType transactionType,
        InventoryReferenceType referenceType,
        String referenceId,
        String idempotencyKey,
        String note,
        UUID userId
    );

    /**
     * Điều chỉnh tồn kho (inventory adjustment)
     * @param containerType Loại bình
     * @param newQuantity Tồn mới
     * @param reason Lý do điều chỉnh
     * @param idempotencyKey Key unique
     * @param userId User thực hiện
     * @return InventoryTransaction
     */
    InventoryTransaction adjust(
        String containerType,
        Integer newQuantity,
        String reason,
        String idempotencyKey,
        UUID userId
    );
    
    /**
     * Cộng tồn vỏ rỗng (có lock pessimistic + ghi nhật ký kho loại vỏ rỗng).
     * Giữ lại cho tương thích; tự sinh idempotency key và ghi MANUAL.
     */
    Inventory increaseEmptyQuantity(String containerType, Integer quantity, String note);

    /**
     * Cộng tồn vỏ rỗng kèm chứng từ + idempotency (ghi InventoryTransaction với emptyShell=true).
     */
    InventoryTransaction increaseEmptyQuantity(
        String containerType,
        Integer quantity,
        InventoryTransactionType transactionType,
        InventoryReferenceType referenceType,
        String referenceId,
        String idempotencyKey,
        String note,
        UUID userId
    );

    /**
     * Trừ tồn vỏ rỗng (có lock pessimistic + ghi nhật ký kho loại vỏ rỗng).
     * Giữ lại cho tương thích; tự sinh idempotency key và ghi MANUAL.
     */
    Inventory decreaseEmptyQuantity(String containerType, Integer quantity, String note);

    /**
     * Trừ tồn vỏ rỗng kèm chứng từ + idempotency (ghi InventoryTransaction với emptyShell=true).
     */
    InventoryTransaction decreaseEmptyQuantity(
        String containerType,
        Integer quantity,
        InventoryTransactionType transactionType,
        InventoryReferenceType referenceType,
        String referenceId,
        String idempotencyKey,
        String note,
        UUID userId
    );

    /**
     * Đặt lại tồn vỏ rỗng theo số kiểm kê thực tế (có lock pessimistic + ghi nhật ký).
     */
    Inventory adjustEmptyQuantity(String containerType, Integer newQuantity, String reason);

    /**
     * Đặt lại tồn vỏ rỗng kèm chứng từ + idempotency (ghi InventoryTransaction với emptyShell=true).
     */
    InventoryTransaction adjustEmptyQuantity(
        String containerType,
        Integer newQuantity,
        String reason,
        InventoryReferenceType referenceType,
        String referenceId,
        String idempotencyKey,
        UUID userId
    );

    /**
     * Lấy tồn kho theo loại bình
     */
    Inventory getByContainerType(String containerType);

    /**
     * Lấy lịch sử giao dịch theo loại bình
     */
    List<InventoryTransaction> getHistory(String containerType, int limit);

    /**
     * Verify tính toàn vẹn dữ liệu: tồn hiện tại = tồn đầu + sum(IN) - sum(OUT)
     */
    boolean verifyIntegrity(String containerType);
}
