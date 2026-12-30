package poly.duantn.service;

import poly.duantn.dto.CancelExpenseRequest;
import poly.duantn.dto.ExpenseRequest;
import poly.duantn.dto.ExpenseResponse;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public interface ExpenseService {

    /**
     * Ghi nhận chi phí phát sinh trong ngày cho chính tài khoản đang đăng nhập.
     */
    ExpenseResponse createExpense(ExpenseRequest request, String username);

    /**
     * Xem danh sách chi phí theo ngày.
     * - OWNER/ADMIN/ACCOUNTANT: xem toàn bộ (có thể lọc theo employeeId).
     * - Vai trò khác (SHIPPER...): chỉ xem chi phí của chính mình.
     */
    List<ExpenseResponse> getExpenses(LocalDate date, UUID employeeId, boolean includeCancelled, String username);

    /**
     * Sửa khoản chi phí đang có hiệu lực.
     * - OWNER/ADMIN/ACCOUNTANT: sửa mọi khoản.
     * - SHIPPER: chỉ sửa khoản do chính mình tạo.
     */
    ExpenseResponse updateExpense(UUID id, ExpenseRequest request, String username);

    /**
     * Hủy khoản chi phí (soft-cancel, lưu vết kế toán).
     * Chỉ OWNER/ADMIN/ACCOUNTANT được phép hủy.
     */
    ExpenseResponse cancelExpense(UUID id, CancelExpenseRequest request, String username);
}
