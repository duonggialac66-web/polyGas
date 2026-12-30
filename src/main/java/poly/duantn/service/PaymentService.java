package poly.duantn.service;

import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Payment;
import poly.duantn.entity.enums.PaymentMethod;

import java.util.List;
import java.util.UUID;

/**
 * Phase 3 - P3-2: Quản lý thu tiền COD và nộp quỹ.
 */
public interface PaymentService {

    /**
     * Ghi nhận shipper đã thu tiền của một đơn hàng.
     * Bắt buộc có idempotencyKey để chống tạo trùng.
     */
    Payment recordCollection(UUID orderId, Double amount, PaymentMethod method,
                             String referenceNumber, String note, String username,
                             String idempotencyKey);

    /**
     * Ghi nhận thanh toán cho phiếu giao gas trực tiếp (không có CustomerOrderEntity).
     * Bắt buộc có idempotencyKey để chống tạo trùng.
     */
    Payment recordDeliveryReportCollection(DeliveryReport deliveryReport, Double amount, PaymentMethod method,
                                           String referenceNumber, String note, String username,
                                           String idempotencyKey);

    /**
     * Shipper nộp tiền về quỹ. Chuyển trạng thái COLLECTED_BY_SHIPPER → SUBMITTED.
     */
    Payment submitToFund(UUID paymentId, Double submittedAmount, String username);

    List<Payment> getByOrder(UUID orderId);

    List<Payment> getUnreconciledByShipper(UUID shipperId);

    List<Payment> getBySettlement(UUID settlementId);
}
