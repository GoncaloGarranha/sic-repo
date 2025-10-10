CREATE EXTENSION IF NOT EXISTS pgcrypto;


CREATE SCHEMA IF NOT EXISTS hq;
CREATE SCHEMA IF NOT EXISTS catalog;  -- p/ receber catalog.store das lojas
CREATE SCHEMA IF NOT EXISTS shared;    -- recebe shared.customer_profile (Stores -> HQ)
CREATE SCHEMA IF NOT EXISTS store;     -- p/ receber store.sales das lojas

-- Utilizador de replicação do HQ (publisher para products/overrides)
DO $$
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'hq_pub') THEN
            CREATE ROLE hq_pub WITH LOGIN REPLICATION PASSWORD 'hq_password';
        END IF;
END$$;

GRANT USAGE ON SCHEMA hq TO hq_pub;
GRANT USAGE ON SCHEMA catalog TO hq_pub;
GRANT USAGE ON SCHEMA shared TO hq_pub;


--------------------------------------------------------------------------------
--- Clientes (PUBLISHER na loja, SUBSCRIBER no HQ)
--------------------------------------------------------------------------------
DROP TABLE IF EXISTS shared.customer_profile CASCADE;
CREATE TABLE shared.customer_profile (
    customer_id UUID PRIMARY KEY,
    address     TEXT,
    nif         TEXT,
    created_at  TIMESTAMPTZ(3) NOT NULL,
    updated_at  TIMESTAMPTZ(3) NOT NULL
);

DROP SUBSCRIPTION IF EXISTS sub_customer;
CREATE SUBSCRIPTION sub_customer
    CONNECTION 'host=sic-sales-multi-pg-store-a-1 port=5432 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_customers_to_hq
    WITH (copy_data = true, create_slot = true, enabled = true);

DROP SUBSCRIPTION IF EXISTS sub_customer_b;
CREATE SUBSCRIPTION sub_customer_b
    CONNECTION 'host=sic-sales-multi-pg-store-b-1 port=5432 dbname=postgres user=store_b_sub password=store_b_password'
    PUBLICATION pub_customers_to_hq
    WITH (copy_data = true, create_slot = true, enabled = true);

CREATE OR REPLACE VIEW hq.customers AS
SELECT * FROM shared.customer_profile;

--------------------------------------------------------------------------------
--- LOJA
--------------------------------------------------------------------------------
DROP TABLE IF EXISTS hq.store CASCADE;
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

DROP PUBLICATION IF EXISTS pub_store_to_store;
CREATE PUBLICATION pub_store_to_store FOR TABLE hq.store;
GRANT SELECT ON hq.store TO hq_pub;
--------------------------------------------------------------------------------
--- PRODUTOS E PREÇOS (PUBLISHER no HQ, SUBSCRIBER nas lojas)
--------------------------------------------------------------------------------

DROP TABLE IF EXISTS hq.product CASCADE;
CREATE TABLE hq.product (
    product_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    sku TEXT UNIQUE NOT NULL,
    product_name TEXT NOT NULL,
    description TEXT,
    global_price NUMERIC(10,2) NOT NULL,
    is_active BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMPTZ ,
    updated_at TIMESTAMPTZ
);
GRANT SELECT ON hq.product TO hq_pub;


DROP TABLE IF EXISTS hq.store_price_override;
CREATE TABLE hq.store_price_override (
    product_id  UUID NOT NULL REFERENCES hq.product(product_id),
    store_id    UUID NOT NULL, -- corresponde a catalog.store.store_id (replicado das lojas)
    local_price NUMERIC(10,2) NOT NULL,
    updated_at  TIMESTAMPTZ(3) NOT NULL,
    PRIMARY KEY (store_id, product_id)
);
GRANT SELECT ON hq.store_price_override TO hq_pub;

DROP PUBLICATION IF EXISTS pub_product_to_store;
CREATE PUBLICATION pub_product_to_store FOR TABLE hq.product;

DROP PUBLICATION IF EXISTS pub_price_override_to_store;
CREATE PUBLICATION pub_price_override_to_store FOR TABLE hq.store_price_override;

