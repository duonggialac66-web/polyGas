-- =========================================================================
-- Migration 008 - Chuẩn hóa RBAC về 5 vai trò + OWNER và 10 cụm quyền (67 mã)
-- CSDL: SQL Server / polyGasDB
-- -------------------------------------------------------------------------
-- Mục tiêu:
--   1) Chỉnh tài khoản mẫu accountant01 ở bảng nguoi_dung từ ADMIN -> EMPLOYEE.
--   2) Chuẩn hóa vai_tro_he_thong về OWNER + 5 vai trò:
--      ADMIN, CSKH, SHIPPER, ACCOUNTANT, CUSTOMER.
--      Chuyển user đang giữ SALES / DISPATCHER -> CSKH; ngừng kích hoạt
--      WAREHOUSE / EMPLOYEE / SALES / DISPATCHER (không xóa dữ liệu lịch sử).
--   3) Xóa các mã quyền dư thừa không còn trong PermissionCode.java khỏi
--      vai_tro_quyen và vai_tro_quyen_pham_vi.
--   4) Đồng bộ CHECK constraint cột ma_quyen khớp 100% với 67 mã trong PermissionCode.
--   5) Đồng bộ quyền mặc định và phạm vi dữ liệu (DataScope) cho các vai trò.
--
-- GHI CHÚ CHÊNH LỆCH VỚI database/init_schema_and_data.sql:
--   - File init_schema_and_data.sql hiện CHƯA có DDL tạo 4 bảng RBAC mới:
--     dbo.vai_tro_he_thong, dbo.vai_tro_quyen, dbo.vai_tro_quyen_pham_vi,
--     dbo.nguoi_dung_vai_tro (hiện đang được Hibernate ddl-auto=update tạo khi khởi động).
--   - Dòng 516 của init_schema_and_data.sql vẫn seed accountant01 với vai_tro = N'ADMIN'
--     (migration này sửa thành N'EMPLOYEE' cho các DB đã khởi tạo).
-- =========================================================================

USE [polyGasDB];
GO

-- -------------------------------------------------------------------------
-- 1) Sửa legacy role của accountant01 (tránh bị nhận nhầm là ADMIN)
-- -------------------------------------------------------------------------
UPDATE dbo.nguoi_dung
SET vai_tro = N'EMPLOYEE',
    ngay_cap_nhat = SYSDATETIME()
WHERE ten_dang_nhap = N'accountant01'
  AND vai_tro = N'ADMIN';
GO

