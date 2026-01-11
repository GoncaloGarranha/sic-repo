/*
MIT License
Copyright (c) 2025, Nuno Datia, ISEL
*/

--------------------------------------------------------------------------------
--- HQ SERVICE SCHEMA - Tables, Triggers, Indexes Only
--- Flyway-managed - Runs during application startup
--------------------------------------------------------------------------------

-- 1. SCHEMAS
CREATE SCHEMA IF NOT EXISTS hq;
CREATE SCHEMA IF NOT EXISTS shared;
CREATE SCHEMA IF NOT EXISTS store;
CREATE SCHEMA IF NOT EXISTS retail;
CREATE SCHEMA IF NOT EXISTS catalog;
CREATE SCHEMA IF NOT EXISTS online;

-- 2. REPLICATION USERS
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'hq_pub') THEN
        CREATE ROLE hq_pub WITH LOGIN REPLICATION PASSWORD 'hq_password';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'rep_user') THEN
        CREATE ROLE rep_user WITH LOGIN REPLICATION PASSWORD 'rep_password';
    END IF;
END $$;

GRANT USAGE ON SCHEMA hq TO hq_pub;
GRANT USAGE ON SCHEMA shared TO hq_pub;
GRANT USAGE ON SCHEMA store TO hq_pub;
GRANT USAGE ON SCHEMA shared TO rep_user;
GRANT USAGE ON SCHEMA store TO rep_user;

--------------------------------------------------------------------------------
--- MASTER TABLES (HQ is PUBLISHER)
--------------------------------------------------------------------------------

-- STORES
DROP TABLE IF EXISTS hq.store CASCADE;
CREATE TABLE IF NOT EXISTS hq.store (
    store_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code       TEXT NOT NULL UNIQUE,
    store_name TEXT NOT NULL,
    address    TEXT,
    phone      TEXT,
    timezone   TEXT DEFAULT 'Europe/Lisbon',
    created_at TIMESTAMPTZ DEFAULT now(),
    updated_at TIMESTAMPTZ DEFAULT now()
);

-- PRODUCTS
DROP TABLE IF EXISTS hq.product CASCADE;
CREATE TABLE IF NOT EXISTS hq.product (
    product_id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sku          TEXT UNIQUE NOT NULL,
    product_name TEXT NOT NULL,
    description  TEXT,
    global_price NUMERIC(10,2) NOT NULL,
    is_active    BOOLEAN DEFAULT TRUE,
    created_at   TIMESTAMPTZ DEFAULT now(),
    updated_at   TIMESTAMPTZ DEFAULT now()
);

-- HQ LOCAL STORAGE
DROP TABLE IF EXISTS hq.local_product_storage CASCADE;
CREATE TABLE IF NOT EXISTS hq.local_product_storage (
    storage_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    product_id    BIGINT NOT NULL REFERENCES hq.product(product_id),
    quantity      NUMERIC(14,3) NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    reserved_qty  NUMERIC(14,3) NOT NULL DEFAULT 0 CHECK (reserved_qty >= 0),
    location_code TEXT NOT NULL,
    created_at    TIMESTAMPTZ DEFAULT now(),
    updated_at    TIMESTAMPTZ DEFAULT now(),
    UNIQUE (product_id, location_code)
);

--------------------------------------------------------------------------------
--- SUBSCRIBER TABLES (Receive data from stores)
--------------------------------------------------------------------------------

-- CUSTOMERS (from stores)
DROP TABLE IF EXISTS shared.customers CASCADE;
CREATE TABLE shared.customers (
     customer_id   BIGINT PRIMARY KEY,
     address       TEXT,
     email         TEXT,
     customer_name TEXT,
     nif           TEXT,
     phone         TEXT,
     created_at    TIMESTAMPTZ DEFAULT now(),
     updated_at    TIMESTAMPTZ DEFAULT now()
);

-- SALES (from stores)
DROP TABLE IF EXISTS store.sales CASCADE;
CREATE TABLE store.sales (
    sale_id        BIGINT PRIMARY KEY,
    channel        TEXT NOT NULL,
    currency       TEXT NOT NULL,
    customer_id    BIGINT REFERENCES shared.customers(customer_id),
    sale_datetime  TIMESTAMPTZ NOT NULL,
    sale_number    TEXT NOT NULL,
    status         TEXT NOT NULL,
    store_id       BIGINT REFERENCES hq.store(store_id),
    total_discount NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_gross    NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_net      NUMERIC(12,2) NOT NULL DEFAULT 0,
    total_tax      NUMERIC(12,2) NOT NULL DEFAULT 0,
    created_at     TIMESTAMPTZ DEFAULT now(),
    updated_at     TIMESTAMPTZ DEFAULT now()
);

-- SALE ITEMS (from stores)
DROP TABLE IF EXISTS store.sale_item CASCADE;
CREATE TABLE store.sale_item (
    sale_item_id    BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    discount_amount NUMERIC(12,2)  NOT NULL CHECK (discount_amount >= 0),
    line_total      NUMERIC(12,2)  NOT NULL CHECK (line_total >= 0),
    product_id      BIGINT NOT NULL REFERENCES hq.product(product_id),
    quantity        NUMERIC(12,3)  NOT NULL CHECK (quantity > 0),
    sale_id         BIGINT NOT NULL REFERENCES store.sales(sale_id),
    tax_rate_pct    NUMERIC(5,2)   NOT NULL CHECK (tax_rate_pct >= 0),
    unit_price      NUMERIC(12,2)  NOT NULL CHECK (unit_price >= 0),
    created_at      TIMESTAMPTZ DEFAULT now()
);
