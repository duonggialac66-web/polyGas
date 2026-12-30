-- =========================================================================
-- Migration 011 - Giao hang noi o, Truy vet trach nhiem & Nghiep vu Shipper
-- CSDL: SQL Server / polyGasDB
-- -------------------------------------------------------------------------
-- Muc tieu:
--   1) Bo sung cot truy vet nguoi lap don, nguoi duyet, nguoi phan cong,
--      nguoi sua cuoi, moc thoi gian xac nhan/nhan giao/hoan thanh va vung noi o
--      tren bang dbo.don_dat_khach.
--   2) Bo sung thong tin giao thieu / hu hong trong qua trinh giao va
--      nguoi chiu trach nhiem tren bang dbo.bao_cao_giao_hang.
--   3) Tao bang dbo.lich_su_don_dat luu toan bo lich su sua doi & xac nhan
--      phieu dat hang (ai thao tac, khi nao, thoi gian xac nhan, du lieu cu/moi).
--   4) Cap nhat quyen SHIPPER: bo sung CUSTOMER_CREDIT_VIEW (thu no khach hang)
--      va CYLINDER_MOVEMENT_VIEW (tra cuu cong no vo khi giao/thu no).
-- =========================================================================

USE [polyGasDB];
GO

-- -------------------------------------------------------------------------
-- 1) Bang dbo.don_dat_khach: truy vet trach nhiem & pham vi noi o
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.don_dat_khach', 'U') IS NOT NULL
BEGIN
    IF COL_LENGTH('dbo.don_dat_khach', 'nguoi_tao_id') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD nguoi_tao_id UNIQUEIDENTIFIER NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'nguoi_duyet_id') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD nguoi_duyet_id UNIQUEIDENTIFIER NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'ngay_duyet') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD ngay_duyet DATETIME2(6) NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'nguoi_phan_cong_id') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD nguoi_phan_cong_id UNIQUEIDENTIFIER NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'ngay_phan_cong') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD ngay_phan_cong DATETIME2(6) NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'ngay_nhan_giao') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD ngay_nhan_giao DATETIME2(6) NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'ngay_hoan_thanh') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD ngay_hoan_thanh DATETIME2(6) NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'nguoi_sua_cuoi_id') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD nguoi_sua_cuoi_id UNIQUEIDENTIFIER NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'khu_vuc_noi_o') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD khu_vuc_noi_o NVARCHAR(120) NULL;

    IF COL_LENGTH('dbo.don_dat_khach', 'khoang_cach_km') IS NULL
        ALTER TABLE dbo.don_dat_khach ADD khoang_cach_km FLOAT NULL;
END
GO

-- -------------------------------------------------------------------------
-- 2) Bang dbo.bao_cao_giao_hang: chi tiet giao thieu / hu hong & trach nhiem
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.bao_cao_giao_hang', 'U') IS NOT NULL
BEGIN
    IF COL_LENGTH('dbo.bao_cao_giao_hang', 'so_luong_dat') IS NULL
        ALTER TABLE dbo.bao_cao_giao_hang ADD so_luong_dat INT NULL;

    IF COL_LENGTH('dbo.bao_cao_giao_hang', 'so_luong_giao_thuc_te') IS NULL
        ALTER TABLE dbo.bao_cao_giao_hang ADD so_luong_giao_thuc_te INT NULL;

    IF COL_LENGTH('dbo.bao_cao_giao_hang', 'so_luong_hu_hong_giao') IS NULL
        ALTER TABLE dbo.bao_cao_giao_hang ADD so_luong_hu_hong_giao INT NOT NULL DEFAULT 0;

    IF COL_LENGTH('dbo.bao_cao_giao_hang', 'so_luong_thieu') IS NULL
        ALTER TABLE dbo.bao_cao_giao_hang ADD so_luong_thieu INT NOT NULL DEFAULT 0;

    IF COL_LENGTH('dbo.bao_cao_giao_hang', 'ly_do_su_co') IS NULL
        ALTER TABLE dbo.bao_cao_giao_hang ADD ly_do_su_co NVARCHAR(500) NULL;

    IF COL_LENGTH('dbo.bao_cao_giao_hang', 'nguoi_chiu_trach_nhiem_id') IS NULL
        ALTER TABLE dbo.bao_cao_giao_hang ADD nguoi_chiu_trach_nhiem_id UNIQUEIDENTIFIER NULL;

    IF COL_LENGTH('dbo.bao_cao_giao_hang', 'thoi_gian_xac_nhan_giao') IS NULL
        ALTER TABLE dbo.bao_cao_giao_hang ADD thoi_gian_xac_nhan_giao DATETIME2(6) NULL;
END
GO

-- -------------------------------------------------------------------------
-- 3) Bang dbo.lich_su_don_dat: lich su sua doi & dong thoi gian xac nhan don
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.lich_su_don_dat', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.lich_su_don_dat (
        id                      UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
        don_dat_khach_id        UNIQUEIDENTIFIER NOT NULL,
        hanh_dong               NVARCHAR(60)     NOT NULL,
        trang_thai_cu           NVARCHAR(30)     NULL,
        trang_thai_moi          NVARCHAR(30)     NULL,
        nguoi_thuc_hien_id      UNIQUEIDENTIFIER NULL,
        ten_nguoi_thuc_hien     NVARCHAR(255)    NULL,
        vai_tro_nguoi_thuc_hien NVARCHAR(50)     NULL,
        thoi_gian_thuc_hien     DATETIME2(6)     NOT NULL,
        thoi_gian_xac_nhan      DATETIME2(6)     NULL,
        ly_do                   NVARCHAR(500)    NULL,
        du_lieu_cu_json         NVARCHAR(MAX)    NULL,
        du_lieu_moi_json        NVARCHAR(MAX)    NULL,
        ghi_chu                 NVARCHAR(1000)   NULL,
        CONSTRAINT FK_LichSuDonDat_DonDat FOREIGN KEY (don_dat_khach_id)
            REFERENCES dbo.don_dat_khach(id) ON DELETE CASCADE
    );

    CREATE INDEX IX_LichSuDonDat_DonDat
        ON dbo.lich_su_don_dat (don_dat_khach_id, thoi_gian_thuc_hien DESC);
END
GO

-- -------------------------------------------------------------------------
-- 4) Bo sung quyen cho SHIPPER (thu no + xem cong no vo khi giao)
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.vai_tro_he_thong', 'U') IS NOT NULL
   AND OBJECT_ID('dbo.vai_tro_quyen', 'U') IS NOT NULL
BEGIN
    DECLARE @shipperRoleId UNIQUEIDENTIFIER;
    SELECT @shipperRoleId = id FROM dbo.vai_tro_he_thong WHERE ma_vai_tro = 'SHIPPER';

    IF @shipperRoleId IS NOT NULL
    BEGIN
        IF NOT EXISTS (
            SELECT 1 FROM dbo.vai_tro_quyen
            WHERE vai_tro_id = @shipperRoleId AND ma_quyen = 'CUSTOMER_CREDIT_VIEW'
        )
        INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
        VALUES (NEWID(), @shipperRoleId, 'CUSTOMER_CREDIT_VIEW', SYSUTCDATETIME());

        IF NOT EXISTS (
            SELECT 1 FROM dbo.vai_tro_quyen
            WHERE vai_tro_id = @shipperRoleId AND ma_quyen = 'CYLINDER_MOVEMENT_VIEW'
        )
        INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
        VALUES (NEWID(), @shipperRoleId, 'CYLINDER_MOVEMENT_VIEW', SYSUTCDATETIME());
    END
END
GO
