BEGIN;

-- === 1) STORES ===============================================================
WITH s(code, store_name, address, phone, tz) AS (
    VALUES
        ('ST-001','Chiado Store','Rua Garrett 50, Lisboa','+351210000001','Europe/Lisbon'),
        ('ST-002','Porto Store','Rua de Santa Catarina 400, Porto','+351220000002','Europe/Lisbon'),
        ('ST-003','Faro Store','Rua de Santo António 10, Faro','+351289000003','Europe/Lisbon')
)
INSERT INTO hq.store (code, store_name, address, phone, timezone)
SELECT code, store_name, address, phone, tz FROM s
ON CONFLICT (code) DO NOTHING;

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
ON CONFLICT (sku) DO NOTHING;

-- === 3) LOCAL PRODUCT STORAGE ==============================================
-- Store-product associations: each store carries all products
INSERT INTO hq.local_product_storage (product_id, quantity, reserved_qty, location_code)
SELECT p.product_id, 200, 0, s.code
FROM hq.product p
CROSS JOIN hq.store s
ON CONFLICT (product_id, location_code) DO NOTHING;
COMMIT;


