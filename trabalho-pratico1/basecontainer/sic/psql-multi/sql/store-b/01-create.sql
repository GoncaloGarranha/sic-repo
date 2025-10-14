CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE SCHEMA IF NOT EXISTS privacy;     -- PII (fica na loja)
CREATE SCHEMA IF NOT EXISTS shared;-- vistas seguras p/ HQ
CREATE SCHEMA IF NOT EXISTS store;
CREATE SCHEMA IF NOT EXISTS shared; -- "perfil limpo" p/ HQ
CREATE SCHEMA IF NOT EXISTS hq;      -- dados do HQ (sem PII)

DO $$
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'store_b_sub') THEN
            CREATE ROLE store_b_sub WITH LOGIN REPLICATION PASSWORD 'store_b_password';
        END IF;
    END$$;

GRANT USAGE ON SCHEMA shared TO store_b_sub;
GRANT USAGE ON SCHEMA store TO store_b_sub;
GRANT USAGE ON SCHEMA hq TO store_b_sub;

GRANT SELECT ON shared.customer_profile TO store_b_sub;
ALTER DEFAULT PRIVILEGES IN SCHEMA shared
    GRANT SELECT ON TABLES TO store_b_sub;

-- 1) Tabela de clientes (LOJA) — PII fica aqui
DROP TABLE IF EXISTS privacy.customers CASCADE;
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

-- Fragmentação vertical (sem nome/telefone/email)
DROP TABLE IF EXISTS shared.customer_profile CASCADE;
CREATE TABLE IF NOT EXISTS shared.customer_profile (
    customer_id UUID PRIMARY KEY,
    address     TEXT,
    nif         TEXT,
    created_at  TIMESTAMPTZ(3) NOT NULL,
    updated_at  TIMESTAMPTZ(3) NOT NULL
);

DO $$
    BEGIN
        IF NOT EXISTS (
            SELECT 1 FROM pg_constraint WHERE conname = 'fk_profile_customer'
        ) THEN
            ALTER TABLE shared.customer_profile
                ADD CONSTRAINT fk_profile_customer
                    FOREIGN KEY (customer_id)
                        REFERENCES privacy.customers(customer_id)
                        ON DELETE CASCADE
                        DEFERRABLE INITIALLY DEFERRED;
        END IF;
    END$$;

CREATE OR REPLACE FUNCTION shared.sync_customer_profile()
    RETURNS TRIGGER AS $$
BEGIN
    -- Se for uma operação de INSERT (novo cliente)
    IF (TG_OP = 'INSERT') THEN
        INSERT INTO shared.customer_profile (
            customer_id, address, nif, created_at, updated_at
        )
        VALUES (
                   NEW.customer_id, NEW.address, NEW.nif, NEW.created_at, NEW.updated_at
               );
        RETURN NEW;

        -- Se for uma operação de UPDATE (cliente existente)
    ELSIF (TG_OP = 'UPDATE') THEN
        -- Só atualizamos se alguma das colunas replicadas for alterada
        IF (NEW.address IS DISTINCT FROM OLD.address OR
            NEW.nif IS DISTINCT FROM OLD.nif OR
            NEW.updated_at IS DISTINCT FROM OLD.updated_at) THEN

            UPDATE shared.customer_profile SET
               address = NEW.address,
               nif = NEW.nif,
               updated_at = NEW.updated_at
            WHERE customer_id = NEW.customer_id;
        END IF;
        RETURN NEW;
    END IF;
END;
$$ LANGUAGE plpgsql;

DROP TRIGGER IF EXISTS trg_sync_customer_profile ON privacy.customers;
CREATE TRIGGER trg_sync_customer_profile
    AFTER INSERT OR UPDATE ON privacy.customers
    FOR EACH ROW
EXECUTE FUNCTION shared.sync_customer_profile();

DROP PUBLICATION IF EXISTS pub_customers_to_hq;
CREATE PUBLICATION pub_customers_to_hq FOR TABLE shared.customer_profile;
GRANT SELECT ON shared.customer_profile TO store_b_sub;
GRANT SELECT ON privacy.customers TO store_b_sub;

--------------------------------------------------------------------------------
--- LOJA
--------------------------------------------------------------------------------
DROP TABLE IF EXISTS hq.store CASCADE;
CREATE TABLE IF NOT EXISTS hq.store (
    store_id   UUID PRIMARY KEY, -- chave interna p/ FKs
    code       TEXT NOT NULL UNIQUE,
    store_name TEXT NOT NULL,
    city       TEXT,
    phone      TEXT,
    timezone   TEXT,
    created_at TIMESTAMPTZ(3) NOT NULL,
    updated_at TIMESTAMPTZ(3) NOT NULL
);

