CREATE EXTENSION IF NOT EXISTS "pgcrypto";

DO $$
BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'store_online') THEN
CREATE ROLE store_online_sub WITH LOGIN REPLICATION PASSWORD 'store_online_password';
END IF;
END$$;

GRANT USAGE ON SCHEMA shared TO store_online_sub;
GRANT USAGE ON SCHEMA store TO store_online_sub;
GRANT USAGE ON SCHEMA hq TO store_online_sub;

DROP TABLE IF EXISTS privacy.customers CASCADE;
CREATE TABLE IF NOT EXISTS privacy.customers (
    customer_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    address      TEXT,           -- visible
    created_at   TIMESTAMPTZ(3) NOT NULL,
    email        TEXT,           -- PII (stays local)
    customer_name TEXT,           -- PII (stays local)
    nif          TEXT,           -- visible
    phone        TEXT,           -- PII (stays local)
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
    -- If it's an INSERT operation (new customer)
    IF (TG_OP = 'INSERT') THEN
        INSERT INTO shared.customer_profile (
            customer_id, address, nif, created_at, updated_at
        )
        VALUES (
                   NEW.customer_id, NEW.address, NEW.nif, NEW.created_at, NEW.updated_at
               );
        RETURN NEW;

    -- If it's an UPDATE operation (existing customer)
    ELSIF (TG_OP = 'UPDATE') THEN
        -- We only update if any of the replicated columns has changed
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

--------------------------------------------------------------------------------
--- STORE
--------------------------------------------------------------------------------
DROP TABLE IF EXISTS hq.store CASCADE;
CREATE TABLE IF NOT EXISTS hq.store (
    store_id   UUID PRIMARY KEY, -- Internal key for FKs
    code       TEXT NOT NULL UNIQUE,
    store_name TEXT NOT NULL,
    city       TEXT,
    phone      TEXT,
    timezone   TEXT,
    created_at TIMESTAMPTZ(3) NOT NULL,
    updated_at TIMESTAMPTZ(3) NOT NULL
);

DROP SUBSCRIPTION IF EXISTS sub_store_online;
CREATE SUBSCRIPTION sub_store_online
    CONNECTION 'host=sic-sales-multi-pg-hq-1 port=5432 dbname=postgres user=hq_pub password=hq_password' -- hq_pub is the publishing user
    PUBLICATION pub_store_to_store -- Name of the HQ PUBLICATION
    WITH (copy_data = true, create_slot = true, enabled = true);

--------------------------------------------------------------------------------
--- PRODUCTS AND PRICES (PUBLISHER at HQ, SUBSCRIBER at stores)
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
     store_id    UUID NOT NULL, -- The Store ID to which the override applies
     local_price NUMERIC(10,2) NOT NULL,
     updated_at  TIMESTAMPTZ NOT NULL,
     PRIMARY KEY (store_id, product_id)
);

DROP SUBSCRIPTION IF EXISTS sub_product;
CREATE SUBSCRIPTION sub_product
    CONNECTION 'host=sic-sales-multi-pg-hq-1 port=5432 dbname=postgres user=hq_pub password=hq_password'
    PUBLICATION pub_product_to_store
    WITH (copy_data = true, create_slot = true, enabled = true);

DROP SUBSCRIPTION IF EXISTS sub_price_override;
CREATE SUBSCRIPTION sub_price_override
    CONNECTION 'host=sic-sales-multi-pg-hq-1 port=5432 dbname=postgres user=hq_pub password=hq_password'
    PUBLICATION pub_price_override_to_store
    WITH (copy_data = true, create_slot = true, enabled = true);

--------------------------------------------------------------------------------
--- SALES (PUBLISHER at store, SUBSCRIBER at HQ)
--------------------------------------------------------------------------------

DROP TABLE IF EXISTS store.sales CASCADE;
CREATE TABLE IF NOT EXISTS store.sales (
    sale_id        UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    channel        TEXT NOT NULL,  -- store, online, etc
    currency       TEXT NOT NULL,
    customer_id    UUID REFERENCES privacy.customers(customer_id),  -- allowed, without PII
    sale_datetime  TIMESTAMPTZ(3) NOT NULL,
    sale_number    TEXT NOT NULL,
    status         TEXT NOT NULL,
    store_id       UUID REFERENCES hq.store(store_id),  -- internal key for joins
    total_discount NUMERIC(12,2) NOT NULL CHECK (total_discount >= 0),
    total_gross    NUMERIC(12,2) NOT NULL CHECK (total_gross >= 0),
    total_net      NUMERIC(12,2) NOT NULL CHECK (total_net >= 0),
    total_tax      NUMERIC(12,2) NOT NULL CHECK (total_tax >= 0),
    -- Payment tracking (references payment.payments table)
    payment_status         TEXT,         -- PENDING, SUCCESS, FAILED, REFUNDED
    payment_method         TEXT,         -- card, PayPal, cash, etc
    payment_transaction_id VARCHAR(256), -- Reference to payment.payments.transaction
    created_at     TIMESTAMPTZ(3) NOT NULL,
    updated_at     TIMESTAMPTZ(3) NOT NULL
);

