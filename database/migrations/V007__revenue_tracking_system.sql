-- Migration V007: Revenue Tracking System for Business
-- Purpose: Track daily/monthly revenue, expenses, and profit for dashboard reporting
-- Date: 2024-01-XX

-- ========================================
-- Step 1: Update cash_settlements table
-- ========================================
ALTER TABLE cash_settlements 
ADD COLUMN IF NOT EXISTS delivery_count INT DEFAULT 0 COMMENT 'Số lượt giao hàng trong ca';

ALTER TABLE cash_settlements 
ADD COLUMN IF NOT EXISTS total_collected DECIMAL(15,2) DEFAULT 0 COMMENT 'Tổng tiền thu từ khách';

ALTER TABLE cash_settlements 
ADD COLUMN IF NOT EXISTS total_expenses DECIMAL(15,2) DEFAULT 0 COMMENT 'Tổng chi phí phát sinh';

-- ========================================
-- Step 2: Create revenue_records table (chi tiết giao dịch)
-- ========================================
CREATE TABLE IF NOT EXISTS revenue_records (
  id BINARY(16) PRIMARY KEY DEFAULT (UUID_TO_BIN(UUID())),
  record_date DATE NOT NULL COMMENT 'Ngày giao dịch',
  employee_id BINARY(16) NULL COMMENT 'Nhân viên thực hiện (nếu có)',
  
  -- Revenue & Expenses
  total_revenue DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Tổng doanh thu',
  total_expenses DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Tổng chi phí',
  net_revenue DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Doanh thu ròng = Revenue - Expenses',
  
  -- Source tracking
  source_type VARCHAR(50) NOT NULL COMMENT 'Nguồn: CASH_SETTLEMENT, SALES_ORDER, OTHER',
  source_id BINARY(16) NULL COMMENT 'ID của nguồn (cash_settlement_id, order_id)',
  
  -- Metadata
  notes TEXT COMMENT 'Ghi chú',
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  
  INDEX idx_record_date (record_date),
  INDEX idx_employee (employee_id),
  INDEX idx_source (source_type, source_id),
  INDEX idx_created_at (created_at),
  
  FOREIGN KEY (employee_id) REFERENCES users(id) ON DELETE SET NULL
) COMMENT='Chi tiết từng giao dịch doanh thu/chi phí';

-- ========================================
-- Step 3: Create daily_revenue_summary table
-- ========================================
CREATE TABLE IF NOT EXISTS daily_revenue_summary (
  id BINARY(16) PRIMARY KEY DEFAULT (UUID_TO_BIN(UUID())),
  summary_date DATE NOT NULL COMMENT 'Ngày tổng hợp',
  
  -- Daily totals
  daily_revenue DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Doanh thu ngày',
  daily_expenses DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Chi phí ngày',
  daily_profit DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Lợi nhuận ngày',
  
  -- Statistics
  cash_settlements_count INT DEFAULT 0 COMMENT 'Số phiếu chốt ca',
  total_deliveries INT DEFAULT 0 COMMENT 'Số lượt giao hàng',
  total_orders INT DEFAULT 0 COMMENT 'Số đơn hàng',
  
  -- Metadata
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  
  UNIQUE KEY unique_date (summary_date),
  INDEX idx_date (summary_date)
) COMMENT='Tổng hợp doanh thu theo ngày';

-- ========================================
-- Step 4: Create monthly_revenue_summary table
-- ========================================
CREATE TABLE IF NOT EXISTS monthly_revenue_summary (
  id BINARY(16) PRIMARY KEY DEFAULT (UUID_TO_BIN(UUID())),
  year INT NOT NULL COMMENT 'Năm',
  month INT NOT NULL COMMENT 'Tháng (1-12)',
  
  -- Revenue breakdown
  total_revenue DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Tổng doanh thu tháng',
  revenue_from_cash DECIMAL(15,2) DEFAULT 0 COMMENT 'Doanh thu từ COD',
  revenue_from_transfer DECIMAL(15,2) DEFAULT 0 COMMENT 'Doanh thu từ chuyển khoản',
  revenue_from_other DECIMAL(15,2) DEFAULT 0 COMMENT 'Doanh thu nguồn khác',
  
  -- Expenses breakdown
  total_expenses DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Tổng chi phí tháng',
  expense_employee_operations DECIMAL(15,2) DEFAULT 0 COMMENT 'Chi phí vận hành nhân viên',
  expense_salaries DECIMAL(15,2) DEFAULT 0 COMMENT 'Lương nhân viên',
  expense_supplier_payments DECIMAL(15,2) DEFAULT 0 COMMENT 'Thanh toán nhà cung cấp',
  expense_other_costs DECIMAL(15,2) DEFAULT 0 COMMENT 'Chi phí khác',
  
  -- Profit calculations
  gross_profit DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Lợi nhuận gộp',
  net_profit DECIMAL(15,2) NOT NULL DEFAULT 0 COMMENT 'Lợi nhuận ròng',
  profit_margin DECIMAL(5,2) DEFAULT 0 COMMENT 'Biên lợi nhuận (%)',
  
  -- Statistics
  total_orders INT DEFAULT 0 COMMENT 'Tổng số đơn hàng',
  total_deliveries INT DEFAULT 0 COMMENT 'Tổng số lượt giao hàng',
  average_order_value DECIMAL(15,2) DEFAULT 0 COMMENT 'Giá trị đơn hàng TB',
  
  -- Metadata
  last_updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
  
  UNIQUE KEY unique_year_month (year, month),
  INDEX idx_year_month (year, month),
  INDEX idx_year (year)
) COMMENT='Tổng hợp doanh thu theo tháng cho doanh nghiệp';

