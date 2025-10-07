-- === Loja A: preparação para replicação lógica ===

-- 0) (pré-requisito) Certifica-te que o Postgres arrancou com wal_level=logical
--    SHOW wal_level;

-- 1) Utilizador que o HQ vai usar para subscrever (replication)
DO $$
    BEGIN
        IF NOT EXISTS (SELECT FROM pg_roles WHERE rolname='hq_sub') THEN
            CREATE ROLE hq_sub LOGIN REPLICATION PASSWORD 'REPL_PASSWORD_A';
        END IF;
    END$$;

-- 2) Replica identity (garantir chaves p/ updates/deletes)
ALTER TABLE IF EXISTS ref.product      REPLICA IDENTITY DEFAULT;            -- PK product_id
ALTER TABLE IF EXISTS ref.store        REPLICA IDENTITY DEFAULT;            -- PK store_code
ALTER TABLE IF EXISTS core.sale        REPLICA IDENTITY DEFAULT;            -- PK sale_id
ALTER TABLE IF EXISTS core.sale_item   REPLICA IDENTITY USING INDEX core_sale_item_pkey;

-- 3) Publicação com colunas seguras e (opcional) filtros
DROP PUBLICATION IF EXISTS pub_store_a;

CREATE PUBLICATION pub_store_a WITH (publish = 'insert, update, delete');

-- Tabelas e colunas expostas (sem PII nem inventário)
ALTER PUBLICATION pub_store_a ADD TABLE
    ref.store (store_code, store_name, city, timezone);

ALTER PUBLICATION pub_store_a ADD TABLE
    ref.product (product_id, sku, name, category, list_price, active)
  WHERE (active IS TRUE);  -- filtro opcional

ALTER PUBLICATION pub_store_a ADD TABLE
    core.sale (sale_id, store_code, sale_ts, payment_method, total_net);

ALTER PUBLICATION pub_store_a ADD TABLE
    core.sale_item (sale_id, line_no, product_id, qty, net_amount);
