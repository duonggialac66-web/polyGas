-- =========================================================================
-- HỆ THỐNG POLYGAS ENTERPRISE V3 - GAS DELIVERY MANAGEMENT SYSTEM
-- KỊCH BẢN KHỞI TẠO & NÂNG CẤP CSDL MS SQL SERVER (21 BẢNG CHUẨN 3NF)
-- Ghi chú: Hỗ trợ chạy an toàn trên cả CSDL mới và CSDL đã có sẵn 8 bảng cũ.
-- =========================================================================

IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = N'polyGasDB')
BEGIN
    CREATE DATABASE [polyGasDB];
END
GO

USE [polyGasDB];
GO

-- =========================================================================
-- PHẦN 1: 8 BẢNG NỀN TẢNG (Tạo mới nếu chưa có + ALTER cột mở rộng V3)
-- =========================================================================

-- 1. BẢNG USERS (Người dùng, Nhân viên & Khách hàng)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'users')
BEGIN
    CREATE TABLE users (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        name NVARCHAR(255) NOT NULL,
        username NVARCHAR(100) NOT NULL UNIQUE,
        password NVARCHAR(255) NOT NULL,
        role NVARCHAR(50) NOT NULL DEFAULT 'EMPLOYEE',
        phone NVARCHAR(20) NULL,
        start_date DATE NULL,
        status NVARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
        base_salary FLOAT NOT NULL DEFAULT 0,
        avatar_url NVARCHAR(500) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 2. BẢNG CUSTOMERS (Danh bạ Khách hàng)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'customers')