-- ========================================
-- Step 5: Create stored procedure for updating summaries
-- ========================================
DELIMITER $$

CREATE PROCEDURE IF NOT EXISTS update_revenue_summaries(
  IN p_date DATE,
  IN p_revenue DECIMAL(15,2),
  IN p_expenses DECIMAL(15,2),
  IN p_profit DECIMAL(15,2),
  IN p_deliveries INT
)
BEGIN
  DECLARE v_year INT;
  DECLARE v_month INT;
  
  SET v_year = YEAR(p_date);
  SET v_month = MONTH(p_date);
  
  -- Update daily summary
  INSERT INTO daily_revenue_summary (
    summary_date, daily_revenue, daily_expenses, daily_profit, 
    cash_settlements_count, total_deliveries
  )
  VALUES (p_date, p_revenue, p_expenses, p_profit, 1, p_deliveries)
  ON DUPLICATE KEY UPDATE
    daily_revenue = daily_revenue + VALUES(daily_revenue),
    daily_expenses = daily_expenses + VALUES(daily_expenses),
    daily_profit = daily_profit + VALUES(daily_profit),
    cash_settlements_count = cash_settlements_count + 1,
    total_deliveries = total_deliveries + VALUES(total_deliveries),
    updated_at = CURRENT_TIMESTAMP;
  
  -- Update monthly summary
  INSERT INTO monthly_revenue_summary (
    year, month, total_revenue, revenue_from_cash, 
    total_expenses, expense_employee_operations,
    gross_profit, net_profit, total_deliveries
  )
  VALUES (v_year, v_month, p_revenue, p_revenue, p_expenses, p_expenses, p_profit, p_profit, p_deliveries)
  ON DUPLICATE KEY UPDATE
    total_revenue = total_revenue + VALUES(total_revenue),
    revenue_from_cash = revenue_from_cash + VALUES(revenue_from_cash),
    total_expenses = total_expenses + VALUES(total_expenses),
    expense_employee_operations = expense_employee_operations + VALUES(expense_employee_operations),
    gross_profit = gross_profit + VALUES(gross_profit),
    net_profit = net_profit + VALUES(net_profit),
    total_deliveries = total_deliveries + VALUES(total_deliveries),
    profit_margin = IF(total_revenue > 0, (net_profit / total_revenue) * 100, 0),
    last_updated_at = CURRENT_TIMESTAMP;
END$$

DELIMITER ;

-- ========================================
-- Step 6: Create indexes for performance
-- ========================================
CREATE INDEX IF NOT EXISTS idx_cash_settlements_date ON cash_settlements(settlement_date);
CREATE INDEX IF NOT EXISTS idx_cash_settlements_status ON cash_settlements(status);
CREATE INDEX IF NOT EXISTS idx_cash_settlements_employee ON cash_settlements(shipper_id);

-- ========================================
-- Step 7: Verification queries
-- ========================================
-- Check tables created
SELECT 
  TABLE_NAME, 
  TABLE_ROWS, 
  CREATE_TIME 
FROM information_schema.TABLES 
WHERE TABLE_SCHEMA = DATABASE() 
  AND TABLE_NAME IN ('revenue_records', 'daily_revenue_summary', 'monthly_revenue_summary');

-- Check columns added to cash_settlements
SELECT 
  COLUMN_NAME, 
  COLUMN_TYPE, 
  COLUMN_DEFAULT, 
  IS_NULLABLE 
FROM information_schema.COLUMNS 
WHERE TABLE_SCHEMA = DATABASE() 
  AND TABLE_NAME = 'cash_settlements' 
  AND COLUMN_NAME IN ('delivery_count', 'total_collected', 'total_expenses');

-- ========================================
-- Step 8: Sample data for testing (optional)
-- ========================================
-- Insert sample monthly summary for current month
INSERT IGNORE INTO monthly_revenue_summary (year, month, total_revenue, total_expenses, net_profit)
VALUES (YEAR(CURDATE()), MONTH(CURDATE()), 0, 0, 0);

-- ========================================
-- Rollback instructions (if needed)
-- ========================================
/*
-- To rollback this migration:

DROP PROCEDURE IF EXISTS update_revenue_summaries;
DROP TABLE IF EXISTS monthly_revenue_summary;
DROP TABLE IF EXISTS daily_revenue_summary;
DROP TABLE IF EXISTS revenue_records;

ALTER TABLE cash_settlements DROP COLUMN IF EXISTS total_expenses;
ALTER TABLE cash_settlements DROP COLUMN IF EXISTS total_collected;
ALTER TABLE cash_settlements DROP COLUMN IF EXISTS delivery_count;
*/
