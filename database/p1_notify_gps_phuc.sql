-- =========================================================================
-- DDL SQL GIAI ĐOẠN 1 - PHÂN HỆ TRỌNG PHÚC (GPS & THÔNG BÁO)
-- Tạo 2 bảng mới chuẩn MS SQL Server (đồng bộ với database/init_schema_and_data.sql)
-- =========================================================================

USE [polyGasDB];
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
