-- =========================================================================
-- Migration 004 - Sửa 2 lỗi CSDL (AN TOÀN, KHÔNG MẤT DỮ LIỆU, CÓ ROLLBACK)
-- CSDL: SQL Server / polyGasDB
-- -------------------------------------------------------------------------
-- 1) bang_luong_thang: bổ sung cột khau_tru (khấu trừ lương).
--    Hibernate đã cố chạy: ALTER TABLE bang_luong_thang ADD khau_tru FLOAT(53) NOT NULL
--    → SQL Server từ chối vì bảng đã có dữ liệu và cột NOT NULL thiếu DEFAULT.
--    Thêm cột với DEFAULT 0 (đúng nghiệp vụ: mặc định tháng chưa phát sinh khấu trừ).
--
-- 2) vai_tro_quyen / vai_tro_quyen_pham_vi: đồng bộ CHECK constraint cột ma_quyen
--    theo enum PermissionCode hiện tại.
--    Constraint do Hibernate sinh tự động khi tạo bảng chỉ chứa các mã tại thời điểm
--    tạo bảng → thiếu mã "COD_SHIFT_CLOSE" nên INSERT của DataInitializer (vai trò
--    OWNER nhận toàn bộ catalog) vi phạm CK__vai_tro_q__ma_qu__2AD55B43.
--    Cách xử lý: KHÔNG xóa hẳn ràng buộc, chỉ DROP rồi ADD lại kèm giá trị còn thiếu
--    để giữ nguyên tính toàn vẹn dữ liệu.
-- =========================================================================

USE [polyGasDB];
GO

-- -------------------------------------------------------------------------
-- 1) bang_luong_thang.khau_tru
-- -------------------------------------------------------------------------
IF COL_LENGTH('bang_luong_thang', 'khau_tru') IS NULL
BEGIN
    ALTER TABLE bang_luong_thang ADD khau_tru FLOAT NOT NULL DEFAULT 0;
END
GO

-- -------------------------------------------------------------------------
-- 2) Đồng bộ CHECK constraint cột ma_quyen (bổ sung COD_SHIFT_CLOSE)
--    Tên constraint do Hibernate sinh tự động nên phải tra cứu động.
--    (Giữ nguyên ràng buộc; chạy lại nhiều lần vẫn an toàn.)
-- -------------------------------------------------------------------------
DECLARE @ck sysname;

-- 2a) vai_tro_quyen.ma_quyen
SELECT @ck = name
FROM sys.check_constraints
WHERE parent_object_id = OBJECT_ID('dbo.vai_tro_quyen')
  AND COL_NAME(parent_object_id, parent_column_id) = 'ma_quyen';
IF @ck IS NOT NULL
    EXEC('ALTER TABLE dbo.vai_tro_quyen DROP CONSTRAINT [' + @ck + ']');

