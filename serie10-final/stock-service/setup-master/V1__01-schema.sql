CREATE SCHEMA IF NOT EXISTS hq;
CREATE SCHEMA IF NOT EXISTS retail;

-- Tabelas necessárias para as entidades Java
CREATE TABLE IF NOT EXISTS hq.store (
     store_id   BIGINT PRIMARY KEY,
     code       TEXT NOT NULL UNIQUE,
     store_name TEXT NOT NULL,
     address    TEXT,
     phone      TEXT,
     timezone   TEXT,
     created_at TIMESTAMPTZ DEFAULT now(),
     updated_at TIMESTAMPTZ DEFAULT now()
);

CREATE TABLE IF NOT EXISTS hq.product (
    product_id   BIGINT PRIMARY KEY,
    sku          TEXT NOT NULL UNIQUE,
    product_name TEXT NOT NULL,
    description  TEXT,
    global_price NUMERIC(10,2) NOT NULL,
    is_active    BOOLEAN DEFAULT TRUE,
    created_at   TIMESTAMPTZ DEFAULT now(),
    updated_at   TIMESTAMPTZ DEFAULT now()
);

CREATE TABLE IF NOT EXISTS retail.inventory (
    store_id     BIGINT NOT NULL REFERENCES hq.store(store_id),
    product_id   BIGINT NOT NULL REFERENCES hq.product(product_id),
    qty_on_hand  NUMERIC(12,3) NOT NULL DEFAULT 0,
    safety_stock NUMERIC(12,3) NOT NULL DEFAULT 0,
    updated_at   TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (store_id, product_id)
);

-- Triggers de Auditoria Local
CREATE OR REPLACE FUNCTION retail.touch_updated_at()
RETURNS TRIGGER LANGUAGE plpgsql AS $$
BEGIN
  NEW.updated_at := clock_timestamp();
  RETURN NEW;
END $$;

DROP TRIGGER IF EXISTS trg_touch_stores ON hq.store;
CREATE TRIGGER trg_touch_stores BEFORE UPDATE ON hq.store
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();

DROP TRIGGER IF EXISTS trg_touch_products ON hq.product;
CREATE TRIGGER trg_touch_products BEFORE UPDATE ON hq.product
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();

DROP TRIGGER IF EXISTS trg_touch_inventory ON retail.inventory;
CREATE TRIGGER trg_touch_inventory BEFORE UPDATE ON retail.inventory
FOR EACH ROW EXECUTE FUNCTION retail.touch_updated_at();