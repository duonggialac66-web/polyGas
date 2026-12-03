-- =========================================================================
-- HỆ THỐNG POLYGAS ENTERPRISE - SỬA LỖI FONT TIẾNG VIỆT & CHUYỂN TOÀN BỘ CỘT SANG NVARCHAR
-- =========================================================================
-- Hướng dẫn: Mở SQL Server Management Studio (SSMS), chọn database polyGasDB và bấm Execute (F5)

USE [polyGasDB];
GO

-- 1. CHUYỂN TOÀN BỘ CÁC CỘT CHỨA CHỮ SANG KIỂU NVARCHAR (HỖ TRỢ UNICODE TIẾNG VIỆT CÓ DẤU)
PRINT N'>>> Đang chuyển đổi cấu trúc các cột sang NVARCHAR...';

-- Bảng users
ALTER TABLE users ALTER COLUMN name NVARCHAR(255) NOT NULL;
GO

-- Bảng customers
ALTER TABLE customers ALTER COLUMN name NVARCHAR(255) NOT NULL;
ALTER TABLE customers ALTER COLUMN address NVARCHAR(500) NULL;
GO

-- Bảng inventories (Loại bình)
-- Nếu có khóa UNIQUE cần kiểm tra hoặc đổi kiểu trực tiếp
ALTER TABLE inventories ALTER COLUMN container_type NVARCHAR(100) NOT NULL;
GO

-- Bảng delivery_reports
ALTER TABLE delivery_reports ALTER COLUMN customer_name NVARCHAR(255) NOT NULL;
GO

-- Bảng expenses
ALTER TABLE expenses ALTER COLUMN description NVARCHAR(500) NOT NULL;
GO

-- Bảng salary_formulas
ALTER TABLE salary_formulas ALTER COLUMN name NVARCHAR(255) NOT NULL;
ALTER TABLE salary_formulas ALTER COLUMN description NVARCHAR(1000) NULL;
GO

PRINT N'>>> Đã chuyển thành công các cột sang kiểu dữ liệu NVARCHAR!';
GO

-- 2. CẬP NHẬT LẠI DỮ LIỆU ĐANG BỊ DẤU HỎI CHẤM (?) THÀNH TIẾNG VIỆT CHUẨN CÓ DẤU
PRINT N'>>> Đang cập nhật dữ liệu tiếng Việt có dấu chuẩn vào bảng users...';

-- Sửa bảng users với tiền tố N'...'
UPDATE users 
SET name = N'Quản trị viên PolyGas' 
WHERE username = 'admin' OR name LIKE N'%PolyGas%' OR name LIKE N'%OriginGas%' OR name LIKE N'%Qu?n%';

UPDATE users 
SET name = N'Nguyễn Văn Giao' 
WHERE username = 'shipper01' OR name LIKE N'%Nguy?n%';

UPDATE users 
SET name = N'Trần Thị Hạnh' 
WHERE name LIKE N'%H?nh%' OR name LIKE N'%Tr?n Th?%';

UPDATE users 
SET name = N'Trần Văn Tặc' 
WHERE name LIKE N'%T?c%' OR name LIKE N'%Tr?n Van%';

-- Cập nhật bảng inventories (Kho bình gas)
UPDATE inventories SET container_type = N'Bình 12kg Xám' WHERE container_type LIKE N'%12kg%X%';
UPDATE inventories SET container_type = N'Bình 12kg Đỏ' WHERE container_type LIKE N'%12kg%%';
UPDATE inventories SET container_type = N'Bình 45kg Công Nghiệp' WHERE container_type LIKE N'%45kg%';
UPDATE inventories SET container_type = N'Gas Lon Mini' WHERE container_type LIKE N'%Mini%';

-- Cập nhật bảng salary_formulas
UPDATE salary_formulas 
SET name = N'Công thức lương chuẩn PolyGas 2026',
    description = N'Công thức chuẩn: (Lương cơ bản / 26 * Ngày công) + (Hoa hồng * Hệ số tăng ca) + Thưởng/Phụ cấp'
WHERE is_active = 1;

PRINT N'>>> HOÀN TẤT! Dữ liệu đã hiển thị đầy đủ tiếng Việt có dấu trong SSMS!';
GO

-- 3. TRUY VẤN KIỂM TRA LẠI KẾT QUẢ
SELECT id, username, name, role, base_salary, created_at FROM users;
SELECT id, container_type, full_quantity, empty_quantity FROM inventories;
GO
