-- Migration: mat_hang_ncc - thay ton_kho_id bằng ten_loai_gas
-- Chạy trong SQL Server Management Studio hoặc Azure Data Studio

-- 1. Thêm cột ten_loai_gas nếu chưa có
IF NOT EXISTS (
    SELECT 1 FROM sys.columns 
    WHERE object_id = OBJECT_ID(N'mat_hang_ncc') AND name = 'ten_loai_gas'
)
BEGIN
    ALTER TABLE mat_hang_ncc ADD ten_loai_gas NVARCHAR(100) NULL;
    PRINT N'Đã thêm cột ten_loai_gas vào mat_hang_ncc';
END

-- 2. Xóa FK ton_kho_id nếu tồn tại
IF EXISTS (
    SELECT 1 FROM sys.foreign_keys 
    WHERE parent_object_id = OBJECT_ID(N'mat_hang_ncc') 
    AND name = 'FK_MatHangNCC_TonKho'
)
BEGIN
    ALTER TABLE mat_hang_ncc DROP CONSTRAINT FK_MatHangNCC_TonKho;
    PRINT N'Đã xóa FK FK_MatHangNCC_TonKho';
END

-- 3. Xóa cột ton_kho_id nếu còn tồn tại
IF EXISTS (
    SELECT 1 FROM sys.columns 
    WHERE object_id = OBJECT_ID(N'mat_hang_ncc') AND name = 'ton_kho_id'
)
BEGIN
    ALTER TABLE mat_hang_ncc DROP COLUMN ton_kho_id;
    PRINT N'Đã xóa cột ton_kho_id khỏi mat_hang_ncc';
END

-- 4. Set NOT NULL cho ten_loai_gas (sau khi đã có dữ liệu)
IF EXISTS (
    SELECT 1 FROM sys.columns 
    WHERE object_id = OBJECT_ID(N'mat_hang_ncc') AND name = 'ten_loai_gas' AND is_nullable = 1
)
BEGIN
    -- Fill default cho dòng cũ nếu có
    UPDATE mat_hang_ncc SET ten_loai_gas = N'Chưa cấu hình' WHERE ten_loai_gas IS NULL;
    
    ALTER TABLE mat_hang_ncc ALTER COLUMN ten_loai_gas NVARCHAR(100) NOT NULL;
    PRINT N'Đã chuyển ten_loai_gas sang NOT NULL';
END

-- 5. Thêm unique constraint nếu chưa có
IF NOT EXISTS (
    SELECT 1 FROM sys.key_constraints 
    WHERE name = 'UK_MatHangNCC_NCC_LoaiGas'
)
BEGIN
    ALTER TABLE mat_hang_ncc 
    ADD CONSTRAINT UK_MatHangNCC_NCC_LoaiGas UNIQUE (nha_cung_cap_id, ten_loai_gas);
    PRINT N'Đã thêm unique constraint UK_MatHangNCC_NCC_LoaiGas';
END

-- 6. Thêm cột ten_loai_gas vào chi_tiet_don_nhap nếu chưa có
IF NOT EXISTS (
    SELECT 1 FROM sys.columns 
    WHERE object_id = OBJECT_ID(N'chi_tiet_don_nhap') AND name = 'ten_loai_gas'
)
BEGIN
    ALTER TABLE chi_tiet_don_nhap ADD ten_loai_gas NVARCHAR(100) NULL;
    PRINT N'Đã thêm cột ten_loai_gas vào chi_tiet_don_nhap';
END

-- 7. Cho phép ton_kho_id NULL trong chi_tiet_don_nhap
IF EXISTS (
    SELECT 1 FROM sys.columns 
    WHERE object_id = OBJECT_ID(N'chi_tiet_don_nhap') AND name = 'ton_kho_id' AND is_nullable = 0
)
BEGIN
    ALTER TABLE chi_tiet_don_nhap ALTER COLUMN ton_kho_id UNIQUEIDENTIFIER NULL;
    PRINT N'Đã chuyển chi_tiet_don_nhap.ton_kho_id sang NULL';
END

PRINT N'=== Migration hoàn tất ===';
