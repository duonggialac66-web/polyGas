package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
import poly.duantn.service.SalaryService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller quản lý Lương, Cấu hình Hoa Hồng & Công Thức SpEL (/api/v1/salary)
 */
@RestController
@RequestMapping("/api/v1/salary")
@RequiredArgsConstructor
@Slf4j
public class SalaryController {

    private final SalaryService salaryService;

    // =========================================================================
    // 1. CẤU HÌNH HOA HỒNG THEO LOẠI BÌNH (ADMIN)
    // =========================================================================

    @GetMapping("/configs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SalaryConfigResponse>>> getConfigs() {
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.getAllConfigs(),
                "Lấy danh sách cấu hình hoa hồng thành công"
        ));
    }

    @PutMapping("/configs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SalaryConfigResponse>> upsertConfig(
            @Valid @RequestBody SalaryConfigRequest request
    ) {
        log.info("API PUT /api/v1/salary/configs - inventoryId={}", request.getInventoryId());
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.saveConfig(request),
                "Cập nhật cấu hình hoa hồng thành công"
        ));
    }

    // =========================================================================
    // 2. CÔNG THỨC LƯƠNG SPEL (CHỈ ADMIN)
    // =========================================================================

    @GetMapping("/formulas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<List<SalaryFormulaResponse>>> getFormulas() {
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.getAllFormulas(),
                "Lấy danh sách công thức lương thành công"
        ));
    }

    @PutMapping("/formulas")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SalaryFormulaResponse>> saveFormula(
            @Valid @RequestBody SalaryFormulaRequest request
    ) {
        log.info("API PUT /api/v1/salary/formulas - name={}, active={}", request.getName(), request.getIsActive());
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.saveFormula(request),
                "Lưu công thức tính lương thành công"
        ));
    }

    // =========================================================================
    // 3. NHẬP BIẾN SỐ THÁNG & TÍNH / CHỐT BẢNG LƯƠNG (ADMIN)
    // =========================================================================

    @GetMapping("/payroll")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SalaryMonthlyPayrollResponse>> getMonthlyPayroll(
            @RequestParam(required = false) String month
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.getMonthlyPayroll(month),
                "Lấy bảng lương tháng thành công"
        ));
    }

    @PostMapping("/inputs")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SalaryBreakdownResponse>> saveMonthlyInput(
            @Valid @RequestBody SalaryInputRequest request
    ) {
        log.info("API POST /api/v1/salary/inputs - employeeId={}, month={}", request.getEmployeeId(), request.getMonth());
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.saveMonthlyInput(request),
                "Cập nhật ngày công & thưởng thành công"
        ));
    }

    @PostMapping("/calculate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SalaryMonthlyPayrollResponse>> calculatePayroll(
            @RequestParam(required = false) String month,
            @Valid @RequestBody(required = false) SalaryCalculateRequest request
    ) {
        String targetMonth = (request != null && request.getMonth() != null && !request.getMonth().isBlank())
                ? request.getMonth()
                : month;
        UUID formulaId = request != null ? request.getFormulaId() : null;
        log.info("API POST /api/v1/salary/calculate - month={}, formulaId={}", targetMonth, formulaId);
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.calculateMonthlyPayroll(targetMonth, formulaId),
                "Tính bảng lương tháng thành công"
        ));
    }

    @PostMapping("/finalize")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<SalaryMonthlyPayrollResponse>> finalizePayroll(
            @RequestParam(required = false) String month,
            @Valid @RequestBody(required = false) SalaryCalculateRequest request,
            Authentication authentication
    ) {
        String targetMonth = (request != null && request.getMonth() != null && !request.getMonth().isBlank())
                ? request.getMonth()
                : month;
        UUID formulaId = request != null ? request.getFormulaId() : null;
        String username = authentication != null ? authentication.getName() : null;
        log.info("API POST /api/v1/salary/finalize - month={}, by={}", targetMonth, username);
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.finalizeMonthlyPayroll(targetMonth, formulaId, username),
                "Chốt khóa kỳ lương thành công"
        ));
    }

    // =========================================================================
    // 4. HOA HỒNG CÁ NHÂN CHO NHÂN VIÊN / SHIPPER (T4.4)
    // =========================================================================

    @GetMapping("/my-commission")
    @PreAuthorize("hasAnyRole('ADMIN', 'EMPLOYEE')")
    public ResponseEntity<ApiResponse<SalaryMyCommissionResponse>> getMyCommission(
            @RequestParam(required = false) String month,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.getMyCommission(month, username),
                "Lấy thông tin hoa hồng tháng thành công"
        ));
    }
}
