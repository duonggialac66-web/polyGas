-- Migration: mở rộng CHECK constraint của nhat_ky_kho.loai_tham_chieu
-- cho phép giá trị EMPTY_SHELL_PURCHASE (phiếu mua vỏ rỗng NCC).
USE [polyGasDB];
GO

DECLARE @constraintName NVARCHAR(200);
DECLARE cur CURSOR LOCAL FAST_FORWARD FOR
    SELECT cc.name
    FROM sys.check_constraints cc
    WHERE cc.parent_object_id = OBJECT_ID('nhat_ky_kho')
      AND cc.definition LIKE '%loai_tham_chieu%'
      AND cc.definition NOT LIKE '%EMPTY_SHELL_PURCHASE%';

OPEN cur;
FETCH NEXT FROM cur INTO @constraintName;
WHILE @@FETCH_STATUS = 0
BEGIN
    EXEC('ALTER TABLE nhat_ky_kho DROP CONSTRAINT ' + QUOTENAME(@constraintName));
    FETCH NEXT FROM cur INTO @constraintName;
END
CLOSE cur;
DEALLOCATE cur;
GO

IF NOT EXISTS (
    SELECT 1 FROM sys.check_constraints
    WHERE parent_object_id = OBJECT_ID('nhat_ky_kho')
      AND definition LIKE '%EMPTY_SHELL_PURCHASE%'
)
BEGIN
    ALTER TABLE nhat_ky_kho ADD CONSTRAINT CK_NhatKyKho_LoaiThamChieu CHECK (
        loai_tham_chieu IN (
            'PURCHASE_ORDER', 'GOODS_RECEIPT', 'CUSTOMER_ORDER', 'DELIVERY_REPORT',
            'STOCKTAKE', 'EMPTY_SHELL_PURCHASE', 'MANUAL'
        )
    );
END
GO
