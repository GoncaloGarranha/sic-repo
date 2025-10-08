CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE SCHEMA IF NOT EXISTS privacy;     -- PII (fica na loja)
CREATE SCHEMA IF NOT EXISTS shared;-- vistas seguras p/ HQ
CREATE SCHEMA IF NOT EXISTS catalog;  -- dados da loja (sem PII)
CREATE SCHEMA IF NOT EXISTS sales;   -- vendas (sem PII)
CREATE SCHEMA IF NOT EXISTS stock;
CREATE SCHEMA IF NOT EXISTS hq;


DO $$
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'store_b_sub') THEN
        CREATE ROLE store_b_sub WITH LOGIN REPLICATION PASSWORD 'store_b_password';
    END IF;
END$$;


-- 1) Tabela de clientes (LOJA) — PII fica aqui
CREATE TABLE IF NOT EXISTS privacy.customers (
    customer_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    address      TEXT,           -- visivel
    created_at   TIMESTAMPTZ(3) NOT NULL,
    email        TEXT,           -- PII (NÃO sai)
    customer_name TEXT,           -- PII (NÃO sai)
    nif          TEXT,           -- visivel
    phone        TEXT,           -- PII (NÃO sai)
    updated_at   TIMESTAMPTZ(3) NOT NULL
    );

--- CATALOG SCHEMA ---

CREATE TABLE IF NOT EXISTS catalog.store (
    store_id   UUID PRIMARY KEY DEFAULT gen_random_uuid(), -- chave interna p/ FKs
    code       TEXT NOT NULL UNIQUE,
    store_name TEXT NOT NULL,
    city       TEXT,
    phone      TEXT,
    timezone   TEXT,
    created_at TIMESTAMPTZ(3) NOT NULL,
    updated_at TIMESTAMPTZ(3) NOT NULL
    );

DROP PUBLICATION IF EXISTS pub_store;
CREATE PUBLICATION pub_store FOR TABLE catalog.store;

DROP TABLE IF EXISTS catalog.product CASCADE;
CREATE TABLE catalog.product (
                                 product_id   UUID PRIMARY KEY,
                                 store_id     INT,
                                 sku          TEXT UNIQUE NOT NULL,
                                 product_name TEXT NOT NULL,
                                 description  TEXT,
                                 global_price NUMERIC(10,2) NOT NULL,
                                 store_price  NUMERIC(10,2),
                                 is_active    BOOLEAN,
                                 created_at   TIMESTAMPTZ,
                                 updated_at   TIMESTAMPTZ
);

CREATE SUBSCRIPTION sub_product
    CONNECTION 'host=sic-sales-multi-pg-hq-1 port=5432 dbname=postgres user=hq_sub password=hq_password'
    PUBLICATION pub_product
    WITH (copy_data = true, create_slot = true, enabled = true);

--- SALES SCHEMA ---

CREATE TABLE IF NOT EXISTS sales.sales (
    sale_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    channel       TEXT NOT NULL,  -- loja, online, etc
    currency      TEXT NOT NULL,
    customer_id  UUID REFERENCES privacy.customers(customer_id),  -- permitido, sem PII
    sale_datetime TIMESTAMPTZ(3) NOT NULL,
    sale_number   TEXT NOT NULL,
    status        TEXT NOT NULL,
    store_id      UUID REFERENCES catalog.store(store_id),  -- chave interna p/ joins
    total_discount NUMERIC(12,2) NOT NULL CHECK (total_discount >= 0),
    total_gross   NUMERIC(12,2) NOT NULL CHECK (total_gross >= 0),
    total_net     NUMERIC(12,2) NOT NULL CHECK (total_net >= 0),
    total_tax     NUMERIC(12,2) NOT NULL CHECK (total_tax >= 0),
    created_at     TIMESTAMPTZ(3) NOT NULL,
    updated_at     TIMESTAMPTZ(3) NOT NULL
    );

DROP PUBLICATION IF EXISTS pub_sales;
CREATE PUBLICATION pub_sales FOR TABLE catalog.store;



CREATE TABLE IF NOT EXISTS sales.payments
(
    payment_id   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    amount       NUMERIC(12,2) NOT NULL CHECK (amount >= 0),
    method       TEXT          NOT NULL,  -- cash, card, etc
    provider_ref TEXT,        -- visa, mastercard, etc
    sale_id      UUID          NOT NULL REFERENCES sales.sales(sale_id),
    status       TEXT          NOT NULL
    );

CREATE TABLE IF NOT EXISTS sales.sale_item (
    sale_item_id    UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    discount_amount NUMERIC(12,2)  NOT NULL CHECK (discount_amount >= 0),
    line_total      NUMERIC(12,2)  NOT NULL CHECK (line_total >= 0),
    product_id      UUID           NOT NULL REFERENCES catalog.product(product_id),
    quantity        NUMERIC(12,3)  NOT NULL CHECK (quantity > 0),
    sale_id         UUID           NOT NULL REFERENCES sales.sales(sale_id),
    tax_rate_pct    NUMERIC(5,2)   NOT NULL CHECK (tax_rate_pct >= 0),
    unit_price      NUMERIC(12,2)  NOT NULL CHECK (unit_price >= 0),
    created_at      TIMESTAMPTZ(3) NOT NULL
    );

--- STOCK SCHEMA ---

CREATE TABLE IF NOT EXISTS stock.inventory (
    product_id   UUID NOT NULL REFERENCES catalog.product(product_id),
    store_id     UUID NOT NULL REFERENCES catalog.store(store_id),
    qty_on_hand  NUMERIC(12,3) NOT NULL,             -- saldo atual
    safety_stock NUMERIC(12,3),                      -- opcional
    updated_at   TIMESTAMPTZ(3) NOT NULL,
    PRIMARY KEY (product_id, store_id)
    );

DROP PUBLICATION IF EXISTS pub_inv;
CREATE PUBLICATION pub_inv FOR TABLE stock.inventory;

CREATE TABLE IF NOT EXISTS stock.stock_movement (
    movement_id  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id   UUID NOT NULL REFERENCES catalog.product(product_id),
    store_id     UUID NOT NULL REFERENCES catalog.store(store_id),
    ref_sale_id  UUID REFERENCES sales.sales(sale_id),                                -- opcional (liga a sales.sale)
    reason       TEXT NOT NULL,                       -- purchase|transfer|sale|adjust|return...
    qty_delta    NUMERIC(12,3) NOT NULL,              -- + entrada | - saída
    created_at   TIMESTAMPTZ(3) NOT NULL
    );


