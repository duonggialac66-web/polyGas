-- =========================================================================
-- HỆ THỐNG POLYGAS ENTERPRISE V4 - HỆ THỐNG QUẢN LÝ GIAO GAS
-- KỊCH BẢN KHỞI TẠO & NÂNG CẤP CSDL MS SQL SERVER (24 BẢNG CHUẨN 3NF)
-- Toàn bộ tên bảng và cột đã đổi sang tiếng Việt không dấu.
-- =========================================================================

IF NOT EXISTS (SELECT name FROM sys.databases WHERE name = N'polyGasDB')
BEGIN
    CREATE DATABASE [polyGasDB];
END
GO

USE [polyGasDB];
GO

-- =========================================================================
-- PHẦN 1: 8 BẢNG NỀN TẢNG
-- =========================================================================

-- 1. BẢNG nguoi_dung
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'nguoi_dung')
BEGIN
    CREATE TABLE nguoi_dung (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ten NVARCHAR(255) NOT NULL,
        ten_dang_nhap NVARCHAR(100) NOT NULL UNIQUE,
        mat_khau NVARCHAR(255) NOT NULL,
        vai_tro NVARCHAR(50) NOT NULL DEFAULT N'EMPLOYEE',
        so_dien_thoai NVARCHAR(20) NULL,
        ngay_vao_lam DATE NULL,
        trang_thai NVARCHAR(20) NOT NULL DEFAULT N'ACTIVE',
        luong_co_ban FLOAT NOT NULL DEFAULT 0,
        anh_dai_dien NVARCHAR(500) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 2. BẢNG khach_hang
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'khach_hang')
BEGIN
    CREATE TABLE khach_hang (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nguoi_dung_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ten NVARCHAR(255) NOT NULL,
        so_dien_thoai NVARCHAR(20) NULL,
        dia_chi NVARCHAR(500) NULL,
        vi_do FLOAT NULL,
        kinh_do FLOAT NULL,
        hang_khach NVARCHAR(20) NOT NULL DEFAULT N'LE',
        no_vo INT NOT NULL DEFAULT 0 CHECK (no_vo >= 0),
        so_ngay_nap_tb INT NULL,
        lan_dat_cuoi DATE NULL,
        ghi_chu NVARCHAR(MAX) NULL,
        bam_ten NVARCHAR(255) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE UNIQUE NONCLUSTERED INDEX IX_KhachHang_BamTen ON khach_hang(bam_ten) WHERE bam_ten IS NOT NULL;
    CREATE UNIQUE NONCLUSTERED INDEX IX_KhachHang_NguoiDung ON khach_hang(nguoi_dung_id) WHERE nguoi_dung_id IS NOT NULL;
END
GO

-- 3. BẢNG ton_kho
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'ton_kho')
BEGIN
    CREATE TABLE ton_kho (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        loai_binh NVARCHAR(100) NOT NULL UNIQUE,
        so_binh_day INT NOT NULL DEFAULT 0 CHECK (so_binh_day >= 0),
        so_vo_rong INT NOT NULL DEFAULT 0 CHECK (so_vo_rong >= 0),
        nguong_canh_bao INT NOT NULL DEFAULT 10,
        gia_toi_thieu_mac_dinh FLOAT NOT NULL DEFAULT 0,
        mo_ta NVARCHAR(500) NULL,
        anh_minh_hoa NVARCHAR(500) NULL,
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 4. BẢNG bao_cao_giao_hang
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'bao_cao_giao_hang')
BEGIN
    CREATE TABLE bao_cao_giao_hang (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nhan_vien_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ngay_giao DATE NOT NULL,
        khach_hang_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES khach_hang(id),
        ten_khach NVARCHAR(255) NOT NULL,
        ton_kho_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES ton_kho(id),
        don_khach_id UNIQUEIDENTIFIER NULL,
        so_luong INT NOT NULL CHECK (so_luong > 0),
        vo_tra_lai INT NOT NULL DEFAULT 0 CHECK (vo_tra_lai >= 0),
        vo_hu INT NOT NULL DEFAULT 0 CHECK (vo_hu >= 0),
        don_gia FLOAT NOT NULL DEFAULT 0,
        tong_tien FLOAT NOT NULL DEFAULT 0,
        thuc_nhan FLOAT NOT NULL DEFAULT 0,
        trang_thai_thanh_toan NVARCHAR(20) NOT NULL DEFAULT N'PAID',
        ghi_chu NVARCHAR(MAX) NULL,
        duong_dan_bien_lai NVARCHAR(500) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_BaoCaoGH_NhanVien_NgayGiao ON bao_cao_giao_hang(nhan_vien_id, ngay_giao);
    CREATE NONCLUSTERED INDEX IX_BaoCaoGH_TrangThaiTT ON bao_cao_giao_hang(trang_thai_thanh_toan);
    CREATE NONCLUSTERED INDEX IX_BaoCaoGH_TonKho ON bao_cao_giao_hang(ton_kho_id);
END
ELSE
BEGIN
    IF COL_LENGTH('bang_luong_thang', 'tong_hoa_hong') IS NULL
        ALTER TABLE bang_luong_thang ADD tong_hoa_hong FLOAT NOT NULL DEFAULT 0;
    IF COL_LENGTH('bang_luong_thang', 'da_chot') IS NULL
        ALTER TABLE bang_luong_thang ADD da_chot BIT NOT NULL DEFAULT 0;
    IF COL_LENGTH('bang_luong_thang', 'thoi_gian_chot') IS NULL
        ALTER TABLE bang_luong_thang ADD thoi_gian_chot DATETIME2 NULL;
    IF COL_LENGTH('bang_luong_thang', 'nguoi_chot') IS NULL
        ALTER TABLE bang_luong_thang ADD nguoi_chot NVARCHAR(100) NULL;
END
GO

-- 5. BẢNG chi_phi
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'chi_phi')
BEGIN
    CREATE TABLE chi_phi (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nhan_vien_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ngay_chi DATE NOT NULL,
        mo_ta NVARCHAR(500) NOT NULL,
        so_tien FLOAT NOT NULL CHECK (so_tien > 0),
        ghi_chu NVARCHAR(MAX) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_ChiPhi_NhanVien_NgayChi ON chi_phi(nhan_vien_id, ngay_chi);
END
GO

-- 6. BẢNG cong_thuc_luong
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'cong_thuc_luong')
BEGIN
    CREATE TABLE cong_thuc_luong (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ten NVARCHAR(255) NOT NULL,
        bieu_thuc NVARCHAR(1000) NOT NULL,
        hieu_luc BIT NOT NULL DEFAULT 1,
        ngay_hieu_luc DATE NOT NULL,
        mo_ta NVARCHAR(1000) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 7. BẢNG bang_luong_thang
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'bang_luong_thang')
BEGIN
    CREATE TABLE bang_luong_thang (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nhan_vien_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        cong_thuc_luong_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES cong_thuc_luong(id),
        thang NVARCHAR(7) NOT NULL,
        ngay_cong FLOAT NOT NULL DEFAULT 26.0,
        he_so_tang_ca FLOAT NOT NULL DEFAULT 1.0,
        thuong FLOAT NOT NULL DEFAULT 0,
        tong_hoa_hong FLOAT NOT NULL DEFAULT 0,
        luong_tinh FLOAT NOT NULL DEFAULT 0,
        da_chot BIT NOT NULL DEFAULT 0,
        thoi_gian_chot DATETIME2 NULL,
        nguoi_chot NVARCHAR(100) NULL,
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT UK_BangLuong_NhanVien_Thang UNIQUE (nhan_vien_id, thang)
    );
