package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.CancelExpenseRequest;
import poly.duantn.dto.ExpenseRequest;
import poly.duantn.dto.ExpenseResponse;
import poly.duantn.entity.Expense;
import poly.duantn.entity.ExpenseCategory;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.ExpenseStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.ExpenseCategoryRepository;
import poly.duantn.repository.ExpenseRepository;
import poly.duantn.repository.UserRepository;
import poly.duantn.service.AuthorizationService;
import poly.duantn.service.ExpenseService;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExpenseServiceImpl implements ExpenseService {

    /** Các vai trò được xem/sửa/hủy mọi khoản chi phí theo nghiệp vụ hiện có. */
    private static final Set<String> FULL_ACCESS_ROLES = Set.of("OWNER", "ADMIN", "ACCOUNTANT");
    private static final int MAX_DESCRIPTION_LENGTH = 500;
    private static final int MAX_NOTES_LENGTH = 2000;
    private static final int MAX_RECEIPT_URL_LENGTH = 500;
    private static final int MAX_CANCEL_REASON_LENGTH = 500;

    private final ExpenseRepository expenseRepository;
    private final ExpenseCategoryRepository expenseCategoryRepository;
    private final UserRepository userRepository;
    private final AuthorizationService authorizationService;

    @Override
    @Transactional
    public ExpenseResponse createExpense(ExpenseRequest request, String username) {
        User creator = resolveCurrentUser(username);
        boolean fullAccess = isFullAccess(creator);
        validateExpenseRequest(request);
        ExpenseCategory category = resolveCategory(request.getCategoryId());

        LocalDate date = request.getExpenseDate() != null ? request.getExpenseDate() : LocalDate.now();

        Expense expense = Expense.builder()
                .employee(creator)
                .category(category)
                .status(ExpenseStatus.ACTIVE)
                .expenseDate(date)
                .description(request.getDescription().trim())
                .amount(request.getAmount())
                .notes(normalizeOptionalText(request.getNotes()))
                .receiptImageUrl(normalizeOptionalText(request.getReceiptImageUrl()))
                .build();

        Expense saved = expenseRepository.save(expense);
        log.info("Recorded expense id={}, employeeId={}, categoryId={}, amount={}, date={}",
                saved.getId(), creator.getId(), category.getId(), saved.getAmount(), saved.getExpenseDate());

        return mapToResponse(saved, creator, fullAccess);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ExpenseResponse> getExpenses(LocalDate date, UUID employeeId, boolean includeCancelled, String username) {
        User actor = resolveCurrentUser(username);
        boolean fullAccess = isFullAccess(actor);
        LocalDate targetDate = date != null ? date : LocalDate.now();

        // Vai trò không có quyền quản lý toàn bộ không được phép truy vấn chi phí của nhân viên khác
        if (!fullAccess && employeeId != null && !employeeId.equals(actor.getId())) {
            throw new AccessDeniedException("Bạn chỉ được xem chi phí của chính mình");
        }
        UUID effectiveEmployeeId = fullAccess ? employeeId : actor.getId();
        if (effectiveEmployeeId != null && !userRepository.existsById(effectiveEmployeeId)) {
            throw new ResourceNotFoundException("User (Nhân viên)", "id", effectiveEmployeeId);
        }

        List<Expense> expenses;
        if (effectiveEmployeeId != null) {
            expenses = includeCancelled
                    ? expenseRepository.findByEmployeeIdAndExpenseDateOrderByCreatedAtDesc(effectiveEmployeeId, targetDate)
                    : expenseRepository.findActiveByEmployeeIdAndExpenseDate(effectiveEmployeeId, targetDate);
        } else {
            expenses = includeCancelled
                    ? expenseRepository.findByExpenseDateOrderByCreatedAtDesc(targetDate)
                    : expenseRepository.findActiveByExpenseDate(targetDate);
        }

        return expenses.stream()
                .map(e -> mapToResponse(e, actor, fullAccess))
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public ExpenseResponse updateExpense(UUID id, ExpenseRequest request, String username) {
        User actor = resolveCurrentUser(username);
        boolean fullAccess = isFullAccess(actor);

        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khoản chi phí", "id", id));

        ensureCanModify(expense, actor, fullAccess);

        if (expense.getStatus() == ExpenseStatus.CANCELLED) {
            throw new BadRequestException("Không thể sửa khoản chi phí đã hủy");
        }

        validateExpenseRequest(request);
        ExpenseCategory category = resolveCategory(request.getCategoryId());

        expense.setCategory(category);
        expense.setDescription(request.getDescription().trim());
        expense.setAmount(request.getAmount());
        if (request.getExpenseDate() != null) {
            expense.setExpenseDate(request.getExpenseDate());
        }
        expense.setNotes(normalizeOptionalText(request.getNotes()));
        expense.setReceiptImageUrl(normalizeOptionalText(request.getReceiptImageUrl()));

        Expense saved = expenseRepository.save(expense);
        log.info("Updated expense id={}, actorId={}, categoryId={}, amount={}",
                saved.getId(), actor.getId(), category.getId(), saved.getAmount());

        return mapToResponse(saved, actor, fullAccess);
    }

    @Override
    @Transactional
    public ExpenseResponse cancelExpense(UUID id, CancelExpenseRequest request, String username) {
        User actor = resolveCurrentUser(username);
        boolean fullAccess = isFullAccess(actor);

        // Không cho phép hủy nếu vai trò không thuộc nhóm quản lý chi phí (vd: SHIPPER)
        if (!fullAccess) {
            throw new AccessDeniedException("Bạn không có quyền hủy khoản chi phí");
        }

        Expense expense = expenseRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Khoản chi phí", "id", id));

        if (expense.getStatus() == ExpenseStatus.CANCELLED) {
            throw new BadRequestException("Khoản chi phí đã được hủy trước đó");
        }

        String reason = request != null && request.getReason() != null ? request.getReason().trim() : "";
        if (reason.isEmpty()) {
            throw new BadRequestException("Vui lòng nhập lý do hủy khoản chi phí");
        }
        if (reason.length() > MAX_CANCEL_REASON_LENGTH) {
            throw new BadRequestException("Lý do hủy không được vượt quá " + MAX_CANCEL_REASON_LENGTH + " ký tự");
        }

        expense.setStatus(ExpenseStatus.CANCELLED);
        expense.setCancelReason(reason);
        expense.setCancelledBy(actor);
        expense.setCancelledAt(LocalDateTime.now());

        Expense saved = expenseRepository.save(expense);
        log.info("Cancelled expense id={}, actorId={}, reason={}", saved.getId(), actor.getId(), reason);

        return mapToResponse(saved, actor, fullAccess);
    }

    private User resolveCurrentUser(String username) {
        if (username == null || username.isBlank()) {
            throw new AccessDeniedException("Không xác định được tài khoản đang đăng nhập");
        }
        return userRepository.findByUsername(username.trim())
                .orElseThrow(() -> new BadRequestException("Không tìm thấy tài khoản '" + username + "'"));
    }

    private boolean isFullAccess(User user) {
        Set<String> roleCodes = authorizationService.getRoleCodes(user.getId());
        if (roleCodes == null || roleCodes.isEmpty()) {
            return false;
        }
        return roleCodes.stream().anyMatch(FULL_ACCESS_ROLES::contains);
    }

    private void ensureCanModify(Expense expense, User actor, boolean fullAccess) {
        if (fullAccess) {
            return;
        }
        boolean owner = expense.getEmployee() != null
                && actor.getId() != null
                && actor.getId().equals(expense.getEmployee().getId());
        if (!owner) {
            throw new AccessDeniedException("Bạn chỉ được sửa khoản chi phí do chính mình tạo");
        }
    }

    private void validateExpenseRequest(ExpenseRequest request) {
        if (request == null) {
            throw new BadRequestException("Dữ liệu chi phí không được để trống");
        }
        if (request.getCategoryId() == null) {
            throw new BadRequestException("Vui lòng chọn loại chi phí");
        }
        if (request.getAmount() == null || !Double.isFinite(request.getAmount()) || request.getAmount() <= 0) {
            throw new BadRequestException("Số tiền chi phí phải lớn hơn 0");
        }
        if (request.getDescription() == null || request.getDescription().trim().isEmpty()) {
            throw new BadRequestException("Mô tả chi phí không được để trống");
        }
        if (request.getDescription().trim().length() > MAX_DESCRIPTION_LENGTH) {
            throw new BadRequestException("Mô tả chi phí không được vượt quá " + MAX_DESCRIPTION_LENGTH + " ký tự");
        }
        if (request.getNotes() != null && request.getNotes().length() > MAX_NOTES_LENGTH) {
            throw new BadRequestException("Ghi chú không được vượt quá " + MAX_NOTES_LENGTH + " ký tự");
        }
        if (request.getReceiptImageUrl() != null && request.getReceiptImageUrl().length() > MAX_RECEIPT_URL_LENGTH) {
            throw new BadRequestException("Đường dẫn ảnh chứng từ không được vượt quá " + MAX_RECEIPT_URL_LENGTH + " ký tự");
        }
    }

    private ExpenseCategory resolveCategory(UUID categoryId) {
        if (categoryId == null) {
            throw new BadRequestException("Vui lòng chọn loại chi phí");
        }
        return expenseCategoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResourceNotFoundException("Loại chi phí", "id", categoryId));
    }

    private String normalizeOptionalText(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private ExpenseResponse mapToResponse(Expense expense, User actor, boolean fullAccess) {
        boolean cancelled = expense.getStatus() == ExpenseStatus.CANCELLED;
        boolean owner = actor != null
                && expense.getEmployee() != null
                && actor.getId() != null
                && actor.getId().equals(expense.getEmployee().getId());

        return ExpenseResponse.builder()
                .id(expense.getId())
                .employeeId(expense.getEmployee() != null ? expense.getEmployee().getId() : null)
                .employeeName(expense.getEmployee() != null ? expense.getEmployee().getName() : null)
                .categoryId(expense.getCategory() != null ? expense.getCategory().getId() : null)
                .categoryName(expense.getCategory() != null ? expense.getCategory().getName() : null)
                .expenseDate(expense.getExpenseDate())
                .description(expense.getDescription())
                .amount(expense.getAmount())
                .notes(expense.getNotes())
                .receiptImageUrl(expense.getReceiptImageUrl())
                .status(cancelled ? ExpenseStatus.CANCELLED.name() : ExpenseStatus.ACTIVE.name())
                .cancelReason(expense.getCancelReason())
                .cancelledById(expense.getCancelledBy() != null ? expense.getCancelledBy().getId() : null)
                .cancelledByName(expense.getCancelledBy() != null ? expense.getCancelledBy().getName() : null)
                .cancelledAt(expense.getCancelledAt())
                .canEdit(!cancelled && (fullAccess || owner))
                .canCancel(!cancelled && fullAccess)
                .createdAt(expense.getCreatedAt())
                .updatedAt(expense.getUpdatedAt())
                .build();
    }
}
