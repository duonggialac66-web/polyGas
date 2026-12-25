-- =========================================================================
-- Migration 009 - Mở Nhật ký kiểm toán chỉ đọc (AUDIT_LOG_VIEW) & Lịch sử kho cho Kế toán
-- CSDL: SQL Server / polyGasDB
-- -------------------------------------------------------------------------
-- Mục tiêu:
--   1) Đảm bảo bảng dbo.nhat_ky_kiem_toan (AuditLog) đã tồn tại (tận dụng bảng sẵn có).
--   2) Đồng bộ CHECK constraint cột ma_quyen khớp 68 mã trong PermissionCode.java
--      (thêm AUDIT_LOG_VIEW).
--   3) Cấp AUDIT_LOG_VIEW cho OWNER, ADMIN, ACCOUNTANT (tuyệt đối không cấp cho
--      CSKH, SHIPPER, CUSTOMER).
--   4) Cấp INVENTORY_HISTORY_VIEW cho ACCOUNTANT để đối chiếu lịch sử nhập/xuất kho.
-- =========================================================================

USE [polyGasDB];
GO

-- -------------------------------------------------------------------------
-- 1) Đảm bảo bảng dbo.nhat_ky_kiem_toan tồn tại (không tạo bảng trùng)
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.nhat_ky_kiem_toan', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.nhat_ky_kiem_toan (
        id                   UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
        nguoi_thuc_hien_id   UNIQUEIDENTIFIER NULL,
        ma_hanh_dong         NVARCHAR(100)    NOT NULL,
        loai_doi_tuong       NVARCHAR(100)    NULL,
        doi_tuong_id         UNIQUEIDENTIFIER NULL,
        du_lieu_truoc        NVARCHAR(MAX)    NULL,
        du_lieu_sau          NVARCHAR(MAX)    NULL,
        ly_do                NVARCHAR(1000)   NULL,
        thoi_diem            DATETIME2(6)     NOT NULL,
        nguon                NVARCHAR(50)     NULL,
        ma_tuong_quan        NVARCHAR(100)    NULL
    );

    CREATE INDEX IX_NhatKyKiemToan_HanhDong ON dbo.nhat_ky_kiem_toan (ma_hanh_dong);
    CREATE INDEX IX_NhatKyKiemToan_DoiTuong ON dbo.nhat_ky_kiem_toan (loai_doi_tuong, doi_tuong_id);
    CREATE INDEX IX_NhatKyKiemToan_ThoiDiem ON dbo.nhat_ky_kiem_toan (thoi_diem);
END
GO

