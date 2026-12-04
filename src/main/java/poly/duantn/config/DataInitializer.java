package poly.duantn.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.*;
import poly.duantn.util.NameHashUtil;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Lớp khởi tạo & đồng bộ dữ liệu mẫu ban đầu cho hệ thống PolyGas Enterprise
 * Hỗ trợ tự động chuyển đổi các cột VARCHAR cũ sang NVARCHAR trên SQL Server,
 * cập nhật ràng buộc CHECK / cột V3 mới và tái nạp dữ liệu tiếng Việt chuẩn có dấu.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final InventoryRepository inventoryRepository;
    private final SalaryConfigRepository salaryConfigRepository;
    private final SalaryFormulaRepository salaryFormulaRepository;
    private final CustomerRepository customerRepository;
    private final CustomerPriceRepository customerPriceRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final CustomerOrderItemRepository customerOrderItemRepository;
    private final DeliveryReportRepository deliveryReportRepository;
    private final ExpenseRepository expenseRepository;
    private final MonthlySalaryInputRepository monthlySalaryInputRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;
    private final PlatformTransactionManager transactionManager;

    @Value("${app.data.reset-on-startup:false}")
    private boolean resetOnStartup;

    @Override
    public void run(String... args) throws Exception {
        try {
            // Bước 1: Đồng bộ cột V3 & gỡ CHECK constraint cũ trên users.role (nếu bảng tạo từ bản cũ chưa có CUSTOMER)
            ensureV3SchemaAndConstraints();

            // Bước 2: Ép SQL Server chuyển đổi các cột còn là VARCHAR sang NVARCHAR
            alterColumnsToNvarchar();

            // Bước 3: Kiểm tra cờ resetOnStartup hoặc dữ liệu cũ bị lỗi font để dọn dẹp
            if (resetOnStartup || isOldDataCorrupted()) {
                log.info(">>> [PolyGas] Phát hiện dữ liệu cũ bị lỗi font hoặc cờ reset=true. Bắt đầu xóa sạch dữ liệu cũ...");
                cleanOldData();
            }

            seedUsers();
            seedInventories();
            backfillInventoryDefaultMinPrices();
            seedSalaryConfigs();
            seedSalaryFormula();
            seedCustomers();
            seedSampleCustomer();
            seedDeliveryReports();
            seedExpenses();

            log.info(">>> [PolyGas Enterprise] Hoàn tất nạp 100% dữ liệu mới tiếng Việt có dấu chuẩn NVARCHAR vào SQL Server!");
        } catch (Exception e) {
            log.error(">>> [PolyGas Enterprise] Lỗi trong quá trình khởi tạo dữ liệu: {}", e.getMessage(), e);
        }
    }

    /**
     * Đồng bộ schema nâng cấp V3 trên CSDL SQL Server đã tồn tại trước đó:
     * - Gỡ CHECK constraint cũ trên users.role (chỉ cho ADMIN/EMPLOYEE) và tạo lại cho phép cả CUSTOMER
     * - Bổ sung các cột NOT NULL mới kèm DEFAULT nếu Hibernate trước đó bỏ qua trên bảng đã có dữ liệu
     */
    private void ensureV3SchemaAndConstraints() {
        try {
            List<String> roleConstraints = jdbcTemplate.queryForList(
                    "SELECT cc.name FROM sys.check_constraints cc " +
                    "LEFT JOIN sys.columns c ON cc.parent_object_id = c.object_id AND cc.parent_column_id = c.column_id " +
                    "WHERE cc.parent_object_id = OBJECT_ID('users') " +
                    "AND (c.name = 'role' OR cc.definition LIKE '%role%')",
                    String.class
            );
            for (String constraintName : roleConstraints) {
                jdbcTemplate.execute("ALTER TABLE users DROP CONSTRAINT [" + constraintName + "]");
                log.info("-> Đã gỡ CHECK constraint cũ trên users.role: {}", constraintName);
            }
            if (!roleConstraints.isEmpty()) {
                jdbcTemplate.execute("ALTER TABLE users ADD CONSTRAINT CK_Users_Role CHECK (role IN ('ADMIN', 'MANAGER', 'EMPLOYEE', 'CUSTOMER'))");
                log.info("-> Đã cập nhật CHECK constraint CK_Users_Role (ADMIN, MANAGER, EMPLOYEE, CUSTOMER)");
            }
        } catch (Exception ex) {
            log.warn("-> Cảnh báo khi cập nhật CHECK constraint users.role: {}", ex.getMessage());
        }

        try {
            jdbcTemplate.execute(
                    "IF COL_LENGTH('users', 'permissions') IS NULL " +
                    "    ALTER TABLE users ADD permissions NVARCHAR(500) NULL; " +
                    "IF COL_LENGTH('inventories', 'default_min_price') IS NULL " +
                    "    ALTER TABLE inventories ADD default_min_price FLOAT NOT NULL CONSTRAINT DF_Inventories_DefaultMinPrice DEFAULT 0; " +
                    "IF COL_LENGTH('delivery_reports', 'empty_returned_qty') IS NULL " +
                    "    ALTER TABLE delivery_reports ADD empty_returned_qty INT NOT NULL CONSTRAINT DF_DeliveryReports_EmptyReturned DEFAULT 0; " +
                    "IF COL_LENGTH('delivery_reports', 'damaged_empty_qty') IS NULL " +
                    "    ALTER TABLE delivery_reports ADD damaged_empty_qty INT NOT NULL CONSTRAINT DF_DeliveryReports_DamagedEmpty DEFAULT 0; " +
                    "IF COL_LENGTH('customers', 'customer_tier') IS NULL " +
                    "    ALTER TABLE customers ADD customer_tier NVARCHAR(20) NOT NULL CONSTRAINT DF_Customers_Tier DEFAULT 'LE'; " +
                    "IF COL_LENGTH('customers', 'owed_empty_qty') IS NULL " +
                    "    ALTER TABLE customers ADD owed_empty_qty INT NOT NULL CONSTRAINT DF_Customers_OwedEmpty DEFAULT 0;"
            );
        } catch (Exception ex) {
            log.warn("-> Cảnh báo khi kiểm tra bổ sung cột V3 trên SQL Server: {}", ex.getMessage());
        }
    }

    /**
     * Tự động chuyển đổi các cột còn mang kiểu VARCHAR sang NVARCHAR trực tiếp trên SQL Server
     */
    private void alterColumnsToNvarchar() {
        try {
            log.info("-> Đang kiểm tra và chuyển đổi các cột sang NVARCHAR trong CSDL...");
            jdbcTemplate.execute("ALTER TABLE users ALTER COLUMN name NVARCHAR(255) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE customers ALTER COLUMN name NVARCHAR(255) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE customers ALTER COLUMN address NVARCHAR(500) NULL");
            jdbcTemplate.execute("ALTER TABLE delivery_reports ALTER COLUMN customer_name NVARCHAR(255) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE expenses ALTER COLUMN description NVARCHAR(500) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE salary_formulas ALTER COLUMN name NVARCHAR(255) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE salary_formulas ALTER COLUMN description NVARCHAR(1000) NULL");

            String alterInventorySql =
                "DECLARE @cName NVARCHAR(200); " +
                "SELECT @cName = name FROM sys.key_constraints WHERE parent_object_id = OBJECT_ID('inventories') AND type = 'UQ'; " +
                "IF @cName IS NOT NULL EXEC('ALTER TABLE inventories DROP CONSTRAINT ' + @cName); " +
                "ALTER TABLE inventories ALTER COLUMN container_type NVARCHAR(100) NOT NULL; " +
                "IF NOT EXISTS (SELECT * FROM sys.key_constraints WHERE parent_object_id = OBJECT_ID('inventories') AND type = 'UQ') " +
                "    ALTER TABLE inventories ADD CONSTRAINT UQ_inventories_container_type UNIQUE (container_type);";
            jdbcTemplate.execute(alterInventorySql);

            log.info("-> Đã chuyển đổi thành công các cột sang kiểu dữ liệu NVARCHAR!");
        } catch (Exception ex) {
            log.warn("-> Cảnh báo chuyển đổi cột sang NVARCHAR (có thể bảng chưa tạo hoặc đã là NVARCHAR): {}", ex.getMessage());
        }
    }

    /**
     * Kiểm tra xem dữ liệu trong CSDL có bị lỗi font (chứa dấu '?' hoặc tên cũ OriginGas) hay không
     */
    private boolean isOldDataCorrupted() {
        boolean corruptedUser = userRepository.findAll().stream()
                .anyMatch(u -> (u.getName() != null && (u.getName().contains("?") || u.getName().contains("OriginGas"))));
        boolean corruptedInventory = inventoryRepository.findAll().stream()
                .anyMatch(i -> (i.getContainerType() != null && i.getContainerType().contains("?")));
        boolean corruptedFormula = salaryFormulaRepository.findAll().stream()
                .anyMatch(f -> (f.getName() != null && (f.getName().contains("?") || f.getName().contains("OriginGas"))));
        return corruptedUser || corruptedInventory || corruptedFormula;
    }

    /**
     * Xóa sạch dữ liệu cũ theo đúng thứ tự ràng buộc khóa ngoại (Foreign Key Constraints)
     */
    private void cleanOldData() {
        try {
            new TransactionTemplate(transactionManager).executeWithoutResult(status -> {
                monthlySalaryInputRepository.deleteAllInBatch();
                deliveryReportRepository.deleteAllInBatch();
                customerOrderItemRepository.deleteAllInBatch();
                customerOrderRepository.deleteAllInBatch();
                customerPriceRepository.deleteAllInBatch();
                expenseRepository.deleteAllInBatch();
                salaryConfigRepository.deleteAllInBatch();
                salaryFormulaRepository.deleteAllInBatch();
                customerRepository.deleteAllInBatch();
                inventoryRepository.deleteAllInBatch();
                userRepository.deleteAllInBatch();
            });
            log.info("-> Đã xóa sạch toàn bộ các bảng dữ liệu cũ thành công!");
        } catch (Exception ex) {
            log.warn("-> Cảnh báo khi dọn dẹp dữ liệu cũ: {}", ex.getMessage());
        }
    }

    private void seedUsers() {
        try {
            if (!userRepository.existsByUsername("admin")) {
                User admin = User.builder()
                        .username("admin")
                        .password(passwordEncoder.encode("123456"))
                        .name("Quản trị viên PolyGas")
                        .role(Role.ADMIN)
                        .status(UserStatus.ACTIVE)
                        .phone("0901234567")
                        .baseSalary(15000000.0)
                        .startDate(LocalDate.of(2026, 1, 1))
                        .build();
                userRepository.save(admin);
                log.info("-> Đã tạo tài khoản Quản trị viên: admin / 123456 (Quản trị viên PolyGas)");
            }

            if (!userRepository.existsByUsername("shipper01")) {
                User shipper = User.builder()
                        .username("shipper01")
                        .password(passwordEncoder.encode("123456"))
                        .name("Nguyễn Văn Giao")
                        .role(Role.EMPLOYEE)
                        .status(UserStatus.ACTIVE)
                        .phone("0987654321")
                        .baseSalary(7000000.0)
                        .startDate(LocalDate.of(2026, 2, 1))
                        .build();
                userRepository.save(shipper);
                log.info("-> Đã tạo tài khoản Shipper 01: shipper01 / 123456 (Nguyễn Văn Giao)");
            }

            if (!userRepository.existsByUsername("shipper02")) {
                User shipper2 = User.builder()
                        .username("shipper02")
                        .password(passwordEncoder.encode("123456"))
                        .name("Trần Văn Tốc")
                        .role(Role.EMPLOYEE)
                        .status(UserStatus.ACTIVE)
                        .phone("0933445566")
                        .baseSalary(6800000.0)
                        .startDate(LocalDate.of(2026, 3, 1))
                        .build();
                userRepository.save(shipper2);
                log.info("-> Đã tạo tài khoản Shipper 02: shipper02 / 123456 (Trần Văn Tốc)");
            }

            if (!userRepository.existsByUsername("accountant01")) {
                User accountant = User.builder()
                        .username("accountant01")
                        .password(passwordEncoder.encode("123456"))
                        .name("Trần Thị Hạnh")
                        .role(Role.MANAGER)
                        .permissions("VIEW_DASHBOARD,VIEW_REPORTS,MANAGE_CUSTOMERS")
                        .status(UserStatus.ACTIVE)
                        .phone("0912345678")
                        .baseSalary(10000000.0)
                        .startDate(LocalDate.of(2026, 2, 15))
                        .build();
                userRepository.save(accountant);
                log.info("-> Đã tạo tài khoản Quản lý mẫu: accountant01 / 123456 (Trần Thị Hạnh - MANAGER)");
            }

            if (!userRepository.existsByUsername("customer01")) {
                User customerUser = User.builder()
                        .username("customer01")
                        .password(passwordEncoder.encode("123456"))
                        .name("Quán Ăn Bình Dân Cô Ba")
                        .role(Role.CUSTOMER)
                        .status(UserStatus.ACTIVE)
                        .phone("0912345679")
                        .baseSalary(0.0)
                        .startDate(LocalDate.of(2026, 3, 1))
                        .build();
                userRepository.save(customerUser);
                log.info("-> Đã khởi tạo tài khoản Khách hàng mẫu: customer01 / 123456");
            }
        } catch (Exception ex) {
            log.warn("-> Lỗi tạo users: {}", ex.getMessage());
        }
    }

    private void seedSampleCustomer() {
        try {
            Optional<User> customerUserOpt = userRepository.findByUsername("customer01");
            if (customerUserOpt.isEmpty()) {
                return;
            }
            String sampleName = "Quán Ăn Bình Dân Cô Ba";
            String nameHash = NameHashUtil.generateNameHash(sampleName);
            if (!customerRepository.existsByNameHash(nameHash)) {
                Customer customer = Customer.builder()
                        .user(customerUserOpt.get())
                        .name(sampleName)
                        .phone("0912345679")
                        .address("123 Lê Lợi, Quận 1, TP.HCM")
                        .latitude(10.7731)
                        .longitude(106.7012)
                        .customerTier("SI")
                        .owedEmptyQty(0)
                        .avgRefillDays(14)
                        .notes("Khách hàng quán ăn mẫu gắn với tài khoản customer01")
                        .nameHash(nameHash)
                        .build();
                customerRepository.save(customer);
                log.info("-> Đã khởi tạo hồ sơ Khách hàng mẫu liên kết customer01");
            }
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp hồ sơ khách hàng mẫu: {}", ex.getMessage());
        }
    }

    private void seedInventories() {
        if (inventoryRepository.count() > 0) {
            return;
        }

        seedInventoryItem("Bình 12kg Xám", 100, 30, 15, 380000.0, "Bình gas dân dụng 12kg van chụp/ngang tiêu chuẩn");
        seedInventoryItem("Bình 12kg Đỏ", 80, 25, 15, 390000.0, "Bình gas 12kg vỏ đỏ an toàn cao cấp");
        seedInventoryItem("Bình 45kg Công Nghiệp", 30, 10, 5, 1350000.0, "Bình gas công nghiệp 45kg dành cho quán ăn, nhà hàng");
        seedInventoryItem("Gas Lon Mini", 200, 50, 30, 25000.0, "Lon gas mini du lịch tiện lợi");
    }

    private void seedInventoryItem(String type, int full, int empty, int warning, double defaultMinPrice, String description) {
        try {
            if (inventoryRepository.findByContainerType(type).isEmpty() && !inventoryRepository.existsByContainerType(type)) {
                Inventory item = Inventory.builder()
                        .containerType(type)
                        .fullQuantity(full)
                        .emptyQuantity(empty)
                        .warningThreshold(warning)
                        .defaultMinPrice(defaultMinPrice)
                        .description(description)
                        .build();
                inventoryRepository.save(item);
                log.info("-> Đã nạp kho gas chuẩn: {} (Đầy: {}, Vỏ: {})", type, full, empty);
            }
        } catch (Exception ex) {
            log.warn("-> Lỗi tạo kho cho '{}': {}", type, ex.getMessage());
        }
    }

    private void backfillInventoryDefaultMinPrices() {
        Map<String, Double> defaultPrices = Map.of(
                "Bình 12kg Xám", 380000.0,
                "Bình 12kg Đỏ", 390000.0,
                "Bình 45kg Công Nghiệp", 1350000.0,
                "Gas Lon Mini", 25000.0
        );
        try {
            inventoryRepository.findAll().forEach(inv -> {
                if (inv.getDefaultMinPrice() == null || inv.getDefaultMinPrice() <= 0) {
                    Double fallback = defaultPrices.get(inv.getContainerType());
                    if (fallback != null) {
                        inv.setDefaultMinPrice(fallback);
                        inventoryRepository.save(inv);
                        log.info("-> Đã cập nhật defaultMinPrice cho {}: {}", inv.getContainerType(), fallback);
                    }
                }
            });
        } catch (Exception ex) {
            log.warn("-> Không thể cập nhật defaultMinPrice mặc định: {}", ex.getMessage());
        }
    }

    private void seedSalaryConfigs() {
        if (salaryConfigRepository.count() > 0) {
            return;
        }

        seedSalaryConfigItem("Bình 12kg Xám", 15000.0, 100, 500000.0);
        seedSalaryConfigItem("Bình 12kg Đỏ", 15000.0, 100, 500000.0);
        seedSalaryConfigItem("Bình 45kg Công Nghiệp", 50000.0, 30, 1000000.0);
        seedSalaryConfigItem("Gas Lon Mini", 2000.0, null, null);
    }

    private void seedSalaryConfigItem(String type, double commission, Integer threshold, Double bonus) {
        try {
            Optional<Inventory> optInv = inventoryRepository.findByContainerType(type);
            if (optInv.isPresent()) {
                Inventory inv = optInv.get();
                if (!salaryConfigRepository.existsByInventoryId(inv.getId())) {
                    SalaryConfig config = SalaryConfig.builder()
                            .inventory(inv)
                            .commissionPerUnit(commission)
                            .milestoneBonusThreshold(threshold)
                            .milestoneBonusAmount(bonus)
                            .build();
                    salaryConfigRepository.save(config);
                    log.info("-> Đã cấu hình hoa hồng cho: {} ({} ₫/bình)", type, commission);
                }
            }
        } catch (Exception ex) {
            log.warn("-> Lỗi cấu hình hoa hồng cho '{}': {}", type, ex.getMessage());
        }
    }

    private void seedSalaryFormula() {
        try {
            if (salaryFormulaRepository.findByIsActiveTrue().isEmpty()) {
                SalaryFormula formula = SalaryFormula.builder()
                        .name("Công thức lương chuẩn PolyGas 2026")
                        .formulaExpression("(#baseSalary / 26 * #workDays) + (#commissionTotal * #overtime) + #bonus")
                        .isActive(true)
                        .effectiveDate(LocalDate.of(2026, 1, 1))
                        .description("Công thức chuẩn: (Lương cơ bản / 26 * Ngày công) + (Hoa hồng * Hệ số tăng ca) + Thưởng/Phụ cấp")
                        .build();
                salaryFormulaRepository.save(formula);
                log.info("-> Đã nạp công thức tính lương SpEL chuẩn: {}", formula.getName());
            }
        } catch (Exception ex) {
            log.warn("-> Lỗi nạp công thức tính lương: {}", ex.getMessage());
        }
    }

    private void seedCustomers() {
        if (customerRepository.count() > 0) {
            return;
        }

        seedCustomerItem("Đại Lý Gas Hoàng Gia", "0912345678", "128 Đường Lê Lợi, Quận 1, TP.HCM", 10.776889, 106.700806, "Đại lý bán buôn, thanh toán chuyển khoản");
        seedCustomerItem("Nhà Hàng Biển Đông", "0908765432", "54 Nguyễn Thị Minh Khai, Quận 3, TP.HCM", 10.781234, 106.694567, "Giao trước 10h sáng hàng ngày, nợ vỏ bình 45kg");
        seedCustomerItem("Quán Cơm Niêu Sài Gòn", "0934567890", "27 Tú Xương, Võ Thị Sáu, Quận 3, TP.HCM", 10.783456, 106.689012, "Giao bình 12kg xám vào cửa sau khu bếp");
        seedCustomerItem("Hộ Gia Đình Chị Mai", "0977889900", "15/4 Cách Mạng Tháng 8, Phường 10, Quận 10, TP.HCM", 10.772345, 106.678901, "Khách hộ gia đình, trả tiền mặt");
    }

    private void seedCustomerItem(String name, String phone, String address, Double lat, Double lng, String notes) {
        try {
            String nameHash = NameHashUtil.generateNameHash(name);
            if (!customerRepository.existsByNameHash(nameHash)) {
                Customer c = Customer.builder()
                        .name(name)
                        .nameHash(nameHash)
                        .phone(phone)
                        .address(address)
                        .latitude(lat)
                        .longitude(lng)
                        .notes(notes)
                        .build();
                customerRepository.save(c);
                log.info("-> Đã nạp khách hàng: {} ({})", name, address);
            }
        } catch (Exception e) {
            log.warn("-> Lỗi nạp khách hàng '{}': {}", name, e.getMessage());
        }
    }

    private void seedDeliveryReports() {
        if (deliveryReportRepository.count() > 0) {
            return;
        }

        User shipper = userRepository.findByUsername("shipper01").orElse(null);
        if (shipper == null) return;

        Inventory inv12Grey = inventoryRepository.findByContainerType("Bình 12kg Xám").orElse(null);
        Inventory inv45 = inventoryRepository.findByContainerType("Bình 45kg Công Nghiệp").orElse(null);
        Inventory inv12Red = inventoryRepository.findByContainerType("Bình 12kg Đỏ").orElse(null);

        Customer cComNieu = customerRepository.findByNameContainingIgnoreCase("Cơm Niêu").stream().findFirst().orElse(null);
        Customer cBienDong = customerRepository.findByNameContainingIgnoreCase("Biển Đông").stream().findFirst().orElse(null);
        Customer cMai = customerRepository.findByNameContainingIgnoreCase("Chị Mai").stream().findFirst().orElse(null);

        if (inv12Grey != null && cComNieu != null) {
            deliveryReportRepository.save(DeliveryReport.builder()
                    .employee(shipper)
                    .customer(cComNieu)
                    .customerName(cComNieu.getName())
                    .inventory(inv12Grey)
                    .quantity(2)
                    .emptyReturnedQty(2)
                    .unitPrice(350000.0)
                    .total(700000.0)
                    .actualReceived(700000.0)
                    .paymentStatus(PaymentStatus.PAID)
                    .reportDate(LocalDate.now())
                    .notes("Giao tại bếp tầng trệt, khách trả tiền mặt đủ")
                    .build());
        }

        if (inv45 != null && cBienDong != null) {
            deliveryReportRepository.save(DeliveryReport.builder()
                    .employee(shipper)
                    .customer(cBienDong)
                    .customerName(cBienDong.getName())
                    .inventory(inv45)
                    .quantity(1)
                    .emptyReturnedQty(0)
                    .unitPrice(1250000.0)
                    .total(1250000.0)
                    .actualReceived(0.0)
                    .paymentStatus(PaymentStatus.DEBT)
                    .reportDate(LocalDate.now())
                    .notes("Khách hẹn chiều 17h ghé lấy tiền mặt, nợ 1 vỏ 45kg chưa trả")
                    .build());
        }

        if (inv12Red != null && cMai != null) {
            deliveryReportRepository.save(DeliveryReport.builder()
                    .employee(shipper)
                    .customer(cMai)
                    .customerName(cMai.getName())
                    .inventory(inv12Red)
                    .quantity(1)
                    .emptyReturnedQty(1)
                    .unitPrice(360000.0)
                    .total(360000.0)
                    .actualReceived(360000.0)
                    .paymentStatus(PaymentStatus.PAID)
                    .reportDate(LocalDate.now())
                    .notes("Khách thanh toán qua mã QR")
                    .build());
        }
        log.info("-> Đã nạp các phiếu báo cáo giao gas trong ngày vào CSDL");
    }

    private void seedExpenses() {
        if (expenseRepository.count() > 0) {
            return;
        }

        User shipper = userRepository.findByUsername("shipper01").orElse(null);
        if (shipper == null) return;

        expenseRepository.save(Expense.builder()
                .employee(shipper)
                .expenseDate(LocalDate.now())
                .description("Đổ xăng xe máy giao gas ca sáng")
                .amount(65000.0)
                .notes("Cây xăng Petrolimex số 3")
                .build());

        expenseRepository.save(Expense.builder()
                .employee(shipper)
                .expenseDate(LocalDate.now())
                .description("Vá săm xe máy đường Lê Lợi")
                .amount(30000.0)
                .notes("Cán đinh khi đang chở bình 45kg")
                .build());

        log.info("-> Đã nạp chi phí vận hành ca trực thật vào CSDL");
    }
}