END
GO

-- 8. BẢNG cau_hinh_hoa_hong
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'cau_hinh_hoa_hong')
BEGIN
    CREATE TABLE cau_hinh_hoa_hong (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ton_kho_id UNIQUEIDENTIFIER NOT NULL UNIQUE FOREIGN KEY REFERENCES ton_kho(id),
        hoa_hong_moi_don FLOAT NOT NULL DEFAULT 0,
        nguong_moc_thuong INT NULL,
        tien_thuong_moc FLOAT NULL,
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- =========================================================================
-- PHẦN 2: 13 BẢNG NGHIỆP VỤ V3
-- =========================================================================

-- 9. BẢNG gia_rieng_khach
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'gia_rieng_khach')
BEGIN
    CREATE TABLE gia_rieng_khach (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        khach_hang_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES khach_hang(id),
        ton_kho_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES ton_kho(id),
        gia_hien_tai FLOAT NOT NULL DEFAULT 0,
        gia_truoc FLOAT NULL,
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT UK_GiaRiengKhach_Khach_TonKho UNIQUE (khach_hang_id, ton_kho_id)
    );
END
GO

-- 10. BẢNG don_dat_khach
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'don_dat_khach')
BEGIN
    CREATE TABLE don_dat_khach (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ma_don NVARCHAR(50) NOT NULL UNIQUE,
        khach_hang_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES khach_hang(id),
        nhan_vien_phan_cong_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        dia_chi_giao NVARCHAR(500) NOT NULL,
        vi_do FLOAT NULL,
        kinh_do FLOAT NULL,
        tong_tien FLOAT NOT NULL DEFAULT 0,
        trang_thai NVARCHAR(20) NOT NULL DEFAULT N'PENDING',
        ly_do_huy NVARCHAR(500) NULL,
        ghi_chu NVARCHAR(1000) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_DonDatKhach_TrangThai ON don_dat_khach(trang_thai);
    CREATE NONCLUSTERED INDEX IX_DonDatKhach_NhanVien ON don_dat_khach(nhan_vien_phan_cong_id);
END
GO

-- FK từ bao_cao_giao_hang(don_khach_id) -> don_dat_khach(id)
IF NOT EXISTS (SELECT * FROM sys.foreign_keys WHERE name = N'FK_BaoCaoGH_DonDatKhach')
BEGIN
    ALTER TABLE bao_cao_giao_hang
    ADD CONSTRAINT FK_BaoCaoGH_DonDatKhach
    FOREIGN KEY (don_khach_id) REFERENCES don_dat_khach(id);
END
GO

-- 11. BẢNG chi_tiet_don_khach
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'chi_tiet_don_khach')
BEGIN
    CREATE TABLE chi_tiet_don_khach (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        don_khach_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES don_dat_khach(id),
        ton_kho_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES ton_kho(id),
        so_luong INT NOT NULL CHECK (so_luong > 0),
        don_gia FLOAT NOT NULL DEFAULT 0,
        thanh_tien FLOAT NOT NULL DEFAULT 0
    );