-- -------------------------------------------------------------------------
-- 2) Đồng bộ CHECK constraint cột ma_quyen khớp đủ 68 mã (thêm AUDIT_LOG_VIEW)
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.vai_tro_quyen', 'U') IS NOT NULL
BEGIN
    DECLARE @ck1 sysname;
    SELECT @ck1 = name
    FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID('dbo.vai_tro_quyen')
      AND COL_NAME(parent_object_id, parent_column_id) = 'ma_quyen';
    IF @ck1 IS NOT NULL
        EXEC('ALTER TABLE dbo.vai_tro_quyen DROP CONSTRAINT [' + @ck1 + ']');

    ALTER TABLE dbo.vai_tro_quyen
        ADD CONSTRAINT CK_vai_tro_quyen_ma_quyen CHECK (ma_quyen IN (
            'DASHBOARD_VIEW', 'FINANCIAL_DASHBOARD_VIEW', 'DELIVERY_REPORT_VIEW',
            'SALES_ORDER_VIEW', 'SALES_ORDER_CREATE', 'SALES_ORDER_UPDATE', 'SALES_ORDER_CONFIRM', 'SALES_ORDER_CANCEL',
            'DELIVERY_ASSIGN', 'DRIVER_OWN_DELIVERIES_VIEW', 'DELIVERY_RESULT_UPDATE', 'EMPLOYEE_LOCATION_VIEW', 'EMPLOYEE_LOCATION_UPDATE',
            'INVENTORY_VIEW', 'INVENTORY_HISTORY_VIEW',
            'PURCHASE_ORDER_VIEW', 'PURCHASE_ORDER_CREATE', 'PURCHASE_ORDER_UPDATE', 'PURCHASE_ORDER_SUBMIT', 'PURCHASE_ORDER_APPROVE', 'PURCHASE_ORDER_CANCEL',
            'GOODS_RECEIPT_CREATE', 'GOODS_RECEIPT_COUNT', 'GOODS_RECEIPT_INSPECT', 'GOODS_RECEIPT_CONFIRM',
            'STOCKTAKE_CREATE', 'STOCKTAKE_COUNT', 'INVENTORY_ADJUST_APPROVE',
            'PRODUCT_CREATE', 'PRODUCT_UPDATE', 'PRODUCT_DEACTIVATE',
            'SUPPLIER_VIEW', 'SUPPLIER_CREATE', 'SUPPLIER_UPDATE', 'SUPPLIER_PAYABLE_VIEW', 'SUPPLIER_PAYMENT_RECORD',
            'CYLINDER_MOVEMENT_VIEW', 'CYLINDER_MOVEMENT_RECORD', 'CYLINDER_RECONCILE',
            'CUSTOMER_VIEW', 'CUSTOMER_CREATE', 'CUSTOMER_UPDATE', 'CUSTOMER_CREDIT_VIEW',
            'PAYMENT_RECORD', 'COD_VIEW', 'COD_RECONCILE', 'COD_SETTLEMENT_CONFIRM', 'COD_SHIFT_CLOSE',
            'COST_VIEW', 'PROFIT_VIEW', 'EXPENSE_MANAGE', 'SALARY_VIEW', 'SALARY_MANAGE',
            'PROFILE_VIEW', 'USER_VIEW', 'USER_CREATE', 'USER_UPDATE', 'USER_DISABLE',
            'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW', 'AUDIT_LOG_VIEW',
            'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT', 'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
        ));
END
GO

IF OBJECT_ID('dbo.vai_tro_quyen_pham_vi', 'U') IS NOT NULL
BEGIN
    DECLARE @ck2 sysname;
    SELECT @ck2 = name
    FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID('dbo.vai_tro_quyen_pham_vi')
      AND COL_NAME(parent_object_id, parent_column_id) = 'ma_quyen';
    IF @ck2 IS NOT NULL
        EXEC('ALTER TABLE dbo.vai_tro_quyen_pham_vi DROP CONSTRAINT [' + @ck2 + ']');

    ALTER TABLE dbo.vai_tro_quyen_pham_vi
        ADD CONSTRAINT CK_vai_tro_quyen_pham_vi_ma_quyen CHECK (ma_quyen IN (
            'DASHBOARD_VIEW', 'FINANCIAL_DASHBOARD_VIEW', 'DELIVERY_REPORT_VIEW',
            'SALES_ORDER_VIEW', 'SALES_ORDER_CREATE', 'SALES_ORDER_UPDATE', 'SALES_ORDER_CONFIRM', 'SALES_ORDER_CANCEL',
            'DELIVERY_ASSIGN', 'DRIVER_OWN_DELIVERIES_VIEW', 'DELIVERY_RESULT_UPDATE', 'EMPLOYEE_LOCATION_VIEW', 'EMPLOYEE_LOCATION_UPDATE',
            'INVENTORY_VIEW', 'INVENTORY_HISTORY_VIEW',
            'PURCHASE_ORDER_VIEW', 'PURCHASE_ORDER_CREATE', 'PURCHASE_ORDER_UPDATE', 'PURCHASE_ORDER_SUBMIT', 'PURCHASE_ORDER_APPROVE', 'PURCHASE_ORDER_CANCEL',
            'GOODS_RECEIPT_CREATE', 'GOODS_RECEIPT_COUNT', 'GOODS_RECEIPT_INSPECT', 'GOODS_RECEIPT_CONFIRM',
            'STOCKTAKE_CREATE', 'STOCKTAKE_COUNT', 'INVENTORY_ADJUST_APPROVE',
            'PRODUCT_CREATE', 'PRODUCT_UPDATE', 'PRODUCT_DEACTIVATE',
            'SUPPLIER_VIEW', 'SUPPLIER_CREATE', 'SUPPLIER_UPDATE', 'SUPPLIER_PAYABLE_VIEW', 'SUPPLIER_PAYMENT_RECORD',
            'CYLINDER_MOVEMENT_VIEW', 'CYLINDER_MOVEMENT_RECORD', 'CYLINDER_RECONCILE',
            'CUSTOMER_VIEW', 'CUSTOMER_CREATE', 'CUSTOMER_UPDATE', 'CUSTOMER_CREDIT_VIEW',
            'PAYMENT_RECORD', 'COD_VIEW', 'COD_RECONCILE', 'COD_SETTLEMENT_CONFIRM', 'COD_SHIFT_CLOSE',
            'COST_VIEW', 'PROFIT_VIEW', 'EXPENSE_MANAGE', 'SALARY_VIEW', 'SALARY_MANAGE',
            'PROFILE_VIEW', 'USER_VIEW', 'USER_CREATE', 'USER_UPDATE', 'USER_DISABLE',
            'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW', 'AUDIT_LOG_VIEW',
            'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT', 'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
        ));
