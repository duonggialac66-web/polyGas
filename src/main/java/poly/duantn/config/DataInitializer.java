package poly.duantn.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import poly.duantn.entity.*;
import poly.duantn.entity.enums.CustomerOrderStatus;
import poly.duantn.entity.enums.PaymentStatus;
import poly.duantn.entity.enums.PurchaseOrderStatus;
import poly.duantn.entity.enums.Role;
import poly.duantn.entity.enums.SupplierCylinderTransactionType;
import poly.duantn.entity.enums.UserStatus;
import poly.duantn.repository.*;
import poly.duantn.util.NameHashUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Lớp khởi tạo & đồng bộ dữ liệu mẫu ban đầu cho hệ thống PolyGas Enterprise
 * Hỗ trợ tự động chuyển đổi các cột VARCHAR cũ sang NVARCHAR trên SQL Server,
 * xóa sạch dữ liệu lỗi font và tái nạp 100% dữ liệu tiếng Việt chuẩn có dấu.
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
    private final DeliveryReportRepository deliveryReportRepository;
    private final ExpenseRepository expenseRepository;
    private final MonthlySalaryInputRepository monthlySalaryInputRepository;
    private final SupplierRepository supplierRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final SupplierCylinderTransactionRepository supplierCylinderTransactionRepository;
    private final NotificationRepository notificationRepository;
    private final CustomerOrderRepository customerOrderRepository;
    private final DocumentChangeLogRepository documentChangeLogRepository;
    private final EmployeeLocationRepository employeeLocationRepository;
    private final SupplierItemRepository supplierItemRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    @Value("${app.data.reset-on-startup:false}")
    private boolean resetOnStartup;

    @Override
    @Transactional
    public void run(String... args) throws Exception {
        try {
            // Bước 0: Migration mat_hang_ncc - thay ton_kho_id bằng ten_loai_gas
            migrateMatHangNcc();

            // Bước 0.5: Sửa dữ liệu đơn nhập kho cũ không có inventory reference
            fixReceivedPOInventory();

            // Bước 0.6: Sửa sổ công nợ vỏ NCC cho các đơn đã nhập kho nhưng chưa ghi nợ
            fixSupplierCylinderDebt();

            // Bước 1: Ép SQL Server chuyển đổi các cột còn là VARCHAR sang NVARCHAR
            alterColumnsToNvarchar();

            // Bước 2: Bỏ qua cleanOldData - seed methods tự kiểm tra count() > 0 để không ghi đè dữ liệu người dùng
            // if (resetOnStartup || isOldDataCorrupted()) {
            //     log.info(">>> [PolyGas] Phát hiện dữ liệu cũ bị lỗi font hoặc cờ reset=true. Bắt đầu xóa sạch dữ liệu cũ...");
            //     cleanOldData();
            // }

            seedUsers();
            seedInventories();
            backfillInventoryDefaultMinPrices();
            backfillInventoryImages();
            seedSalaryConfigs();
            seedSalaryFormula();
            seedCustomers();
            seedSampleCustomer();
            seedCustomerPrices();
            seedSuppliers();
            seedSupplierItems();
            seedSupplierCylinderTransactions();
            seedPurchaseOrders();
            seedDeliveryReports();
            seedExpenses();
            seedNotifications();
            seedCustomerOrders();
            seedChangeLogs();
            seedEmployeeLocations();

            log.info(">>> [PolyGas Enterprise] Hoàn tất nạp 100% dữ liệu mới tiếng Việt có dấu chuẩn NVARCHAR vào SQL Server!");
        } catch (Exception e) {
            log.error(">>> [PolyGas Enterprise] Lỗi trong quá trình khởi tạo dữ liệu: {}", e.getMessage(), e);
        }
    }

    /**
     * Migration: thay cột ton_kho_id bằng ten_loai_gas trong bảng mat_hang_ncc
     * và thêm ten_loai_gas vào chi_tiet_don_nhap
     */
    private void migrateMatHangNcc() {
        try {
            log.info("-> Đang kiểm tra migration mat_hang_ncc...");

            // 1. Thêm cột ten_loai_gas nếu chưa có (cho phép NULL trước)
            Boolean colExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys.columns WHERE object_id = OBJECT_ID('mat_hang_ncc') AND name = 'ten_loai_gas'",
                Integer.class) > 0;

            if (!colExists) {
                jdbcTemplate.execute("ALTER TABLE mat_hang_ncc ADD ten_loai_gas NVARCHAR(100) NULL");
                log.info("  -> Đã thêm cột ten_loai_gas vào mat_hang_ncc");
            }

            // 2. Fill dữ liệu cũ
            jdbcTemplate.execute("UPDATE mat_hang_ncc SET ten_loai_gas = N'Chưa cấu hình' WHERE ten_loai_gas IS NULL");

            // 3. Chuyển sang NOT NULL
            Boolean isNullable = jdbcTemplate.queryForObject(
                "SELECT is_nullable FROM sys.columns WHERE object_id = OBJECT_ID('mat_hang_ncc') AND name = 'ten_loai_gas'",
                Boolean.class);
            if (Boolean.TRUE.equals(isNullable)) {
                jdbcTemplate.execute("ALTER TABLE mat_hang_ncc ALTER COLUMN ten_loai_gas NVARCHAR(100) NOT NULL");
            }

            // 4. Xóa mọi FK trên cột ton_kho_id (bao gồm cả FK do Hibernate tự sinh)
            List<String> fkNames = jdbcTemplate.queryForList(
                "SELECT fk.name FROM sys.foreign_keys fk " +
                "JOIN sys.foreign_key_columns fkc ON fk.object_id = fkc.constraint_object_id " +
                "JOIN sys.columns c ON fkc.parent_object_id = c.object_id AND fkc.parent_column_id = c.column_id " +
                "WHERE fk.parent_object_id = OBJECT_ID('mat_hang_ncc') AND c.name = 'ton_kho_id'",
                String.class);
            for (String fkName : fkNames) {
                jdbcTemplate.execute("ALTER TABLE mat_hang_ncc DROP CONSTRAINT " + fkName);
                log.info("  -> Đã xóa FK {} trên cột ton_kho_id", fkName);
            }

            // 5. Xóa cột ton_kho_id cũ
            Boolean oldColExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys.columns WHERE object_id = OBJECT_ID('mat_hang_ncc') AND name = 'ton_kho_id'",
                Integer.class) > 0;
            if (oldColExists) {
                jdbcTemplate.execute("ALTER TABLE mat_hang_ncc DROP COLUMN ton_kho_id");
                log.info("  -> Đã xóa cột ton_kho_id khỏi mat_hang_ncc");
            }

            // 6. Thêm ten_loai_gas vào chi_tiet_don_nhap nếu chưa có
            Boolean ctColExists = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM sys.columns WHERE object_id = OBJECT_ID('chi_tiet_don_nhap') AND name = 'ten_loai_gas'",
                Integer.class) > 0;
            if (!ctColExists) {
                jdbcTemplate.execute("ALTER TABLE chi_tiet_don_nhap ADD ten_loai_gas NVARCHAR(100) NULL");
                log.info("  -> Đã thêm cột ten_loai_gas vào chi_tiet_don_nhap");
            }

            // 7. Cho phép ton_kho_id NULL trong chi_tiet_don_nhap
            Boolean ctNullable = jdbcTemplate.queryForObject(
                "SELECT is_nullable FROM sys.columns WHERE object_id = OBJECT_ID('chi_tiet_don_nhap') AND name = 'ton_kho_id'",
                Boolean.class);
            if (Boolean.FALSE.equals(ctNullable)) {
                jdbcTemplate.execute("ALTER TABLE chi_tiet_don_nhap ALTER COLUMN ton_kho_id UNIQUEIDENTIFIER NULL");
            }

            log.info("-> Migration mat_hang_ncc hoàn tất.");
        } catch (Exception e) {
            log.warn("-> Lỗi migration mat_hang_ncc (có thể đã được migration trước đó): {}", e.getMessage());
        }
    }

    /**
     * Migration: Sửa các đơn đặt hàng NCC đã RECEIVED nhưng items không có inventory reference
     * (do gasTypeName không khớp containerType trong kho tại thời điểm nhập)
     */
    private void fixReceivedPOInventory() {
        try {
            List<PurchaseOrder> receivedPOs = purchaseOrderRepository.findAll().stream()
                    .filter(po -> po.getStatus() == PurchaseOrderStatus.RECEIVED)
                    .collect(java.util.stream.Collectors.toList());

            int fixedCount = 0;
            for (PurchaseOrder po : receivedPOs) {
                if (po.getItems() == null || po.getItems().isEmpty()) continue;

                for (PurchaseOrderItem item : po.getItems()) {
                    if (item.getInventory() != null) continue; // Đã có inventory, bỏ qua

                    String gasTypeName = item.getGasTypeName();
                    if (gasTypeName == null || gasTypeName.isBlank()) continue;

                    // Tìm hoặc tạo mới inventory
                    Inventory inventory = inventoryRepository.findByContainerType(gasTypeName.trim()).orElse(null);
                    if (inventory == null) {
                        inventory = inventoryRepository.save(Inventory.builder()
                                .containerType(gasTypeName.trim())
                                .fullQuantity(0)
                                .emptyQuantity(0)
                                .warningThreshold(10)
                                .defaultMinPrice(0.0)
                                .description("Tự động tạo khi sửa dữ liệu đơn nhập kho")
                                .build());
                        log.info("  -> Tự động tạo tồn kho mới: {}", gasTypeName.trim());
                    }

                    // Cập nhật số lượng tồn kho
                    int qty = item.getQuantity() != null ? item.getQuantity() : 0;
                    int exchanged = item.getEmptyExchangedQty() != null ? item.getEmptyExchangedQty() : 0;
                    int fullBefore = inventory.getFullQuantity() != null ? inventory.getFullQuantity() : 0;
                    int emptyBefore = inventory.getEmptyQuantity() != null ? inventory.getEmptyQuantity() : 0;

                    inventory.setFullQuantity(fullBefore + qty);
                    if (exchanged > 0) {
                        inventory.setEmptyQuantity(Math.max(0, emptyBefore - exchanged));
                    }
                    inventory.setUpdatedAt(LocalDateTime.now());
                    inventoryRepository.save(inventory);

                    // Gán inventory vào item
                    item.setInventory(inventory);
                    purchaseOrderItemRepository.save(item);

                    fixedCount++;
                    log.info("  -> Đã sửa item gasTypeName='{}' qty={} cho đơn {}", gasTypeName, qty, po.getOrderCode());
                }
            }

            if (fixedCount > 0) {
                log.info("-> Migration fixReceivedPOInventory: đã sửa {} dòng mặt hàng từ {} đơn", fixedCount, receivedPOs.size());
            } else {
                log.info("-> Migration fixReceivedPOInventory: không có dữ liệu cần sửa");
            }
        } catch (Exception e) {
            log.warn("-> Lỗi migration fixReceivedPOInventory: {}", e.getMessage());
        }
    }

    /**
     * Migration: Ghi sổ công nợ vỏ NCC cho các đơn đã RECEIVED nhưng chưa có giao dịch nợ
     * (bù đắp cho migration fixReceivedPOInventory chưa ghi nợ)
     */
    private void fixSupplierCylinderDebt() {
        try {
            List<PurchaseOrder> receivedPOs = purchaseOrderRepository.findAll().stream()
                    .filter(po -> po.getStatus() == PurchaseOrderStatus.RECEIVED)
                    .collect(java.util.stream.Collectors.toList());

            int debtFixed = 0;
            for (PurchaseOrder po : receivedPOs) {
                if (po.getItems() == null || po.getItems().isEmpty()) continue;
                if (po.getSupplier() == null) continue;

                // Kiểm tra xem đơn này đã có giao dịch nợ vỏ chưa
                boolean hasDebtTx = supplierCylinderTransactionRepository
                        .existsByPurchaseOrderIdAndTransactionType(po.getId(), SupplierCylinderTransactionType.DEBT_IMPORT);
                if (hasDebtTx) continue; // Đã có giao dịch nợ, bỏ qua

                // Tính tổng vỏ nợ của đơn
                int totalOwed = po.getItems().stream()
                        .mapToInt(item -> item.getEmptyOwedQty() != null ? item.getEmptyOwedQty() : 0)
                        .sum();
                if (totalOwed <= 0) continue; // Không có nợ, bỏ qua

                // Tính số dư vỏ hiện tại của NCC
                Supplier supplier = po.getSupplier();
                int currentOwed = supplier.getOwedEmptyQty() != null ? supplier.getOwedEmptyQty() : 0;
                int newBalance = currentOwed + totalOwed;

                // Ghi giao dịch nợ vỏ
                supplierCylinderTransactionRepository.save(SupplierCylinderTransaction.builder()
                        .supplier(supplier)
                        .transactionType(SupplierCylinderTransactionType.DEBT_IMPORT)
                        .quantityChange(totalOwed)
                        .balanceAfter(newBalance)
                        .purchaseOrder(po)
                        .performedBy(po.getCreatedBy())
                        .notes("Sửa dữ liệu - Nợ vỏ từ đơn " + po.getOrderCode())
                        .build());

                // Cập nhật số dư vỏ NCC
                supplier.setOwedEmptyQty(newBalance);
                supplierRepository.save(supplier);

                debtFixed++;
                log.info("  -> Đã ghi nợ vỏ {} cho NCC '{}' từ đơn {} ({} → {})",
                        totalOwed, supplier.getName(), po.getOrderCode(), currentOwed, newBalance);
            }

            if (debtFixed > 0) {
                log.info("-> Migration fixSupplierCylinderDebt: đã sửa công nợ vỏ cho {} đơn", debtFixed);
            } else {
                log.info("-> Migration fixSupplierCylinderDebt: không có dữ liệu cần sửa");
            }
        } catch (Exception e) {
            log.warn("-> Lỗi migration fixSupplierCylinderDebt: {}", e.getMessage());
        }
    }

    /**
     * Tự động chuyển đổi các cột còn mang kiểu VARCHAR sang NVARCHAR trực tiếp trên SQL Server
     */
    private void alterColumnsToNvarchar() {
        try {
            log.info("-> Đang kiểm tra và chuyển đổi các cột sang NVARCHAR trong CSDL...");
            jdbcTemplate.execute("ALTER TABLE nguoi_dung ALTER COLUMN ten NVARCHAR(255) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE khach_hang ALTER COLUMN ten NVARCHAR(255) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE khach_hang ALTER COLUMN dia_chi NVARCHAR(500) NULL");
            jdbcTemplate.execute("ALTER TABLE bao_cao_giao_hang ALTER COLUMN ten_khach NVARCHAR(255) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE chi_phi ALTER COLUMN mo_ta NVARCHAR(500) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE cong_thuc_luong ALTER COLUMN ten NVARCHAR(255) NOT NULL");
            jdbcTemplate.execute("ALTER TABLE cong_thuc_luong ALTER COLUMN mo_ta NVARCHAR(1000) NULL");

            String alterInventorySql =
                "DECLARE @cName NVARCHAR(200); " +
                "SELECT @cName = name FROM sys.key_constraints WHERE parent_object_id = OBJECT_ID('ton_kho') AND type = 'UQ'; " +
                "IF @cName IS NOT NULL EXEC('ALTER TABLE ton_kho DROP CONSTRAINT ' + @cName); " +
                "ALTER TABLE ton_kho ALTER COLUMN loai_binh NVARCHAR(100) NOT NULL; " +
                "IF NOT EXISTS (SELECT * FROM sys.key_constraints WHERE parent_object_id = OBJECT_ID('ton_kho') AND type = 'UQ') " +
                "    ALTER TABLE ton_kho ADD CONSTRAINT UQ_ton_kho_loai_binh UNIQUE (loai_binh);";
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
            // Xoá các bảng nghiệp vụ tham chiếu users/customers/inventories trước để tránh lỗi khoá ngoại
            deleteRowsIfExists(
                    "mat_hang_ncc",
                    "giao_dich_vo_ncc",
                    "thong_bao",
                    "nhat_ky_thay_doi",
                    "chi_tiet_don_khach",
                    "don_dat_khach",
                    "chi_tiet_don_nhap",
                    "don_nhap_hang",
                    "chi_tiet_kiem_ke",
                    "phieu_kiem_ke",
                    "vi_tri_nhan_vien"
            );
            monthlySalaryInputRepository.deleteAllInBatch();
            deliveryReportRepository.deleteAllInBatch();
            expenseRepository.deleteAllInBatch();
            customerPriceRepository.deleteAllInBatch();
            salaryConfigRepository.deleteAllInBatch();
            salaryFormulaRepository.deleteAllInBatch();
            customerRepository.deleteAllInBatch();
            inventoryRepository.deleteAllInBatch();
            userRepository.deleteAllInBatch();
            log.info("-> Đã xóa sạch toàn bộ các bảng dữ liệu cũ thành công!");
        } catch (Exception ex) {
            log.warn("-> Cảnh báo khi dọn dẹp dữ liệu cũ: {}", ex.getMessage());
        }
    }

    /**
     * Xoá dữ liệu các bảng phụ (nếu tồn tại) bằng SQL thuần để tránh lỗi khoá ngoại khi reset
     */
    private void deleteRowsIfExists(String... tables) {
        for (String table : tables) {
            try {
                jdbcTemplate.update("DELETE FROM " + table);
            } catch (Exception ex) {
                log.debug("-> Bỏ qua bảng {} khi dọn dữ liệu: {}", table, ex.getMessage());
            }
        }
    }

    /**
     * Tạo vài thông báo mẫu để chuông thông báo có dữ liệu ngay sau khi reset
     */
    private void seedNotifications() {
        try {
            if (notificationRepository.count() > 0) {
                return;
            }
            userRepository.findByUsername("admin").ifPresent(admin -> {
                notificationRepository.save(Notification.builder()
                        .recipient(admin)
                        .title("Chào mừng đến PolyGas Enterprise")
                        .message("Hệ thống đã sẵn sàng. Theo dõi đơn đặt hàng nhà cung cấp, phiếu kiểm kê kho và đơn gas từ cổng khách hàng.")
                        .type("SYSTEM")
                        .build());
                notificationRepository.save(Notification.builder()
                        .recipient(admin)
                        .title("Hướng dẫn: xử lý đơn gas của khách")
                        .message("Vào màn Đơn Khách Hàng để xác nhận đơn, phân công shipper và chuyển trạng thái giao hàng.")
                        .type("ORDER")
                        .build());
            });
            customerRepository.findByUserUsername("customer01").ifPresent(customer -> {
                if (customer.getUser() == null) {
                    return;
                }
                notificationRepository.save(Notification.builder()
                        .recipient(customer.getUser())
                        .title("Giá riêng cho tài khoản của bạn đã được thiết lập")
                        .message("Bạn được hưởng giá ưu đãi riêng cho bình 12kg. Giá ưu đãi áp dụng ngay khi đặt gas online.")
                        .type("PRICE")
                        .build());
            });
        } catch (Exception ex) {
            log.warn("-> Cảnh báo khi tạo thông báo mẫu: {}", ex.getMessage());
        }
    }

    /**
     * Tạo vài đơn đặt gas mẫu ở nhiều trạng thái để màn "Đơn Khách" có dữ liệu ngay sau khi reset:
     * PENDING → CONFIRMED → ASSIGNED → DELIVERING → COMPLETED và một đơn CANCELLED kèm lý do.
     * Có 1 đơn thuộc tài khoản customer01 để kiểm chứng luồng "Đơn của tôi" bên cổng khách.
     */
    private void seedCustomerOrders() {
        try {
            if (customerOrderRepository.count() > 0) {
                return;
            }
            List<Customer> customers = customerRepository.findAll();
            if (customers.isEmpty()) {
                return;
            }
            User shipper1 = userRepository.findByUsername("shipper01").orElse(null);
            User shipper2 = userRepository.findByUsername("shipper02").orElse(null);

            Customer online = customerRepository.findByUserUsername("customer01").orElse(customers.get(0));
            Customer other1 = customers.get(0);
            Customer other2 = customers.size() > 1 ? customers.get(1) : other1;

            seedCustomerOrder("ORD-DEMO-0001", online, null, CustomerOrderStatus.PENDING, 25,
                    "Giao trước 17h, gọi điện trước khi tới", null);
            seedCustomerOrder("ORD-DEMO-0002", other1, null, CustomerOrderStatus.CONFIRMED, 90,
                    "Xuất hoá đơn công ty giúp em", null);
            seedCustomerOrder("ORD-DEMO-0003", other2, shipper1, CustomerOrderStatus.ASSIGNED, 180,
                    "Giao vào cửa sau khu bếp", null);
            seedCustomerOrder("ORD-DEMO-0004", online, shipper2, CustomerOrderStatus.DELIVERING, 240,
                    null, null);
            seedCustomerOrder("ORD-DEMO-0005", other1, shipper1, CustomerOrderStatus.COMPLETED, 1500,
                    null, null);
            seedCustomerOrder("ORD-DEMO-0006", other2, null, CustomerOrderStatus.CANCELLED, 2880,
                    null, "Khách đổi sang bình 45kg nên huỷ đơn 12kg");
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp đơn đặt gas mẫu: {}", ex.getMessage());
        }
    }

    private void seedCustomerOrder(String orderCode, Customer customer, User shipper, CustomerOrderStatus status,
                                   int minutesAgo, String notes, String cancelReason) {
        if (customerOrderRepository.existsByOrderCode(orderCode)) {
            return;
        }

        CustomerOrderEntity order = CustomerOrderEntity.builder()
                .orderCode(orderCode)
                .customer(customer)
                .assignedEmployee(shipper)
                .deliveryAddress(customer.getAddress() != null ? customer.getAddress() : "Chưa cập nhật địa chỉ")
                .latitude(customer.getLatitude())
                .longitude(customer.getLongitude())
                .status(status)
                .notes(notes)
                .cancelReason(cancelReason)
                .build();

        seedCustomerOrderItem(order, customer, "Bình 12kg Xám", 2);
        seedCustomerOrderItem(order, customer, "Gas Lon Mini", 6);
        if (status == CustomerOrderStatus.COMPLETED) {
            seedCustomerOrderItem(order, customer, "Bình 45kg Công Nghiệp", 1);
        }

        order.recalculateTotalAmount();
        CustomerOrderEntity saved = customerOrderRepository.save(order);

        // @PrePersist luôn gán created_at = now(); lùi lại để danh sách có thứ tự thời gian thực tế
        if (minutesAgo > 0) {
            try {
                jdbcTemplate.update(
                        "UPDATE don_dat_khach SET ngay_tao = DATEADD(minute, ?, ngay_tao), "
                                + "ngay_cap_nhat = DATEADD(minute, ?, ngay_cap_nhat) WHERE id = ?",
                        -minutesAgo, -minutesAgo, saved.getId().toString());
            } catch (Exception ex) {
                log.debug("-> Không lùi được thời gian đơn {}: {}", orderCode, ex.getMessage());
            }
        }
        log.info("-> Đã nạp đơn đặt gas mẫu {} ({}, {} ₫)", orderCode, status, saved.getTotalAmount());
    }

    /** Thêm dòng bình gas vào đơn mẫu, ưu tiên giá riêng của khách nếu đã cấu hình */
    private void seedCustomerOrderItem(CustomerOrderEntity order, Customer customer, String containerType, int quantity) {
        inventoryRepository.findByContainerType(containerType).ifPresent(inventory -> {
            double unitPrice = customerPriceRepository
                    .findByCustomerIdAndInventoryId(customer.getId(), inventory.getId())
                    .map(CustomerPriceEntity::getCurrentPrice)
                    .orElse(inventory.getDefaultMinPrice() != null ? inventory.getDefaultMinPrice() : 0.0);

            CustomerOrderItemEntity item = CustomerOrderItemEntity.builder()
                    .inventory(inventory)
                    .quantity(quantity)
                    .unitPrice(unitPrice)
                    .build();
            item.calculateSubtotal();
            order.addItem(item);
        });
    }

    /**
     * Tạo vài bản ghi nhật ký thay đổi mẫu (audit trail) cho màn "Nhật Ký Thay Đổi"
     * để có dữ liệu đối chiếu ngay sau khi reset.
     */
    private void seedChangeLogs() {
        try {
            if (documentChangeLogRepository.count() > 0) {
                return;
            }
            Optional<User> adminOpt = userRepository.findByUsername("admin");
            if (adminOpt.isEmpty()) {
                return;
            }
            User admin = adminOpt.get();

            inventoryRepository.findByContainerType("Bình 12kg Xám").ifPresent(inv ->
                    saveChangeLog(admin, inv, "ADJUST",
                            "Nhập kho đầu kỳ 20 bình 12kg Xám từ nhà cung cấp",
                            "{\"containerType\":\"Bình 12kg Xám\",\"fullQuantity\":80,\"emptyQuantity\":30}",
                            "{\"containerType\":\"Bình 12kg Xám\",\"fullQuantity\":100,\"emptyQuantity\":30}"));

            inventoryRepository.findByContainerType("Bình 45kg Công Nghiệp").ifPresent(inv ->
                    saveChangeLog(admin, inv, "ADJUST",
                            "Cân bằng tồn kho sau khi kiểm kê ca sáng",
                            "{\"containerType\":\"Bình 45kg Công Nghiệp\",\"fullQuantity\":28,\"emptyQuantity\":10}",
                            "{\"containerType\":\"Bình 45kg Công Nghiệp\",\"fullQuantity\":30,\"emptyQuantity\":10}"));

            inventoryRepository.findByContainerType("Bình 12kg Đỏ").ifPresent(inv ->
                    saveChangeLog(admin, inv, "UPDATE",
                            "Điều chỉnh giá chuẩn theo bảng giá nhà cung cấp",
                            "{\"containerType\":\"Bình 12kg Đỏ\",\"defaultMinPrice\":385000.0,\"warningThreshold\":15}",
                            "{\"containerType\":\"Bình 12kg Đỏ\",\"defaultMinPrice\":390000.0,\"warningThreshold\":15}"));
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp nhật ký thay đổi mẫu: {}", ex.getMessage());
        }
    }

    private void saveChangeLog(User actor, Inventory inventory, String actionType, String reason,
                               String oldDataJson, String newDataJson) {
        documentChangeLogRepository.save(DocumentChangeLog.builder()
                .performedBy(actor)
                .documentType("INVENTORY")
                .documentId(inventory.getId())
                .documentCode(inventory.getContainerType())
                .actionType(actionType)
                .reason(reason)
                .oldDataJson(oldDataJson)
                .newDataJson(newDataJson)
                .build());
        log.info("-> Đã nạp nhật ký thay đổi mẫu cho {} ({})", inventory.getContainerType(), actionType);
    }

    /**
     * Ghim sẵn vị trí GPS của 2 shipper quanh TP.HCM để màn "Vị Trí Shipper" có marker ngay sau reset.
     * Bản ghi thật do shipper tạo khi bấm "Ghim vị trí của tôi" (POST /employee/location).
     */
    private void seedEmployeeLocations() {
        try {
            if (employeeLocationRepository.count() > 0) {
                return;
            }
            seedEmployeeLocation("shipper01", 10.7769, 106.7009, "ONLINE");
            seedEmployeeLocation("shipper02", 10.8031, 106.7135, "BUSY");
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp vị trí GPS mẫu: {}", ex.getMessage());
        }
    }

    private void seedEmployeeLocation(String username, double latitude, double longitude, String status) {
        userRepository.findByUsername(username).ifPresent(user -> {
            if (employeeLocationRepository.findByEmployeeId(user.getId()).isPresent()) {
                return;
            }
            employeeLocationRepository.save(EmployeeLocation.builder()
                    .employee(user)
                    .latitude(latitude)
                    .longitude(longitude)
                    .availabilityStatus(status)
                    .activeOrdersCount(0)
                    .build());
            log.info("-> Đã ghim vị trí GPS mẫu cho {} ({}, {}) - {}", username, latitude, longitude, status);
        });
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
                        .role(Role.ADMIN)
                        .status(UserStatus.ACTIVE)
                        .phone("0912345678")
                        .baseSalary(10000000.0)
                        .startDate(LocalDate.of(2026, 2, 15))
                        .build();
                userRepository.save(accountant);
                log.info("-> Đã tạo tài khoản Kế toán: accountant01 / 123456 (Trần Thị Hạnh)");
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

    /**
     * Seed bảng giá bán riêng cho tài khoản khách hàng mẫu customer01
     * (để cổng đặt gas online hiển thị đúng nhãn "Giá riêng" thay vì giá niêm yết)
     */
    private void seedCustomerPrices() {
        try {
            Optional<Customer> customerOpt = customerRepository.findByUserUsername("customer01");
            if (customerOpt.isEmpty() || customerPriceRepository.count() > 0) {
                return;
            }
            Customer customer = customerOpt.get();
            seedCustomerPriceItem(customer, "Bình 12kg Xám", 365000.0, 380000.0);
            seedCustomerPriceItem(customer, "Bình 12kg Đỏ", 375000.0, 390000.0);
            seedCustomerPriceItem(customer, "Bình 45kg Công Nghiệp", 1320000.0, 1350000.0);
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp bảng giá riêng cho khách hàng mẫu: {}", ex.getMessage());
        }
    }

    private void seedCustomerPriceItem(Customer customer, String containerType, double price, double previousPrice) {
        inventoryRepository.findByContainerType(containerType).ifPresent(inventory -> {
            if (!customerPriceRepository.existsByCustomerIdAndInventoryId(customer.getId(), inventory.getId())) {
                customerPriceRepository.save(CustomerPriceEntity.builder()
                        .customer(customer)
                        .inventory(inventory)
                        .currentPrice(price)
                        .previousPrice(previousPrice)
                        .build());
                log.info("-> Đã nạp giá riêng cho {} - {}: {} ₫", customer.getName(), containerType, price);
            }
        });
    }

    private void seedInventories() {
        if (inventoryRepository.count() > 0) {
            return;
        }

        seedInventoryItem("Bình 12kg Xám", 100, 30, 15, 380000.0, "Bình gas dân dụng 12kg van chụp/ngang tiêu chuẩn", "/products/binh-12kg-xam.jpg");
        seedInventoryItem("Bình 12kg Đỏ", 80, 25, 15, 390000.0, "Bình gas 12kg vỏ đỏ an toàn cao cấp", "/products/binh-12kg-do.jpg");
        seedInventoryItem("Bình 45kg Công Nghiệp", 30, 10, 5, 1350000.0, "Bình gas công nghiệp 45kg dành cho quán ăn, nhà hàng", "/products/binh-45kg-cong-nghiep.jpg");
        seedInventoryItem("Gas Lon Mini", 200, 50, 30, 25000.0, "Lon gas mini du lịch tiện lợi", "/products/gas-lon-mini.jpg");
    }

    private void seedInventoryItem(String type, int full, int empty, int warning, double defaultMinPrice, String description, String imageUrl) {
        try {
            if (inventoryRepository.findByContainerType(type).isEmpty() && !inventoryRepository.existsByContainerType(type)) {
                Inventory item = Inventory.builder()
                        .containerType(type)
                        .fullQuantity(full)
                        .emptyQuantity(empty)
                        .warningThreshold(warning)
                        .defaultMinPrice(defaultMinPrice)
                        .description(description)
                        .imageUrl(imageUrl)
                        .build();
                inventoryRepository.save(item);
                log.info("-> Đã nạp kho gas chuẩn: {} (Đầy: {}, Vỏ: {})", type, full, empty);
            }
        } catch (Exception ex) {
            log.warn("-> Lỗi tạo kho cho '{}': {}", type, ex.getMessage());
        }
    }

    /**
     * Gán ảnh đại diện cho từng loại bình gas khi cột image_url còn trống
     * (ảnh tĩnh được phục vụ từ frontend/public/products)
     */
    private void backfillInventoryImages() {
        Map<String, String> images = Map.of(
                "Bình 12kg Xám", "/products/binh-12kg-xam.jpg",
                "Bình 12kg Đỏ", "/products/binh-12kg-do.jpg",
                "Bình 45kg Công Nghiệp", "/products/binh-45kg-cong-nghiep.jpg",
                "Gas Lon Mini", "/products/gas-lon-mini.jpg"
        );
        try {
            inventoryRepository.findAll().forEach(inv -> {
                if (inv.getImageUrl() == null || inv.getImageUrl().isBlank()) {
                    String image = images.get(inv.getContainerType());
                    if (image != null) {
                        inv.setImageUrl(image);
                        inventoryRepository.save(inv);
                        log.info("-> Đã cập nhật ảnh sản phẩm cho {}: {}", inv.getContainerType(), image);
                    }
                }
            });
        } catch (Exception ex) {
            log.warn("-> Không thể cập nhật ảnh sản phẩm mặc định: {}", ex.getMessage());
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
                    .receiptUrl("/receipts/phieu-giao-gas-mau.png")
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

    /**
     * Seed 3 Nhà cung cấp gas mẫu (Petrolimex, Saigon Petro, TotalEnergies)
     */
    private void seedSuppliers() {
        try {
            seedSingleSupplier(
                    "Tổng Công Ty Gas Petrolimex",
                    "02838291234",
                    "Số 1 Khâm Thiên, Đống Đa, Hà Nội",
                    "0101234567",
                    "Ông Trần Minh Tuấn"
            );
            seedSingleSupplier(
                    "Saigon Petro (SP Gas)",
                    "02838225566",
                    "27 Nguyễn Thông, Quận 3, TP.HCM",
                    "0300588991",
                    "Bà Nguyễn Thị Lan"
            );
            seedSingleSupplier(
                    "TotalEnergies LPG Việt Nam",
                    "02838123456",
                    "Lô A2 Khu Công Nghiệp Cát Lái, TP. Thủ Đức, TP.HCM",
                    "0302445577",
                    "Ông Lê Hoàng Nam"
            );
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp danh sách Nhà cung cấp mẫu: {}", ex.getMessage());
        }
    }

    private void seedSingleSupplier(String name, String phone, String address, String taxCode, String contactPerson) {
        if (!supplierRepository.existsByNameIgnoreCase(name)) {
            supplierRepository.save(Supplier.builder()
                    .name(name)
                    .phone(phone)
                    .address(address)
                    .taxCode(taxCode)
                    .contactPerson(contactPerson)
                    .owedEmptyQty(0)
                    .isActive(true)
                    .build());
            log.info("-> Đã seed Nhà cung cấp mẫu: {}", name);
        }
    }

    /**
     * Seed bảng ánh xạ NCC - Mặt hàng: mỗi NCC cung cấp một số loại bình chính
     */
    private void seedSupplierItems() {
        try {
            if (supplierItemRepository.count() > 0) {
                return;
            }
            // Petrolimex: cung cấp bình 12kg Xám, 12kg Đỏ, 45kg
            seedSingleSupplierItem("Tổng Công Ty Gas Petrolimex", "Bình 12kg Xám", 300000.0, true);
            seedSingleSupplierItem("Tổng Công Ty Gas Petrolimex", "Bình 12kg Đỏ", 305000.0, false);
            seedSingleSupplierItem("Tổng Công Ty Gas Petrolimex", "Bình 45kg Công Nghiệp", 1150000.0, true);
            // Saigon Petro: cung cấp bình 12kg Đỏ, 12kg Xám, Gas Lon Mini
            seedSingleSupplierItem("Saigon Petro (SP Gas)", "Bình 12kg Đỏ", 305000.0, true);
            seedSingleSupplierItem("Saigon Petro (SP Gas)", "Bình 12kg Xám", 298000.0, false);
            seedSingleSupplierItem("Saigon Petro (SP Gas)", "Gas Lon Mini", 18000.0, true);
            // TotalEnergies: cung cấp bình 12kg Xám, 45kg
            seedSingleSupplierItem("TotalEnergies LPG Việt Nam", "Bình 12kg Xám", 298000.0, false);
            seedSingleSupplierItem("TotalEnergies LPG Việt Nam", "Bình 45kg Công Nghiệp", 1140000.0, false);
            seedSingleSupplierItem("TotalEnergies LPG Việt Nam", "Gas Lon Mini", 17500.0, true);
            log.info("-> Đã seed ánh xạ NCC-Mặt hàng mẫu");
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp ánh xạ NCC-Mặt hàng mẫu: {}", ex.getMessage());
        }
    }

    private void seedSingleSupplierItem(String supplierName, String gasTypeName, double unitPrice, boolean isPreferred) {
        Supplier supplier = supplierRepository.findByNameIgnoreCase(supplierName).orElse(null);
        if (supplier == null) {
            return;
        }
        if (!supplierItemRepository.existsBySupplierIdAndGasTypeName(supplier.getId(), gasTypeName)) {
            supplierItemRepository.save(SupplierItem.builder()
                    .supplier(supplier)
                    .gasTypeName(gasTypeName)
                    .unitPrice(unitPrice)
                    .isPreferred(isPreferred)
                    .isActive(true)
                    .build());
        }
    }

    /**
     * Seed lịch sử sổ công nợ vỏ NCC để màn đối chiếu có dữ liệu ngay sau khi reset
     */
    private void seedSupplierCylinderTransactions() {
        try {
            if (supplierCylinderTransactionRepository.count() > 0) {
                return;
            }
            User admin = userRepository.findByUsername("admin").orElse(null);
            seedCylinderHistory("Tổng Công Ty Gas Petrolimex", 20, 12, admin);
            seedCylinderHistory("Saigon Petro (SP Gas)", 30, 18, admin);
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp lịch sử sổ vỏ NCC: {}", ex.getMessage());
        }
    }

    /**
     * Seed vài đơn nhập hàng NCC để màn Báo cáo nhập hàng và cột "Giá nhập gần nhất"
     * có dữ liệu ngay sau reset. Đơn mẫu chỉ tạo chứng từ, KHÔNG ghi nhật ký kho /
     * sổ vỏ nợ vì tồn đầu kỳ đã được seed riêng (tránh cộng trùng).
     */
    private void seedPurchaseOrders() {
        try {
            if (purchaseOrderRepository.count() > 0) {
                return;
            }
            User admin = userRepository.findByUsername("admin").orElse(null);
            if (admin == null) {
                return;
            }

            seedSinglePurchaseOrder(
                    "PO-DEMO-0001", "Tổng Công Ty Gas Petrolimex", PurchaseOrderStatus.RECEIVED,
                    LocalDate.now().minusDays(12), false, admin,
                    new String[]{"Bình 12kg Xám", "Bình 45kg Công Nghiệp"},
                    new int[]{40, 10},
                    new double[]{300000.0, 1150000.0},
                    new int[]{15, 4},
                    new int[]{0, 0}
            );
            seedSinglePurchaseOrder(
                    "PO-DEMO-0002", "Saigon Petro (SP Gas)", PurchaseOrderStatus.RECEIVED,
                    LocalDate.now().minusDays(6), false, admin,
                    new String[]{"Bình 12kg Đỏ"},
                    new int[]{25},
                    new double[]{305000.0},
                    new int[]{8},
                    new int[]{0}
            );
            seedSinglePurchaseOrder(
                    "PO-DEMO-0003", "TotalEnergies LPG Việt Nam", PurchaseOrderStatus.CONFIRMED,
                    LocalDate.now().minusDays(1), true, admin,
                    new String[]{"Bình 12kg Xám"},
                    new int[]{30},
                    new double[]{298000.0},
                    new int[]{5},
                    new int[]{3}
            );
            log.info("-> Đã seed 3 đơn nhập hàng NCC mẫu (2 đã nhập kho, 1 chờ nhận)");
        } catch (Exception ex) {
            log.warn("-> Bỏ qua nạp đơn nhập hàng mẫu: {}", ex.getMessage());
        }
    }

    private void seedSinglePurchaseOrder(String orderCode, String supplierName, PurchaseOrderStatus status,
                                         LocalDate orderDate, boolean allowEmptyDebt, User createdBy,
                                         String[] containerTypes, int[] quantities, double[] unitPrices,
                                         int[] exchangedQty, int[] owedQty) {
        Supplier supplier = supplierRepository.findByNameIgnoreCase(supplierName).orElse(null);
        if (supplier == null) {
            return;
        }

        PurchaseOrder po = PurchaseOrder.builder()
                .orderCode(orderCode)
                .supplier(supplier)
                .createdBy(createdBy)
                .orderDate(orderDate)
                .expectedDate(orderDate.plusDays(1))
                .status(status)
                .allowEmptyDebt(allowEmptyDebt)
                .notes("Đơn mẫu dữ liệu demo")
                .createdAt(orderDate.atTime(8, 30))
                .build();

        for (int i = 0; i < containerTypes.length; i++) {
            Inventory inventory = inventoryRepository.findByContainerType(containerTypes[i]).orElse(null);
            if (inventory == null) {
                continue;
            }
            PurchaseOrderItem item = PurchaseOrderItem.builder()
                    .inventory(inventory)
                    .quantity(quantities[i])
                    .unitPrice(unitPrices[i])
                    .emptyExchangedQty(exchangedQty[i])
                    .emptyOwedQty(owedQty[i])
                    .build();
            item.calculateSubtotal();
            po.addItem(item);
        }

        if (po.getItems().isEmpty()) {
            return;
        }
        po.recalculateTotalAmount();
        purchaseOrderRepository.save(po);
    }

    private void seedCylinderHistory(String supplierName, int importQty, int returnedQty, User performedBy) {
        supplierRepository.findByNameIgnoreCase(supplierName).ifPresent(supplier -> {
            int current = supplier.getOwedEmptyQty() != null ? supplier.getOwedEmptyQty() : 0;
            LocalDateTime timestamp = LocalDateTime.now().minusDays(12);

            if (current > 0) {
                // Hồ sơ NCC đã có số dư, chỉ ghi một dòng đầu kỳ để sổ khớp với owedEmptyQty
                supplierCylinderTransactionRepository.save(SupplierCylinderTransaction.builder()
                        .supplier(supplier)
                        .transactionType(SupplierCylinderTransactionType.ADJUST)
                        .quantityChange(current)
                        .balanceAfter(current)
                        .performedBy(performedBy)
                        .notes("Số dư vỏ đầu kỳ")
                        .createdAt(timestamp)
                        .build());
                return;
            }

            int balance = importQty;
            supplierCylinderTransactionRepository.save(SupplierCylinderTransaction.builder()
                    .supplier(supplier)
                    .transactionType(SupplierCylinderTransactionType.DEBT_IMPORT)
                    .quantityChange(importQty)
                    .balanceAfter(balance)
                    .performedBy(performedBy)
                    .notes("Nhập hàng đợt đầu trong tháng")
                    .createdAt(timestamp)
                    .build());

            balance -= returnedQty;
            supplierCylinderTransactionRepository.save(SupplierCylinderTransaction.builder()
                    .supplier(supplier)
                    .transactionType(SupplierCylinderTransactionType.RETURN)
                    .quantityChange(-returnedQty)
                    .balanceAfter(balance)
                    .performedBy(performedBy)
                    .notes("Trả vỏ đợt 1")
                    .createdAt(timestamp.plusDays(5))
                    .build());

            supplier.setOwedEmptyQty(balance);
            supplierRepository.save(supplier);
            log.info("-> Đã seed sổ vỏ NCC {}: nhập {} - trả {} = còn nợ {}", supplierName, importQty, returnedQty, balance);
        });
    }
}