BEGIN
    CREATE TABLE customers (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        user_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES users(id),
        name NVARCHAR(255) NOT NULL,
        phone NVARCHAR(20) NULL,
        address NVARCHAR(500) NULL,
        latitude FLOAT NULL,
        longitude FLOAT NULL,
        customer_tier NVARCHAR(20) NOT NULL DEFAULT 'LE',
        owed_empty_qty INT NOT NULL DEFAULT 0 CHECK (owed_empty_qty >= 0),
        avg_refill_days INT NULL,
        last_order_date DATE NULL,
        notes NVARCHAR(MAX) NULL,
        name_hash NVARCHAR(255) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE UNIQUE NONCLUSTERED INDEX IX_Customers_NameHash ON customers(name_hash) WHERE name_hash IS NOT NULL;
    CREATE UNIQUE NONCLUSTERED INDEX IX_Customers_UserId ON customers(user_id) WHERE user_id IS NOT NULL;
END
ELSE
BEGIN
    IF COL_LENGTH('customers', 'user_id') IS NULL
        ALTER TABLE customers ADD user_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES users(id);
    IF COL_LENGTH('customers', 'customer_tier') IS NULL
        ALTER TABLE customers ADD customer_tier NVARCHAR(20) NOT NULL DEFAULT 'LE';
    IF COL_LENGTH('customers', 'owed_empty_qty') IS NULL
        ALTER TABLE customers ADD owed_empty_qty INT NOT NULL DEFAULT 0;
    IF COL_LENGTH('customers', 'avg_refill_days') IS NULL
        ALTER TABLE customers ADD avg_refill_days INT NULL;
    IF COL_LENGTH('customers', 'last_order_date') IS NULL
        ALTER TABLE customers ADD last_order_date DATE NULL;
    IF NOT EXISTS (SELECT * FROM sys.indexes WHERE name = 'IX_Customers_UserId' AND object_id = OBJECT_ID('customers'))
        CREATE UNIQUE NONCLUSTERED INDEX IX_Customers_UserId ON customers(user_id) WHERE user_id IS NOT NULL;
END
GO

-- 3. BẢNG INVENTORIES (Kho hàng bình gas)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'inventories')
BEGIN
    CREATE TABLE inventories (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        container_type NVARCHAR(100) NOT NULL UNIQUE,
        full_quantity INT NOT NULL DEFAULT 0 CHECK (full_quantity >= 0),
        empty_quantity INT NOT NULL DEFAULT 0 CHECK (empty_quantity >= 0),
        warning_threshold INT NOT NULL DEFAULT 10,
        default_min_price FLOAT NOT NULL DEFAULT 0,
        description NVARCHAR(500) NULL,
        image_url NVARCHAR(500) NULL,
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
ELSE
BEGIN
    IF COL_LENGTH('inventories', 'default_min_price') IS NULL
        ALTER TABLE inventories ADD default_min_price FLOAT NOT NULL DEFAULT 0;
    IF COL_LENGTH('inventories', 'description') IS NULL
        ALTER TABLE inventories ADD description NVARCHAR(500) NULL;
    IF COL_LENGTH('inventories', 'image_url') IS NULL
        ALTER TABLE inventories ADD image_url NVARCHAR(500) NULL;
END
GO

-- 4. BẢNG DELIVERY_REPORTS (Báo cáo Giao hàng & Thu hồi vỏ)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'delivery_reports')
BEGIN
    CREATE TABLE delivery_reports (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        employee_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES users(id),
        report_date DATE NOT NULL,
        customer_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES customers(id),
        customer_name NVARCHAR(255) NOT NULL,
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        customer_order_id UNIQUEIDENTIFIER NULL,
        quantity INT NOT NULL CHECK (quantity > 0),
        empty_returned_qty INT NOT NULL DEFAULT 0 CHECK (empty_returned_qty >= 0),
        damaged_empty_qty INT NOT NULL DEFAULT 0 CHECK (damaged_empty_qty >= 0),
        unit_price FLOAT NOT NULL DEFAULT 0,
        total FLOAT NOT NULL DEFAULT 0,
        actual_received FLOAT NOT NULL DEFAULT 0,
        payment_status NVARCHAR(20) NOT NULL DEFAULT 'PAID',
        notes NVARCHAR(MAX) NULL,
        receipt_url NVARCHAR(500) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_DeliveryReports_Employee_Date ON delivery_reports(employee_id, report_date);
    CREATE NONCLUSTERED INDEX IX_DeliveryReports_PaymentStatus ON delivery_reports(payment_status);
    CREATE NONCLUSTERED INDEX IX_DeliveryReports_Inventory ON delivery_reports(inventory_id);
END
ELSE
BEGIN
    IF COL_LENGTH('delivery_reports', 'customer_order_id') IS NULL
        ALTER TABLE delivery_reports ADD customer_order_id UNIQUEIDENTIFIER NULL;
    IF COL_LENGTH('delivery_reports', 'empty_returned_qty') IS NULL
        ALTER TABLE delivery_reports ADD empty_returned_qty INT NOT NULL DEFAULT 0;
    IF COL_LENGTH('delivery_reports', 'damaged_empty_qty') IS NULL
        ALTER TABLE delivery_reports ADD damaged_empty_qty INT NOT NULL DEFAULT 0;
END
GO

-- 5. BẢNG EXPENSES (Chi phí phát sinh hàng ngày)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'expenses')
BEGIN
    CREATE TABLE expenses (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        employee_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES users(id),
        expense_date DATE NOT NULL,
        description NVARCHAR(500) NOT NULL,
        amount FLOAT NOT NULL CHECK (amount > 0),
        notes NVARCHAR(MAX) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_Expenses_Employee_Date ON expenses(employee_id, expense_date);
END
GO

-- 6. BẢNG SALARY_FORMULAS (Công thức tính lương động SpEL)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'salary_formulas')
BEGIN
    CREATE TABLE salary_formulas (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        name NVARCHAR(255) NOT NULL,
        formula_expression NVARCHAR(1000) NOT NULL,
        is_active BIT NOT NULL DEFAULT 1,
        effective_date DATE NOT NULL,
        description NVARCHAR(1000) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 7. BẢNG MONTHLY_SALARY_INPUTS (Biến số & Bảng Lương Tháng)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'monthly_salary_inputs')
