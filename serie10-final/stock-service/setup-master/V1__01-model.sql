/**
 * 
 * ND, 2025
 * */
CREATE SCHEMA IF NOT EXISTS hq;
CREATE SCHEMA IF NOT EXISTS retail;

BEGIN;

DO $$
    BEGIN
        IF NOT EXISTS (SELECT 1 FROM pg_roles WHERE rolname = 'stock_user') THEN
            CREATE ROLE stock_user WITH LOGIN REPLICATION PASSWORD 'stock_password';
        END IF;
    END$$;

GRANT USAGE ON SCHEMA hq TO stock_user;

------------------------------------------------ Store ---------------------------------------
DROP TABLE IF EXISTS hq.store CASCADE;
CREATE TABLE IF NOT EXISTS hq.store (
     store_id         BIGINT  PRIMARY KEY,
     code             TEXT        NOT NULL UNIQUE,      --
     store_name       TEXT        NOT NULL,
     address          TEXT,
     phone            TEXT,
     timezone         TEXT,
     created_at       TIMESTAMPTZ DEFAULT now(),
     updated_at       TIMESTAMPTZ DEFAULT now()
);
GRANT SELECT ON hq.store TO stock_user;
DROP SUBSCRIPTION IF EXISTS sub_store_metadata_from_hq_to_stock;
CREATE SUBSCRIPTION sub_store_metadata_from_hq_to_stock
    CONNECTION 'host=hq-db port=5432 dbname=postgres user=hq_pub password=hq_password'
    PUBLICATION pub_store_metadata
    WITH (
        copy_data = true,
        create_slot = true,
        enabled = true
        );

------------------------------------------------ Products --------------------------------------------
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

GRANT SELECT ON hq.product TO stock_user;
DROP SUBSCRIPTION IF EXISTS sub_products_from_hq_to_stock;
CREATE SUBSCRIPTION sub_products_from_hq_to_stock
    CONNECTION 'host=hq-db port=5432 dbname=postgres user=hq_pub password=hq_password'
    PUBLICATION pub_product_to_store
    WITH (
        copy_data = true,
        create_slot = true,
        enabled = true
        );

------------------------------------------------ Inventory --------------------------------------------
DROP TABLE IF EXISTS retail.inventory CASCADE;
CREATE TABLE IF NOT EXISTS retail.inventory (
    store_id         BIGINT  NOT NULL REFERENCES hq.store(store_id),
    product_id       BIGINT  NOT NULL REFERENCES hq.product(product_id),
    qty_on_hand      NUMERIC(12,3) NOT NULL DEFAULT 0,
    safety_stock     NUMERIC(12,3) NOT NULL DEFAULT 0,
    updated_at       TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (store_id, product_id)
);
DROP SUBSCRIPTION IF EXISTS sub_inventory_from_store_001;
CREATE SUBSCRIPTION sub_inventory_from_store_001
    CONNECTION 'host=store-db port=5432 dbname=postgres user=rep_user password=rep_password'
    PUBLICATION pub_inventory_from_store_001
    WITH (
        copy_data = true,
        create_slot = true,
        enabled = true
        );
GRANT SELECT ON retail.inventory TO stock_user;

------------------------------------------------ Stock Movements --------------------------------------------
CREATE TABLE IF NOT EXISTS retail.stock_movements (
  movement_id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
  store_id         BIGINT  NOT NULL REFERENCES hq.store(store_id),
  product_id       BIGINT  NOT NULL REFERENCES hq.product(product_id),
  qty_delta        NUMERIC(12,3) NOT NULL,  -- 
  reason           TEXT    NOT NULL,        -- e.g., SALE, RECEIPT, RETURN, ADJUSTMENT
  created_at       TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE INDEX IF NOT EXISTS idx_stock_movements_lookup
  ON retail.stock_movements(store_id, product_id, created_at);

-- Triggers: updated_at maintenance 

CREATE OR REPLACE FUNCTION retail.touch_updated_at()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
  NEW.updated_at := clock_timestamp();
  RETURN NEW;
END $$;

DROP TRIGGER IF EXISTS trg_touch_stores ON retail.stores;
CREATE TRIGGER trg_touch_stores
BEFORE UPDATE ON retail.stores
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();

DROP TRIGGER IF EXISTS trg_touch_products ON retail.products;
CREATE TRIGGER trg_touch_products
BEFORE UPDATE ON retail.products
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();

DROP TRIGGER IF EXISTS trg_touch_movements ON retail.stock_movements;
CREATE TRIGGER trg_touch_movements
BEFORE UPDATE ON retail.stock_movements
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();

DROP TRIGGER IF EXISTS trg_touch_inventory ON retail.inventory;
CREATE TRIGGER trg_touch_inventory
BEFORE UPDATE ON retail.inventory
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();


-- Views: current stock 


CREATE OR REPLACE VIEW retail.v_stock AS
SELECT i.store_id, i.product_id, i.qty_on_hand, i.safety_stock, i.updated_at
FROM retail.inventory i;


COMMIT