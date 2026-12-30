-- =========================================================================
-- Migration 008 - Nâng cấp nghiệp vụ Quản lý Chi phí vận hành
-- CSDL: SQL Server. Script KHÔNG dùng lệnh USE, vì vậy hãy chạy tường minh trên
--       CSDL đích thông qua tham số của công cụ dòng lệnh mà bạn sử dụng.
-- -------------------------------------------------------------------------
-- Nội dung:
--   1) Tạo bảng danh mục loại chi phí: loai_chi_phi
--   2) Bổ sung cột vào bảng chi_phi:
--      - loai_chi_phi_id (FK -> loai_chi_phi.id, cho phép NULL với chứng từ cũ)
--      - trang_thai (ACTIVE / CANCELLED, mặc định ACTIVE)
--      - ly_do_huy, nguoi_huy_id, ngay_huy (lưu vết hủy mềm, không xóa cứng)
--      - anh_chung_tu (ảnh hóa đơn/chứng từ)
--
-- AN TOÀN:
--   - Script có tính idempotent (chạy lại nhiều lần không lỗi, không trùng cột/FK).
--   - KHÔNG xóa bảng, KHÔNG xóa cột, KHÔNG xóa dữ liệu cũ.
--   - Chứng từ cũ tự động nhận trang_thai = 'ACTIVE' và loai_chi_phi_id = NULL.
-- =========================================================================

SET NOCOUNT ON;
GO

-- -------------------------------------------------------------------------
-- 1) Bảng danh mục loại chi phí
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.loai_chi_phi', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.loai_chi_phi (
        id UNIQUEIDENTIFIER NOT NULL,
        ten NVARCHAR(100) NOT NULL,
        ten_chuan_hoa NVARCHAR(100) NOT NULL,
        ngay_tao DATETIME2 NOT NULL,
        CONSTRAINT PK_loai_chi_phi PRIMARY KEY CLUSTERED (id),
        CONSTRAINT UK_LoaiChiPhi_TenChuanHoa UNIQUE (ten_chuan_hoa)
    );
END
GO

-- -------------------------------------------------------------------------
-- 2) Bổ sung cột cho bảng chi_phi
-- -------------------------------------------------------------------------
IF COL_LENGTH('dbo.chi_phi', 'loai_chi_phi_id') IS NULL
    ALTER TABLE dbo.chi_phi ADD loai_chi_phi_id UNIQUEIDENTIFIER NULL;
GO

IF COL_LENGTH('dbo.chi_phi', 'trang_thai') IS NULL
BEGIN
    ALTER TABLE dbo.chi_phi
        ADD trang_thai NVARCHAR(20) NOT NULL
            CONSTRAINT DF_ChiPhi_TrangThai DEFAULT 'ACTIVE';
END
GO

IF COL_LENGTH('dbo.chi_phi', 'ly_do_huy') IS NULL
    ALTER TABLE dbo.chi_phi ADD ly_do_huy NVARCHAR(500) NULL;
GO

IF COL_LENGTH('dbo.chi_phi', 'nguoi_huy_id') IS NULL
    ALTER TABLE dbo.chi_phi ADD nguoi_huy_id UNIQUEIDENTIFIER NULL;
GO

IF COL_LENGTH('dbo.chi_phi', 'ngay_huy') IS NULL
    ALTER TABLE dbo.chi_phi ADD ngay_huy DATETIME2 NULL;
GO

IF COL_LENGTH('dbo.chi_phi', 'anh_chung_tu') IS NULL
    ALTER TABLE dbo.chi_phi ADD anh_chung_tu NVARCHAR(500) NULL;
GO

-- Đảm bảo chứng từ cũ không bị NULL trạng thái (được tính là hợp lệ)
UPDATE dbo.chi_phi
SET trang_thai = 'ACTIVE'
WHERE trang_thai IS NULL;
GO

-- -------------------------------------------------------------------------
-- 3) Ràng buộc toàn vẹn dữ liệu
-- -------------------------------------------------------------------------
IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints WHERE name = 'CK_ChiPhi_TrangThai'
)
    ALTER TABLE dbo.chi_phi
        ADD CONSTRAINT CK_ChiPhi_TrangThai CHECK (trang_thai IN ('ACTIVE', 'CANCELLED'));
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ChiPhi_LoaiChiPhi'
)
    ALTER TABLE dbo.chi_phi
        ADD CONSTRAINT FK_ChiPhi_LoaiChiPhi
            FOREIGN KEY (loai_chi_phi_id) REFERENCES dbo.loai_chi_phi (id);
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.foreign_keys WHERE name = 'FK_ChiPhi_NguoiHuy'
)
    ALTER TABLE dbo.chi_phi
        ADD CONSTRAINT FK_ChiPhi_NguoiHuy
            FOREIGN KEY (nguoi_huy_id) REFERENCES dbo.nguoi_dung (id);
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.indexes
    WHERE name = 'IX_ChiPhi_LoaiChiPhi' AND object_id = OBJECT_ID('dbo.chi_phi')
)
    CREATE INDEX IX_ChiPhi_LoaiChiPhi ON dbo.chi_phi (loai_chi_phi_id);
GO

-- -------------------------------------------------------------------------
-- 4) Kiểm tra sau khi chạy
-- -------------------------------------------------------------------------
SELECT
    COLUMN_NAME, DATA_TYPE, IS_NULLABLE
FROM INFORMATION_SCHEMA.COLUMNS
WHERE TABLE_NAME = 'chi_phi'
ORDER BY ORDINAL_POSITION;
GO
