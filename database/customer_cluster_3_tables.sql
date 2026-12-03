-- =========================================================================
-- CỤM KHÁCH HÀNG ĐẶT GAS & GIÁ RIÊNG (3 BẢNG MỚI - MS SQL SERVER)
-- Tác giả: Nhật Anh (Nhánh: feat/p1-customer-nhatanh)
-- Mục đích: Gửi Lạc ghép vào database/init_schema_and_data.sql
-- =========================================================================

USE [polyGasDB];
GO

-- 1. BẢNG CUSTOMER_PRICES (Giá riêng từng khách hàng theo loại bình)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'customer_prices')
BEGIN
    CREATE TABLE customer_prices (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        customer_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES customers(id),
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        current_price FLOAT NOT NULL DEFAULT 0 CHECK (current_price >= 0),
        previous_price FLOAT NULL,
        updated_at DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT UK_CustomerPrices_Customer_Inventory UNIQUE (customer_id, inventory_id)
    );
END
GO

-- 2. BẢNG CUSTOMER_ORDERS (Đơn đặt gas online của khách hàng)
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
        total_amount FLOAT NOT NULL DEFAULT 0 CHECK (total_amount >= 0),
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

-- Bổ sung khóa ngoại từ delivery_reports(customer_order_id) -> customer_orders(id)
IF EXISTS (SELECT * FROM sys.tables WHERE name = 'delivery_reports')
   AND COL_LENGTH('delivery_reports', 'customer_order_id') IS NOT NULL
   AND NOT EXISTS (SELECT * FROM sys.foreign_keys WHERE name = 'FK_DeliveryReports_CustomerOrder')
BEGIN
    ALTER TABLE delivery_reports
    ADD CONSTRAINT FK_DeliveryReports_CustomerOrder
    FOREIGN KEY (customer_order_id) REFERENCES customer_orders(id);
END
GO

-- 3. BẢNG CUSTOMER_ORDER_ITEMS (Chi tiết sản phẩm trong đơn khách đặt)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'customer_order_items')
BEGIN
    CREATE TABLE customer_order_items (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        customer_order_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES customer_orders(id),
        inventory_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES inventories(id),
        quantity INT NOT NULL CHECK (quantity > 0),
        unit_price FLOAT NOT NULL DEFAULT 0 CHECK (unit_price >= 0),
        subtotal FLOAT NOT NULL DEFAULT 0 CHECK (subtotal >= 0)
    );
END
GO