DROP PUBLICATION IF EXISTS pub_sales;
CREATE PUBLICATION pub_sales FOR TABLE store.sales;

GRANT USAGE ON SCHEMA store TO store_online_sub;
GRANT SELECT ON store.sales TO store_online_sub;


--------------------------------------------------------------------------------
--- SALE_ITEM (PUBLISHER at store, SUBSCRIBER at HQ)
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

GRANT SELECT ON store.sale_item TO store_online_sub;

--------------------------------------------------------------------------------
--- SAGA LOG TABLE (SHARED)
--------------------------------------------------------------------------------

DROP TABLE IF EXISTS public.sagalog;
CREATE TABLE public.sagalog (
    id char(36) NOT NULL,
    state int NOT NULL,
    orderinfo varchar(1024) NOT NULL,
    created_at timestamp WITH TIME ZONE DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT sagalog_pkey PRIMARY KEY (id)
);

-----------------------------------------------------------------------------------
--- CREDIT CARD AND PAYMENT TABLES (LOCAL IN PAYMENT SERVICE)
-----------------------------------------------------------------------------------

-- Credit cards linked directly to privacy.customers (no duplicate customer table)
DROP TABLE IF EXISTS payment.creditcard CASCADE;
CREATE TABLE payment.creditcard (
    creditcard_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id UUID NOT NULL REFERENCES privacy.customers(customer_id),
    cardnumber VARCHAR(19) UNIQUE NOT NULL,
    card_type VARCHAR(50) NOT NULL,  -- VISA, MASTERCARD, AMEX, DISCOVER, OTHER
    plafond NUMERIC(10,2) DEFAULT 1000.00 CHECK (plafond >= 0),
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT check_card_type CHECK (card_type IN ('VISA', 'MASTERCARD', 'AMEX', 'DISCOVER', 'OTHER'))
);

-- Payment transactions (used by payment-service)
DROP TABLE IF EXISTS payment.payments CASCADE;
CREATE TABLE payment.payments (
    id BIGSERIAL PRIMARY KEY,
    creditcard_id UUID NOT NULL REFERENCES payment.creditcard(creditcard_id),
    amount NUMERIC(10,2) NOT NULL,
    issuer VARCHAR(256) NOT NULL,
    transaction VARCHAR(256) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ
);

-- Index for fast lookup by customer and credit card
CREATE INDEX idx_creditcard_customer ON payment.creditcard(customer_id);
CREATE INDEX idx_payment_creditcard ON payment.payments(creditcard_id);

--------------------------------------------------------------------------------
--- PERFORMANCE INDEXES ON FOREIGN KEYS
--------------------------------------------------------------------------------
-- PostgreSQL does NOT automatically create indexes on foreign key columns
-- These indexes dramatically improve JOIN performance and FK constraint checks

-- Indexes on store.sales foreign keys and filters
CREATE INDEX idx_sales_customer_id ON store.sales(customer_id);
CREATE INDEX idx_sales_store_id ON store.sales(store_id);
CREATE INDEX idx_sales_status ON store.sales(status);  -- Frequently filtered
CREATE INDEX idx_sales_channel ON store.sales(channel);  -- For online/physical store queries
CREATE INDEX idx_sales_sale_datetime ON store.sales(sale_datetime);  -- Date range queries
CREATE INDEX idx_sales_payment_status ON store.sales(payment_status);  -- Payment status filtering
CREATE INDEX idx_sales_payment_transaction ON store.sales(payment_transaction_id);  -- Link to payment service

-- Indexes on store.sale_item foreign keys
CREATE INDEX idx_sale_item_sale_id ON store.sale_item(sale_id);
CREATE INDEX idx_sale_item_product_id ON store.sale_item(product_id);

-- Index on hq.store_price_override (composite index on PK already exists)
CREATE INDEX idx_price_override_product ON hq.store_price_override(product_id);