BEGIN
    CREATE TABLE monthly_salary_inputs (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        employee_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES users(id),
        salary_formula_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES salary_formulas(id),
        month NVARCHAR(7) NOT NULL,
        work_days FLOAT NOT NULL DEFAULT 26.0,
        overtime FLOAT NOT NULL DEFAULT 1.0,
        bonus FLOAT NOT NULL DEFAULT 0,
        commission_total FLOAT NOT NULL DEFAULT 0,
        calculated_salary FLOAT NOT NULL DEFAULT 0,
        is_finalized BIT NOT NULL DEFAULT 0,
        finalized_at DATETIME2 NULL,
        finalized_by NVARCHAR(100) NULL,
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT UK_Salary_Employee_Month UNIQUE (employee_id, month)
    );
    CREATE NONCLUSTERED INDEX IX_Salary_Formula ON monthly_salary_inputs(salary_formula_id);
END
ELSE
BEGIN
    IF COL_LENGTH('monthly_salary_inputs', 'commission_total') IS NULL
        ALTER TABLE monthly_salary_inputs ADD commission_total FLOAT NOT NULL DEFAULT 0;
    IF COL_LENGTH('monthly_salary_inputs', 'is_finalized') IS NULL
        ALTER TABLE monthly_salary_inputs ADD is_finalized BIT NOT NULL DEFAULT 0;
    IF COL_LENGTH('monthly_salary_inputs', 'finalized_at') IS NULL
        ALTER TABLE monthly_salary_inputs ADD finalized_at DATETIME2 NULL;
    IF COL_LENGTH('monthly_salary_inputs', 'finalized_by') IS NULL
        ALTER TABLE monthly_salary_inputs ADD finalized_by NVARCHAR(100) NULL;
END
GO

-- 8. BẢNG SALARY_CONFIGS (Cấu hình hoa hồng theo loại bình)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'salary_configs')
BEGIN
    CREATE TABLE salary_configs (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        inventory_id UNIQUEIDENTIFIER NOT NULL UNIQUE FOREIGN KEY REFERENCES inventories(id),
        commission_per_unit FLOAT NOT NULL DEFAULT 0,
        milestone_bonus_threshold INT NULL,
        milestone_bonus_amount FLOAT NULL,
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- =========================================================================
-- PHẦN 2: 13 BẢNG MỚI POLYGAS ENTERPRISE V3
-- =========================================================================

-- 9. BẢNG CUSTOMER_PRICES (Giá riêng từng khách hàng theo loại bình)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'customer_prices')
BEGIN
    CREATE TABLE customer_prices (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        customer_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES customers(id),
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        current_price FLOAT NOT NULL DEFAULT 0,
        previous_price FLOAT NULL,
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT UK_CustomerPrices_Customer_Inventory UNIQUE (customer_id, inventory_id)
    );
END
GO

-- 10. BẢNG CUSTOMER_ORDERS (Đơn đặt gas online của khách hàng)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'customer_orders')
BEGIN
    CREATE TABLE customer_orders (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        order_code NVARCHAR(50) NOT NULL UNIQUE,
        customer_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES customers(id),
        assigned_employee_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES users(id),
        delivery_address NVARCHAR(500) NOT NULL,
        latitude FLOAT NULL,
        longitude FLOAT NULL,
        total_amount FLOAT NOT NULL DEFAULT 0,
        status NVARCHAR(20) NOT NULL DEFAULT 'PENDING',
        cancel_reason NVARCHAR(500) NULL,
        notes NVARCHAR(1000) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_CustomerOrders_Status ON customer_orders(status);
    CREATE NONCLUSTERED INDEX IX_CustomerOrders_Employee ON customer_orders(assigned_employee_id);
END
GO

-- Bổ sung FK từ delivery_reports(customer_order_id) -> customer_orders(id)
IF NOT EXISTS (SELECT * FROM sys.foreign_keys WHERE name = 'FK_DeliveryReports_CustomerOrder')
BEGIN
    ALTER TABLE delivery_reports
    ADD CONSTRAINT FK_DeliveryReports_CustomerOrder
    FOREIGN KEY (customer_order_id) REFERENCES customer_orders(id);
END
GO

-- 11. BẢNG CUSTOMER_ORDER_ITEMS (Chi tiết sản phẩm trong đơn khách đặt)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'customer_order_items')
BEGIN
    CREATE TABLE customer_order_items (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        customer_order_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES customer_orders(id),
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        quantity INT NOT NULL CHECK (quantity > 0),
        unit_price FLOAT NOT NULL DEFAULT 0,
        subtotal FLOAT NOT NULL DEFAULT 0
    );
