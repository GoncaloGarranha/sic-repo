--
-- STORE SERVICE - SCHEMA ONLY (no publications, no subscriptions)
--
CREATE SCHEMA IF NOT EXISTS retail;
CREATE SCHEMA IF NOT EXISTS hq;
CREATE SCHEMA IF NOT EXISTS shared;
CREATE SCHEMA IF NOT EXISTS store;

DO $$
  BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'rep_user') THEN
        CREATE ROLE rep_user WITH LOGIN REPLICATION PASSWORD 'rep_password';
    END IF;
  END$$;

GRANT USAGE ON SCHEMA shared TO rep_user;
GRANT USAGE ON SCHEMA retail TO rep_user;

------------------------------CUSTOMERS --------------------------------
DROP TABLE IF EXISTS shared.customers CASCADE;
CREATE TABLE IF NOT EXISTS shared.customers (
  customer_id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  address      TEXT,
  email        TEXT,
  customer_name TEXT,
  nif          TEXT,
  phone        TEXT,
  created_at  TIMESTAMPTZ DEFAULT now(),
  updated_at  TIMESTAMPTZ DEFAULT now()
);

------------------------------STORE (replica from HQ) --------------------------------
DROP TABLE IF EXISTS hq.store CASCADE;
CREATE TABLE IF NOT EXISTS hq.store (
  store_id         BIGINT PRIMARY KEY,
  code             TEXT NOT NULL UNIQUE,
  store_name       TEXT NOT NULL,
  address          TEXT,
  phone            TEXT,
  timezone         TEXT,
  created_at       TIMESTAMPTZ DEFAULT now(),
  updated_at       TIMESTAMPTZ DEFAULT now()
);

COMMENT ON TABLE hq.store IS 'Physical store catalog (replicated from HQ).';

------------------------------PRODUCTS (replica from HQ) --------------------------------
DROP TABLE IF EXISTS hq.product CASCADE;
CREATE TABLE IF NOT EXISTS hq.product (
  product_id       BIGINT PRIMARY KEY,
  sku              TEXT NOT NULL UNIQUE,
  product_name     TEXT NOT NULL,
  description      TEXT,
  global_price     NUMERIC(10,2) NOT NULL,
  is_active        BOOLEAN DEFAULT TRUE,
  created_at       TIMESTAMPTZ DEFAULT now(),
  updated_at       TIMESTAMPTZ DEFAULT now()
);

COMMENT ON TABLE hq.product IS 'Products master (replicated from HQ).';

-------------------------------SALES --------------------------------
DROP TABLE IF EXISTS store.sales CASCADE;
CREATE TABLE IF NOT EXISTS store.sales (
    sale_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    channel       TEXT NOT NULL,
    currency      TEXT NOT NULL,
    customer_id   BIGINT REFERENCES shared.customers(customer_id),
    sale_datetime TIMESTAMPTZ NOT NULL,
    sale_number   TEXT NOT NULL,
    status        TEXT NOT NULL,
    store_id      BIGINT REFERENCES hq.store(store_id),
    total_discount NUMERIC(12,2) NOT NULL CHECK (total_discount >= 0),
    total_gross   NUMERIC(12,2) NOT NULL CHECK (total_gross >= 0),
    total_net     NUMERIC(12,2) NOT NULL CHECK (total_net >= 0),
    total_tax     NUMERIC(12,2) NOT NULL CHECK (total_tax >= 0),
    created_at     TIMESTAMPTZ DEFAULT now(),
    updated_at     TIMESTAMPTZ DEFAULT now()
);

------------------------------INVENTORY --------------------------------
DROP TABLE IF EXISTS retail.inventory CASCADE;
CREATE TABLE IF NOT EXISTS retail.inventory (
    store_id         BIGINT  NOT NULL REFERENCES hq.store(store_id),
    product_id       BIGINT  NOT NULL REFERENCES hq.product(product_id),
    qty_on_hand      NUMERIC(12,3) NOT NULL DEFAULT 0,
    safety_stock     NUMERIC(12,3) NOT NULL DEFAULT 0,
    updated_at       TIMESTAMPTZ  DEFAULT now(),
    PRIMARY KEY (store_id, product_id)
);

COMMENT ON TABLE retail.inventory IS 'Current stock per store/product with last update timestamp.';

----------------------------------------------------------------------
-- TRIGGERS
----------------------------------------------------------------------

CREATE OR REPLACE FUNCTION retail.touch_updated_at()
RETURNS TRIGGER LANGUAGE plpgsql AS $$ BEGIN 
  NEW.updated_at := clock_timestamp(); 
  RETURN NEW; 
END $$;

DROP TRIGGER IF EXISTS trg_touch_store ON hq.store;
CREATE TRIGGER trg_touch_stores
BEFORE UPDATE ON hq.store
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();

DROP TRIGGER IF EXISTS trg_touch_products ON hq.product;
CREATE TRIGGER trg_touch_products
BEFORE UPDATE ON hq.product
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();

DROP TRIGGER IF EXISTS trg_touch_inventory ON retail.inventory;
CREATE TRIGGER trg_touch_inventory
BEFORE UPDATE ON retail.inventory
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();