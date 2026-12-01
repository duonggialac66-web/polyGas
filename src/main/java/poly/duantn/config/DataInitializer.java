package poly.duantn.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import poly.duantn.entity.Customer;
import poly.duantn.entity.Inventory;
import poly.duantn.entity.SalaryConfig;
import poly.duantn.entity.SalaryFormula;
import poly.duantn.entity.User;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.*;
import poly.duantn.util.NameHashUtil;

import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final InventoryRepository inventoryRepository;
    private final SalaryConfigRepository salaryConfigRepository;
    private final SalaryFormulaRepository salaryFormulaRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) throws Exception {
        try {
            seedUsers();
            seedSampleCustomer();
            seedInventories();
            backfillInventoryDefaultMinPrices();
            seedSalaryConfigs();
            seedSalaryFormula();
            fixEncodingIssues();
            log.info(">>> [PolyGas Enterprise] Đã kiểm tra và nạp thành công dữ liệu mẫu vào CSDL!");
        } catch (Exception e) {
            log.warn(">>> [PolyGas Enterprise] Dữ liệu mẫu đã tồn tại hoặc xảy ra cảnh báo: {}", e.getMessage());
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
                log.info("-> Đã khởi tạo tài khoản Quản trị viên mặc định: admin / 123456");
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
                log.info("-> Đã khởi tạo tài khoản Nhân viên giao gas mẫu: shipper01 / 123456");
            }

            if (!userRepository.existsByUsername("customer01")) {
                User customerUser = User.builder()
                        .username("customer01")
                        .password(passwordEncoder.encode("123456"))
                        .name("Quán Ăn Bình Dân Cô Ba")
                        .role(Role.CUSTOMER)
                        .status(UserStatus.ACTIVE)
                        .phone("0912345678")
                        .baseSalary(0.0)
                        .startDate(LocalDate.of(2026, 3, 1))
                        .build();
                userRepository.save(customerUser);
                log.info("-> Đã khởi tạo tài khoản Khách hàng mẫu: customer01 / 123456");
            }
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp users (đã tồn tại hoặc trùng lặp): {}", ex.getMessage());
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
                        .phone("0912345678")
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
            log.info("-> Bảng inventories đã có dữ liệu trong CSDL, bỏ qua seed.");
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
                log.info("-> Đã nạp tồn kho mẫu cho loại: {}", type);
            }
        } catch (Exception ex) {
            log.warn("-> Tồn kho cho loại '{}' đã tồn tại trong CSDL, bỏ qua.", type);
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
            log.info("-> Bảng salary_configs đã có dữ liệu trong CSDL, bỏ qua seed.");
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
                    log.info("-> Đã nạp cấu hình hoa hồng liên kết khóa ngoại với kho cho: {}", type);
                }
            }
        } catch (Exception ex) {
            log.warn("-> Cấu hình hoa hồng cho '{}' đã tồn tại, bỏ qua.", type);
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
                log.info("-> Đã nạp công thức tính lương SpEL chuẩn vào CSDL");
            }
        } catch (Exception ex) {
            log.warn("-> Công thức tính lương đã tồn tại, bỏ qua.");
        }
    }

    /**
     * Tự động quét và sửa các bản ghi bị lỗi font do dữ liệu cũ lưu vào VARCHAR (?)
     */
    private void fixEncodingIssues() {
        try {
            userRepository.findAll().forEach(user -> {
                boolean changed = false;
                if ("admin".equalsIgnoreCase(user.getUsername())) {
                    if (!"Quản trị viên PolyGas".equals(user.getName())) {
                        user.setName("Quản trị viên PolyGas");
                        changed = true;
                    }
                } else if ("shipper01".equalsIgnoreCase(user.getUsername())) {
                    if (!"Nguyễn Văn Giao".equals(user.getName())) {
                        user.setName("Nguyễn Văn Giao");
                        changed = true;
                    }
                } else if (user.getName() != null && user.getName().contains("?")) {
                    // Sửa các trường hợp người dùng bị lỗi dấu '?' trong CSDL
                    String fixedName = user.getName()
                            .replace("Nguy?n", "Nguyễn")
                            .replace("Qu?n tr? viên", "Quản trị viên")
                            .replace("Tr?n Th? H?nh", "Trần Thị Hạnh")
                            .replace("Tr?n Van T?c", "Trần Văn Tặc")
                            .replace("Tr?n", "Trần")
                            .replace("Th?", "Thị")
                            .replace("H?nh", "Hạnh")
                            .replace("T?c", "Tặc")
                            .replace("Van", "Văn");
                    user.setName(fixedName);
                    changed = true;
                }
                if (changed) {
                    userRepository.save(user);
                    log.info("-> Đã tự động cập nhật tên chuẩn Tiếng Việt cho tài khoản: {}", user.getUsername());
                }
            });
        } catch (Exception ex) {
            log.warn("-> Cảnh báo khi chuẩn hóa font tiếng Việt: {}", ex.getMessage());
        }
    }
}
