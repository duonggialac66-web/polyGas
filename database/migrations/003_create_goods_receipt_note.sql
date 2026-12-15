-- Phase 2 - P2-1: Migration cho Phiếu nhận hàng (GRN)
-- Bảng: phieu_nhan_hang, chi_tiet_phieu_nhan

-- Tạo bảng phieu_nhan_hang
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'phieu_nhan_hang')
BEGIN
    CREATE TABLE phieu_nhan_hang (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ma_phieu NVARCHAR(50) NOT NULL UNIQUE,
        don_nhap_hang_id UNIQUEIDENTIFIER NOT NULL,
        nha_cung_cap_id UNIQUEIDENTIFIER NOT NULL,
        nguoi_nhan_id UNIQUEIDENTIFIER NOT NULL,
        nguoi_xac_nhan_id UNIQUEIDENTIFIER NULL,
        trang_thai NVARCHAR(20) NOT NULL DEFAULT 'DRAFT',
        ngay_nhan DATE NOT NULL,
        thoi_gian_xac_nhan DATETIME2 NULL,
        ghi_chu NVARCHAR(1000) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT GETDATE(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT GETDATE(),
        
        CONSTRAINT FK_PhieuNhanHang_DonNhapHang 
            FOREIGN KEY (don_nhap_hang_id) REFERENCES don_nhap_hang(id),
        CONSTRAINT FK_PhieuNhanHang_NhaCungCap 
            FOREIGN KEY (nha_cung_cap_id) REFERENCES nha_cung_cap(id),
        CONSTRAINT FK_PhieuNhanHang_NguoiNhan 
            FOREIGN KEY (nguoi_nhan_id) REFERENCES nguoi_dung(id),
        CONSTRAINT FK_PhieuNhanHang_NguoiXacNhan 
            FOREIGN KEY (nguoi_xac_nhan_id) REFERENCES nguoi_dung(id)
    );

    -- Index cho tìm kiếm
    CREATE INDEX IX_PhieuNhanHang_MaPhieu ON phieu_nhan_hang(ma_phieu);
    CREATE INDEX IX_PhieuNhanHang_PO ON phieu_nhan_hang(don_nhap_hang_id);
    CREATE INDEX IX_PhieuNhanHang_NgayNhan ON phieu_nhan_hang(ngay_nhan);
    CREATE INDEX IX_PhieuNhanHang_TrangThai ON phieu_nhan_hang(trang_thai);

    PRINT 'Created table: phieu_nhan_hang';
END
GO

-- Tạo bảng chi_tiet_phieu_nhan
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = 'chi_tiet_phieu_nhan')
BEGIN
    CREATE TABLE chi_tiet_phieu_nhan (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        phieu_nhan_id UNIQUEIDENTIFIER NOT NULL,
        ton_kho_id UNIQUEIDENTIFIER NOT NULL,
        so_luong_dat INT NOT NULL DEFAULT 0,
        so_luong_thuc_nhan INT NOT NULL DEFAULT 0,
        so_luong_tot INT NOT NULL DEFAULT 0,
        so_luong_hong INT NOT NULL DEFAULT 0,
        so_luong_thieu INT NOT NULL DEFAULT 0,
        so_luong_thua INT NOT NULL DEFAULT 0,
        so_luong_tra_lai INT NOT NULL DEFAULT 0,
        don_gia FLOAT NOT NULL DEFAULT 0,
        ghi_chu NVARCHAR(500) NULL,
        
        CONSTRAINT FK_ChiTietPhieuNhan_PhieuNhan 
            FOREIGN KEY (phieu_nhan_id) REFERENCES phieu_nhan_hang(id) ON DELETE CASCADE,
        CONSTRAINT FK_ChiTietPhieuNhan_TonKho 
            FOREIGN KEY (ton_kho_id) REFERENCES ton_kho(id)
    );

    -- Index
    CREATE INDEX IX_ChiTietPhieuNhan_PhieuNhan ON chi_tiet_phieu_nhan(phieu_nhan_id);
    CREATE INDEX IX_ChiTietPhieuNhan_TonKho ON chi_tiet_phieu_nhan(ton_kho_id);

    PRINT 'Created table: chi_tiet_phieu_nhan';
END
GO

-- Thêm enum values mới cho PurchaseOrderStatus nếu chưa có
-- (SQL Server không có enum, dùng constraint check - nhưng cột trang_thai đã có từ trước)
-- Chỉ cần đảm bảo app code xử lý: SUBMITTED, PARTIALLY_RECEIVED, CLOSED

PRINT 'Migration 003: Goods Receipt Note - COMPLETED';
GO
