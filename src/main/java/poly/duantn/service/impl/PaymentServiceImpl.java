package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.CustomerOrderEntity;
import poly.duantn.entity.Payment;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PaymentCollectionStatus;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CustomerOrderRepository;
import poly.duantn.repository.PaymentRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.PaymentService;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Phase 3 - P3-2: Ghi nhận tiền COD shipper đã thu và nộp quỹ.
 *
 * <p>Nguyên tắc: không xóa giao dịch đã ghi; sai thì tạo bút toán đảo
 * (BR-018). Mọi giao dịch đều có {@code idempotencyKey} để chống tạo trùng.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentServiceImpl implements PaymentService {

    private final PaymentRepository paymentRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public Payment recordCollection(UUID orderId, Double amount, PaymentMethod method,
                                    String referenceNumber, String note, String username,
                                    String idempotencyKey) {
        if (orderId == null) {
            throw new BadRequestException("Vui lòng chọn đơn hàng cần ghi nhận thanh toán");
        }
        if (amount == null || amount <= 0) {
            throw new BadRequestException("Số tiền thu phải lớn hơn 0");
        }

        String key = (idempotencyKey != null && !idempotencyKey.isBlank())
                ? idempotencyKey.trim()
                : "PAYMENT:ORDER:" + orderId + ":"
                    + String.format("%.0f", amount) + ":" + System.currentTimeMillis();

        if (paymentRepository.existsByIdempotencyKey(key)) {
            log.info("[Payment] Giao dịch trùng key '{}', trả kết quả cũ", key);
            return paymentRepository.findByIdempotencyKey(key)
                    .orElseThrow(() -> new ResourceNotFoundException("Thanh toán", "idempotencyKey", key));
        }

        CustomerOrderEntity order = customerOrderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Đơn đặt hàng", "id", orderId));

        User collector = resolveUser(username);

        Payment payment = Payment.builder()
                .customerOrder(order)
                .customer(order.getCustomer())
                .amount(amount)
                .method(method != null ? method : PaymentMethod.CASH)
                .collectionStatus(PaymentCollectionStatus.COLLECTED_BY_SHIPPER)
                .collectedBy(collector)
                .collectedAt(LocalDateTime.now())
                .referenceNumber(referenceNumber)
                .note(note)
                .idempotencyKey(key)
                .build();

        Payment saved = paymentRepository.save(payment);
        log.info("[Payment] Ghi nhận thu {} đ cho đơn {} bởi {} (key={})",
                amount, order.getOrderCode(), username, key);
        return saved;
    }

    @Override
    @Transactional
    public Payment submitToFund(UUID paymentId, Double submittedAmount, String username) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Thanh toán", "id", paymentId));

        if (payment.getCollectionStatus() == PaymentCollectionStatus.RECONCILED) {
            throw new BadRequestException("Giao dịch đã đối soát, không thể nộp quỹ lại");
        }
        if (payment.getCollectionStatus() != PaymentCollectionStatus.COLLECTED_BY_SHIPPER) {
            throw new BadRequestException("Chỉ giao dịch đang do shipper giữ mới được nộp quỹ");
        }

        double collected = payment.getAmount() != null ? payment.getAmount() : 0.0;
        double submitted = submittedAmount != null ? submittedAmount : collected;
        if (submitted <= 0) {
            throw new BadRequestException("Số tiền nộp quỹ phải lớn hơn 0");
        }

        double difference = submitted - collected;
        if (difference == 0.0) {
            payment.setCollectionStatus(PaymentCollectionStatus.SUBMITTED);
        } else {
            payment.setCollectionStatus(PaymentCollectionStatus.DISCREPANCY);
            String extra = String.format("Nộp quỹ %,.0f đ, đã thu %,.0f đ (lệch %,.0f đ)",
                    submitted, collected, difference);
            payment.setNote(appendNote(payment.getNote(), extra));
            log.warn("[Payment] Lệch nộp quỹ payment {}: {}", paymentId, extra);
        }

        Payment saved = paymentRepository.save(payment);
        log.info("[Payment] {} nộp quỹ payment {}: {} đ", username, paymentId, submitted);
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> getByOrder(UUID orderId) {
        return paymentRepository.findByCustomerOrderId(orderId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> getUnreconciledByShipper(UUID shipperId) {
        return paymentRepository.findUnreconciledByShipperId(shipperId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Payment> getBySettlement(UUID settlementId) {
        return paymentRepository.findBySettlementId(settlementId);
    }

    private User resolveUser(String username) {
        if (username == null || username.isBlank()) {
            throw new BadRequestException("Không xác định được tài khoản đang đăng nhập");
        }
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new BadRequestException("Không tìm thấy tài khoản '" + username + "'"));
    }

    private String appendNote(String current, String extra) {
        if (current == null || current.isBlank()) {
            return extra;
        }
        return current + " | " + extra;
    }
}
