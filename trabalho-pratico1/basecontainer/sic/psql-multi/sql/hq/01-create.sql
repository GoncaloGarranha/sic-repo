CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE SCHEMA IF NOT EXISTS hq;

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

DO $$
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'hq_sub') THEN
            CREATE ROLE hq_sub WITH LOGIN REPLICATION PASSWORD 'Muda_Esta_Senha!';
        END IF;
END$$;

DROP PUBLICATION IF EXISTS pub_product;
CREATE PUBLICATION pub_product FOR TABLE hq.product;

ALTER SYSTEM SET wal_level = logical;
ALTER SYSTEM SET max_replication_slots = 10;
ALTER SYSTEM SET max_wal_senders = 10;