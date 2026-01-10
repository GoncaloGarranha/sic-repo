
begin;

CREATE EXTENSION IF NOT EXISTS citext;

CREATE OR REPLACE FUNCTION retail._pick(arr anyarray) RETURNS anyelement
LANGUAGE sql IMMUTABLE STRICT AS $$
  SELECT arr[1 + (random() * (array_length(arr,1)-1))::int]
$$;

 -------------------------------CUSTOMERS --------------------------------
INSERT INTO shared.customers (address, email, customer_name, nif, phone)
VALUES (
           'Rua da Liberdade, nº 10, Lisboa',
           'joao.silva@email.com',
           'João Silva',
           '123456789',
           '+351 912 345 678'
       );

-- Inserir um segundo cliente para garantir volume de teste
INSERT INTO shared.customers (address, email, customer_name, nif, phone)
VALUES (
           'Avenida dos Aliados, nº 5, Porto',
           'maria.ferreira@email.com',
           'Maria Ferreira',
           '987654321',
           '+351 922 987 654'
       );

  -------------------------------Sales --------------------------------
INSERT INTO store.sales (
    channel,
    currency,
    customer_id,
    sale_datetime,
    sale_number,
    status,
    store_id,
    total_discount,
    total_gross,
    total_net,
    total_tax
)
SELECT
    'Physical Store',
    'EUR',
    (SELECT customer_id FROM shared.customers WHERE nif = '123456789' LIMIT 1), -- João Silva
    now(),
    'SALE-2026-001',
    'COMPLETED',
    (SELECT store_id FROM hq.store WHERE code = 'ST-001' LIMIT 1), -- Chiado Store
    0.00,
    100.00,
    81.30,
    18.70;

INSERT INTO store.sales (
    channel,
    currency,
    customer_id,
    sale_datetime,
    sale_number,
    status,
    store_id,
    total_discount,
    total_gross,
    total_net,
    total_tax
)
SELECT
    'Online',
    'EUR',
    (SELECT customer_id FROM shared.customers WHERE nif = '987654321' LIMIT 1), -- Maria Ferreira
    now() - interval '1 hour',
    'SALE-2026-002',
    'COMPLETED',
    (SELECT store_id FROM hq.store WHERE code = 'ST-001' LIMIT 1),
    5.00,
    50.00,
    36.58,
    8.42;

INSERT INTO retail.inventory (store_id, product_id, qty_on_hand, safety_stock)
SELECT s.store_id, p.product_id, 100, 10
FROM retail.stores s
CROSS JOIN retail.products p
ON CONFLICT (store_id, product_id) DO NOTHING;

DROP FUNCTION IF EXISTS retail._pick(anyarray);

COMMIT;