ALTER TABLE dbo.vai_tro_quyen
    ADD CONSTRAINT CK_vai_tro_quyen_ma_quyen CHECK (ma_quyen IN (
        'DASHBOARD_VIEW', 'FINANCIAL_DASHBOARD_VIEW',
        'USER_VIEW', 'USER_CREATE', 'USER_UPDATE', 'USER_DISABLE',
        'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW',
        'APPROVAL_POLICY_VIEW', 'APPROVAL_POLICY_MANAGE', 'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT',
        'PRODUCT_VIEW', 'PRODUCT_CREATE', 'PRODUCT_UPDATE', 'PRODUCT_DEACTIVATE',
        'SUPPLIER_VIEW', 'SUPPLIER_CREATE', 'SUPPLIER_UPDATE', 'SUPPLIER_PAYABLE_VIEW', 'SUPPLIER_PAYMENT_RECORD',
        'PURCHASE_REQUEST_CREATE', 'PURCHASE_REQUEST_VIEW', 'PURCHASE_ORDER_VIEW', 'PURCHASE_ORDER_CREATE',
        'PURCHASE_ORDER_UPDATE', 'PURCHASE_ORDER_SUBMIT', 'PURCHASE_ORDER_APPROVE', 'PURCHASE_ORDER_CANCEL',
        'DELIVERY_SCHEDULE_MANAGE',
        'GOODS_RECEIPT_CREATE', 'GOODS_RECEIPT_COUNT', 'GOODS_RECEIPT_INSPECT', 'GOODS_RECEIPT_CONFIRM',
        'RECEIPT_DISCREPANCY_MANAGE', 'SUPPLIER_RETURN_APPROVE',
        'INVENTORY_VIEW', 'INVENTORY_HISTORY_VIEW', 'INVENTORY_TRANSFER_CREATE', 'INVENTORY_TRANSFER_CONFIRM',
        'STOCKTAKE_CREATE', 'STOCKTAKE_COUNT', 'INVENTORY_ADJUST_REQUEST', 'INVENTORY_ADJUST_APPROVE',
        'PRICE_LIST_VIEW', 'PRICE_LIST_UPDATE', 'CUSTOMER_PRICE_VIEW', 'CUSTOMER_PRICE_CREATE',
        'CUSTOMER_PRICE_UPDATE', 'PRICE_EXCEPTION_REQUEST', 'PRICE_EXCEPTION_APPROVE', 'COST_VIEW',
        'MARGIN_ALERT_CONFIGURE',
        'CUSTOMER_VIEW', 'CUSTOMER_CREATE', 'CUSTOMER_UPDATE', 'CUSTOMER_CREDIT_VIEW', 'CUSTOMER_CREDIT_UPDATE',
        'SALES_ORDER_CREATE', 'SALES_ORDER_VIEW', 'SALES_ORDER_UPDATE', 'SALES_ORDER_CONFIRM',
        'SALES_ORDER_CANCEL', 'SALES_RETURN_CREATE', 'SALES_RETURN_APPROVE',
        'DELIVERY_ASSIGN', 'DELIVERY_TRIP_CREATE', 'DELIVERY_TRIP_UPDATE', 'DRIVER_HANDOVER_CONFIRM',
        'DELIVERY_RESULT_UPDATE', 'DELIVERY_RETURN_RECEIVE', 'DRIVER_OWN_DELIVERIES_VIEW',
        'CYLINDER_MOVEMENT_VIEW', 'CYLINDER_MOVEMENT_RECORD', 'CYLINDER_RECONCILE', 'CYLINDER_ADJUST_APPROVE',
        'PAYMENT_RECORD', 'PAYMENT_VERIFY', 'COD_VIEW', 'COD_RECONCILE', 'COD_SETTLEMENT_CONFIRM',
        'COD_SHIFT_CLOSE', 'CASH_TRANSACTION_CREATE', 'CASH_TRANSACTION_APPROVE',
        'BANK_TRANSACTION_VIEW', 'BANK_TRANSACTION_RECONCILE',
        'REVENUE_VIEW', 'COGS_VIEW', 'PROFIT_VIEW', 'RECEIVABLE_VIEW', 'PAYABLE_VIEW', 'EXPENSE_MANAGE',
        'INVENTORY_REPORT_VIEW', 'SALES_REPORT_VIEW', 'DELIVERY_REPORT_VIEW', 'FINANCE_REPORT_VIEW',
        'AUDIT_LOG_VIEW', 'AUDIT_LOG_EXPORT',
        'SALARY_VIEW', 'SALARY_MANAGE', 'EMPLOYEE_LOCATION_VIEW', 'EMPLOYEE_LOCATION_UPDATE',
        'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
    ));

-- 2b) vai_tro_quyen_pham_vi.ma_quyen
SELECT @ck = name
FROM sys.check_constraints
WHERE parent_object_id = OBJECT_ID('dbo.vai_tro_quyen_pham_vi')
  AND COL_NAME(parent_object_id, parent_column_id) = 'ma_quyen';
IF @ck IS NOT NULL
    EXEC('ALTER TABLE dbo.vai_tro_quyen_pham_vi DROP CONSTRAINT [' + @ck + ']');

