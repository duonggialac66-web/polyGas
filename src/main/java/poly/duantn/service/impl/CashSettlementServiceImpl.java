package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.dto.CloseShiftRequest;
import poly.duantn.dto.ShiftDataResponse;
import poly.duantn.entity.CashSettlement;
import poly.duantn.entity.DeliveryReport;
import poly.duantn.entity.Expense;
import poly.duantn.entity.MonthlySalaryInput;
import poly.duantn.entity.Payment;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.PaymentCollectionStatus;
import poly.duantn.entity.enums.PaymentMethod;
import poly.duantn.entity.enums.SettlementStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.CashSettlementRepository;
import poly.duantn.repository.DeliveryReportRepository;
import poly.duantn.repository.ExpenseRepository;
import poly.duantn.repository.MonthlySalaryInputRepository;
import poly.duantn.repository.PaymentRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.CashSettlementService;
import poly.duantn.service.RevenueSummaryService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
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
    private final DeliveryReportRepository deliveryReportRepository;
    private final ExpenseRepository expenseRepository;
    private final MonthlySalaryInputRepository monthlySalaryInputRepository;
    private final RevenueSummaryService revenueSummaryService;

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

        List<Payment> payments = paymentRepository.findUnreconciledByShipperId(shipperId).stream()
                .filter(p -> p.getMethod() == null || p.getMethod() == PaymentMethod.CASH)
                .toList();
        if (payments.isEmpty()) {
            throw new BadRequestException("Shipper không có khoản thu tiền mặt nào chưa đối soát");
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

        // Thiếu tiền (nộp < phải nộp) → khấu trừ phần thiếu vào lương tháng tương ứng của nhân viên
        Double diff = saved.getDifference();
        if (diff != null && diff < 0 && saved.getShipper() != null && saved.getSettlementDate() != null) {
            double shortfall = Math.abs(diff);
            String month = YearMonth.from(saved.getSettlementDate()).toString();
            User employee = saved.getShipper();
            MonthlySalaryInput input = monthlySalaryInputRepository
                    .findByEmployeeIdAndMonth(employee.getId(), month)
                    .orElseGet(() -> MonthlySalaryInput.builder()
                            .employee(employee)
                            .month(month)
                            .build());
            double current = input.getDeduction() != null ? input.getDeduction() : 0.0;
            input.setDeduction(current + shortfall);
            monthlySalaryInputRepository.save(input);
            log.info("[Settlement] Phiếu {} thiếu {} đ → khấu trừ vào lương tháng {} của {} (tổng khấu trừ: {} đ)",
                    settlementId, shortfall, month, employee.getUsername(), input.getDeduction());
        }

        // BUG-SHP-02: Chỉ ghi nhận doanh thu khi phiếu đã được admin xác nhận (CONFIRMED),
        // tránh cộng trùng nếu phiếu bị reject rồi shipper chốt lại.
        if (saved.getShipper() != null && saved.getSettlementDate() != null) {
            BigDecimal cashRevenue = saved.getTotalCollected() != null
                    ? BigDecimal.valueOf(saved.getTotalCollected())
                    : BigDecimal.valueOf(saved.getCollectedAmount() != null ? saved.getCollectedAmount() : 0.0);
            BigDecimal expenses = saved.getTotalExpenses() != null
                    ? BigDecimal.valueOf(saved.getTotalExpenses())
                    : BigDecimal.ZERO;
            int deliveryCount = saved.getDeliveryCount() != null ? saved.getDeliveryCount() : payments.size();
            try {
                revenueSummaryService.recordCashSettlementRevenue(
                        saved.getSettlementDate(),
                        saved.getShipper(),
                        cashRevenue,
                        expenses,
                        saved.getId(),
                        deliveryCount
                );
                log.info("[Settlement] Đã ghi nhận doanh thu cho phiếu đã duyệt {}", saved.getId());
            } catch (Exception e) {
                log.error("[Settlement] Lỗi khi ghi nhận doanh thu cho phiếu {}: {}", saved.getId(), e.getMessage(), e);
            }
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
        CashSettlement settlement = cashSettlementRepository.findById(settlementId)
                .orElseThrow(() -> new ResourceNotFoundException("Phiếu đối soát", "id", settlementId));
        User scopedShipper = resolveScopedShipperOrNull();
        if (scopedShipper != null && (settlement.getShipper() == null
                || !scopedShipper.getId().equals(settlement.getShipper().getId()))) {
            throw new AccessDeniedException("Bạn chỉ được xem phiếu đối soát của chính mình");
        }
        return settlement;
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
        User scopedShipper = resolveScopedShipperOrNull();
        if (scopedShipper != null) {
            result = result.stream()
                    .filter(s -> s.getShipper() != null && scopedShipper.getId().equals(s.getShipper().getId()))
                    .toList();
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

    // ============= Chốt ca nhân viên mới =============

    @Override
    @Transactional(readOnly = true)
    public ShiftDataResponse getShiftData(UUID employeeId, LocalDate settlementDate) {
        User scopedShipper = resolveScopedShipperOrNull();
        if (scopedShipper != null && !scopedShipper.getId().equals(employeeId)) {
            throw new AccessDeniedException("Bạn chỉ được xem dữ liệu ca giao hàng của chính mình");
        }
        User employee = userRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "id", employeeId));

        LocalDate date = settlementDate != null ? settlementDate : LocalDate.now();

        // Lấy danh sách delivery reports và expenses
        List<DeliveryReport> deliveries = deliveryReportRepository.findByEmployeeIdAndReportDate(employeeId, date);
        List<Expense> expenses = expenseRepository.findActiveByEmployeeIdAndExpenseDate(employeeId, date);

        // Tính tổng số đơn giao, tiền mặt thực thu (phải nộp), chuyển khoản (đối chiếu) và tổng chi
        int deliveryCount = deliveries.size();
        BigDecimal totalCollected = BigDecimal.valueOf(deliveries.stream()
                .mapToDouble(DeliveryReport::resolveCashReceived)
                .sum());
        BigDecimal totalTransfer = BigDecimal.valueOf(deliveries.stream()
                .mapToDouble(DeliveryReport::resolveTransferReceived)
                .sum());
        BigDecimal totalExpenses = BigDecimal.valueOf(expenses.stream()
                .mapToDouble(e -> e.getAmount() != null ? e.getAmount() : 0.0)
                .sum());
        BigDecimal expectedAmount = totalCollected.subtract(totalExpenses);

        List<ShiftDataResponse.DeliveryItem> deliveryItems = deliveries.stream()
                .map(d -> ShiftDataResponse.DeliveryItem.builder()
                        .deliveryReportId(d.getId())
                        .containerType(d.getInventory() != null ? d.getInventory().getContainerType() : null)
                        .quantity(d.getQuantity())
                        .unitPrice(toMoney(d.getUnitPrice()))
                        .total(toMoney(d.getTotal()))
                        .amountCollected(toMoney(d.getActualReceived()))
                        .cashCollected(toMoney(d.resolveCashReceived()))
                        .transferCollected(toMoney(d.resolveTransferReceived()))
                        .customerName(d.getCustomerName())
                        .build())
                .toList();

        List<ShiftDataResponse.ExpenseItem> expenseItems = expenses.stream()
                .map(e -> ShiftDataResponse.ExpenseItem.builder()
                        .expenseId(e.getId())
                        .description(e.getDescription())
                        .amount(toMoney(e.getAmount()))
                        .build())
                .toList();

        return ShiftDataResponse.builder()
                .employeeId(employeeId)
                .employeeName(employee.getName())
                .employeeUsername(employee.getUsername())
                .settlementDate(date)
                .deliveryCount(deliveryCount)
                .totalCollected(totalCollected)
                .totalTransfer(totalTransfer)
                .deliveries(deliveryItems)
                .totalExpenses(totalExpenses)
                .expenses(expenseItems)
                .expectedAmount(expectedAmount)
                .build();
    }

    private BigDecimal toMoney(Double value) {
        return BigDecimal.valueOf(value != null ? value : 0.0);
    }

    @Override
    @Transactional
    public CashSettlement closeShift(CloseShiftRequest request, String username) {
        UUID employeeId = request.getEmployeeId();
        User scopedShipper = resolveScopedShipperOrNull();
        if (scopedShipper != null && !scopedShipper.getId().equals(employeeId)) {
            throw new AccessDeniedException("Bạn chỉ được chốt ca giao hàng cho chính mình");
        }
        LocalDate settlementDate = request.getSettlementDate() != null ? request.getSettlementDate() : LocalDate.now();
        Double actualSubmitted = request.getSubmittedAmount() != null ? request.getSubmittedAmount().doubleValue() : null;

        if (actualSubmitted == null || actualSubmitted < 0) {
            throw new BadRequestException("Số tiền thực nộp không hợp lệ");
        }

        User employee = userRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "id", employeeId));

        // Kiểm tra xem đã có phiếu chốt ca chưa
        cashSettlementRepository.findByShipperIdAndDate(employeeId, settlementDate).ifPresent(existing -> {
            if (existing.getStatus() != SettlementStatus.REJECTED) {
                throw new BadRequestException(
                        "Nhân viên đã có phiếu chốt ca ngày " + settlementDate + " ở trạng thái "
                                + existing.getStatus().getLabel());
            }
        });

        // Lấy shift data
        ShiftDataResponse shiftData = getShiftData(employeeId, settlementDate);

        // Tạo phiếu chốt ca
        BigDecimal expAmt = shiftData.getExpectedAmount() != null ? shiftData.getExpectedAmount() : BigDecimal.ZERO;
        BigDecimal subAmt = request.getSubmittedAmount();
        CashSettlement settlement = CashSettlement.builder()
                .shipper(employee) // Reusing shipper field for employee
                .settlementDate(settlementDate)
                .deliveryCount(shiftData.getDeliveryCount())
                .totalCollected(shiftData.getTotalCollected() != null ? shiftData.getTotalCollected().doubleValue() : 0.0)
                .totalTransfer(shiftData.getTotalTransfer() != null ? shiftData.getTotalTransfer().doubleValue() : 0.0)
                .totalExpenses(shiftData.getTotalExpenses() != null ? shiftData.getTotalExpenses().doubleValue() : 0.0)
                .expectedAmount(expAmt.doubleValue())
                .submittedAmount(subAmt.doubleValue())
                .difference(subAmt.subtract(expAmt).doubleValue())
                .status(SettlementStatus.PENDING_CONFIRM) // Chờ admin/kế toán kiểm đếm & xác nhận
                .note(request.getNotes())
                .build();

        CashSettlement saved = cashSettlementRepository.save(settlement);

        log.info("[Shift Close] Chốt ca {} ngày {} - {} đơn, tiền mặt {} đ, CK {} đ, chi {} đ, nộp {} đ, chênh {} đ",
                employee.getUsername(), settlementDate, shiftData.getDeliveryCount(),
                shiftData.getTotalCollected(), shiftData.getTotalTransfer(), shiftData.getTotalExpenses(),
                actualSubmitted, settlement.getDifference());

        return saved;
    }

    private User resolveScopedShipperOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            return null;
        }
        boolean canManageAllCod = auth.getAuthorities().stream().anyMatch(a -> {
            String code = a.getAuthority();
            return "ROLE_OWNER".equals(code)
                    || "ROLE_ADMIN".equals(code)
                    || "ROLE_ACCOUNTANT".equals(code)
                    || PermissionCode.COD_RECONCILE.authority().equals(code)
                    || PermissionCode.COD_SETTLEMENT_CONFIRM.authority().equals(code);
        });
        if (canManageAllCod) {
            return null;
        }
        return userRepository.findByUsername(auth.getName()).orElse(null);
    }
}