-- -------------------------------------------------------------------------
-- 2) Đảm bảo tồn tại OWNER + 5 vai trò chuẩn hóa trong dbo.vai_tro_he_thong
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.vai_tro_he_thong', 'U') IS NOT NULL
BEGIN
    DECLARE @now DATETIME2(6) = SYSDATETIME();

    MERGE dbo.vai_tro_he_thong AS target
    USING (VALUES
        (N'OWNER',      N'Chủ cửa hàng',                     N'Vai trò bảo vệ tối cao, toàn quyền hệ thống',                                   1, 1, 1),
        (N'ADMIN',      N'Quản trị',                         N'Quản trị hệ thống, cấu hình, kho và toàn quyền nghiệp vụ (trừ cấp/thu OWNER)', 1, 0, 1),
        (N'CSKH',       N'Chăm sóc khách hàng & Điều phối',  N'Quản lý khách hàng, báo giá, tạo/xác nhận đơn bán và phân công shipper',      1, 0, 1),
        (N'SHIPPER',    N'Giao hàng',                        N'Chỉ thao tác trên đơn được giao cho chính mình, thu tiền và vỏ bình',          1, 0, 1),
        (N'ACCOUNTANT', N'Kế toán',                          N'Doanh thu/lợi nhuận, chi phí, công nợ, đối soát COD và bảng lương',             1, 0, 1),
        (N'CUSTOMER',   N'Khách hàng',                       N'Chỉ tự đặt hàng, xem đơn và sửa hồ sơ trên cổng khách hàng',                   1, 0, 1)
    ) AS src(ma, ten, mo_ta, vai_tro_he_thong, vai_tro_bao_ve, hoat_dong)
    ON target.ma = src.ma
    WHEN MATCHED THEN
        UPDATE SET
            ten = src.ten,
            mo_ta = src.mo_ta,
            vai_tro_he_thong = src.vai_tro_he_thong,
            vai_tro_bao_ve = src.vai_tro_bao_ve,
            hoat_dong = 1,
            ngay_cap_nhat = @now
    WHEN NOT MATCHED THEN
        INSERT (id, ma, ten, mo_ta, vai_tro_he_thong, vai_tro_bao_ve, hoat_dong, ngay_tao, ngay_cap_nhat)
        VALUES (NEWID(), src.ma, src.ten, src.mo_ta, src.vai_tro_he_thong, src.vai_tro_bao_ve, src.hoat_dong, @now, @now);

    -- Gộp người dùng đang giữ SALES / DISPATCHER -> CSKH (an toàn, giữ lịch sử bằng thoi_gian_thu_hoi)
    DECLARE @cskhId UNIQUEIDENTIFIER = (SELECT TOP 1 id FROM dbo.vai_tro_he_thong WHERE ma = N'CSKH');

    IF @cskhId IS NOT NULL AND OBJECT_ID('dbo.nguoi_dung_vai_tro', 'U') IS NOT NULL
    BEGIN
        INSERT INTO dbo.nguoi_dung_vai_tro (id, nguoi_dung_id, vai_tro_id, hieu_luc_tu, thoi_gian_cap, ly_do)
        SELECT DISTINCT NEWID(), ur.nguoi_dung_id, @cskhId, @now, @now, N'Migration 008: gộp SALES/DISPATCHER -> CSKH'
        FROM dbo.nguoi_dung_vai_tro ur
        JOIN dbo.vai_tro_he_thong r ON r.id = ur.vai_tro_id
        WHERE r.ma IN (N'SALES', N'DISPATCHER')
          AND ur.thoi_gian_thu_hoi IS NULL
          AND NOT EXISTS (
              SELECT 1 FROM dbo.nguoi_dung_vai_tro cur
              WHERE cur.nguoi_dung_id = ur.nguoi_dung_id
                AND cur.vai_tro_id = @cskhId
                AND cur.thoi_gian_thu_hoi IS NULL
          );

        UPDATE ur
        SET ur.thoi_gian_thu_hoi = @now,
            ur.ly_do = COALESCE(ur.ly_do, N'Migration 008: chuẩn hóa về CSKH')
        FROM dbo.nguoi_dung_vai_tro ur
        JOIN dbo.vai_tro_he_thong r ON r.id = ur.vai_tro_id
        WHERE r.ma IN (N'SALES', N'DISPATCHER')
          AND ur.thoi_gian_thu_hoi IS NULL;
    END

    -- Ngừng kích hoạt các vai trò cũ không còn sử dụng
    UPDATE dbo.vai_tro_he_thong
    SET hoat_dong = 0,
        ngay_cap_nhat = @now
    WHERE ma IN (N'SALES', N'DISPATCHER', N'WAREHOUSE', N'EMPLOYEE');
END
GO

-- -------------------------------------------------------------------------
-- 3) Xóa các mã quyền không còn sử dụng & đồng bộ CHECK constraint ma_quyen
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.vai_tro_quyen', 'U') IS NOT NULL
BEGIN
    DELETE FROM dbo.vai_tro_quyen
    WHERE ma_quyen NOT IN (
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
        'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW',
        'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT', 'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
    );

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
            'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW',
            'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT', 'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
        ));
END
GO

IF OBJECT_ID('dbo.vai_tro_quyen_pham_vi', 'U') IS NOT NULL
BEGIN
    DELETE FROM dbo.vai_tro_quyen_pham_vi
    WHERE ma_quyen NOT IN (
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
        'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW',
        'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT', 'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
    );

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
            'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW',
            'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT', 'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
        ));
END
GO

