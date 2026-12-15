package poly.duantn.service;

import poly.duantn.entity.CylinderDebt;
import poly.duantn.entity.CylinderTransaction;
import poly.duantn.entity.enums.CylinderCondition;
import poly.duantn.entity.enums.CylinderTransactionType;

import java.util.List;
import java.util.UUID;

/**
 * Phase 4 - P4-2: Nghiệp vụ vỏ bình và công nợ vỏ của khách hàng.
 *
 * <p>Công nợ vỏ = tổng giao ra − tổng thu về (không trộn với công nợ tiền).
 * Mọi điều chỉnh đều ghi bút toán, không xóa lịch sử.</p>
 */
public interface CylinderService {

    /**
     * Ghi nhận giao bình đầy cho khách (phát sinh nghĩa vụ trả vỏ).
     */
    CylinderTransaction recordGiveOut(UUID customerId,
                                      UUID orderId,
                                      UUID inventoryId,
                                      String cylinderType,
                                      Integer quantity,
                                      Double amount,
                                      String username,
                                      String idempotencyKey);

    /**
     * Ghi nhận thu vỏ về từ khách.
     */
    CylinderTransaction recordReturn(UUID customerId,
                                     UUID orderId,
                                     UUID inventoryId,
                                     String cylinderType,
                                     CylinderCondition condition,
                                     Integer quantity,
                                     Double amount,
                                     String username,
                                     String idempotencyKey);

    /**
     * Tính lại số dư công nợ vỏ của một (khách hàng, loại bình) từ lịch sử giao dịch.
     */
    CylinderDebt syncDebt(UUID customerId, String cylinderType);

    /**
     * Đối chiếu công nợ vỏ thực tế với sổ sách; chênh lệch ghi bằng bút toán ADJUST.
     */
    CylinderDebt reconcile(UUID customerId,
                           String cylinderType,
                           Integer actualQuantity,
                           String reason,
                           String username);

    List<CylinderDebt> getDebts(UUID customerId);

    List<CylinderTransaction> getTransactions(UUID customerId, CylinderTransactionType type);

    /**
     * Backfill công nợ vỏ từ lịch sử {@code DeliveryReport}.
     */
    int backfillFromDeliveryReports();

    /**
     * Ghi bút toán điều chỉnh công nợ vỏ (dùng nội bộ cho reconcile/backfill).
     */
    CylinderTransaction recordAdjustment(UUID customerId,
                                         String cylinderType,
                                         Integer delta,
                                         String reason,
                                         String username);
}