END
GO

-- 12. BẢNG nha_cung_cap
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'nha_cung_cap')
BEGIN
    CREATE TABLE nha_cung_cap (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ten NVARCHAR(255) NOT NULL,
        so_dien_thoai NVARCHAR(20) NULL,
        dia_chi NVARCHAR(500) NULL,
        ma_so_thue NVARCHAR(50) NULL,
        nguoi_lien_he NVARCHAR(255) NULL,
        no_vo INT NOT NULL DEFAULT 0 CHECK (no_vo >= 0),
        hieu_luc BIT NOT NULL DEFAULT 1,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 13. BẢNG don_nhap_hang
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'don_nhap_hang')
BEGIN
    CREATE TABLE don_nhap_hang (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ma_don NVARCHAR(50) NOT NULL UNIQUE,
        nha_cung_cap_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nha_cung_cap(id),
        nguoi_tao_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ngay_dat DATE NOT NULL,
        ngay_mong DATE NULL,
        trang_thai NVARCHAR(20) NOT NULL DEFAULT N'DRAFT',
        cho_phep_no_vo BIT NOT NULL DEFAULT 0,
        tong_tien FLOAT NOT NULL DEFAULT 0,
        ghi_chu NVARCHAR(1000) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 14. BẢNG chi_tiet_don_nhap
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'chi_tiet_don_nhap')
BEGIN
    CREATE TABLE chi_tiet_don_nhap (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        don_nhap_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES don_nhap_hang(id),
        ten_loai_gas NVARCHAR(100) NOT NULL,
        ton_kho_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES ton_kho(id),
        so_luong INT NOT NULL CHECK (so_luong > 0),
        vo_doi_tra INT NOT NULL DEFAULT 0 CHECK (vo_doi_tra >= 0),
        vo_no INT NOT NULL DEFAULT 0 CHECK (vo_no >= 0),
        don_gia FLOAT NOT NULL DEFAULT 0,
        thanh_tien FLOAT NOT NULL DEFAULT 0
    );