-- -------------------------------------------------------------------------
-- 4) Đồng bộ quyền cho 5 vai trò + OWNER
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.vai_tro_quyen', 'U') IS NOT NULL
BEGIN
    DECLARE @pNow DATETIME2(6) = SYSDATETIME();

    -- Xóa quyền cũ của 5 vai trò chuẩn hóa để nạp lại khớp 100% ma trận mới
    DELETE rp
    FROM dbo.vai_tro_quyen rp
    JOIN dbo.vai_tro_he_thong r ON r.id = rp.vai_tro_id
    WHERE r.ma IN (N'OWNER', N'ADMIN', N'CSKH', N'SHIPPER', N'ACCOUNTANT', N'CUSTOMER');

    -- OWNER & ADMIN: toàn bộ 67 quyền
    INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
    SELECT NEWID(), r.id, v.ma_quyen, @pNow
    FROM dbo.vai_tro_he_thong r
    CROSS JOIN (VALUES
        ('DASHBOARD_VIEW'), ('FINANCIAL_DASHBOARD_VIEW'), ('DELIVERY_REPORT_VIEW'),
        ('SALES_ORDER_VIEW'), ('SALES_ORDER_CREATE'), ('SALES_ORDER_UPDATE'), ('SALES_ORDER_CONFIRM'), ('SALES_ORDER_CANCEL'),
        ('DELIVERY_ASSIGN'), ('DRIVER_OWN_DELIVERIES_VIEW'), ('DELIVERY_RESULT_UPDATE'), ('EMPLOYEE_LOCATION_VIEW'), ('EMPLOYEE_LOCATION_UPDATE'),
        ('INVENTORY_VIEW'), ('INVENTORY_HISTORY_VIEW'),
        ('PURCHASE_ORDER_VIEW'), ('PURCHASE_ORDER_CREATE'), ('PURCHASE_ORDER_UPDATE'), ('PURCHASE_ORDER_SUBMIT'), ('PURCHASE_ORDER_APPROVE'), ('PURCHASE_ORDER_CANCEL'),
        ('GOODS_RECEIPT_CREATE'), ('GOODS_RECEIPT_COUNT'), ('GOODS_RECEIPT_INSPECT'), ('GOODS_RECEIPT_CONFIRM'),
        ('STOCKTAKE_CREATE'), ('STOCKTAKE_COUNT'), ('INVENTORY_ADJUST_APPROVE'),
        ('PRODUCT_CREATE'), ('PRODUCT_UPDATE'), ('PRODUCT_DEACTIVATE'),
        ('SUPPLIER_VIEW'), ('SUPPLIER_CREATE'), ('SUPPLIER_UPDATE'), ('SUPPLIER_PAYABLE_VIEW'), ('SUPPLIER_PAYMENT_RECORD'),
        ('CYLINDER_MOVEMENT_VIEW'), ('CYLINDER_MOVEMENT_RECORD'), ('CYLINDER_RECONCILE'),
        ('CUSTOMER_VIEW'), ('CUSTOMER_CREATE'), ('CUSTOMER_UPDATE'), ('CUSTOMER_CREDIT_VIEW'),
        ('PAYMENT_RECORD'), ('COD_VIEW'), ('COD_RECONCILE'), ('COD_SETTLEMENT_CONFIRM'), ('COD_SHIFT_CLOSE'),
        ('COST_VIEW'), ('PROFIT_VIEW'), ('EXPENSE_MANAGE'), ('SALARY_VIEW'), ('SALARY_MANAGE'),
        ('PROFILE_VIEW'), ('USER_VIEW'), ('USER_CREATE'), ('USER_UPDATE'), ('USER_DISABLE'),
        ('ROLE_VIEW'), ('ROLE_CREATE'), ('ROLE_UPDATE'), ('ROLE_ASSIGN'), ('PERMISSION_CATALOG_VIEW'),
        ('APPROVAL_TASK_VIEW'), ('APPROVAL_DECISION_SUBMIT'), ('STOREFRONT_SETTING_MANAGE'), ('FILE_UPLOAD')
    ) AS v(ma_quyen)
    WHERE r.ma IN (N'OWNER', N'ADMIN');

    -- CSKH
    INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
    SELECT NEWID(), r.id, v.ma_quyen, @pNow
    FROM dbo.vai_tro_he_thong r
    CROSS JOIN (VALUES
        ('DELIVERY_REPORT_VIEW'),
        ('SALES_ORDER_VIEW'), ('SALES_ORDER_CREATE'), ('SALES_ORDER_UPDATE'), ('SALES_ORDER_CONFIRM'), ('SALES_ORDER_CANCEL'),
        ('DELIVERY_ASSIGN'), ('EMPLOYEE_LOCATION_VIEW'),
        ('INVENTORY_VIEW'),
        ('CUSTOMER_VIEW'), ('CUSTOMER_CREATE'), ('CUSTOMER_UPDATE'), ('CUSTOMER_CREDIT_VIEW'),
        ('CYLINDER_MOVEMENT_VIEW'),
        ('PROFILE_VIEW'), ('FILE_UPLOAD')
    ) AS v(ma_quyen)
    WHERE r.ma = N'CSKH';

    -- SHIPPER
    INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
    SELECT NEWID(), r.id, v.ma_quyen, @pNow
    FROM dbo.vai_tro_he_thong r
    CROSS JOIN (VALUES
        ('DELIVERY_REPORT_VIEW'),
        ('DRIVER_OWN_DELIVERIES_VIEW'), ('DELIVERY_RESULT_UPDATE'), ('EMPLOYEE_LOCATION_UPDATE'),
        ('INVENTORY_VIEW'), ('CUSTOMER_VIEW'),
        ('CYLINDER_MOVEMENT_RECORD'),
        ('PAYMENT_RECORD'), ('COD_VIEW'), ('COD_SHIFT_CLOSE'),
        ('EXPENSE_MANAGE'),
        ('PROFILE_VIEW'), ('FILE_UPLOAD')
    ) AS v(ma_quyen)
    WHERE r.ma = N'SHIPPER';

    -- ACCOUNTANT
    INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
    SELECT NEWID(), r.id, v.ma_quyen, @pNow
    FROM dbo.vai_tro_he_thong r
    CROSS JOIN (VALUES
        ('DASHBOARD_VIEW'), ('FINANCIAL_DASHBOARD_VIEW'), ('DELIVERY_REPORT_VIEW'),
        ('SUPPLIER_VIEW'), ('SUPPLIER_PAYABLE_VIEW'), ('SUPPLIER_PAYMENT_RECORD'), ('PURCHASE_ORDER_VIEW'),
        ('CUSTOMER_VIEW'), ('CUSTOMER_CREDIT_VIEW'), ('CYLINDER_MOVEMENT_VIEW'),
        ('PAYMENT_RECORD'), ('COD_VIEW'), ('COD_RECONCILE'), ('COD_SETTLEMENT_CONFIRM'),
        ('COST_VIEW'), ('PROFIT_VIEW'), ('EXPENSE_MANAGE'), ('SALARY_VIEW'), ('SALARY_MANAGE'),
        ('APPROVAL_TASK_VIEW'), ('APPROVAL_DECISION_SUBMIT'), ('PROFILE_VIEW')
    ) AS v(ma_quyen)
    WHERE r.ma = N'ACCOUNTANT';
