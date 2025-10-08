CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE SCHEMA IF NOT EXISTS hq;

DO $$
BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'hq_sub') THEN
CREATE ROLE hq_sub WITH LOGIN REPLICATION PASSWORD 'hq_password';
END IF;
END$$;

CREATE TABLE hq.product (
    product_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    store_id INT,
    sku TEXT UNIQUE NOT NULL,
    product_name TEXT NOT NULL,
    description TEXT,
    global_price NUMERIC(10,2) NOT NULL,
    store_price NUMERIC(10,2),
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ ,
    updated_at TIMESTAMPTZ
);

DROP PUBLICATION IF EXISTS pub_product;
CREATE PUBLICATION pub_product FOR TABLE hq.product;

CREATE TABLE IF NOT EXISTS hq.sales (
    sale_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    channel       TEXT NOT NULL,  -- loja, online, etc
    currency      TEXT NOT NULL,
    customer_id  UUID REFERENCES privacy.customers(customer_id),  -- permitido, sem PII
    sale_datetime TIMESTAMPTZ(3) NOT NULL,
    sale_number   TEXT NOT NULL,
    status        TEXT NOT NULL,
    store_id      UUID REFERENCES hq.store(store_id),  -- chave interna p/ joins
    total_discount NUMERIC(12,2) NOT NULL CHECK (total_discount >= 0),
    total_gross   NUMERIC(12,2) NOT NULL CHECK (total_gross >= 0),
    total_net     NUMERIC(12,2) NOT NULL CHECK (total_net >= 0),
    total_tax     NUMERIC(12,2) NOT NULL CHECK (total_tax >= 0),
    created_at     TIMESTAMPTZ(3) NOT NULL,
    updated_at     TIMESTAMPTZ(3) NOT NULL
    );

DROP SUBSCRIPTION IF EXISTS sub_sales_a;
CREATE SUBSCRIPTION sub_sales_a
    CONNECTION 'host=store-a-server port=5433 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_sales
    WITH (copy_data = true, create_slot = true, enabled = true);


DROP SUBSCRIPTION IF EXISTS sub_sales_b;
CREATE SUBSCRIPTION sub_sales_b
    CONNECTION 'host=store-b-server port=5434 dbname=postgres user=store_b_sub password=store_b_password'
    PUBLICATION pub_sales
    WITH (copy_data = true, create_slot = true, enabled = true);


--- STORES TABLES ---

CREATE TABLE IF NOT EXISTS hq.store (
    store_id   UUID PRIMARY KEY DEFAULT gen_random_uuid(), -- chave interna p/ FKs
    code       TEXT NOT NULL UNIQUE,
    store_name TEXT NOT NULL,
    city       TEXT,
    phone      TEXT,
    timezone   TEXT,
    created_at TIMESTAMPTZ(3) NOT NULL,
    updated_at TIMESTAMPTZ(3) NOT NULL
    );

DROP SUBSCRIPTION IF EXISTS sub_store_a;
CREATE SUBSCRIPTION sub_store_a
    CONNECTION 'host=store-a-server port=5433 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_stores
    WITH (copy_data = true, create_slot = true, enabled = true);


DROP SUBSCRIPTION IF EXISTS sub_store_b;
CREATE SUBSCRIPTION sub_store_b
    CONNECTION 'host=store-b-server port=5434 dbname=postgres user=store_b_sub password=store_b_password'
    PUBLICATION pub_stores
    WITH (copy_data = true, create_slot = true, enabled = true);


CREATE TABLE IF NOT EXISTS hq.inventory (
    product_id   UUID NOT NULL REFERENCES hq.product(product_id),
    store_id     UUID NOT NULL REFERENCES hq.store(store_id),
    qty_on_hand  NUMERIC(12,3) NOT NULL,             -- saldo atual
    safety_stock NUMERIC(12,3),                      -- opcional
    updated_at   TIMESTAMPTZ(3) NOT NULL,
    PRIMARY KEY (product_id, store_id)
    );

DROP SUBSCRIPTION IF EXISTS sub_inv_a;
CREATE SUBSCRIPTION sub_inv_a
    CONNECTION 'host=store-a-server port=5433 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_inv
    WITH (copy_data = true, create_slot = true, enabled = true);


DROP SUBSCRIPTION IF EXISTS sub_inv_b;
CREATE SUBSCRIPTION sub_inv_b
    CONNECTION 'host=store-b-server port=5434 dbname=postgres user=store_b_sub password=store_b_password'
    PUBLICATION pub_inv
    WITH (copy_data = true, create_slot = true, enabled = true);


ALTER SYSTEM SET wal_level = logical;
ALTER SYSTEM SET max_replication_slots = 10;
ALTER SYSTEM SET max_wal_senders = 10;