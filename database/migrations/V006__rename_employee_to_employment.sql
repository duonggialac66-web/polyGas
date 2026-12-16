-- Migration: Rename EMPLOYEE role to EMPLOYMENT
-- Date: 2024-01-XX
-- Purpose: Separate internal staff (EMPLOYMENT) from customer accounts (CUSTOMER)
--          CUSTOMER is managed separately and not part of RBAC system

-- Step 1: Update User table - Rename EMPLOYEE to EMPLOYMENT
UPDATE users 
SET role = 'EMPLOYMENT' 
WHERE role = 'EMPLOYEE';

-- Step 2: Update RoleDefinition table if exists
-- Rename role code and name
UPDATE role_definitions 
SET 
    code = 'EMPLOYMENT',
    name = 'Nhân Viên',
    description = 'Nhân viên nội bộ: giao hàng, bán hàng, thủ kho, kế toán, v.v. Phân quyền chi tiết dựa trên RBAC.'
WHERE code = 'EMPLOYEE';

-- Step 3: Verify no CUSTOMER users in users table (should be managed in customers table)
-- If any found, they should be migrated to customers table or deleted
SELECT COUNT(*) as customer_users_count 
FROM users 
WHERE role = 'CUSTOMER';

-- Note: If customer_users_count > 0, run this:
-- DELETE FROM users WHERE role = 'CUSTOMER';
-- Or migrate them to customers table first

-- Step 4: Add index for role lookup
CREATE INDEX IF NOT EXISTS idx_users_role ON users(role);

-- Step 5: Update any application_settings or config tables if role names are stored there
-- (Example - adjust to your schema)
-- UPDATE application_settings SET value = 'EMPLOYMENT' WHERE key = 'default_staff_role' AND value = 'EMPLOYEE';

-- Verification queries
SELECT role, COUNT(*) as count 
FROM users 
GROUP BY role 
ORDER BY role;

-- Expected result:
-- ADMIN      | X
-- EMPLOYMENT | Y
-- OWNER      | Z
-- (CUSTOMER should be 0 or absent)
