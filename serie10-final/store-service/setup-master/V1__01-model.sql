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
DROP PUBLICATION IF EXISTS pub_customers_to_hq;
CREATE PUBLICATION pub_customers_to_hq FOR TABLE shared.customers;
GRANT SELECT ON shared.customers TO rep_user;
------------------------------STORE --------------------------------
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
GRANT SELECT ON hq.store TO rep_user;
DROP SUBSCRIPTION IF EXISTS sub_store_metadata_from_hq;
CREATE SUBSCRIPTION sub_store_metadata_from_hq
    CONNECTION 'host=hq-db port=5432 dbname=postgres user=hq_pub password=hq_password'
    PUBLICATION pub_store_metadata
    WITH (
        copy_data = true,
        create_slot = true,
        enabled = true
        );

COMMENT ON TABLE hq.store IS 'Physical store catalog.';
COMMENT ON COLUMN hq.store.store_id IS 'Human code (e.g. ST-001). This can depend on the implementation.';

------------------------------PRODUCTS --------------------------------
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
COMMENT ON TABLE hq.product IS 'Products master.';

GRANT SELECT ON hq.product TO rep_user;
DROP SUBSCRIPTION IF EXISTS sub_products_from_hq;
CREATE SUBSCRIPTION sub_products_from_hq
    CONNECTION 'host=hq-db port=5432 dbname=postgres user=hq_pub password=hq_password'
    PUBLICATION pub_product_to_store
    WITH (
        copy_data = true,
        create_slot = true,
        enabled = true
        );

-------------------------------Sales --------------------------------
DROP TABLE IF EXISTS store.sales CASCADE;
CREATE TABLE IF NOT EXISTS store.sales (
    sale_id        BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    channel       TEXT NOT NULL,
    currency      TEXT NOT NULL,
    customer_id   BIGINT REFERENCES shared.customers(customer_id),
    sale_datetime TIMESTAMPTZ(3) NOT NULL,
    sale_number   TEXT NOT NULL,
    status        TEXT NOT NULL,
    store_id      BIGINT REFERENCES hq.store(store_id),  -- chave interna p/ joins
    total_discount NUMERIC(12,2) NOT NULL CHECK (total_discount >= 0),
    total_gross   NUMERIC(12,2) NOT NULL CHECK (total_gross >= 0),
    total_net     NUMERIC(12,2) NOT NULL CHECK (total_net >= 0),
    total_tax     NUMERIC(12,2) NOT NULL CHECK (total_tax >= 0),
    created_at     TIMESTAMPTZ DEFAULT now(),
    updated_at     TIMESTAMPTZ DEFAULT now()
);

DROP PUBLICATION IF EXISTS pub_sales;
CREATE PUBLICATION pub_sales FOR TABLE store.sales;

GRANT USAGE ON SCHEMA store TO rep_user;
GRANT SELECT ON store.sales TO rep_user;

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

DROP PUBLICATION IF EXISTS pub_inventory_from_store_001 ;
CREATE PUBLICATION pub_inventory_from_store_001 FOR TABLE retail.inventory;
GRANT SELECT ON retail.inventory TO rep_user;

----------------------------------------------------------------------

COMMENT ON TABLE retail.inventory IS 'Current stock per store/product with last update timestamp.';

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