END
GO

-- -------------------------------------------------------------------------
-- 3) Cấp AUDIT_LOG_VIEW cho OWNER, ADMIN, ACCOUNTANT & INVENTORY_HISTORY_VIEW cho ACCOUNTANT
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.vai_tro_quyen', 'U') IS NOT NULL
   AND OBJECT_ID('dbo.vai_tro_he_thong', 'U') IS NOT NULL
BEGIN
    DECLARE @now DATETIME2(6) = SYSDATETIME();

    -- Cấp AUDIT_LOG_VIEW cho OWNER, ADMIN, ACCOUNTANT
    INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
    SELECT NEWID(), r.id, 'AUDIT_LOG_VIEW', @now
    FROM dbo.vai_tro_he_thong r
    WHERE r.ma IN (N'OWNER', N'ADMIN', N'ACCOUNTANT')
      AND NOT EXISTS (
          SELECT 1 FROM dbo.vai_tro_quyen rp
          WHERE rp.vai_tro_id = r.id AND rp.ma_quyen = 'AUDIT_LOG_VIEW'
      );

    -- Đảm bảo CSKH, SHIPPER, CUSTOMER tuyệt đối không giữ AUDIT_LOG_VIEW
    DELETE rp
    FROM dbo.vai_tro_quyen rp
    JOIN dbo.vai_tro_he_thong r ON r.id = rp.vai_tro_id
    WHERE r.ma IN (N'CSKH', N'SHIPPER', N'CUSTOMER')
      AND rp.ma_quyen = 'AUDIT_LOG_VIEW';

    -- Cấp thêm INVENTORY_HISTORY_VIEW cho ACCOUNTANT
    INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
    SELECT NEWID(), r.id, 'INVENTORY_HISTORY_VIEW', @now
    FROM dbo.vai_tro_he_thong r
    WHERE r.ma = N'ACCOUNTANT'
      AND NOT EXISTS (
          SELECT 1 FROM dbo.vai_tro_quyen rp
          WHERE rp.vai_tro_id = r.id AND rp.ma_quyen = 'INVENTORY_HISTORY_VIEW'
      );
END
GO

-- -------------------------------------------------------------------------
-- Kiểm tra kết quả sau khi chạy
-- -------------------------------------------------------------------------
SELECT r.ma AS role_code, COUNT(rp.id) AS total_permissions,
       MAX(CASE WHEN rp.ma_quyen = 'AUDIT_LOG_VIEW' THEN 1 ELSE 0 END) AS has_audit_log_view,
       MAX(CASE WHEN rp.ma_quyen = 'INVENTORY_HISTORY_VIEW' THEN 1 ELSE 0 END) AS has_inventory_history_view
FROM dbo.vai_tro_he_thong r
LEFT JOIN dbo.vai_tro_quyen rp ON rp.vai_tro_id = r.id
WHERE r.hoat_dong = 1
GROUP BY r.ma
ORDER BY r.ma;
GO