END
GO

-- 12. BẢNG SUPPLIERS (Nhà cung cấp & Theo dõi nợ vỏ NCC)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'suppliers')
BEGIN
    CREATE TABLE suppliers (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        name NVARCHAR(255) NOT NULL,
        phone NVARCHAR(20) NULL,
        address NVARCHAR(500) NULL,
        tax_code NVARCHAR(50) NULL,
        contact_person NVARCHAR(255) NULL,
        owed_empty_qty INT NOT NULL DEFAULT 0 CHECK (owed_empty_qty >= 0),
        is_active BIT NOT NULL DEFAULT 1,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 13. BẢNG PURCHASE_ORDERS (Đơn nhập hàng Nhà cung cấp)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'purchase_orders')
BEGIN
    CREATE TABLE purchase_orders (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        order_code NVARCHAR(50) NOT NULL UNIQUE,
        supplier_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES suppliers(id),
        created_by UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES users(id),
        order_date DATE NOT NULL,
        expected_date DATE NULL,
        status NVARCHAR(20) NOT NULL DEFAULT 'DRAFT',
        allow_empty_debt BIT NOT NULL DEFAULT 0,
        total_amount FLOAT NOT NULL DEFAULT 0,
        notes NVARCHAR(1000) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 14. BẢNG PURCHASE_ORDER_ITEMS (Chi tiết mặt hàng nhập & đổi/nợ vỏ NCC)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'purchase_order_items')
BEGIN
    CREATE TABLE purchase_order_items (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        purchase_order_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES purchase_orders(id),
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        quantity INT NOT NULL CHECK (quantity > 0),
        empty_exchanged_qty INT NOT NULL DEFAULT 0 CHECK (empty_exchanged_qty >= 0),
        empty_owed_qty INT NOT NULL DEFAULT 0 CHECK (empty_owed_qty >= 0),
        unit_price FLOAT NOT NULL DEFAULT 0,
        subtotal FLOAT NOT NULL DEFAULT 0
    );
END
GO

-- 15. BẢNG INVENTORY_BATCHES (Phân lô nhập kho & Hạn kiểm định)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'inventory_batches')
BEGIN
    CREATE TABLE inventory_batches (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        batch_code NVARCHAR(50) NOT NULL UNIQUE,
        purchase_order_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES purchase_orders(id),
        supplier_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES suppliers(id),
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        import_date DATE NOT NULL,
        quantity_imported INT NOT NULL CHECK (quantity_imported >= 0),
        remaining_quantity INT NOT NULL CHECK (remaining_quantity >= 0),
        import_price FLOAT NOT NULL DEFAULT 0,
        inspection_expiry DATE NULL,
        notes NVARCHAR(500) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 16. BẢNG STOCK_TRANSACTIONS (Nhật ký xuất/nhập/điều chỉnh kho)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'stock_transactions')
