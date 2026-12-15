package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.Payment;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PaymentCollectionStatus;
import poly.duantn.entity.enums.SettlementStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CashSettlementRepository;
import poly.duantn.repository.PaymentRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.CashSettlementService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/**
 * Phase 3 - P3-2: Đối soát ca thu tiền COD của shipper.
 *
 * <p>COD shipper đang giữ ({@code COLLECTED_BY_SHIPPER}/{@code SUBMITTED})
 * được gom vào phiếu đối soát. Chênh lệch âm/dương đều được lưu vết,
 * không xóa giao dịch.</p>
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class CashSettlementServiceImpl implements CashSettlementService {

    private final CashSettlementRepository cashSettlementRepository;
    private final PaymentRepository paymentRepository;
    private final UserRepository userRepository;

    @Override
    @Transactional
    public CashSettlement createSettlement(UUID shipperId, LocalDate settlementDate, String note, String username) {
        User shipper = userRepository.findById(shipperId)
                .orElseThrow(() -> new ResourceNotFoundException("Shipper", "id", shipperId));

        LocalDate date = settlementDate != null ? settlementDate : LocalDate.now();
        cashSettlementRepository.findByShipperIdAndDate(shipperId, date).ifPresent(existing -> {
            if (existing.getStatus() != SettlementStatus.REJECTED) {
                throw new BadRequestException(
                        "Shipper đã có phiếu đối soát ngày " + date + " ở trạng thái "
                                + existing.getStatus().getLabel());
            }
        });

        List<Payment> payments = paymentRepository.findUnreconciledByShipperId(shipperId);
        if (payments.isEmpty()) {
            throw new BadRequestException("Shipper không có khoản thu nào chưa đối soát");
        }

        double expected = payments.stream()
                .mapToDouble(p -> p.getAmount() != null ? p.getAmount() : 0.0)
                .sum();

        CashSettlement settlement = CashSettlement.builder()
                .shipper(shipper)
                .settlementDate(date)
                .expectedAmount(expected)
                .collectedAmount(expected)
                .submittedAmount(0.0)
                .difference(-expected)
                .status(SettlementStatus.OPEN)
                .note(note)
                .build();

        CashSettlement saved = cashSettlementRepository.save(settlement);

        for (Payment payment : payments) {
            payment.setSettlement(saved);
            paymentRepository.save(payment);
            saved.getPayments().add(payment);
        }

        log.info("[Settlement] Mở phiếu đối soát {} cho {} ngày {}: dự kiến {} đ ({} giao dịch)",
                saved.getId(), shipper.getUsername(), date, expected, payments.size());
        return saved;
    }

    @Override
    @Transactional
    public CashSettlement reconcile(UUID settlementId, Double actualAmount, String reason, String username) {
        CashSettlement settlement = getById(settlementId);
        if (settlement.getStatus() != SettlementStatus.OPEN) {
            throw new BadRequestException("Chỉ phiếu đang mở mới được đối soát");
        }
        if (actualAmount == null || actualAmount < 0) {
            throw new BadRequestException("Số tiền thực nộp không hợp lệ");
        }

        settlement.setSubmittedAmount(actualAmount);
        settlement.recalculateDifference();
        settlement.setStatus(SettlementStatus.PENDING_CONFIRM);

        if (reason != null && !reason.isBlank()) {
            settlement.setNote(appendNote(settlement.getNote(), reason.trim()));
        }

        CashSettlement saved = cashSettlementRepository.save(settlement);
        log.info("[Settlement] Đối soát {}: nộp {} đ, chênh lệch {} đ",
                settlementId, actualAmount, saved.getDifference());
        return saved;
    }

    @Override
    @Transactional
    public CashSettlement confirm(UUID settlementId, String username) {
        CashSettlement settlement = getById(settlementId);
        if (settlement.getStatus() != SettlementStatus.PENDING_CONFIRM) {
            throw new BadRequestException("Chỉ phiếu chờ xác nhận mới được xác nhận");
        }

        User confirmer = resolveUser(username);
        settlement.setStatus(SettlementStatus.CONFIRMED);
        settlement.setConfirmedBy(confirmer);
        settlement.setConfirmedAt(LocalDateTime.now());
        CashSettlement saved = cashSettlementRepository.save(settlement);

        List<Payment> payments = paymentRepository.findBySettlementId(settlementId);
        for (Payment payment : payments) {
            payment.setCollectionStatus(PaymentCollectionStatus.RECONCILED);
            paymentRepository.save(payment);
        }

        log.info("[Settlement] Xác nhận phiếu {} bởi {}, {} giao dịch đã đối soát",
                settlementId, username, payments.size());
        return saved;
    }

    @Override
    @Transactional
    public CashSettlement reject(UUID settlementId, String reason, String username) {
        CashSettlement settlement = getById(settlementId);
        if (settlement.getStatus() != SettlementStatus.PENDING_CONFIRM) {
            throw new BadRequestException("Chỉ phiếu chờ xác nhận mới được từ chối");
        }

        settlement.setStatus(SettlementStatus.REJECTED);
        settlement.setNote(appendNote(settlement.getNote(),
                (reason != null && !reason.isBlank() ? "Từ chối: " + reason.trim() : "Từ chối đối soát")));
        CashSettlement saved = cashSettlementRepository.save(settlement);

        // Trả các giao dịch về trạng thái chưa đối soát để lập phiếu mới
        List<Payment> payments = paymentRepository.findBySettlementId(settlementId);
        for (Payment payment : payments) {
            payment.setSettlement(null);
            paymentRepository.save(payment);
        }

        log.info("[Settlement] Từ chối phiếu {} bởi {}, {} giao dịch được mở lại",
                settlementId, username, payments.size());
        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public CashSettlement getById(UUID settlementId) {
        return cashSettlementRepository.findById(settlementId)
                .orElseThrow(() -> new ResourceNotFoundException("Phiếu đối soát", "id", settlementId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CashSettlement> search(SettlementStatus status, LocalDate fromDate, LocalDate toDate) {
        List<CashSettlement> result;
        if (fromDate != null && toDate != null) {
            result = cashSettlementRepository.findBySettlementDateBetween(fromDate, toDate);
        } else if (status != null) {
            result = cashSettlementRepository.findByStatus(status);
        } else {
            result = cashSettlementRepository.findAll();
        }
        if (status != null) {
            result = result.stream().filter(s -> s.getStatus() == status).toList();
        }
        return result;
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