END
GO

-- 15. BẢNG lo_nhap_kho
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'lo_nhap_kho')
BEGIN
    CREATE TABLE lo_nhap_kho (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ma_lo NVARCHAR(50) NOT NULL UNIQUE,
        don_nhap_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES don_nhap_hang(id),
        nha_cung_cap_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nha_cung_cap(id),
        ton_kho_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES ton_kho(id),
        ngay_nhap DATE NOT NULL,
        so_luong_nhap INT NOT NULL CHECK (so_luong_nhap >= 0),
        so_luong_con INT NOT NULL CHECK (so_luong_con >= 0),
        gia_nhap FLOAT NOT NULL DEFAULT 0,
        han_kiem_dinh DATE NULL,
        ghi_chu NVARCHAR(500) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 16. BẢNG nhat_ky_kho
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'nhat_ky_kho')
BEGIN
    CREATE TABLE nhat_ky_kho (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ton_kho_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES ton_kho(id),
        lo_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES lo_nhap_kho(id),
        nha_cung_cap_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES nha_cung_cap(id),
        nguoi_thuc_hien_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        loai_giao_dich NVARCHAR(20) NOT NULL,
        chieu_ton NVARCHAR(10) NULL,
        bien_dong INT NOT NULL,
        truoc_khi INT NOT NULL,
        sau_khi INT NOT NULL,
        ma_tham_chieu NVARCHAR(100) NULL,
        ghi_chu NVARCHAR(500) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_NhatKyKho_TonKho_NgayTao ON nhat_ky_kho(ton_kho_id, ngay_tao);
END
GO

-- 17. BẢNG phieu_kiem_ke
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'phieu_kiem_ke')
BEGIN
    CREATE TABLE phieu_kiem_ke (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ma_phieu NVARCHAR(50) NOT NULL UNIQUE,
        nguoi_tao_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ngay_kiem_ke DATE NOT NULL,
        trang_thai NVARCHAR(20) NOT NULL DEFAULT N'DRAFT',
        ghi_chu NVARCHAR(1000) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 18. BẢNG chi_tiet_kiem_ke
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'chi_tiet_kiem_ke')
BEGIN
    CREATE TABLE chi_tiet_kiem_ke (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        phieu_kiem_ke_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES phieu_kiem_ke(id),
        ton_kho_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES ton_kho(id),
        so_day_he_thong INT NOT NULL DEFAULT 0,
        so_day_thuc_te INT NOT NULL DEFAULT 0,
        so_vo_he_thong INT NOT NULL DEFAULT 0,
        so_vo_thuc_te INT NOT NULL DEFAULT 0,
        chenh_lech_day INT NOT NULL DEFAULT 0,
        chenh_lech_vo INT NOT NULL DEFAULT 0,
        ghi_chu NVARCHAR(500) NULL
    );
END
GO

