-- =========================================================================
-- Migration 010 - Hệ thống Chat Hỗ Trợ Hybrid (Bot + CSKH Real-time)
-- CSDL: SQL Server / polyGasDB
-- -------------------------------------------------------------------------
-- Mục tiêu:
--   1) Tạo 3 bảng: dbo.cuoc_tro_chuyen, dbo.tin_nhan, dbo.mau_tra_loi.
--   2) Đồng bộ CHECK constraint ma_quyen lên 69 mã quyền (thêm CHAT_SUPPORT).
--   3) Cấp CHAT_SUPPORT cho OWNER, ADMIN, CSKH (KHÔNG cấp cho SHIPPER, ACCOUNTANT, CUSTOMER).
--   4) Seed 5 câu trả lời mẫu tiếng Việt ngành gas.
-- =========================================================================

USE [polyGasDB];
GO

-- -------------------------------------------------------------------------
-- 1) Bảng cuộc trò chuyện
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.cuoc_tro_chuyen', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.cuoc_tro_chuyen (
        id                       UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
        khach_hang_id            UNIQUEIDENTIFIER NOT NULL,
        cskh_id                  UNIQUEIDENTIFIER NULL,
        che_do                   VARCHAR(20)      NOT NULL DEFAULT 'BOT',
        trang_thai               VARCHAR(20)      NOT NULL DEFAULT 'OPEN',
        last_customer_message_at DATETIME2(6)     NULL,
        da_gui_tb_cho            BIT              NOT NULL DEFAULT 0,
        created_at               DATETIME2(6)     NOT NULL DEFAULT SYSDATETIME(),
        updated_at               DATETIME2(6)     NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT FK_cuoc_tro_chuyen_khach FOREIGN KEY (khach_hang_id) REFERENCES dbo.nguoi_dung(id),
        CONSTRAINT FK_cuoc_tro_chuyen_cskh  FOREIGN KEY (cskh_id)       REFERENCES dbo.nguoi_dung(id)
    );

    CREATE INDEX IX_CuocTroChuyen_KhachHang ON dbo.cuoc_tro_chuyen (khach_hang_id, trang_thai);
    CREATE INDEX IX_CuocTroChuyen_ModeWait  ON dbo.cuoc_tro_chuyen (che_do, trang_thai, last_customer_message_at);
END
GO

-- -------------------------------------------------------------------------
-- 2) Bảng tin nhắn
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.tin_nhan', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.tin_nhan (
        id                 UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
        cuoc_tro_chuyen_id UNIQUEIDENTIFIER NOT NULL,
        nguoi_gui_id       UNIQUEIDENTIFIER NULL,
        loai_gui           VARCHAR(20)      NOT NULL,
        noi_dung           NVARCHAR(MAX)    NOT NULL,
        da_doc             BIT              NOT NULL DEFAULT 0,
        gui_luc            DATETIME2(6)     NOT NULL DEFAULT SYSDATETIME(),
        CONSTRAINT FK_tin_nhan_conversation FOREIGN KEY (cuoc_tro_chuyen_id) REFERENCES dbo.cuoc_tro_chuyen(id),
        CONSTRAINT FK_tin_nhan_nguoi_gui    FOREIGN KEY (nguoi_gui_id)       REFERENCES dbo.nguoi_dung(id)
    );

    CREATE INDEX IX_TinNhan_Conversation ON dbo.tin_nhan (cuoc_tro_chuyen_id, gui_luc);
END
GO

-- -------------------------------------------------------------------------
-- 3) Bảng mẫu trả lời tự động / chèn nhanh CSKH
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.mau_tra_loi', 'U') IS NULL
BEGIN
    CREATE TABLE dbo.mau_tra_loi (
        id          UNIQUEIDENTIFIER NOT NULL PRIMARY KEY,
        tieu_de     NVARCHAR(150)    NOT NULL,
        tu_khoa     NVARCHAR(500)    NULL,
        noi_dung    NVARCHAR(MAX)    NOT NULL,
        la_nut_nhanh BIT             NOT NULL DEFAULT 1,
        thu_tu      INT              NOT NULL DEFAULT 0,
        hoat_dong   BIT              NOT NULL DEFAULT 1,
        cap_nhat_luc DATETIME2(6)    NULL
    );
END
ELSE IF COL_LENGTH('dbo.mau_tra_loi', 'cap_nhat_luc') IS NULL
BEGIN
    ALTER TABLE dbo.mau_tra_loi ADD cap_nhat_luc DATETIME2(6) NULL;
END
GO

