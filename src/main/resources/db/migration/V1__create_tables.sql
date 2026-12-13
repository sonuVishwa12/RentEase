-- Building Tenant & Rent Management System
-- MySQL 8.0.16+ (CHECK constraints are enforced from this version)
-- Place at: rent-api/src/main/resources/db/migration/V1__create_tables.sql

-- ---------------------------------------------------------------
-- 1. roles
-- ---------------------------------------------------------------
CREATE TABLE roles (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    name        VARCHAR(20)  NOT NULL,
    created_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_roles_name UNIQUE (name),
    CONSTRAINT ck_roles_name CHECK (name IN ('OWNER', 'MANAGER', 'TENANT'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------
-- 2. users
-- ---------------------------------------------------------------
CREATE TABLE users (
    id             BIGINT        NOT NULL AUTO_INCREMENT,
    name           VARCHAR(100)  NOT NULL,
    email          VARCHAR(150)  NOT NULL,
    phone          VARCHAR(15)   NULL,  -- nullable: the "Create Tenant" sample request has no phone
    password_hash  VARCHAR(255)  NOT NULL,
    role_id        BIGINT        NOT NULL,
    status         VARCHAR(10)   NOT NULL DEFAULT 'ACTIVE',
    created_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT fk_users_role FOREIGN KEY (role_id) REFERENCES roles (id),
    CONSTRAINT ck_users_status CHECK (status IN ('ACTIVE', 'INACTIVE'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------
-- 3. buildings
-- ---------------------------------------------------------------
CREATE TABLE buildings (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    owner_id    BIGINT        NOT NULL,
    name        VARCHAR(150)  NOT NULL,
    location    VARCHAR(255)  NOT NULL,
    created_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT fk_buildings_owner FOREIGN KEY (owner_id) REFERENCES users (id)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------
-- 4. building_managers (many-to-many: buildings <-> manager users)
-- ---------------------------------------------------------------
CREATE TABLE building_managers (
    id           BIGINT     NOT NULL AUTO_INCREMENT,
    building_id  BIGINT     NOT NULL,
    manager_id   BIGINT     NOT NULL,
    assigned_at  TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_at   TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP  NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_building_manager UNIQUE (building_id, manager_id),
    CONSTRAINT fk_bm_building FOREIGN KEY (building_id) REFERENCES buildings (id) ON DELETE CASCADE,
    CONSTRAINT fk_bm_manager  FOREIGN KEY (manager_id)  REFERENCES users (id)     ON DELETE CASCADE
) ENGINE=InnoDB;

-- ---------------------------------------------------------------
-- 5. rooms
-- ---------------------------------------------------------------
CREATE TABLE rooms (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    building_id  BIGINT       NOT NULL,
    room_number  VARCHAR(20)  NOT NULL,
    room_type    VARCHAR(10)  NOT NULL,
    status       VARCHAR(10)  NOT NULL DEFAULT 'AVAILABLE',
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_room_per_building UNIQUE (building_id, room_number),
    CONSTRAINT fk_rooms_building FOREIGN KEY (building_id) REFERENCES buildings (id),
    CONSTRAINT ck_rooms_type   CHECK (room_type IN ('1_BHK', '2_BHK', '3_BHK')),
    CONSTRAINT ck_rooms_status CHECK (status IN ('AVAILABLE', 'OCCUPIED'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------
-- 6. tenants (profile attached to a user with role TENANT)
-- ---------------------------------------------------------------
CREATE TABLE tenants (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    user_id      BIGINT       NOT NULL,
    tenant_type  VARCHAR(10)  NOT NULL,
    created_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    CONSTRAINT uq_tenants_user UNIQUE (user_id),
    CONSTRAINT fk_tenants_user FOREIGN KEY (user_id) REFERENCES users (id),
    CONSTRAINT ck_tenants_type CHECK (tenant_type IN ('FAMILY', 'BACHELOR'))
) ENGINE=InnoDB;

-- ---------------------------------------------------------------
-- 7. tenancies (one row per stay; keeps room history)
-- ---------------------------------------------------------------
CREATE TABLE tenancies (
    id              BIGINT         NOT NULL AUTO_INCREMENT,
    tenant_id       BIGINT         NOT NULL,
    room_id         BIGINT         NOT NULL,
    people_count    INT            NOT NULL,
    monthly_rent    DECIMAL(12,2)  NOT NULL,
    deposit_amount  DECIMAL(12,2)  NOT NULL,
    move_in_date    DATE           NOT NULL,
    move_out_date   DATE           NULL,
    status          VARCHAR(10)    NOT NULL DEFAULT 'ACTIVE',
    created_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    -- Helper columns so the database itself enforces
    -- "one ACTIVE tenancy per room" and "one ACTIVE tenancy per tenant".
    -- They hold the id only while ACTIVE, otherwise NULL (UNIQUE allows many NULLs).
    active_room_id    BIGINT GENERATED ALWAYS AS (CASE WHEN status = 'ACTIVE' THEN room_id   END) STORED,
    active_tenant_id  BIGINT GENERATED ALWAYS AS (CASE WHEN status = 'ACTIVE' THEN tenant_id END) STORED,

    PRIMARY KEY (id),
    CONSTRAINT uq_one_active_per_room   UNIQUE (active_room_id),
    CONSTRAINT uq_one_active_per_tenant UNIQUE (active_tenant_id),
    CONSTRAINT fk_tenancies_tenant FOREIGN KEY (tenant_id) REFERENCES tenants (id),
    CONSTRAINT fk_tenancies_room   FOREIGN KEY (room_id)   REFERENCES rooms (id),
    CONSTRAINT ck_tenancies_people  CHECK (people_count > 0),
    CONSTRAINT ck_tenancies_rent    CHECK (monthly_rent >= 0),
    CONSTRAINT ck_tenancies_deposit CHECK (deposit_amount >= 0),
    CONSTRAINT ck_tenancies_status  CHECK (status IN ('ACTIVE', 'INACTIVE')),
    CONSTRAINT ck_tenancies_dates   CHECK (move_out_date IS NULL OR move_out_date >= move_in_date)
) ENGINE=InnoDB;

-- ---------------------------------------------------------------
-- 8. payments
-- ---------------------------------------------------------------
CREATE TABLE payments (
    id                BIGINT         NOT NULL AUTO_INCREMENT,
    tenancy_id        BIGINT         NOT NULL,
    payment_type      VARCHAR(20)    NOT NULL,
    amount            DECIMAL(12,2)  NOT NULL,
    billing_month     CHAR(7)        NULL,      -- 'yyyy-MM'; NULL only for DEPOSIT
    due_date          DATE           NOT NULL,
    payment_date      DATE           NULL,      -- NULL until paid
    status            VARCHAR(10)    NOT NULL DEFAULT 'PENDING',
    reference_number  VARCHAR(100)   NULL,
    notes             VARCHAR(500)   NULL,
    recorded_by       BIGINT         NOT NULL,
    created_at        TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at        TIMESTAMP      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    -- UNIQUE treats NULLs as distinct, so a plain (tenancy_id, payment_type, billing_month)
    -- constraint would allow many deposits. This helper column fixes that.
    billing_key  VARCHAR(10) GENERATED ALWAYS AS (IFNULL(billing_month, 'DEPOSIT')) STORED,

    PRIMARY KEY (id),
    CONSTRAINT uq_payment_period UNIQUE (tenancy_id, payment_type, billing_key),
    CONSTRAINT fk_payments_tenancy  FOREIGN KEY (tenancy_id)  REFERENCES tenancies (id),
    CONSTRAINT fk_payments_recorder FOREIGN KEY (recorded_by) REFERENCES users (id),
    CONSTRAINT ck_payments_type   CHECK (payment_type IN ('DEPOSIT', 'MONTHLY_RENT', 'WATER_BILL', 'ELECTRICITY_BILL')),
    CONSTRAINT ck_payments_status CHECK (status IN ('PENDING', 'PAID')),
    CONSTRAINT ck_payments_amount CHECK (amount > 0),
    CONSTRAINT ck_payments_month_format
        CHECK (billing_month IS NULL OR billing_month REGEXP '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    CONSTRAINT ck_payments_month_rule
        CHECK ((payment_type = 'DEPOSIT' AND billing_month IS NULL)
            OR (payment_type <> 'DEPOSIT' AND billing_month IS NOT NULL)),
    CONSTRAINT ck_payments_paid_rule
        CHECK ((status = 'PAID' AND payment_date IS NOT NULL)
            OR (status = 'PENDING' AND payment_date IS NULL))
) ENGINE=InnoDB;

-- Extra indexes for the monthly report (GET /api/payments?month=&buildingId=)
CREATE INDEX idx_payments_month  ON payments (billing_month);
CREATE INDEX idx_payments_status ON payments (status);
CREATE INDEX idx_payments_due    ON payments (due_date);

-- ---------------------------------------------------------------
-- Seed data (Flyway: put this in V2__seed_roles.sql if you prefer)
-- ---------------------------------------------------------------
INSERT INTO roles (name) VALUES ('OWNER'), ('MANAGER'), ('TENANT');