DROP SUBSCRIPTION IF EXISTS sub_store_b;
CREATE SUBSCRIPTION sub_store_b
    CONNECTION 'host=sic-sales-multi-pg-hq-1 port=5432 dbname=postgres user=hq_pub password=hq_password' -- hq_pub é o user que publica
    PUBLICATION pub_store_to_store -- Nome da PUBLICATION do HQ
    WITH (copy_data = true, create_slot = true, enabled = true);

--------------------------------------------------------------------------------
--- PRODUTOS E PREÇOS (PUBLISHER no HQ, SUBSCRIBER nas lojas)
--------------------------------------------------------------------------------

DROP TABLE IF EXISTS hq.product CASCADE;
CREATE TABLE hq.product (
    product_id   UUID PRIMARY KEY,
    sku          TEXT UNIQUE NOT NULL,
    product_name TEXT NOT NULL,
    description  TEXT,
    global_price NUMERIC(10,2) NOT NULL,
    is_active    BOOLEAN,
    created_at   TIMESTAMPTZ,
    updated_at   TIMESTAMPTZ
);

DROP TABLE IF EXISTS hq.store_price_override;
CREATE TABLE hq.store_price_override (
    product_id  UUID NOT NULL REFERENCES hq.product(product_id),
    store_id    UUID NOT NULL, -- O ID da Loja a que o override se aplica
    local_price NUMERIC(10,2) NOT NULL,
    updated_at  TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (store_id, product_id)
);

DROP SUBSCRIPTION IF EXISTS sub_product_b;
CREATE SUBSCRIPTION sub_product_b
    CONNECTION 'host=sic-sales-multi-pg-hq-1 port=5432 dbname=postgres user=hq_pub password=hq_password'
    PUBLICATION pub_product_to_store
    WITH (copy_data = true, create_slot = true, enabled = true);

DROP SUBSCRIPTION IF EXISTS sub_price_override_b;
CREATE SUBSCRIPTION sub_price_override_b
    CONNECTION 'host=sic-sales-multi-pg-hq-1 port=5432 dbname=postgres user=hq_pub password=hq_password'
    PUBLICATION pub_price_override_to_store
    WITH (copy_data = true, create_slot = true, enabled = true);

--------------------------------------------------------------------------------
--- SALES(PUBLISHER na loja, SUBSCRIBER no HQ)
--------------------------------------------------------------------------------

DROP TABLE IF EXISTS store.sales CASCADE;
CREATE TABLE IF NOT EXISTS store.sales (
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

DROP PUBLICATION IF EXISTS pub_sales;
CREATE PUBLICATION pub_sales FOR TABLE store.sales;

GRANT USAGE ON SCHEMA store TO store_b_sub;
GRANT SELECT ON store.sales TO store_b_sub;
--------------------------------------------------------------------------------
--- PAYMENTS(PUBLISHER na loja, SUBSCRIBER no HQ)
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

DROP PUBLICATION IF EXISTS pub_payments;
CREATE PUBLICATION pub_payments FOR TABLE store.payments;

GRANT SELECT ON store.payments TO store_b_sub;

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

DROP PUBLICATION IF EXISTS pub_sale_item;
CREATE PUBLICATION pub_sale_item FOR TABLE store.sale_item;

GRANT SELECT ON store.sale_item TO store_b_sub;

--------------------------------------------------------------------------------
--- STOCK_MOVEMENT E INVENTORY (sem publication, só local)
--------------------------------------------------------------------------------

DROP TABLE IF EXISTS store.inventory CASCADE;
CREATE TABLE IF NOT EXISTS store.inventory (
    product_id   UUID NOT NULL REFERENCES hq.product(product_id),
    store_id     UUID NOT NULL REFERENCES hq.store(store_id),
    qty_on_hand  NUMERIC(12,3) NOT NULL,             -- saldo atual
    safety_stock NUMERIC(12,3),                      -- opcional
    updated_at   TIMESTAMPTZ(3) NOT NULL,
    PRIMARY KEY (product_id, store_id)
);

CREATE TABLE IF NOT EXISTS store.stock_movement (
    movement_id  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    product_id   UUID NOT NULL REFERENCES hq.product(product_id),
    store_id     UUID NOT NULL REFERENCES hq.store(store_id),
    ref_sale_id  UUID REFERENCES store.sales(sale_id), -- opcional (liga a sales.sale)
    reason       TEXT NOT NULL, -- purchase|transfer|sale|adjust|return...
    qty_delta    NUMERIC(12,3) NOT NULL, -- + entrada | - saída
    created_at   TIMESTAMPTZ(3) NOT NULL
);


SELECT
    subname
FROM pg_stat_subscription
WHERE subname = 'sub_customer_b';