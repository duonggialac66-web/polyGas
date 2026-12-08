package poly.duantn.service;

import poly.duantn.dto.*;

import java.util.List;
import java.util.UUID;

/**
 * Service quản lý Cấu hình hoa hồng, Công thức lương SpEL, Tính lương tháng và Chốt kỳ lương
 */
public interface SalaryService {

    // ===== Cấu hình hoa hồng theo loại bình =====
    List<SalaryConfigResponse> getAllConfigs();

    SalaryConfigResponse saveConfig(SalaryConfigRequest request);

    // ===== Công thức lương SpEL =====
    List<SalaryFormulaResponse> getAllFormulas();

    SalaryFormulaResponse saveFormula(SalaryFormulaRequest request);

    /**
     * Kiểm tra cú pháp và biến hợp lệ của biểu thức SpEL
     */
    void validateFormulaExpression(String formulaExpression);

    /**
     * Đánh giá biểu thức SpEL với 5 biến chuẩn:
     * #baseSalary, #workDays, #commissionTotal, #overtime, #bonus
     */
    double evaluateFormula(
            String formulaExpression,
            double baseSalary,
            double workDays,
            double commissionTotal,
            double overtime,
            double bonus
    );

    // ===== Biến số tháng & Bảng lương =====
    SalaryBreakdownResponse saveMonthlyInput(SalaryInputRequest request);

    SalaryMonthlyPayrollResponse getMonthlyPayroll(String month);

    SalaryMonthlyPayrollResponse calculateMonthlyPayroll(String month, UUID formulaId);

    SalaryMonthlyPayrollResponse finalizeMonthlyPayroll(String month, UUID formulaId, String currentUsername);

    // ===== Hoa hồng cá nhân của nhân viên =====
    SalaryMyCommissionResponse getMyCommission(String month, String currentUsername);
}