ALTER TABLE dbo.vai_tro_quyen_pham_vi
    ADD CONSTRAINT CK_vai_tro_quyen_pham_vi_ma_quyen CHECK (ma_quyen IN (
        'DASHBOARD_VIEW', 'FINANCIAL_DASHBOARD_VIEW',
        'USER_VIEW', 'USER_CREATE', 'USER_UPDATE', 'USER_DISABLE',
        'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW',
        'APPROVAL_POLICY_VIEW', 'APPROVAL_POLICY_MANAGE', 'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT',
        'PRODUCT_VIEW', 'PRODUCT_CREATE', 'PRODUCT_UPDATE', 'PRODUCT_DEACTIVATE',
        'SUPPLIER_VIEW', 'SUPPLIER_CREATE', 'SUPPLIER_UPDATE', 'SUPPLIER_PAYABLE_VIEW', 'SUPPLIER_PAYMENT_RECORD',
        'PURCHASE_REQUEST_CREATE', 'PURCHASE_REQUEST_VIEW', 'PURCHASE_ORDER_VIEW', 'PURCHASE_ORDER_CREATE',
        'PURCHASE_ORDER_UPDATE', 'PURCHASE_ORDER_SUBMIT', 'PURCHASE_ORDER_APPROVE', 'PURCHASE_ORDER_CANCEL',
        'DELIVERY_SCHEDULE_MANAGE',
        'GOODS_RECEIPT_CREATE', 'GOODS_RECEIPT_COUNT', 'GOODS_RECEIPT_INSPECT', 'GOODS_RECEIPT_CONFIRM',
        'RECEIPT_DISCREPANCY_MANAGE', 'SUPPLIER_RETURN_APPROVE',
        'INVENTORY_VIEW', 'INVENTORY_HISTORY_VIEW', 'INVENTORY_TRANSFER_CREATE', 'INVENTORY_TRANSFER_CONFIRM',
        'STOCKTAKE_CREATE', 'STOCKTAKE_COUNT', 'INVENTORY_ADJUST_REQUEST', 'INVENTORY_ADJUST_APPROVE',
        'PRICE_LIST_VIEW', 'PRICE_LIST_UPDATE', 'CUSTOMER_PRICE_VIEW', 'CUSTOMER_PRICE_CREATE',
        'CUSTOMER_PRICE_UPDATE', 'PRICE_EXCEPTION_REQUEST', 'PRICE_EXCEPTION_APPROVE', 'COST_VIEW',
        'MARGIN_ALERT_CONFIGURE',
        'CUSTOMER_VIEW', 'CUSTOMER_CREATE', 'CUSTOMER_UPDATE', 'CUSTOMER_CREDIT_VIEW', 'CUSTOMER_CREDIT_UPDATE',
        'SALES_ORDER_CREATE', 'SALES_ORDER_VIEW', 'SALES_ORDER_UPDATE', 'SALES_ORDER_CONFIRM',
        'SALES_ORDER_CANCEL', 'SALES_RETURN_CREATE', 'SALES_RETURN_APPROVE',
        'DELIVERY_ASSIGN', 'DELIVERY_TRIP_CREATE', 'DELIVERY_TRIP_UPDATE', 'DRIVER_HANDOVER_CONFIRM',
        'DELIVERY_RESULT_UPDATE', 'DELIVERY_RETURN_RECEIVE', 'DRIVER_OWN_DELIVERIES_VIEW',
        'CYLINDER_MOVEMENT_VIEW', 'CYLINDER_MOVEMENT_RECORD', 'CYLINDER_RECONCILE', 'CYLINDER_ADJUST_APPROVE',
        'PAYMENT_RECORD', 'PAYMENT_VERIFY', 'COD_VIEW', 'COD_RECONCILE', 'COD_SETTLEMENT_CONFIRM',
        'COD_SHIFT_CLOSE', 'CASH_TRANSACTION_CREATE', 'CASH_TRANSACTION_APPROVE',
        'BANK_TRANSACTION_VIEW', 'BANK_TRANSACTION_RECONCILE',
        'REVENUE_VIEW', 'COGS_VIEW', 'PROFIT_VIEW', 'RECEIVABLE_VIEW', 'PAYABLE_VIEW', 'EXPENSE_MANAGE',
        'INVENTORY_REPORT_VIEW', 'SALES_REPORT_VIEW', 'DELIVERY_REPORT_VIEW', 'FINANCE_REPORT_VIEW',
        'AUDIT_LOG_VIEW', 'AUDIT_LOG_EXPORT',
        'SALARY_VIEW', 'SALARY_MANAGE', 'EMPLOYEE_LOCATION_VIEW', 'EMPLOYEE_LOCATION_UPDATE',
        'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
    ));
GO

-- -------------------------------------------------------------------------
-- Kiểm tra sau khi chạy
-- -------------------------------------------------------------------------
SELECT name, definition
FROM sys.check_constraints
WHERE parent_object_id IN (OBJECT_ID('dbo.vai_tro_quyen'), OBJECT_ID('dbo.vai_tro_quyen_pham_vi'));

-- =========================================================================
-- ROLLBACK (chạy khi cần hoàn tác)
-- -------------------------------------------------------------------------
-- 1) bang_luong_thang.khau_tru:
--      ALTER TABLE bang_luong_thang DROP CONSTRAINT DF__bang_luong_thang__khau_tru__*; -- (nếu có)
--      ALTER TABLE bang_luong_thang DROP COLUMN khau_tru;
--    LƯU Ý: chỉ rollback khi chắc chắn không còn dữ liệu khấu trừ cần giữ.
--
-- 2) CHECK constraint ma_quyen: khôi phục lại ràng buộc cũ (không có COD_SHIFT_CLOSE)
--    bằng cách DROP CK_vai_tro_quyen_ma_quyen / CK_vai_tro_quyen_pham_vi_ma_quyen
--    rồi ADD lại biểu thức cũ nếu cần.
-- =========================================================================