-- 19. BẢNG nhat_ky_thay_doi
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'nhat_ky_thay_doi')
BEGIN
    CREATE TABLE nhat_ky_thay_doi (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nguoi_thuc_hien_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        loai_tai_lieu NVARCHAR(50) NOT NULL,
        tai_lieu_id UNIQUEIDENTIFIER NOT NULL,
        ma_tai_lieu NVARCHAR(100) NULL,
        loai_hanh_dong NVARCHAR(20) NOT NULL,
        ly_do NVARCHAR(1000) NOT NULL,
        du_lieu_cu NVARCHAR(MAX) NULL,
        du_lieu_moi NVARCHAR(MAX) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_NhatKyTD_Loai_TaiLieu ON nhat_ky_thay_doi(loai_tai_lieu, tai_lieu_id);
END
GO

-- 20. BẢNG vi_tri_nhan_vien
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'vi_tri_nhan_vien')
BEGIN
    CREATE TABLE vi_tri_nhan_vien (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nhan_vien_id UNIQUEIDENTIFIER NOT NULL UNIQUE FOREIGN KEY REFERENCES nguoi_dung(id),
        vi_do FLOAT NOT NULL,
        kinh_do FLOAT NOT NULL,
        trang_thai_san_sang NVARCHAR(20) NOT NULL DEFAULT N'OFFLINE',
        so_don_dang_giao INT NOT NULL DEFAULT 0,
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- 21. BẢNG thong_bao
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'thong_bao')
BEGIN
    CREATE TABLE thong_bao (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nguoi_nhan_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        tieu_de NVARCHAR(255) NOT NULL,
        noi_dung NVARCHAR(1000) NOT NULL,
        loai NVARCHAR(50) NOT NULL,
        ma_tham_chieu NVARCHAR(100) NULL,
        da_doc BIT NOT NULL DEFAULT 0,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_ThongBao_NguoiNhan_DaDoc ON thong_bao(nguoi_nhan_id, da_doc);
END
GO

-- 22. BẢNG giao_dich_vo_ncc
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'giao_dich_vo_ncc')
BEGIN
    CREATE TABLE giao_dich_vo_ncc (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nha_cung_cap_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nha_cung_cap(id),
        loai_giao_dich NVARCHAR(20) NOT NULL,
        bien_dong INT NOT NULL,
        so_du_sau INT NOT NULL CHECK (so_du_sau >= 0),
        don_nhap_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES don_nhap_hang(id),
        nguoi_thuc_hien_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ton_kho_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES ton_kho(id),
        ghi_chu NVARCHAR(500) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_GiaoDichVoNCC_NCC_NgayTao ON giao_dich_vo_ncc(nha_cung_cap_id, ngay_tao);
END
GO

-- =========================================================================
-- PHẦN 3: BẢNG BỔ SUNG V4
-- =========================================================================

-- 23. BẢNG mat_hang_ncc (Loại hàng do NCC cung cấp)
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'mat_hang_ncc')
BEGIN
    CREATE TABLE mat_hang_ncc (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        nha_cung_cap_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nha_cung_cap(id),
        ten_loai_gas NVARCHAR(100) NOT NULL,
        don_gia FLOAT NOT NULL DEFAULT 0,
        so_ngay_giao INT NULL,
        uu_tien BIT NOT NULL DEFAULT 0,
        hieu_luc BIT NOT NULL DEFAULT 1,
        ghi_chu NVARCHAR(500) NULL,
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT UK_MatHangNCC_NCC_LoaiGas UNIQUE (nha_cung_cap_id, ten_loai_gas)
    );
    CREATE NONCLUSTERED INDEX IX_MatHangNCC_NCC ON mat_hang_ncc(nha_cung_cap_id);
END
GO