BEGIN
    CREATE TABLE stock_transactions (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        batch_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES inventory_batches(id),
        performed_by UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES users(id),
        transaction_type NVARCHAR(20) NOT NULL,
        quantity_change INT NOT NULL,
        quantity_before INT NOT NULL,
        quantity_after INT NOT NULL,
        reference_id NVARCHAR(100) NULL,
        notes NVARCHAR(500) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_StockTransactions_Inventory_Date ON stock_transactions(inventory_id, created_at);
END
GO

-- 17. BẢNG STOCKTAKES (Phiếu kiểm kê kho định kỳ)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'stocktakes')
BEGIN
    CREATE TABLE stocktakes (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        stocktake_code NVARCHAR(50) NOT NULL UNIQUE,
        created_by UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES users(id),
        stocktake_date DATE NOT NULL,
        status NVARCHAR(20) NOT NULL DEFAULT 'DRAFT',
        notes NVARCHAR(1000) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 18. BẢNG STOCKTAKE_ITEMS (Chi tiết đối chiếu tồn hệ thống vs thực tế)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'stocktake_items')
BEGIN
    CREATE TABLE stocktake_items (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        stocktake_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES stocktakes(id),
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        system_full_qty INT NOT NULL DEFAULT 0,
        actual_full_qty INT NOT NULL DEFAULT 0,
        system_empty_qty INT NOT NULL DEFAULT 0,
        actual_empty_qty INT NOT NULL DEFAULT 0,
        diff_full INT NOT NULL DEFAULT 0,
        diff_empty INT NOT NULL DEFAULT 0,
        notes NVARCHAR(500) NULL
    );
END
GO

