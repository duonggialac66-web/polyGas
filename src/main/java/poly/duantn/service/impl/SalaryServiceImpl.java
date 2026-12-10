package poly.duantn.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.expression.EvaluationContext;
import org.springframework.expression.Expression;
import org.springframework.expression.ExpressionParser;
import org.springframework.expression.spel.standard.SpelExpressionParser;
import org.springframework.expression.spel.support.SimpleEvaluationContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.dto.*;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.exception.BadRequestException;
import poly.duantn.exception.ResourceNotFoundException;
import poly.duantn.repository.*;
import poly.duantn.service.DocumentChangeLogService;
import poly.duantn.service.SalaryService;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SalaryServiceImpl implements SalaryService {

    private static final String DEFAULT_FORMULA = "(#baseSalary / 26 * #workDays) + (#commissionTotal * #overtime) + #bonus";
    private static final Set<String> ALLOWED_VARIABLES = Set.of(
            "baseSalary", "workDays", "commissionTotal", "overtime", "bonus"
    );
    private static final Pattern VARIABLE_PATTERN = Pattern.compile("#([a-zA-Z_][a-zA-Z0-9_]*)");
    private static final ExpressionParser SPEL_PARSER = new SpelExpressionParser();

    private final SalaryConfigRepository salaryConfigRepository;
    private final SalaryFormulaRepository salaryFormulaRepository;
    private final MonthlySalaryInputRepository monthlySalaryInputRepository;
    private final InventoryRepository inventoryRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final UserRepository userRepository;
    private final DocumentChangeLogService documentChangeLogService;

    // =========================================================================
    // 1. CẤU HÌNH HOA HỒNG THEO LOẠI BÌNH
    // =========================================================================

    @Override
    public List<SalaryConfigResponse> getAllConfigs() {
        List<SalaryConfig> configs = salaryConfigRepository.findAllByOrderByInventoryContainerTypeAsc();
        Map<UUID, SalaryConfig> configByInvId = configs.stream()
                .filter(c -> c.getInventory() != null)
                .collect(Collectors.toMap(c -> c.getInventory().getId(), c -> c, (a, b) -> a));

        List<Inventory> inventories = inventoryRepository.findAll();
        inventories.sort(Comparator.comparing(Inventory::getContainerType, String.CASE_INSENSITIVE_ORDER));

        List<SalaryConfigResponse> result = new ArrayList<>();
        for (Inventory inv : inventories) {
            SalaryConfig cfg = configByInvId.get(inv.getId());
            if (cfg != null) {
                result.add(SalaryConfigResponse.fromEntity(cfg));
            } else {
                result.add(SalaryConfigResponse.fromUnconfiguredInventory(inv));
            }
        }
        return result;
    }

    @Override
    @Transactional
    public SalaryConfigResponse saveConfig(SalaryConfigRequest request) {
        Inventory inventory = inventoryRepository.findById(request.getInventoryId())
                .orElseThrow(() -> new ResourceNotFoundException("Loại bình gas", "id", request.getInventoryId()));

        SalaryConfig config = salaryConfigRepository.findByInventoryId(inventory.getId())
                .orElseGet(() -> SalaryConfig.builder().inventory(inventory).build());

        config.setCommissionPerUnit(request.getCommissionPerUnit());
        config.setMilestoneBonusThreshold(request.getMilestoneBonusThreshold());
        config.setMilestoneBonusAmount(
                request.getMilestoneBonusThreshold() != null && request.getMilestoneBonusAmount() != null
                        ? request.getMilestoneBonusAmount()
                        : null
        );

        SalaryConfig saved = salaryConfigRepository.save(config);
        log.info("Đã lưu cấu hình hoa hồng cho '{}': {} đ/bình (mốc: {} -> {})",
                inventory.getContainerType(),
                saved.getCommissionPerUnit(),
                saved.getMilestoneBonusThreshold(),
                saved.getMilestoneBonusAmount());
        return SalaryConfigResponse.fromEntity(saved);
    }

    // =========================================================================
    // 2. CÔNG THỨC LƯƠNG SPEL
    // =========================================================================

    @Override
    public List<SalaryFormulaResponse> getAllFormulas() {
        return salaryFormulaRepository.findByOrderByEffectiveDateDesc().stream()
                .map(SalaryFormulaResponse::fromEntity)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public SalaryFormulaResponse saveFormula(SalaryFormulaRequest request) {
        String expression = request.getFormulaExpression() != null ? request.getFormulaExpression().trim() : "";
        validateFormulaExpression(expression);

        SalaryFormula formula;
        if (request.getId() != null) {
            formula = salaryFormulaRepository.findById(request.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Công thức lương", "id", request.getId()));
        } else {
            formula = new SalaryFormula();
        }

        boolean activate = request.getIsActive() == null || request.getIsActive();
        if (activate) {
            List<SalaryFormula> existing = salaryFormulaRepository.findAll();
            for (SalaryFormula f : existing) {
                if (!f.getId().equals(formula.getId()) && Boolean.TRUE.equals(f.getIsActive())) {
                    f.setIsActive(false);
                    salaryFormulaRepository.save(f);
                }
            }
        }

        formula.setName(request.getName().trim());
        formula.setFormulaExpression(expression);
        formula.setIsActive(activate);
        formula.setEffectiveDate(request.getEffectiveDate() != null ? request.getEffectiveDate() : LocalDate.now());
        formula.setDescription(request.getDescription() != null ? request.getDescription().trim() : null);

        SalaryFormula saved = salaryFormulaRepository.save(formula);
        log.info("Đã lưu công thức lương SpEL '{}': {} (active={})",
                saved.getName(), saved.getFormulaExpression(), saved.getIsActive());
        return SalaryFormulaResponse.fromEntity(saved);
    }

    @Override
    public void validateFormulaExpression(String formulaExpression) {
        if (formulaExpression == null || formulaExpression.isBlank()) {
            throw new BadRequestException("Biểu thức công thức lương không được để trống");
        }
        String trimmed = formulaExpression.trim();
        if (trimmed.contains("T(") || trimmed.contains("new ") || trimmed.contains("@")) {
            throw new BadRequestException("Công thức lương chứa cú pháp không được phép vì lý do bảo mật");
        }

        Matcher matcher = VARIABLE_PATTERN.matcher(trimmed);
        while (matcher.find()) {
            String varName = matcher.group(1);
            if (!ALLOWED_VARIABLES.contains(varName)) {
                throw new BadRequestException(
                        "Biến '#" + varName + "' không hợp lệ. Chỉ cho phép: #baseSalary, #workDays, #commissionTotal, #overtime, #bonus"
                );
            }
        }

        // Thử chạy thử với bộ số liệu mẫu để chắc chắn biểu thức hợp lệ về mặt toán học
        evaluateFormula(trimmed, 7_000_000.0, 26.0, 1_500_000.0, 1.0, 0.0);
    }

    @Override
    public double evaluateFormula(
            String formulaExpression,
            double baseSalary,
            double workDays,
            double commissionTotal,
            double overtime,
            double bonus
    ) {
        if (formulaExpression == null || formulaExpression.isBlank()) {
            throw new BadRequestException("Công thức lương SpEL không được để trống");
        }

        String trimmed = formulaExpression.trim();
        Matcher matcher = VARIABLE_PATTERN.matcher(trimmed);
        while (matcher.find()) {
            String varName = matcher.group(1);
            if (!ALLOWED_VARIABLES.contains(varName)) {
                throw new BadRequestException(
                        "Biến '#" + varName + "' không được hỗ trợ trong công thức lương"
                );
            }
        }

        try {
            Expression exp = SPEL_PARSER.parseExpression(trimmed);
            EvaluationContext context = SimpleEvaluationContext.forReadOnlyDataBinding().build();
            context.setVariable("baseSalary", baseSalary);
            context.setVariable("workDays", workDays);
            context.setVariable("commissionTotal", commissionTotal);
            context.setVariable("overtime", overtime);
            context.setVariable("bonus", bonus);

            Object value = exp.getValue(context);
            if (!(value instanceof Number num)) {
                throw new BadRequestException("Công thức lương phải trả về giá trị số");
            }
            double result = num.doubleValue();
            if (Double.isNaN(result) || Double.isInfinite(result)) {
                throw new BadRequestException("Công thức lương cho kết quả không xác định (lỗi chia cho 0 hoặc NaN)");
            }
            return Math.round(result * 100.0) / 100.0;
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Công thức lương SpEL không hợp lệ: " + ex.getMessage());
        }
    }

    // =========================================================================
    // 3. NHẬP BIẾN SỐ & TÍNH LƯƠNG / CHỐT KỲ LƯƠNG THÁNG
    // =========================================================================

    @Override
    @Transactional
    public SalaryBreakdownResponse saveMonthlyInput(SalaryInputRequest request) {
        String month = normalizeMonth(request.getMonth());
        if (monthlySalaryInputRepository.existsByMonthAndIsFinalizedTrue(month)) {
            throw new BadRequestException("Kỳ lương tháng " + month + " đã được chốt, không thể chỉnh sửa biến số!");
        }

        User employee = userRepository.findById(request.getEmployeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "id", request.getEmployeeId()));
        if (employee.getRole() == Role.CUSTOMER) {
            throw new BadRequestException("Không thể nhập bảng lương cho tài khoản khách hàng");
        }

        SalaryFormula activeFormula = resolveFormula(null);
        MonthlySalaryInput input = monthlySalaryInputRepository
                .findByEmployeeIdAndMonth(employee.getId(), month)
                .orElseGet(() -> MonthlySalaryInput.builder()
                        .employee(employee)
                        .month(month)
                        .build());

        if (Boolean.TRUE.equals(input.getIsFinalized())) {
            throw new BadRequestException("Bảng lương của nhân viên trong tháng " + month + " đã được chốt!");
        }

        input.setWorkDays(request.getWorkDays());
        input.setOvertime(request.getOvertime());
        input.setBonus(request.getBonus());
        input.setSalaryFormula(activeFormula);

        YearMonth ym = YearMonth.parse(month);
        List<CustomerOrderEntity> orders = loadCompletedOrders(employee.getId(), ym);
        Map<UUID, SalaryConfig> configMap = loadConfigMap();

        CommissionCalculation comm = computeCommission(orders, configMap);
        double baseSalary = employee.getBaseSalary() != null ? employee.getBaseSalary() : 0.0;
        double calculated = evaluateFormula(
                activeFormula.getFormulaExpression(),
                baseSalary,
                input.getWorkDays(),
                comm.commissionTotal(),
                input.getOvertime(),
                input.getBonus()
        );

        input.setCommissionTotal(comm.commissionTotal());
        input.setCalculatedSalary(calculated);
        MonthlySalaryInput saved = monthlySalaryInputRepository.save(input);

        return buildBreakdownResponse(employee, saved, activeFormula, comm);
    }

    @Override
    public SalaryMonthlyPayrollResponse getMonthlyPayroll(String month) {
        String targetMonth = normalizeMonth(month);
        return buildPayrollInternal(targetMonth, null, false, false, null);
    }

    @Override
    @Transactional
    public SalaryMonthlyPayrollResponse calculateMonthlyPayroll(String month, UUID formulaId) {
        String targetMonth = normalizeMonth(month);
        if (monthlySalaryInputRepository.existsByMonthAndIsFinalizedTrue(targetMonth)) {
            throw new BadRequestException("Kỳ lương tháng " + targetMonth + " đã được chốt, không thể tính lại!");
        }
        return buildPayrollInternal(targetMonth, formulaId, true, false, null);
    }

    @Override
    @Transactional
    public SalaryMonthlyPayrollResponse finalizeMonthlyPayroll(String month, UUID formulaId, String currentUsername) {
        String targetMonth = normalizeMonth(month);
        if (monthlySalaryInputRepository.existsByMonthAndIsFinalizedTrue(targetMonth)) {
            throw new BadRequestException("Kỳ lương tháng " + targetMonth + " đã được chốt trước đó, không thể chốt lại!");
        }

        SalaryMonthlyPayrollResponse payroll = buildPayrollInternal(targetMonth, formulaId, true, true, currentUsername);

        recordFinalizeAuditLog(targetMonth, payroll, currentUsername);
        log.info("Đã chốt khóa kỳ lương tháng {} bởi {} ({} nhân viên, tổng quỹ: {})",
                targetMonth, currentUsername, payroll.getEmployeeCount(), payroll.getTotalPayroll());
        return payroll;
    }

    // =========================================================================
    // 4. HOA HỒNG CÁ NHÂN CHO SHIPPER / NHÂN VIÊN (T4.4)
    // =========================================================================

    @Override
    public SalaryMyCommissionResponse getMyCommission(String month, String currentUsername) {
        if (currentUsername == null || currentUsername.isBlank()) {
            throw new BadRequestException("Không xác định được tài khoản đang đăng nhập");
        }
        User employee = userRepository.findByUsername(currentUsername.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Nhân viên", "username", currentUsername));

        String targetMonth = normalizeMonth(month);
        YearMonth ym = YearMonth.parse(targetMonth);

        List<CustomerOrderEntity> orders = loadCompletedOrders(employee.getId(), ym);
        Map<UUID, SalaryConfig> configMap = loadConfigMap();
        CommissionCalculation comm = computeCommission(orders, configMap);

        MonthlySalaryInput savedInput = monthlySalaryInputRepository
                .findByEmployeeIdAndMonth(employee.getId(), targetMonth)
                .orElse(null);

        boolean isFinalized = savedInput != null && Boolean.TRUE.equals(savedInput.getIsFinalized());
        SalaryFormula formula = (savedInput != null && savedInput.getSalaryFormula() != null)
                ? savedInput.getSalaryFormula()
                : resolveFormula(null);

        double baseSalary = employee.getBaseSalary() != null ? employee.getBaseSalary() : 0.0;
        double workDays = savedInput != null && savedInput.getWorkDays() != null ? savedInput.getWorkDays() : 26.0;
        double overtime = savedInput != null && savedInput.getOvertime() != null ? savedInput.getOvertime() : 1.0;
        double bonus = savedInput != null && savedInput.getBonus() != null ? savedInput.getBonus() : 0.0;

        double commissionTotal = isFinalized && savedInput.getCommissionTotal() != null
                ? savedInput.getCommissionTotal()
                : comm.commissionTotal();

        double salary = isFinalized && savedInput.getCalculatedSalary() != null
                ? savedInput.getCalculatedSalary()
                : evaluateFormula(formula.getFormulaExpression(), baseSalary, workDays, commissionTotal, overtime, bonus);

        return SalaryMyCommissionResponse.builder()
                .employeeId(employee.getId())
                .employeeName(employee.getName())
                .employeeUsername(employee.getUsername())
                .month(targetMonth)
                .isFinalized(isFinalized)
                .statusLabel(isFinalized ? "Đã chốt" : "Tạm tính")
                .finalizedAt(savedInput != null ? savedInput.getFinalizedAt() : null)
                .totalCylinders(comm.totalCylinders())
                .commissionTotal(commissionTotal)
                .baseSalary(baseSalary)
                .workDays(workDays)
                .overtime(overtime)
                .bonus(bonus)
                .estimatedSalary(salary)
                .formulaExpression(formula.getFormulaExpression())
                .items(comm.items())
                .build();
    }

    // =========================================================================
    // HELPER NỘI BỘ
    // =========================================================================

    private SalaryMonthlyPayrollResponse buildPayrollInternal(
            String month,
            UUID formulaId,
            boolean persist,
            boolean finalize,
            String actorUsername
    ) {
        YearMonth ym = YearMonth.parse(month);
        LocalDate startDate = ym.atDay(1);
        LocalDate endDate = ym.atEndOfMonth();

        List<MonthlySalaryInput> existingInputs = monthlySalaryInputRepository.findByMonth(month);
        Map<UUID, MonthlySalaryInput> inputByEmpId = existingInputs.stream()
                .filter(i -> i.getEmployee() != null)
                .collect(Collectors.toMap(i -> i.getEmployee().getId(), i -> i, (a, b) -> a));

        boolean alreadyFinalized = existingInputs.stream()
                .anyMatch(i -> Boolean.TRUE.equals(i.getIsFinalized()));

        SalaryFormula formula;
        if (alreadyFinalized && !persist) {
            formula = existingInputs.stream()
                    .map(MonthlySalaryInput::getSalaryFormula)
                    .filter(Objects::nonNull)
                    .findFirst()
                    .orElseGet(() -> resolveFormula(null));
        } else {
            formula = resolveFormula(formulaId);
        }

        // Lấy tất cả nhân sự nội bộ (ADMIN + EMPLOYEE đang ACTIVE) + nhân sự đã có bản ghi lương tháng đó
        Map<UUID, User> staffMap = new LinkedHashMap<>();
        userRepository.findAll().stream()
                .filter(u -> u.getRole() != Role.CUSTOMER && u.getStatus() == UserStatus.ACTIVE)
                .sorted(Comparator.comparing(User::getName, String.CASE_INSENSITIVE_ORDER))
                .forEach(u -> staffMap.put(u.getId(), u));
        for (MonthlySalaryInput inp : existingInputs) {
            if (inp.getEmployee() != null) {
                staffMap.putIfAbsent(inp.getEmployee().getId(), inp.getEmployee());
            }
        }

        List<CustomerOrderEntity> monthOrders = customerOrderRepository.findByStatusAndUpdatedAtBetween(
                CustomerOrderStatus.COMPLETED, startDate.atStartOfDay(), endDate.atTime(23, 59, 59));
        Map<UUID, List<CustomerOrderEntity>> ordersByEmpId = monthOrders.stream()
                .filter(o -> o.getAssignedEmployee() != null)
                .collect(Collectors.groupingBy(o -> o.getAssignedEmployee().getId()));

        Map<UUID, SalaryConfig> configMap = loadConfigMap();
        LocalDateTime finalizeTime = finalize ? LocalDateTime.now() : null;
        List<MonthlySalaryInput> toSave = new ArrayList<>();
        List<SalaryBreakdownResponse> breakdowns = new ArrayList<>();

        for (User employee : staffMap.values()) {
            MonthlySalaryInput existing = inputByEmpId.get(employee.getId());
            List<CustomerOrderEntity> empOrders = ordersByEmpId.getOrDefault(employee.getId(), Collections.emptyList());
            CommissionCalculation comm = computeCommission(empOrders, configMap);

            double baseSalary = employee.getBaseSalary() != null ? employee.getBaseSalary() : 0.0;
            double workDays = existing != null && existing.getWorkDays() != null ? existing.getWorkDays() : 26.0;
            double overtime = existing != null && existing.getOvertime() != null ? existing.getOvertime() : 1.0;
            double bonus = existing != null && existing.getBonus() != null ? existing.getBonus() : 0.0;

            boolean rowFinalized = existing != null && Boolean.TRUE.equals(existing.getIsFinalized());
            double commissionTotal;
            double calculatedSalary;

            if (rowFinalized && !persist) {
                commissionTotal = existing.getCommissionTotal() != null ? existing.getCommissionTotal() : comm.commissionTotal();
                calculatedSalary = existing.getCalculatedSalary() != null ? existing.getCalculatedSalary() : 0.0;
            } else {
                commissionTotal = comm.commissionTotal();
                calculatedSalary = evaluateFormula(
                        formula.getFormulaExpression(),
                        baseSalary,
                        workDays,
                        commissionTotal,
                        overtime,
                        bonus
                );
            }

            MonthlySalaryInput record = existing != null ? existing : MonthlySalaryInput.builder()
                    .employee(employee)
                    .month(month)
                    .build();

            if (persist) {
                record.setSalaryFormula(formula);
                record.setWorkDays(workDays);
                record.setOvertime(overtime);
                record.setBonus(bonus);
                record.setCommissionTotal(commissionTotal);
                record.setCalculatedSalary(calculatedSalary);
                if (finalize) {
                    record.setIsFinalized(true);
                    record.setFinalizedAt(finalizeTime);
                    record.setFinalizedBy(actorUsername);
                }
                toSave.add(record);
            } else {
                // Preview record values
                record.setWorkDays(workDays);
                record.setOvertime(overtime);
                record.setBonus(bonus);
                record.setCommissionTotal(commissionTotal);
                record.setCalculatedSalary(calculatedSalary);
                if (record.getSalaryFormula() == null) {
                    record.setSalaryFormula(formula);
                }
            }

            breakdowns.add(buildBreakdownResponse(employee, record, formula, comm));
        }

        if (persist && !toSave.isEmpty()) {
            List<MonthlySalaryInput> savedList = monthlySalaryInputRepository.saveAll(toSave);
            Map<UUID, MonthlySalaryInput> savedByEmp = savedList.stream()
                    .collect(Collectors.toMap(i -> i.getEmployee().getId(), i -> i, (a, b) -> a));
            for (SalaryBreakdownResponse row : breakdowns) {
                MonthlySalaryInput saved = savedByEmp.get(row.getEmployeeId());
                if (saved != null) {
                    row.setId(saved.getId());
                    row.setUpdatedAt(saved.getUpdatedAt());
                }
            }
        }

        LocalDateTime periodFinalizedAt = breakdowns.stream()
                .map(SalaryBreakdownResponse::getFinalizedAt)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        String periodFinalizedBy = breakdowns.stream()
                .map(SalaryBreakdownResponse::getFinalizedBy)
                .filter(Objects::nonNull)
                .findFirst()
                .orElse(null);
        boolean periodFinalized = finalize || alreadyFinalized;

        double totalBase = breakdowns.stream().mapToDouble(b -> b.getBaseSalary() != null ? b.getBaseSalary() : 0.0).sum();
        double totalComm = breakdowns.stream().mapToDouble(b -> b.getCommissionTotal() != null ? b.getCommissionTotal() : 0.0).sum();
        double totalBonus = breakdowns.stream().mapToDouble(b -> b.getBonus() != null ? b.getBonus() : 0.0).sum();
        double totalPayroll = breakdowns.stream().mapToDouble(b -> b.getCalculatedSalary() != null ? b.getCalculatedSalary() : 0.0).sum();

        return SalaryMonthlyPayrollResponse.builder()
                .month(month)
                .isFinalized(periodFinalized)
                .finalizedAt(periodFinalizedAt)
                .finalizedBy(periodFinalizedBy)
                .formulaId(formula.getId())
                .formulaName(formula.getName())
                .formulaExpression(formula.getFormulaExpression())
                .employeeCount(breakdowns.size())
                .totalBaseSalary(totalBase)
                .totalCommission(totalComm)
                .totalBonus(totalBonus)
                .totalPayroll(totalPayroll)
                .employees(breakdowns)
                .build();
    }

    private SalaryBreakdownResponse buildBreakdownResponse(
            User employee,
            MonthlySalaryInput input,
            SalaryFormula formula,
            CommissionCalculation comm
    ) {
        return SalaryBreakdownResponse.builder()
                .id(input.getId())
                .employeeId(employee.getId())
                .employeeName(employee.getName())
                .employeeUsername(employee.getUsername())
                .employeeRole(employee.getRole() != null ? employee.getRole().name() : null)
                .month(input.getMonth())
                .baseSalary(employee.getBaseSalary() != null ? employee.getBaseSalary() : 0.0)
                .workDays(input.getWorkDays())
                .overtime(input.getOvertime())
                .bonus(input.getBonus())
                .totalCylindersDelivered(comm.totalCylinders())
                .commissionTotal(input.getCommissionTotal())
                .commissionDetails(comm.items())
                .calculatedSalary(input.getCalculatedSalary())
                .formulaId(formula != null ? formula.getId() : null)
                .formulaName(formula != null ? formula.getName() : null)
                .formulaExpression(formula != null ? formula.getFormulaExpression() : null)
                .isFinalized(Boolean.TRUE.equals(input.getIsFinalized()))
                .finalizedAt(input.getFinalizedAt())
                .finalizedBy(input.getFinalizedBy())
                .updatedAt(input.getUpdatedAt())
                .build();
    }

    /**
     * Đơn đặt gas đã giao thành công trong tháng của một nhân viên — nguồn tính hoa hồng.
     * Mốc thời gian dùng updatedAt (lần cập nhật cuối = thời điểm chốt đơn COMPLETED).
     */
    private List<CustomerOrderEntity> loadCompletedOrders(UUID employeeId, YearMonth ym) {
        return customerOrderRepository.findByAssignedEmployeeIdAndStatusAndUpdatedAtBetween(
                employeeId,
                CustomerOrderStatus.COMPLETED,
                ym.atDay(1).atStartOfDay(),
                ym.atEndOfMonth().atTime(23, 59, 59)
        );
    }

    private CommissionCalculation computeCommission(
            List<CustomerOrderEntity> orders,
            Map<UUID, SalaryConfig> configByInventoryId
    ) {
        if (orders == null || orders.isEmpty()) {
            return new CommissionCalculation(0, 0.0, Collections.emptyList());
        }

        Map<UUID, Integer> qtyByInv = new LinkedHashMap<>();
        Map<UUID, Inventory> invById = new LinkedHashMap<>();

        for (CustomerOrderEntity order : orders) {
            if (order.getItems() == null) {
                continue;
            }
            for (CustomerOrderItemEntity item : order.getItems()) {
                if (item.getInventory() == null) {
                    continue;
                }
                UUID invId = item.getInventory().getId();
                int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                if (qty <= 0) {
                    continue;
                }
                qtyByInv.merge(invId, qty, Integer::sum);
                invById.putIfAbsent(invId, item.getInventory());
            }
        }

        List<SalaryCommissionItemResponse> items = new ArrayList<>();
        int totalCylinders = 0;
        double totalCommission = 0.0;

        for (Map.Entry<UUID, Integer> entry : qtyByInv.entrySet()) {
            UUID invId = entry.getKey();
            int qty = entry.getValue();
            Inventory inv = invById.get(invId);
            SalaryConfig cfg = configByInventoryId.get(invId);

            double perUnit = (cfg != null && cfg.getCommissionPerUnit() != null) ? cfg.getCommissionPerUnit() : 0.0;
            double unitTotal = qty * perUnit;
            Integer threshold = cfg != null ? cfg.getMilestoneBonusThreshold() : null;
            Double milestoneAmount = cfg != null ? cfg.getMilestoneBonusAmount() : null;
            boolean achieved = threshold != null && threshold > 0
                    && milestoneAmount != null && milestoneAmount > 0
                    && qty >= threshold;
            double itemCommission = unitTotal + (achieved ? milestoneAmount : 0.0);

            totalCylinders += qty;
            totalCommission += itemCommission;

            items.add(SalaryCommissionItemResponse.builder()
                    .inventoryId(invId)
                    .containerType(inv != null ? inv.getContainerType() : "Không xác định")
                    .quantity(qty)
                    .commissionPerUnit(perUnit)
                    .unitCommissionTotal(unitTotal)
                    .milestoneBonusThreshold(threshold)
                    .milestoneBonusAmount(milestoneAmount)
                    .milestoneAchieved(achieved)
                    .totalCommission(itemCommission)
                    .build());
        }

        return new CommissionCalculation(totalCylinders, totalCommission, items);
    }

    private Map<UUID, SalaryConfig> loadConfigMap() {
        List<SalaryConfig> configs = salaryConfigRepository.findAllByOrderByInventoryContainerTypeAsc();
        Map<UUID, SalaryConfig> map = new HashMap<>();
        for (SalaryConfig c : configs) {
            if (c.getInventory() != null) {
                map.put(c.getInventory().getId(), c);
            }
        }
        return map;
    }

    private SalaryFormula resolveFormula(UUID formulaId) {
        if (formulaId != null) {
            return salaryFormulaRepository.findById(formulaId)
                    .orElseThrow(() -> new ResourceNotFoundException("Công thức lương", "id", formulaId));
        }
        return salaryFormulaRepository.findFirstByIsActiveTrueOrderByEffectiveDateDesc()
                .orElseGet(() -> SalaryFormula.builder()
                        .name("Công thức mặc định PolyGas")
                        .formulaExpression(DEFAULT_FORMULA)
                        .isActive(true)
                        .effectiveDate(LocalDate.now())
                        .build());
    }

    private String normalizeMonth(String month) {
        if (month == null || month.isBlank()) {
            return YearMonth.now().toString();
        }
        String trimmed = month.trim();
        try {
            YearMonth parsed = YearMonth.parse(trimmed);
            return parsed.toString();
        } catch (DateTimeParseException ex) {
            throw new BadRequestException("Tháng lương '" + month + "' không hợp lệ, yêu cầu định dạng YYYY-MM (VD: 2026-11)");
        }
    }

    private void recordFinalizeAuditLog(String month, SalaryMonthlyPayrollResponse payroll, String username) {
        if (documentChangeLogService == null || username == null || username.isBlank()) {
            return;
        }
        try {
            UUID docId = UUID.nameUUIDFromBytes(("SALARY_" + month).getBytes(StandardCharsets.UTF_8));
            Map<String, Object> summary = new LinkedHashMap<>();
            summary.put("month", month);
            summary.put("employeeCount", payroll.getEmployeeCount());
            summary.put("totalPayroll", payroll.getTotalPayroll());
            summary.put("formulaExpression", payroll.getFormulaExpression());

            documentChangeLogService.logChange(
                    username,
                    "SALARY_PERIOD",
                    docId,
                    "PAYROLL-" + month,
                    "FINALIZE",
                    "Chốt khóa kỳ lương tháng " + month,
                    null,
                    summary
            );
        } catch (Exception ex) {
            log.warn("Không thể ghi nhật ký chốt lương tháng {}: {}", month, ex.getMessage());
        }
    }

    private record CommissionCalculation(
            int totalCylinders,
            double commissionTotal,
            List<SalaryCommissionItemResponse> items
    ) {
    }
}
