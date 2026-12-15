-- Phase 0 - P0-5: Thêm cột stockPosted vào PurchaseOrder
-- Thực hiện: 2024-12-13

USE [polyGasDB];
GO

-- Kiểm tra cột đã tồn tại chưa
IF COL_LENGTH('don_nhap_hang', 'da_nhap_kho') IS NULL
BEGIN
    ALTER TABLE don_nhap_hang
    ADD da_nhap_kho BIT NOT NULL DEFAULT 0;
    
    PRINT 'Đã thêm cột da_nhap_kho vào bảng don_nhap_hang';
END
ELSE
BEGIN
    PRINT 'Cột da_nhap_kho đã tồn tại';
END
GO

-- Đánh dấu các PO đã RECEIVED là đã cộng tồn
UPDATE don_nhap_hang
SET da_nhap_kho = 1
WHERE trang_thai = 'RECEIVED';

PRINT 'Đã đánh dấu ' + CAST(@@ROWCOUNT AS VARCHAR) + ' PO đã RECEIVED là stockPosted = true';
GO
