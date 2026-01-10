BEGIN;

-- Helpers
CREATE OR REPLACE FUNCTION hq._pick(arr anyarray) RETURNS anyelement
    LANGUAGE sql IMMUTABLE STRICT AS $$
SELECT arr[1 + (random() * (array_length(arr,1)-1))::int]
$$;

-- === 1) STORES ===============================================================
WITH s(code, store_name, address, phone, tz) AS (
    VALUES
        ('ST-001','Chiado Store','Rua Garrett 50, Lisboa','+351210000001','Europe/Lisbon'),
        ('ST-002','Porto Store','Rua de Santa Catarina 400, Porto','+351220000002','Europe/Lisbon'),
        ('ST-003','Faro Store','Rua de Santo António 10, Faro','+351289000003','Europe/Lisbon')
)
INSERT INTO hq.store (code, store_name, address, phone, timezone)
SELECT code, store_name, address, phone, tz FROM s
ON CONFLICT (code) DO NOTHING
RETURNING store_id, code;

-- === 2) PRODUCTS =============================================================
WITH p(sku, product_name, description) AS (
    SELECT
        'P' || to_char(i, 'FM0000') AS sku,
        CASE
            WHEN i<=4 THEN 'Basic Tee '||i
            WHEN i<=8 THEN 'Denim Jeans '||(i-4)
            ELSE 'Sneakers '||(i-8)
            END,
        CASE
            WHEN i<=4 THEN '100% cotton tee'
            WHEN i<=8 THEN 'Regular fit denim'
            ELSE 'Comfort sneakers'
            END
    FROM generate_series(1,12) AS g(i)
)
INSERT INTO hq.product (sku, product_name, description, global_price, is_active)
SELECT sku, product_name, description,
       CASE
           WHEN product_name ILIKE 'Basic Tee%' THEN 9.99
           WHEN product_name ILIKE 'Denim Jeans%' THEN 39.90
           ELSE 59.00
           END,
       TRUE
FROM p
ON CONFLICT (sku) DO NOTHING
RETURNING product_id, sku;

-- === 3) LOCAL PRODUCT STORAGE ==============================================
INSERT INTO hq.local_product_storage (product_id, quantity, reserved_qty, location_code)
SELECT p.product_id, 100 + (random()*50)::NUMERIC(14,3), 0, CONCAT('HQ-WH-0', s.store_id::text)
FROM hq.product p
         CROSS JOIN hq.store s
ON CONFLICT (product_id, location_code) DO NOTHING;

-- === 4) CUSTOMERS ===========================================================
WITH c(name, nif) AS (
    VALUES
        ('Alice Silva','123456789'),
        ('Bruno Costa','987654321'),
        ('Carla Mendes','112233445'),
        ('Daniel Sousa','556677889')
)
INSERT INTO shared.customer_profile (address, nif)
SELECT name || ' Address', nif
FROM c;

-- === 5) SALES ================================================================
INSERT INTO store.sales (channel, currency, customer_id, sale_datetime, sale_number, status, store_id, total_discount, total_gross, total_net, total_tax)
SELECT
    hq._pick(ARRAY['store','online']),
    'EUR',
    c.customer_id,
    now() - (random()*interval '30 days'),
    CONCAT('S', LPAD((ROW_NUMBER() OVER())::text, 5, '0')) AS sale_number,
    'completed',
    s.store_id,
    (random()*10)::NUMERIC(12,2),
    (random()*100 + 10)::NUMERIC(12,2),
    (random()*90 + 10)::NUMERIC(12,2),
    (random()*10)::NUMERIC(12,2)
FROM shared.customer_profile c
         CROSS JOIN hq.store s
LIMIT 10
RETURNING sale_id, store_id;

-- === 6) SALE ITEMS ==========================================================
INSERT INTO store.sale_item (discount_amount, line_total, product_id, quantity, sale_id, tax_rate_pct, unit_price)
SELECT
    (random()*5)::NUMERIC(12,2),
    (random()*50)::NUMERIC(12,2),
    p.product_id,
    (1 + random()*5)::NUMERIC(12,3),
    s.sale_id,
    (5 + random()*15)::NUMERIC(5,2),
    (random()*50 + 10)::NUMERIC(12,2)
FROM store.sales s
         JOIN hq.product p ON random() < 0.7
LIMIT 20;

-- === 7) PAYMENTS ============================================================
INSERT INTO store.payments (amount, method, provider_ref, sale_id, status)
SELECT
    s.total_net,
    hq._pick(ARRAY['store','online']::text[]),
    hq._pick(ARRAY['VISA','Mastercard']::text[]),
    s.sale_id,
    'completed'
FROM store.sales s;

DROP FUNCTION IF EXISTS hq._pick(anyarray);

COMMIT;
