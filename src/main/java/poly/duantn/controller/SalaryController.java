package poly.duantn.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import poly.duantn.dto.*;
import poly.duantn.entity.enums.PermissionCode;
import poly.duantn.security.RequirePermission;
import poly.duantn.service.SalaryService;

import java.util.List;
import java.util.UUID;

/**
 * REST Controller quáº£n lĂ½ LÆ°Æ¡ng, Cáº¥u hĂ¬nh Hoa Há»“ng & CĂ´ng Thá»©c SpEL (/api/v1/salary)
 */
@RestController
@RequestMapping("/api/v1/salary")
@RequiredArgsConstructor
@Slf4j
public class SalaryController {

    private final SalaryService salaryService;

    // =========================================================================
    // 1. Cáº¤U HĂŒNH HOA Há»’NG THEO LOáº I BĂŒNH (ADMIN)
    // =========================================================================

    @GetMapping("/configs")
    @RequirePermission(
            value = {PermissionCode.SALARY_VIEW, PermissionCode.SALARY_MANAGE},
            logical = RequirePermission.Logical.OR)
    public ResponseEntity<ApiResponse<List<SalaryConfigResponse>>> getConfigs() {
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.getAllConfigs(),
                "Láº¥y danh sĂ¡ch cáº¥u hĂ¬nh hoa há»“ng thĂ nh cĂ´ng"
        ));
    }

    @PutMapping("/configs")
    @RequirePermission(PermissionCode.SALARY_MANAGE)
    public ResponseEntity<ApiResponse<SalaryConfigResponse>> upsertConfig(
            @Valid @RequestBody SalaryConfigRequest request
    ) {
        log.info("API PUT /api/v1/salary/configs - inventoryId={}", request.getInventoryId());
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.saveConfig(request),
                "Cáº­p nháº­t cáº¥u hĂ¬nh hoa há»“ng thĂ nh cĂ´ng"
        ));
    }

    // =========================================================================
    // 2. CĂ”NG THá»¨C LÆ¯Æ NG SPEL (CHá»ˆ ADMIN)
    // =========================================================================

    @GetMapping("/formulas")
    @RequirePermission(
            value = {PermissionCode.SALARY_VIEW, PermissionCode.SALARY_MANAGE},
            logical = RequirePermission.Logical.OR)
    public ResponseEntity<ApiResponse<List<SalaryFormulaResponse>>> getFormulas() {
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.getAllFormulas(),
                "Láº¥y danh sĂ¡ch cĂ´ng thá»©c lÆ°Æ¡ng thĂ nh cĂ´ng"
        ));
    }

    @PutMapping("/formulas")
    @RequirePermission(PermissionCode.SALARY_MANAGE)
    public ResponseEntity<ApiResponse<SalaryFormulaResponse>> saveFormula(
            @Valid @RequestBody SalaryFormulaRequest request
    ) {
        log.info("API PUT /api/v1/salary/formulas - name={}, active={}", request.getName(), request.getIsActive());
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.saveFormula(request),
                "LÆ°u cĂ´ng thá»©c tĂ­nh lÆ°Æ¡ng thĂ nh cĂ´ng"
        ));
    }

    // =========================================================================
    // 3. NHáº¬P BIáº¾N Sá» THĂNG & TĂNH / CHá»T Báº¢NG LÆ¯Æ NG (ADMIN)
    // =========================================================================

    @GetMapping("/payroll")
    @RequirePermission(
            value = {PermissionCode.SALARY_VIEW, PermissionCode.SALARY_MANAGE},
            logical = RequirePermission.Logical.OR)
    public ResponseEntity<ApiResponse<SalaryMonthlyPayrollResponse>> getMonthlyPayroll(
            @RequestParam(required = false) String month
    ) {
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.getMonthlyPayroll(month),
                "Láº¥y báº£ng lÆ°Æ¡ng thĂ¡ng thĂ nh cĂ´ng"
        ));
    }

    @PostMapping("/inputs")
    @RequirePermission(PermissionCode.SALARY_MANAGE)
    public ResponseEntity<ApiResponse<SalaryBreakdownResponse>> saveMonthlyInput(
            @Valid @RequestBody SalaryInputRequest request
    ) {
        log.info("API POST /api/v1/salary/inputs - employeeId={}, month={}", request.getEmployeeId(), request.getMonth());
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.saveMonthlyInput(request),
                "Cáº­p nháº­t ngĂ y cĂ´ng & thÆ°á»Ÿng thĂ nh cĂ´ng"
        ));
    }

    @PostMapping("/calculate")
    @RequirePermission(PermissionCode.SALARY_MANAGE)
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
                "TĂ­nh báº£ng lÆ°Æ¡ng thĂ¡ng thĂ nh cĂ´ng"
        ));
    }

    @PostMapping("/finalize")
    @RequirePermission(PermissionCode.SALARY_MANAGE)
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
                "Chá»‘t khĂ³a ká»³ lÆ°Æ¡ng thĂ nh cĂ´ng"
        ));
    }

    // =========================================================================
    // 4. HOA Há»’NG CĂ NHĂ‚N CHO NHĂ‚N VIĂN / SHIPPER (T4.4)
    // =========================================================================

    @GetMapping("/my-commission")
    @RequirePermission(PermissionCode.SALARY_VIEW)
    public ResponseEntity<ApiResponse<SalaryMyCommissionResponse>> getMyCommission(
            @RequestParam(required = false) String month,
            Authentication authentication
    ) {
        String username = authentication != null ? authentication.getName() : null;
        return ResponseEntity.ok(ApiResponse.ok(
                salaryService.getMyCommission(month, username),
                "Láº¥y thĂ´ng tin hoa há»“ng thĂ¡ng thĂ nh cĂ´ng"
        ));
    }
}
