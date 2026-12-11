
-- =====================================================
-- PerkMitra
-- Migration V8: Global Customer Identity & Business Roles
-- =====================================================


-- =====================================================
-- 1. USERS: Support global mobile OTP authentication
-- =====================================================

-- Email and password are optional for OTP-only customers.
ALTER TABLE app.users
    ALTER COLUMN email DROP NOT NULL,
    ALTER COLUMN password_hash DROP NOT NULL;

-- Add globally identifiable mobile number.
ALTER TABLE app.users
    ADD COLUMN mobile_number VARCHAR(20);

-- A mobile number can belong to only one global account.
CREATE UNIQUE INDEX uk_users_mobile_number
    ON app.users (mobile_number)
    WHERE mobile_number IS NOT NULL;

-- Every account must have at least one login identifier.
ALTER TABLE app.users
    ADD CONSTRAINT chk_users_login_identifier
    CHECK (
        email IS NOT NULL
        OR mobile_number IS NOT NULL
    );

-- =====================================================
-- 2. BUSINESS MEMBERS: Update business roles
-- =====================================================

ALTER TABLE app.business_members
    DROP CONSTRAINT chk_business_members_role;

-- Migrate existing role values.
UPDATE app.business_members
SET role = 'OWNER'
WHERE role = 'BUSINESS_OWNER';

UPDATE app.business_members
SET role = 'CASHIER'
WHERE role = 'STAFF';

-- Supported business roles.
ALTER TABLE app.business_members
    ADD CONSTRAINT chk_business_members_role
    CHECK (
        role IN ('OWNER', 'MANAGER', 'CASHIER')
    );

-- =====================================================
-- 3. BUSINESS MEMBERS: Support invitations
-- =====================================================

ALTER TABLE app.business_members
    DROP CONSTRAINT chk_business_members_status;

ALTER TABLE app.business_members
    ADD CONSTRAINT chk_business_members_status
    CHECK (
        status IN ('INVITED', 'ACTIVE', 'INACTIVE')
    );

-- =====================================================
-- 4. CUSTOMERS: Link business profiles to global users
-- =====================================================

ALTER TABLE app.customers
    ADD COLUMN user_id UUID;

ALTER TABLE app.customers
    ADD CONSTRAINT fk_customers_user
    FOREIGN KEY (user_id)
    REFERENCES app.users(id)
    ON DELETE RESTRICT;

-- =====================================================
-- 5. Prevent duplicate profiles per business and user
-- =====================================================

CREATE UNIQUE INDEX uk_customers_business_user
    ON app.customers (business_id, user_id)
    WHERE user_id IS NOT NULL;

-- =====================================================
-- 6. Customer lookup index
-- =====================================================

CREATE INDEX idx_customers_user_id
    ON app.customers (user_id)
    WHERE user_id IS NOT NULL;

-- =====================================================
-- 7. Migration documentation
-- =====================================================

COMMENT ON COLUMN app.users.mobile_number IS
'Globally unique verified mobile number used for customer OTP authentication.';

COMMENT ON COLUMN app.customers.user_id IS
'Optional link to the global PerkMitra user account. Each business maintains its own customer profile.';