-- 24. BẢNG cau_hinh_cua_hang
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'cau_hinh_cua_hang')
BEGIN
    CREATE TABLE cau_hinh_cua_hang (
        khoa_cau_hinh NVARCHAR(100) PRIMARY KEY,
        gia_tri NVARCHAR(MAX) NULL,
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
END
GO

-- =========================================================================
-- PHẦN 4: DỮ LIỆU BAN ĐẦU MẪU
-- =========================================================================

IF NOT EXISTS (SELECT * FROM nguoi_dung WHERE ten_dang_nhap = N'admin')
BEGIN
    INSERT INTO nguoi_dung (id, ten, ten_dang_nhap, mat_khau, vai_tro, so_dien_thoai, ngay_vao_lam, trang_thai, luong_co_ban)
    VALUES (NEWID(), N'Quản trị viên PolyGas', N'admin', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', N'ADMIN', '0901234567', '2026-01-01', N'ACTIVE', 15000000);
END

IF NOT EXISTS (SELECT * FROM nguoi_dung WHERE ten_dang_nhap = N'shipper01')
BEGIN
    INSERT INTO nguoi_dung (id, ten, ten_dang_nhap, mat_khau, vai_tro, so_dien_thoai, ngay_vao_lam, trang_thai, luong_co_ban)
    VALUES (NEWID(), N'Nguyễn Văn Giao', N'shipper01', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', N'EMPLOYEE', '0987654321', '2026-02-01', N'ACTIVE', 7000000);
END

IF NOT EXISTS (SELECT * FROM nguoi_dung WHERE ten_dang_nhap = N'shipper02')
BEGIN
    INSERT INTO nguoi_dung (id, ten, ten_dang_nhap, mat_khau, vai_tro, so_dien_thoai, ngay_vao_lam, trang_thai, luong_co_ban)
    VALUES (NEWID(), N'Trần Văn Tốc', N'shipper02', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', N'EMPLOYEE', '0933445566', '2026-03-01', N'ACTIVE', 6800000);
END

IF NOT EXISTS (SELECT * FROM nguoi_dung WHERE ten_dang_nhap = N'accountant01')
BEGIN
    INSERT INTO nguoi_dung (id, ten, ten_dang_nhap, mat_khau, vai_tro, so_dien_thoai, ngay_vao_lam, trang_thai, luong_co_ban)
    VALUES (NEWID(), N'Trần Thị Hạnh', N'accountant01', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', N'ADMIN', '0912345678', '2026-02-15', N'ACTIVE', 10000000);
END

IF NOT EXISTS (SELECT * FROM nguoi_dung WHERE ten_dang_nhap = N'customer01')
BEGIN
    INSERT INTO nguoi_dung (id, ten, ten_dang_nhap, mat_khau, vai_tro, so_dien_thoai, ngay_vao_lam, trang_thai, luong_co_ban)
    VALUES (NEWID(), N'Quán Ăn Bình Dân Cô Ba', N'customer01', '$2a$10$7zBfWq2R9jA7K7k1rMv.yeJ1a4L1nO6hE9x2V3c4bYyR9Qc1O6789', N'CUSTOMER', '0912345679', '2026-03-01', N'ACTIVE', 0);
END

DECLARE @idXam UNIQUEIDENTIFIER = NEWID();
DECLARE @idDo UNIQUEIDENTIFIER = NEWID();
DECLARE @id45kg UNIQUEIDENTIFIER = NEWID();
DECLARE @idMini UNIQUEIDENTIFIER = NEWID();

IF NOT EXISTS (SELECT * FROM ton_kho WHERE loai_binh = N'Bình 12kg Xám')
BEGIN
    INSERT INTO ton_kho (id, loai_binh, so_binh_day, so_vo_rong, nguong_canh_bao, gia_toi_thieu_mac_dinh, anh_minh_hoa)
    VALUES (@idXam, N'Bình 12kg Xám', 100, 30, 15, 380000, N'/products/binh-12kg-xam.jpg');

    INSERT INTO cau_hinh_hoa_hong (id, ton_kho_id, hoa_hong_moi_don, nguong_moc_thuong, tien_thuong_moc)
    VALUES (NEWID(), @idXam, 15000, 100, 500000);
END

IF NOT EXISTS (SELECT * FROM ton_kho WHERE loai_binh = N'Bình 12kg Đỏ')
BEGIN
    INSERT INTO ton_kho (id, loai_binh, so_binh_day, so_vo_rong, nguong_canh_bao, gia_toi_thieu_mac_dinh, anh_minh_hoa)
    VALUES (@idDo, N'Bình 12kg Đỏ', 80, 25, 15, 390000, N'/products/binh-12kg-do.jpg');

    INSERT INTO cau_hinh_hoa_hong (id, ton_kho_id, hoa_hong_moi_don, nguong_moc_thuong, tien_thuong_moc)
    VALUES (NEWID(), @idDo, 15000, 100, 500000);
END

IF NOT EXISTS (SELECT * FROM ton_kho WHERE loai_binh = N'Bình 45kg Công Nghiệp')
BEGIN
    INSERT INTO ton_kho (id, loai_binh, so_binh_day, so_vo_rong, nguong_canh_bao, gia_toi_thieu_mac_dinh, anh_minh_hoa)
    VALUES (@id45kg, N'Bình 45kg Công Nghiệp', 30, 10, 5, 1350000, N'/products/binh-45kg-cong-nghiep.jpg');

    INSERT INTO cau_hinh_hoa_hong (id, ton_kho_id, hoa_hong_moi_don, nguong_moc_thuong, tien_thuong_moc)
    VALUES (NEWID(), @id45kg, 50000, 30, 1000000);
END

IF NOT EXISTS (SELECT * FROM ton_kho WHERE loai_binh = N'Gas Lon Mini')
BEGIN
    INSERT INTO ton_kho (id, loai_binh, so_binh_day, so_vo_rong, nguong_canh_bao, gia_toi_thieu_mac_dinh, anh_minh_hoa)
    VALUES (@idMini, N'Gas Lon Mini', 200, 50, 30, 25000, N'/products/gas-lon-mini.jpg');

    INSERT INTO cau_hinh_hoa_hong (id, ton_kho_id, hoa_hong_moi_don)
    VALUES (NEWID(), @idMini, 2000);
END

-- Ảnh hiển thị cho 4 loại bình chuẩn
UPDATE ton_kho SET anh_minh_hoa = N'/products/binh-12kg-xam.jpg'
    WHERE loai_binh = N'Bình 12kg Xám' AND (anh_minh_hoa IS NULL OR LTRIM(RTRIM(anh_minh_hoa)) = '');
UPDATE ton_kho SET anh_minh_hoa = N'/products/binh-12kg-do.jpg'
    WHERE loai_binh = N'Bình 12kg Đỏ' AND (anh_minh_hoa IS NULL OR LTRIM(RTRIM(anh_minh_hoa)) = '');
UPDATE ton_kho SET anh_minh_hoa = N'/products/binh-45kg-cong-nghiep.jpg'
    WHERE loai_binh = N'Bình 45kg Công Nghiệp' AND (anh_minh_hoa IS NULL OR LTRIM(RTRIM(anh_minh_hoa)) = '');
UPDATE ton_kho SET anh_minh_hoa = N'/products/gas-lon-mini.jpg'
    WHERE loai_binh = N'Gas Lon Mini' AND (anh_minh_hoa IS NULL OR LTRIM(RTRIM(anh_minh_hoa)) = '');

IF NOT EXISTS (SELECT * FROM cong_thuc_luong WHERE ten = N'Công thức lương chuẩn PolyGas 2026')
BEGIN
    INSERT INTO cong_thuc_luong (id, ten, bieu_thuc, hieu_luc, ngay_hieu_luc, mo_ta)
    VALUES (NEWID(), N'Công thức lương chuẩn PolyGas 2026',
            N'(#baseSalary / 26 * #workDays) + (#commissionTotal * #overtime) + #bonus',
            1, '2026-01-01',
            N'Công thức chuẩn: (Lương cơ bản / 26 * Ngày công) + (Hoa hồng * Hệ số tăng ca) + Thưởng/Phụ cấp');
END

-- 3 NHÀ CUNG CẤP MẪU
IF NOT EXISTS (SELECT * FROM nha_cung_cap WHERE ten = N'Tổng Công Ty Gas Petrolimex')
BEGIN
    INSERT INTO nha_cung_cap (id, ten, so_dien_thoai, dia_chi, ma_so_thue, nguoi_lien_he, no_vo, hieu_luc)
    VALUES (NEWID(), N'Tổng Công Ty Gas Petrolimex', '02838291234', N'Số 1 Khâm Thiên, Đống Đa, Hà Nội', '0101234567', N'Ông Trần Minh Tuấn', 0, 1);
END

IF NOT EXISTS (SELECT * FROM nha_cung_cap WHERE ten = N'Saigon Petro (SP Gas)')
BEGIN
    INSERT INTO nha_cung_cap (id, ten, so_dien_thoai, dia_chi, ma_so_thue, nguoi_lien_he, no_vo, hieu_luc)
    VALUES (NEWID(), N'Saigon Petro (SP Gas)', '02838225566', N'27 Nguyễn Thông, Quận 3, TP.HCM', '0300588991', N'Bà Nguyễn Thị Lan', 0, 1);
END

IF NOT EXISTS (SELECT * FROM nha_cung_cap WHERE ten = N'TotalEnergies LPG Việt Nam')
BEGIN
    INSERT INTO nha_cung_cap (id, ten, so_dien_thoai, dia_chi, ma_so_thue, nguoi_lien_he, no_vo, hieu_luc)
    VALUES (NEWID(), N'TotalEnergies LPG Việt Nam', '02838123456', N'Lô A2 Khu Công Nghiệp Cát Lái, TP. Thủ Đức, TP.HCM', '0302445577', N'Ông Lê Hoàng Nam', 0, 1);
END
GO

-- =====================================================================
-- QUẢN LÝ SHIPPER: CA GIAO HÀNG (CHUYẾN GIAO) + PHIẾU BÀN GIAO
-- =====================================================================
IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'chuyen_giao')
BEGIN
    CREATE TABLE chuyen_giao (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        ma_chuyen NVARCHAR(50) NOT NULL UNIQUE,
        shipper_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        nguoi_tao_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ngay_giao DATE NOT NULL,
        trang_thai NVARCHAR(30) NOT NULL DEFAULT N'WAITING_CONFIRM',
        ghi_chu NVARCHAR(1000) NULL,
        ghi_chu_bao_cao NVARCHAR(1000) NULL,
        ly_do_dieu_chinh NVARCHAR(500) NULL,
        xac_nhan_luc DATETIME2 NULL,
        gui_bao_cao_luc DATETIME2 NULL,
        duyet_luc DATETIME2 NULL,
        nguoi_duyet_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES nguoi_dung(id),
        ngay_tao DATETIME2 NOT NULL DEFAULT SYSDATETIME(),
        ngay_cap_nhat DATETIME2 NOT NULL DEFAULT SYSDATETIME()
    );
    CREATE NONCLUSTERED INDEX IX_ChuyenGiao_Shipper ON chuyen_giao(shipper_id);
    CREATE NONCLUSTERED INDEX IX_ChuyenGiao_TrangThai ON chuyen_giao(trang_thai);
    CREATE NONCLUSTERED INDEX IX_ChuyenGiao_NgayGiao ON chuyen_giao(ngay_giao);
END
GO

IF NOT EXISTS (SELECT * FROM sys.tables WHERE name = N'chi_tiet_ban_giao_shipper')
BEGIN
    CREATE TABLE chi_tiet_ban_giao_shipper (
        id UNIQUEIDENTIFIER PRIMARY KEY DEFAULT NEWID(),
        chuyen_giao_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES chuyen_giao(id),
        ton_kho_id UNIQUEIDENTIFIER NOT NULL FOREIGN KEY REFERENCES ton_kho(id),
        so_luong_ban_giao INT NOT NULL CHECK (so_luong_ban_giao > 0)
    );
    CREATE NONCLUSTERED INDEX IX_BanGiaoShipper_ChuyenGiao ON chi_tiet_ban_giao_shipper(chuyen_giao_id);
    CREATE NONCLUSTERED INDEX IX_BanGiaoShipper_TonKho ON chi_tiet_ban_giao_shipper(ton_kho_id);
END
GO

IF OBJECT_ID('don_dat_khach', 'U') IS NOT NULL
BEGIN
    IF COL_LENGTH('don_dat_khach', 'chuyen_giao_id') IS NULL
        ALTER TABLE don_dat_khach ADD chuyen_giao_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES chuyen_giao(id);
    IF COL_LENGTH('don_dat_khach', 'ly_do_that_bai') IS NULL
        ALTER TABLE don_dat_khach ADD ly_do_that_bai NVARCHAR(500) NULL;
END
GO

IF OBJECT_ID('bao_cao_giao_hang', 'U') IS NOT NULL
BEGIN
    IF COL_LENGTH('bao_cao_giao_hang', 'chuyen_giao_id') IS NULL
        ALTER TABLE bao_cao_giao_hang ADD chuyen_giao_id UNIQUEIDENTIFIER NULL FOREIGN KEY REFERENCES chuyen_giao(id);
END
GO