-- -------------------------------------------------------------------------
-- 4) Đồng bộ CHECK constraint ma_quyen khớp 69 mã (thêm CHAT_SUPPORT)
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
            'CUSTOMER_VIEW', 'CUSTOMER_CREATE', 'CUSTOMER_UPDATE', 'CUSTOMER_CREDIT_VIEW', 'CHAT_SUPPORT',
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
            'CUSTOMER_VIEW', 'CUSTOMER_CREATE', 'CUSTOMER_UPDATE', 'CUSTOMER_CREDIT_VIEW', 'CHAT_SUPPORT',
            'PAYMENT_RECORD', 'COD_VIEW', 'COD_RECONCILE', 'COD_SETTLEMENT_CONFIRM', 'COD_SHIFT_CLOSE',
            'COST_VIEW', 'PROFIT_VIEW', 'EXPENSE_MANAGE', 'SALARY_VIEW', 'SALARY_MANAGE',
            'PROFILE_VIEW', 'USER_VIEW', 'USER_CREATE', 'USER_UPDATE', 'USER_DISABLE',
            'ROLE_VIEW', 'ROLE_CREATE', 'ROLE_UPDATE', 'ROLE_ASSIGN', 'PERMISSION_CATALOG_VIEW', 'AUDIT_LOG_VIEW',
            'APPROVAL_TASK_VIEW', 'APPROVAL_DECISION_SUBMIT', 'STOREFRONT_SETTING_MANAGE', 'FILE_UPLOAD'
        ));
END
GO

-- -------------------------------------------------------------------------
-- 5) Cấp CHAT_SUPPORT cho OWNER, ADMIN, CSKH
-- -------------------------------------------------------------------------
IF OBJECT_ID('dbo.vai_tro_quyen', 'U') IS NOT NULL
   AND OBJECT_ID('dbo.vai_tro_he_thong', 'U') IS NOT NULL
BEGIN
    DECLARE @now DATETIME2(6) = SYSDATETIME();

    INSERT INTO dbo.vai_tro_quyen (id, vai_tro_id, ma_quyen, ngay_tao)
    SELECT NEWID(), r.id, 'CHAT_SUPPORT', @now
    FROM dbo.vai_tro_he_thong r
    WHERE r.ma IN (N'OWNER', N'ADMIN', N'CSKH')
      AND NOT EXISTS (
          SELECT 1 FROM dbo.vai_tro_quyen rp
          WHERE rp.vai_tro_id = r.id AND rp.ma_quyen = 'CHAT_SUPPORT'
      );

    DELETE rp
    FROM dbo.vai_tro_quyen rp
    JOIN dbo.vai_tro_he_thong r ON r.id = rp.vai_tro_id
    WHERE r.ma IN (N'SHIPPER', N'ACCOUNTANT', N'CUSTOMER')
      AND rp.ma_quyen = 'CHAT_SUPPORT';
END
GO

-- -------------------------------------------------------------------------
-- 6) Seed 5 mẫu trả lời ngành gas
-- -------------------------------------------------------------------------
IF NOT EXISTS (SELECT 1 FROM dbo.mau_tra_loi)
BEGIN
    INSERT INTO dbo.mau_tra_loi (id, tieu_de, tu_khoa, noi_dung, la_nut_nhanh, thu_tu, hoat_dong)
    VALUES
    (NEWID(), N'Xem giá gas', N'giá gas, giá bình, bao nhiêu tiền, bảng giá, giá', N'Bảng giá tham khảo tại PolyGas hiện tại: bình dân dụng 12kg từ 365.000đ – 390.000đ (tùy thương hiệu), bình công nghiệp 45kg từ 1.320.000đ. Bạn có thể xem chi tiết từng sản phẩm ngay trên trang /shop hoặc để lại số điện thoại để CSKH báo giá ưu đãi nhé!', 1, 1, 1),
    (NEWID(), N'Giờ giao & phí ship', N'giờ giao, thời gian, phí ship, giao hàng, bao lâu, vận chuyển', N'PolyGas phục vụ giao gas từ 07:00 đến 21:00 tất cả các ngày trong tuần (kể cả Chủ Nhật). Khu vực nội thành giao siêu tốc 20–30 phút và miễn phí vận chuyển + lắp đặt kiểm tra an toàn van dây tận nhà!', 1, 2, 1),
    (NEWID(), N'Đổi / nợ vỏ bình', N'vỏ bình, đổi vỏ, nợ vỏ, cược vỏ, mượn vỏ', N'Khi đổi gas bạn chỉ cần giao lại vỏ bình rỗng tương ứng. Với khách hàng quen/quán ăn có nhu cầu mượn thêm vỏ hoặc chưa kịp đổi vỏ, PolyGas hỗ trợ ghi nhận sổ nợ vỏ minh bạch. Nếu chưa có vỏ ban đầu, cửa hàng áp dụng cọc vỏ theo đúng giá niêm yết và hoàn 100% khi trả vỏ nguyên vẹn.', 1, 3, 1),
    (NEWID(), N'Chính sách khách sỉ', N'khách sỉ, quán ăn, nhà hàng, đại lý, chiết khấu, số lượng lớn', N'PolyGas có chính sách giá sỉ riêng và chiết khấu theo sản lượng tháng cho quán ăn, nhà hàng, bếp ăn công nghiệp và đại lý; hỗ trợ công nợ định kỳ và bảo trì hệ thống dẫn gas. Hãy bấm "Gặp nhân viên CSKH" để được lên báo giá riêng cho cơ sở của bạn!', 1, 4, 1),
    (NEWID(), N'Gặp nhân viên CSKH', N'gặp nhân viên, cskh, tư vấn viên, người thật, hỗ trợ trực tiếp', N'Đã chuyển tới chuyên viên CSKH. Bạn vui lòng đợi trong giây lát, nhân viên sẽ phản hồi ngay ạ!', 1, 5, 1);
END
GO
