-- =========================================================================
-- Migration 006 - Chuẩn hóa quyền vai trò SHIPPER về đúng 14 quyền canonical
-- CSDL: SQL Server / polyGasDB
-- -------------------------------------------------------------------------
-- Bối cảnh:
--   Dữ liệu DB của vai trò SHIPPER đang dư quyền do các lần seed trước
--   (seedDefaultRolePermissions chỉ bổ sung, không thu hồi). Hệ quả:
--     - Menu "Đơn đặt gas", "Công nợ vỏ NCC", "Hóa đơn NCC", ... hiện sai.
--     - Shipper gọi được API điều phối/đơn hàng/tài chính ngoài phạm vi.
--
--   Canonical SHIPPER trong DataInitializer.defaultPermissionsFor gồm 14 mã:
--     DRIVER_OWN_DELIVERIES_VIEW, DELIVERY_RESULT_UPDATE, DRIVER_HANDOVER_CONFIRM,
--     PAYMENT_RECORD, COD_VIEW, COD_SHIFT_CLOSE, CYLINDER_MOVEMENT_RECORD,
--     DELIVERY_REPORT_VIEW, CUSTOMER_VIEW, PRODUCT_VIEW, INVENTORY_VIEW,
--     EMPLOYEE_LOCATION_UPDATE, EXPENSE_MANAGE, FILE_UPLOAD.
--
--   Migration này idempotent: chỉ xóa dòng quyền / phạm vi dữ liệu của SHIPPER
--   nằm ngoài danh sách canonical, không đụng vai trò hay dữ liệu khác.
-- =========================================================================

USE [polyGasDB];
GO

DECLARE @shipperRoleId UNIQUEIDENTIFIER;
SELECT @shipperRoleId = id FROM dbo.vai_tro_he_thong WHERE ma = 'SHIPPER';

IF @shipperRoleId IS NOT NULL
BEGIN
    -- 1) Xóa mọi quyền không thuộc danh sách canonical của SHIPPER
    DELETE rp
    FROM dbo.vai_tro_quyen rp
    WHERE rp.vai_tro_id = @shipperRoleId
      AND rp.ma_quyen NOT IN (
          'DRIVER_OWN_DELIVERIES_VIEW', 'DELIVERY_RESULT_UPDATE',
          'DRIVER_HANDOVER_CONFIRM', 'PAYMENT_RECORD',
          'COD_VIEW', 'COD_SHIFT_CLOSE',
          'CYLINDER_MOVEMENT_RECORD', 'DELIVERY_REPORT_VIEW',
          'CUSTOMER_VIEW', 'PRODUCT_VIEW', 'INVENTORY_VIEW',
          'EMPLOYEE_LOCATION_UPDATE', 'EXPENSE_MANAGE', 'FILE_UPLOAD'
      );

    -- 2) Xóa phạm vi dữ liệu của các quyền không còn thuộc SHIPPER
    --    (đặc biệt SALES_ORDER_VIEW / SALES_ORDER_UPDATE còn sót lại)
    DELETE s
    FROM dbo.vai_tro_quyen_pham_vi s
    WHERE s.vai_tro_id = @shipperRoleId
      AND s.ma_quyen NOT IN (
          'DRIVER_OWN_DELIVERIES_VIEW', 'DELIVERY_RESULT_UPDATE',
          'DRIVER_HANDOVER_CONFIRM', 'PAYMENT_RECORD',
          'COD_VIEW', 'COD_SHIFT_CLOSE',
          'CYLINDER_MOVEMENT_RECORD', 'DELIVERY_REPORT_VIEW',
          'CUSTOMER_VIEW', 'PRODUCT_VIEW', 'INVENTORY_VIEW',
          'EMPLOYEE_LOCATION_UPDATE', 'EXPENSE_MANAGE', 'FILE_UPLOAD'
      );
END
GO

-- Kiểm tra sau khi chạy: SHIPPER còn đúng 14 quyền canonical
SELECT r.ma AS role_code, COUNT(*) AS permission_count
FROM dbo.vai_tro_quyen rp
JOIN dbo.vai_tro_he_thong r ON r.id = rp.vai_tro_id
WHERE r.ma = 'SHIPPER'
GROUP BY r.ma;
GO

-- Chi tiết mã quyền còn lại của SHIPPER
SELECT rp.ma_quyen
FROM dbo.vai_tro_quyen rp
JOIN dbo.vai_tro_he_thong r ON r.id = rp.vai_tro_id
WHERE r.ma = 'SHIPPER'
ORDER BY rp.ma_quyen;
GO
