-- 1. Criar a loja (usar o mesmo UUID em HQ e Store-A)
INSERT INTO hq.store (store_id, code, store_name, city, phone, timezone, created_at, updated_at)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'STOREA', 'Loja A', 'Lisboa', '211234567', 'Europe/Lisbon', now(), now());


-- 2. Criar produtos no HQ
INSERT INTO hq.product (product_id, sku, product_name, description, global_price, is_active, created_at, updated_at)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'SKU001', 'Produto Global', 'Produto só com preço global', 10.00, TRUE, now(), now()),
    ('22222222-2222-2222-2222-222222222222', 'SKU002', 'Produto Override', 'Produto com override para Loja A', 20.00, TRUE, now(), now());

-- 3. Override de preço só para o segundo produto na Loja A
INSERT INTO hq.store_price_override (product_id, store_id, local_price, updated_at)
VALUES
    ('22222222-2222-2222-2222-222222222222', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 15.00, now());

-- 1. Criar a loja (usar o mesmo UUID em HQ e Store-B)
INSERT INTO hq.store (store_id, code, store_name, city, phone, timezone, created_at, updated_at)
VALUES
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'STOREB', 'Loja B', 'Porto', '220987654', 'Europe/Lisbon', now(), now());

-- 3. Override de preço só para o segundo produto na Loja B
INSERT INTO hq.store_price_override (product_id, store_id, local_price, updated_at)
VALUES
    ('22222222-2222-2222-2222-222222222222', 'cccccccc-cccc-cccc-cccc-cccccccccccc', 18.00, now());
