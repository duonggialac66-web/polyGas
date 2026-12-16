-- =========================================================================
-- Migration 005 - Gỡ quyền quản lý/điều phối đơn đặt gas khỏi vai trò SHIPPER
-- CSDL: SQL Server / polyGasDB
-- -------------------------------------------------------------------------
-- Bối cảnh:
--   Vai trò SHIPPER trong DB đang được cấp thừa các quyền quản lý/điều phối đơn
--   (SALES_ORDER_VIEW/CREATE/UPDATE/CONFIRM). Hệ quả:
--     - Menu "Đơn đặt gas" (trang điều phối của admin) hiện với shipper.
--     - Shipper có thể mở trang điều phối và thấy nút báo giá/phân công.
--   Bộ quyền SHIPPER "chuẩn" trong code (DataInitializer.defaultPermissionsFor)
--   KHÔNG bao gồm 4 quyền này, nên đây là quyền thừa cần gỡ để đúng nghiệp vụ:
--   shipper chỉ giao đơn được phân công, admin/điều phối mới xem toàn bộ để
--   báo giá và phân công.
--
-- LƯU Ý AN TOÀN:
--   - Chỉ xóa 4 dòng quyền của vai trò SHIPPER, KHÔNG đụng dữ liệu khác.
--   - Không xóa vai trò, không xóa người dùng, không tạo lại bảng.
--   - DataInitializer chỉ BỔ SUNG quyền mặc định còn thiếu (không thêm 4 quyền
--     này cho SHIPPER), nên sau khi chạy migration, các quyền này sẽ không tự
--     quay trở lại.
-- =========================================================================

USE [polyGasDB];
GO

DELETE rp
FROM dbo.vai_tro_quyen rp
JOIN dbo.vai_tro_he_thong r ON r.id = rp.vai_tro_id
WHERE r.ma = 'SHIPPER'
  AND rp.ma_quyen IN ('SALES_ORDER_VIEW', 'SALES_ORDER_CREATE',
                      'SALES_ORDER_UPDATE', 'SALES_ORDER_CONFIRM');
GO

-- Kiểm tra sau khi chạy: SHIPPER không còn 4 quyền trên
SELECT r.ma AS role_code, rp.ma_quyen
FROM dbo.vai_tro_quyen rp
JOIN dbo.vai_tro_he_thong r ON r.id = rp.vai_tro_id
WHERE r.ma = 'SHIPPER'
  AND rp.ma_quyen IN ('SALES_ORDER_VIEW', 'SALES_ORDER_CREATE',
                      'SALES_ORDER_UPDATE', 'SALES_ORDER_CONFIRM');
-- Kỳ vọng: 0 dòng
GO

-- =========================================================================
-- ROLLBACK (khôi phục 4 quyền cho SHIPPER nếu cần hoàn tác)
-- -------------------------------------------------------------------------
-- INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
-- SELECT NEWID(), r.id, v.ma_quyen, SYSDATETIME()
-- FROM dbo.vai_tro_he_thong r
-- CROSS JOIN (VALUES ('SALES_ORDER_VIEW'), ('SALES_ORDER_CREATE'),
--                    ('SALES_ORDER_UPDATE'), ('SALES_ORDER_CONFIRM')) AS v(ma_quyen)
-- WHERE r.ma = 'SHIPPER'
--   AND NOT EXISTS (
--       SELECT 1 FROM dbo.vai_tro_quyen rp
--       WHERE rp.vai_tro_id = r.id AND rp.ma_quyen = v.ma_quyen
--   );
-- =========================================================================