-- 19. BẢNG DOCUMENT_CHANGE_LOGS (Nhật ký sửa/hủy phiếu bắt buộc lý do)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'document_change_logs')
BEGIN
    CREATE TABLE document_change_logs (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        performed_by UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES users(id),
        document_type NVARCHAR(50) NOT NULL,
        document_id UNIQUEIDENTIFIER NOT NULL,
        document_code NVARCHAR(100) NULL,
        action_type NVARCHAR(20) NOT NULL,
        reason NVARCHAR(1000) NOT NULL,
        old_data_json NVARCHAR(MAX) NULL,
        new_data_json NVARCHAR(MAX) NULL,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_DocumentChangeLogs_Type_Id ON document_change_logs(document_type, document_id);
END
GO

-- 20. BẢNG EMPLOYEE_LOCATIONS (Định vị GPS trực tiếp của Shipper)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'employee_locations')
BEGIN
    CREATE TABLE employee_locations (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        employee_id UNIQUEIDENTIFIER NOT NULL UNIQUE FOREIGN KEY REFERENCES users(id),
        latitude FLOAT NOT NULL,
        longitude FLOAT NOT NULL,
        availability_status NVARCHAR(20) NOT NULL DEFAULT 'OFFLINE',
        active_orders_count INT NOT NULL DEFAULT 0,
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 21. BẢNG NOTIFICATIONS (Thông báo Real-time)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'notifications')
BEGIN
    CREATE TABLE notifications (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        recipient_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES users(id),
        title NVARCHAR(255) NOT NULL,
        message NVARCHAR(1000) NOT NULL,
        type NVARCHAR(50) NOT NULL,
        reference_id NVARCHAR(100) NULL,
        is_read BIT NOT NULL DEFAULT 0,
        created_at DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_Notifications_Recipient_Read ON notifications(recipient_id, is_read);
END
GO

-- =========================================================================
-- PHẦN 3: DỮ LIỆU BAN ĐẦU MẪU (INITIAL SEED DATA CHUẨN POLYGAS)
-- Lưu ý: DataInitializer.java trong Spring Boot cũng tự động seed khi khởi động.
-- =========================================================================

IF NOT EXISTS (SELECT * FROM users WHERE username = 'admin')
BEGIN
    INSERT INTO users (id, name, username, password, role, phone, start_date, status, base_salary)
    VALUES (NEWID(), N'Quản trị viên PolyGas', 'admin', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', 'ADMIN', '0901234567', '2026-01-01', 'ACTIVE', 15000000);
END

IF NOT EXISTS (SELECT * FROM users WHERE username = 'shipper01')
BEGIN
    INSERT INTO users (id, name, username, password, role, phone, start_date, status, base_salary)
    VALUES (NEWID(), N'Nguyễn Văn Giao', 'shipper01', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', 'EMPLOYEE', '0987654321', '2026-02-01', 'ACTIVE', 7000000);
END

IF NOT EXISTS (SELECT * FROM users WHERE username = 'shipper02')
BEGIN
    INSERT INTO users (id, name, username, password, role, phone, start_date, status, base_salary)
    VALUES (NEWID(), N'Trần Văn Tốc', 'shipper02', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', 'EMPLOYEE', '0933445566', '2026-03-01', 'ACTIVE', 6800000);
END

IF NOT EXISTS (SELECT * FROM users WHERE username = 'accountant01')
BEGIN
    INSERT INTO users (id, name, username, password, role, phone, start_date, status, base_salary)
    VALUES (NEWID(), N'Trần Thị Hạnh', 'accountant01', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', 'ADMIN', '0912345678', '2026-02-15', 'ACTIVE', 10000000);
END

IF NOT EXISTS (SELECT * FROM users WHERE username = 'customer01')
BEGIN
    INSERT INTO users (id, name, username, password, role, phone, start_date, status, base_salary)
    VALUES (NEWID(), N'Quán Ăn Bình Dân Cô Ba', 'customer01', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', 'CUSTOMER', '0912345679', '2026-03-01', 'ACTIVE', 0);
END

DECLARE @idXam UNIQUEIDENTIFIER = NEWID();
DECLARE @idDo UNIQUEIDENTIFIER = NEWID();
DECLARE @id45kg UNIQUEIDENTIFIER = NEWID();
DECLARE @idMini UNIQUEIDENTIFIER = NEWID();

IF NOT EXISTS (SELECT * FROM inventories WHERE container_type = N'Bình 12kg Xám')
BEGIN
    INSERT INTO inventories (id, container_type, full_quantity, empty_quantity, warning_threshold, default_min_price, image_url)
    VALUES (@idXam, N'Bình 12kg Xám', 100, 30, 15, 380000, N'/products/binh-12kg-xam.jpg');

    INSERT INTO salary_configs (id, inventory_id, commission_per_unit, milestone_bonus_threshold, milestone_bonus_amount)
    VALUES (NEWID(), @idXam, 15000, 100, 500000);
END

IF NOT EXISTS (SELECT * FROM inventories WHERE container_type = N'Bình 12kg Đỏ')
BEGIN
    INSERT INTO inventories (id, container_type, full_quantity, empty_quantity, warning_threshold, default_min_price, image_url)
    VALUES (@idDo, N'Bình 12kg Đỏ', 80, 25, 15, 390000, N'/products/binh-12kg-do.jpg');

    INSERT INTO salary_configs (id, inventory_id, commission_per_unit, milestone_bonus_threshold, milestone_bonus_amount)
    VALUES (NEWID(), @idDo, 15000, 100, 500000);
END

IF NOT EXISTS (SELECT * FROM inventories WHERE container_type = N'Bình 45kg Công Nghiệp')
BEGIN
    INSERT INTO inventories (id, container_type, full_quantity, empty_quantity, warning_threshold, default_min_price, image_url)
    VALUES (@id45kg, N'Bình 45kg Công Nghiệp', 30, 10, 5, 1350000, N'/products/binh-45kg-cong-nghiep.jpg');

    INSERT INTO salary_configs (id, inventory_id, commission_per_unit, milestone_bonus_threshold, milestone_bonus_amount)
    VALUES (NEWID(), @id45kg, 50000, 30, 1000000);
END

IF NOT EXISTS (SELECT * FROM inventories WHERE container_type = N'Gas Lon Mini')
BEGIN
    INSERT INTO inventories (id, container_type, full_quantity, empty_quantity, warning_threshold, default_min_price, image_url)
    VALUES (@idMini, N'Gas Lon Mini', 200, 50, 30, 25000, N'/products/gas-lon-mini.jpg');

    INSERT INTO salary_configs (id, inventory_id, commission_per_unit)
    VALUES (NEWID(), @idMini, 2000);
END

-- Bổ sung ảnh hiển thị cho 4 loại bình chuẩn (áp dụng cả với DB đã có sẵn dữ liệu)
UPDATE inventories SET image_url = N'/products/binh-12kg-xam.jpg'
    WHERE container_type = N'Bình 12kg Xám' AND (image_url IS NULL OR LTRIM(RTRIM(image_url)) = '');
UPDATE inventories SET image_url = N'/products/binh-12kg-do.jpg'
    WHERE container_type = N'Bình 12kg Đỏ' AND (image_url IS NULL OR LTRIM(RTRIM(image_url)) = '');
UPDATE inventories SET image_url = N'/products/binh-45kg-cong-nghiep.jpg'
    WHERE container_type = N'Bình 45kg Công Nghiệp' AND (image_url IS NULL OR LTRIM(RTRIM(image_url)) = '');
UPDATE inventories SET image_url = N'/products/gas-lon-mini.jpg'
    WHERE container_type = N'Gas Lon Mini' AND (image_url IS NULL OR LTRIM(RTRIM(image_url)) = '');

IF NOT EXISTS (SELECT * FROM salary_formulas WHERE name = N'Công thức lương chuẩn PolyGas 2026')
BEGIN
    INSERT INTO salary_formulas (id, name, formula_expression, is_active, effective_date, description)
    VALUES (NEWID(), N'Công thức lương chuẩn PolyGas 2026',
            N'(#baseSalary / 26 * #workDays) + (#commissionTotal * #overtime) + #bonus',
            1, '2026-01-01',
            N'Công thức chuẩn: (Lương cơ bản / 26 * Ngày công) + (Hoa hồng * Hệ số tăng ca) + Thưởng/Phụ cấp');
END

-- 3 NHÀ CUNG CẤP MẪU (Petrolimex, Saigon Petro, TotalEnergies)
IF NOT EXISTS (SELECT * FROM suppliers WHERE name = N'Tổng Công Ty Gas Petrolimex')
BEGIN
    INSERT INTO suppliers (id, name, phone, address, tax_code, contact_person, owed_empty_qty, is_active)
    VALUES (NEWID(), N'Tổng Công Ty Gas Petrolimex', '02838291234', N'Số 1 Khâm Thiên, Đống Đa, Hà Nội', '0101234567', N'Ông Trần Minh Tuấn', 0, 1);
END

IF NOT EXISTS (SELECT * FROM suppliers WHERE name = N'Saigon Petro (SP Gas)')
BEGIN
    INSERT INTO suppliers (id, name, phone, address, tax_code, contact_person, owed_empty_qty, is_active)
    VALUES (NEWID(), N'Saigon Petro (SP Gas)', '02838225566', N'27 Nguyễn Thông, Quận 3, TP.HCM', '0300588991', N'Bà Nguyễn Thị Lan', 0, 1);
END

IF NOT EXISTS (SELECT * FROM suppliers WHERE name = N'TotalEnergies LPG Việt Nam')
BEGIN
    INSERT INTO suppliers (id, name, phone, address, tax_code, contact_person, owed_empty_qty, is_active)
    VALUES (NEWID(), N'TotalEnergies LPG Việt Nam', '02838123456', N'Lô A2 Khu Công Nghiệp Cát Lái, TP. Thủ Đức, TP.HCM', '0302445577', N'Ông Lê Hoàng Nam', 0, 1);
END
GO