--------------------------------------------------------------------------------
--- SALES,
--------------------------------------------------------------------------------
DROP TABLE IF EXISTS store.sales CASCADE;
CREATE TABLE IF NOT EXISTS store.sales (
    sale_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    channel       TEXT NOT NULL,  -- loja, online, etc
    currency      TEXT NOT NULL,
    customer_id  UUID REFERENCES shared.customer_profile(customer_id),  -- permitido, sem PII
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
    CONNECTION 'host=sic-sales-multi-pg-store-a-1 port=5432 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_sales
    WITH (copy_data = true, create_slot = true, enabled = true);


DROP SUBSCRIPTION IF EXISTS sub_sales_b;
CREATE SUBSCRIPTION sub_sales_b
    CONNECTION 'host=sic-sales-multi-pg-store-b-1 port=5432 dbname=postgres user=store_b_sub password=store_b_password'
    PUBLICATION pub_sales
    WITH (copy_data = true, create_slot = true, enabled = true);

--------------------------------------------------------------------------------
--- PAYMENTS (PUBLISHER na loja, SUBSCRIBER no HQ)
--------------------------------------------------------------------------------
DROP TABLE IF EXISTS store.payments CASCADE;
CREATE TABLE IF NOT EXISTS store.payments
(
    payment_id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    amount       NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    method       TEXT NOT NULL,  -- cash, card, etc
    provider_ref TEXT,-- visa, mastercard, etc
    sale_id      UUID NOT NULL REFERENCES store.sales(sale_id),
    status       TEXT          NOT NULL,
    created_at   TIMESTAMPTZ(3) NOT NULL,
    updated_at   TIMESTAMPTZ(3) NOT NULL
);

DROP SUBSCRIPTION IF EXISTS sub_payments_a;
CREATE SUBSCRIPTION sub_payments_a
    CONNECTION 'host=sic-sales-multi-pg-store-a-1 port=5432 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_payments
    WITH (copy_data = true, create_slot = true, enabled = true);

DROP SUBSCRIPTION IF EXISTS sub_payments_b;
CREATE SUBSCRIPTION sub_payments_b
    CONNECTION 'host=sic-sales-multi-pg-store-b-1 port=5432 dbname=postgres user=store_b_sub password=store_b_password'
    PUBLICATION pub_payments
    WITH (copy_data = true, create_slot = true, enabled = true);

--------------------------------------------------------------------------------
--- SALE_ITEM (PUBLISHER na loja, SUBSCRIBER no HQ)
--------------------------------------------------------------------------------

DROP TABLE IF EXISTS store.sale_item CASCADE;
CREATE TABLE IF NOT EXISTS store.sale_item (
    sale_item_id    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    discount_amount NUMERIC(12,2)  NOT NULL CHECK (discount_amount >= 0),
    line_total      NUMERIC(12,2)  NOT NULL CHECK (line_total >= 0),
    product_id      UUID           NOT NULL REFERENCES hq.product(product_id),
    quantity        NUMERIC(12,3)  NOT NULL CHECK (quantity > 0),
    sale_id         UUID           NOT NULL REFERENCES store.sales(sale_id),
    tax_rate_pct    NUMERIC(5,2)   NOT NULL CHECK (tax_rate_pct >= 0),
    unit_price      NUMERIC(12,2)  NOT NULL CHECK (unit_price >= 0),
    created_at      TIMESTAMPTZ(3) NOT NULL
);

DROP SUBSCRIPTION IF EXISTS sub_sale_item_a;
CREATE SUBSCRIPTION sub_sale_item_a
    CONNECTION 'host=sic-sales-multi-pg-store-a-1 port=5432 dbname=postgres user=store_a_sub password=store_a_password'
    PUBLICATION pub_sale_item
    WITH (copy_data = true, create_slot = true, enabled = true);


DROP SUBSCRIPTION IF EXISTS sub_sale_item_b;
CREATE SUBSCRIPTION sub_sale_item_b
    CONNECTION 'host=sic-sales-multi-pg-store-b-1 port=5432 dbname=postgres user=store_b_sub password=store_b_password'
    PUBLICATION pub_sale_item
    WITH (copy_data = true, create_slot = true, enabled = true);
--------------------------------------------------------------------------------

ALTER SYSTEM SET wal_level = logical;
ALTER SYSTEM SET max_replication_slots = 10;
ALTER SYSTEM SET max_wal_senders = 10;

SELECT * FROM pg_stat_subscription;