END
GO

-- -------------------------------------------------------------------------
-- 5) Đồng bộ phạm vi dữ liệu (DataScope)
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.vai_tro_quyen_pham_vi', 'U') IS NOT NULL
BEGIN
    DECLARE @sNow DATETIME2(6) = SYSDATETIME();

    DELETE s
    FROM dbo.vai_tro_quyen_pham_vi s
    JOIN dbo.vai_tro_he_thong r ON r.id = s.vai_tro_id
    WHERE r.ma IN (N'SHIPPER', N'CSKH');

    INSERT INTO dbo.vai_tro_quyen_pham_vi (id, vai_tro_id, ma_quyen, pham_vi, ngay_tao)
    SELECT NEWID(), r.id, v.ma_quyen, 'ASSIGNED_RECORDS', @sNow
    FROM dbo.vai_tro_he_thong r
    CROSS JOIN (VALUES
        ('DRIVER_OWN_DELIVERIES_VIEW'),
        ('DELIVERY_RESULT_UPDATE'),
        ('DELIVERY_REPORT_VIEW')
    ) AS v(ma_quyen)
    WHERE r.ma = N'SHIPPER';

    INSERT INTO dbo.vai_tro_quyen_pham_vi (id, vai_tro_id, ma_quyen, pham_vi, ngay_tao)
    SELECT NEWID(), r.id, v.ma_quyen, 'STORE_ALL', @sNow
    FROM dbo.vai_tro_he_thong r
    CROSS JOIN (VALUES
        ('CUSTOMER_VIEW'), ('CUSTOMER_CREATE'), ('CUSTOMER_UPDATE'), ('CUSTOMER_CREDIT_VIEW'),
        ('SALES_ORDER_CREATE'), ('SALES_ORDER_VIEW'), ('SALES_ORDER_UPDATE'), ('SALES_ORDER_CONFIRM'), ('SALES_ORDER_CANCEL'),
        ('DELIVERY_ASSIGN')
    ) AS v(ma_quyen)
    WHERE r.ma = N'CSKH';
END
GO

-- -------------------------------------------------------------------------
-- Kiểm tra kết quả sau khi chạy
-- -------------------------------------------------------------------------
SELECT r.ma AS role_code, r.ten AS role_name, r.hoat_dong, COUNT(rp.id) AS permission_count
FROM dbo.vai_tro_he_thong r
LEFT JOIN dbo.vai_tro_quyen rp ON rp.vai_tro_id = r.id
GROUP BY r.ma, r.ten, r.hoat_dong
ORDER BY r.hoat_dong DESC, r.ma;

SELECT ten_dang_nhap, vai_tro FROM dbo.nguoi_dung WHERE ten_dang_nhap IN (N'admin', N'accountant01', N'shipper01', N'customer01');
GO
