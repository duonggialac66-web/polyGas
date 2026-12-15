-- Phase 1 - P1-1: Tạo bảng nhật ký kho
-- Thực hiện: 2024-12-13

USE [polyGasDB];
GO

-- Tạo bảng nhat_ky_kho
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'nhat_ky_kho')
BEGIN
    CREATE TABLE nhat_ky_kho (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ton_kho_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES ton_kho(id),
        loai_binh NVARCHAR(100) NOT NULL,
        loai_giao_dich NVARCHAR(20) NOT NULL,
        huong NVARCHAR(10) NOT NULL,
        so_luong INT NOT NULL,
        ton_truoc INT NOT NULL,
        ton_sau INT NOT NULL,
        loai_tham_chieu NVARCHAR(30) NOT NULL,
        ma_tham_chieu NVARCHAR(100) NOT NULL,
        idempotency_key VARCHAR(200) NOT NULL UNIQUE,
        ghi_chu NVARCHAR(500) NULL,
        nguoi_thuc_hien_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        
        CONSTRAINT CK_NhatKyKho_Huong CHECK (huong IN ('IN', 'OUT')),
        CONSTRAINT CK_NhatKyKho_SoLuong CHECK (so_luong > 0)
    );

    -- Index
    CREATE NONCLUSTERED INDEX IX_NhatKyKho_ContainerType ON nhat_ky_kho(loai_binh);
    CREATE NONCLUSTERED INDEX IX_NhatKyKho_CreatedAt ON nhat_ky_kho(ngay_tao DESC);
    CREATE NONCLUSTERED INDEX IX_NhatKyKho_ReferenceId ON nhat_ky_kho(ma_tham_chieu);
    CREATE UNIQUE NONCLUSTERED INDEX UK_NhatKyKho_IdempotencyKey ON nhat_ky_kho(idempotency_key);

    PRINT 'Đã tạo bảng nhat_ky_kho';
END
ELSE
BEGIN
    PRINT 'Bảng nhat_ky_kho đã tồn tại';
END
GO
