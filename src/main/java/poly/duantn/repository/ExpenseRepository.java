package poly.duantn.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import poly.duantn.entity.Expense;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Repository
public interface ExpenseRepository extends JpaRepository<Expense, UUID> {

    /**
     * Lấy danh sách các khoản chi của nhân viên trong ngày (tối ưu qua Index IX_Expenses_Employee_Date)
     */
    List<Expense> findByEmployeeIdAndExpenseDate(UUID employeeId, LocalDate expenseDate);

    /**
     * Lấy danh sách chi phí của nhân viên trong khoảng thời gian
     */
    List<Expense> findByEmployeeIdAndExpenseDateBetween(UUID employeeId, LocalDate startDate, LocalDate endDate);

    /**
     * Lọc toàn bộ chi phí phát sinh của toàn công ty theo khoảng thời gian
     */
    List<Expense> findByExpenseDateBetween(LocalDate startDate, LocalDate endDate);

    /**
     * Tính tổng chi phí hợp lệ của nhân viên trong ngày (loại bỏ khoản đã hủy, phục vụ đối soát tiền nộp cuối ca)
     */
    @Query("SELECT COALESCE(SUM(e.amount), 0.0) FROM Expense e " +
           "WHERE e.employee.id = :employeeId AND e.expenseDate = :expenseDate " +
           "AND (e.status IS NULL OR e.status <> poly.duantn.entity.enums.ExpenseStatus.CANCELLED)")
    Double sumAmountByEmployeeAndDate(@Param("employeeId") UUID employeeId,
                                      @Param("expenseDate") LocalDate expenseDate);

    /**
     * Tất cả chi phí hợp lệ (không gồm đã hủy) theo ngày.
     */
    @Query("SELECT e FROM Expense e WHERE e.expenseDate = :expenseDate " +
           "AND (e.status IS NULL OR e.status <> poly.duantn.entity.enums.ExpenseStatus.CANCELLED) " +
           "ORDER BY e.createdAt DESC, e.id DESC")
    List<Expense> findActiveByExpenseDate(@Param("expenseDate") LocalDate expenseDate);

    /**
     * Tất cả chi phí (gồm cả đã hủy) theo ngày.
     */
    @Query("SELECT e FROM Expense e WHERE e.expenseDate = :expenseDate " +
           "ORDER BY e.createdAt DESC, e.id DESC")
    List<Expense> findByExpenseDateOrderByCreatedAtDesc(@Param("expenseDate") LocalDate expenseDate);

    /**
     * Chi phí hợp lệ của một nhân viên trong ngày.
     */
    @Query("SELECT e FROM Expense e WHERE e.employee.id = :employeeId AND e.expenseDate = :expenseDate " +
           "AND (e.status IS NULL OR e.status <> poly.duantn.entity.enums.ExpenseStatus.CANCELLED) " +
           "ORDER BY e.createdAt DESC, e.id DESC")
    List<Expense> findActiveByEmployeeIdAndExpenseDate(@Param("employeeId") UUID employeeId,
                                                       @Param("expenseDate") LocalDate expenseDate);

    /**
     * Chi phí (gồm cả đã hủy) của một nhân viên trong ngày.
     */
    @Query("SELECT e FROM Expense e WHERE e.employee.id = :employeeId AND e.expenseDate = :expenseDate " +
           "ORDER BY e.createdAt DESC, e.id DESC")
    List<Expense> findByEmployeeIdAndExpenseDateOrderByCreatedAtDesc(@Param("employeeId") UUID employeeId,
                                                                     @Param("expenseDate") LocalDate expenseDate);
}

