/*
MIT License
Copyright (c) 2025, Nuno Datia, ISEL
Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:
The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.
THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
*/

--------------------------------------------------------------------------------
--- TEST DATA FOR SALES SERVICE
--------------------------------------------------------------------------------

-- 1. CUSTOMERS (privacy.customers) - Local table with PII
-- These customers will auto-replicate to shared.customer_profile via trigger
--------------------------------------------------------------------------------
INSERT INTO privacy.customers (customer_id, address, created_at, email, customer_name, nif, phone, updated_at)
VALUES
    (1, 'Rua da Liberdade, 123, Lisboa', now(), 'maria.silva@email.com', 'Maria Silva', '123456789', '912345678', now()),
    (2, 'Avenida da República, 456, Porto', now(), 'joao.santos@email.com', 'João Santos', '987654321', '923456789', now()),
    (3, 'Rua do Comércio, 789, Braga', now(), 'ana.costa@email.com', 'Ana Costa', '456789123', '934567890', now()),
    (4, 'Praça da Alegria, 321, Faro', now(), 'pedro.alves@email.com', 'Pedro Alves', '789123456', '945678901', now())
ON CONFLICT (customer_id) DO NOTHING;

--------------------------------------------------------------------------------
-- 2. STORES (hq.store) - Test stores for online service
--------------------------------------------------------------------------------
INSERT INTO hq.store (store_id, code, store_name, address, phone, timezone, created_at, updated_at)
VALUES
    (1, 'S000', 'Online Store', 'Lisboa', '210000000', 'Europe/Lisbon', now(), now()),
    (2, 'S001', 'Lisboa Store', 'Lisboa', '211111111', 'Europe/Lisbon', now(), now()),
    (3, 'S002', 'Porto Store', 'Porto', '222222222', 'Europe/Lisbon', now(), now())
ON CONFLICT (store_id) DO NOTHING;

--------------------------------------------------------------------------------
-- 3. PRODUCTS (hq.product) - Test products
--------------------------------------------------------------------------------
INSERT INTO hq.product (product_id, sku, product_name, description, global_price, is_active, created_at, updated_at)
VALUES
    (1, 'P0001', 'Laptop Dell XPS 13', 'High-performance ultrabook', 1299.99, true, now(), now()),
    (2, 'P0002', 'iPhone 15 Pro', 'Latest Apple smartphone', 1199.99, true, now(), now()),
    (3, 'P0003', 'Sony WH-1000XM5', 'Noise-cancelling headphones', 349.99, true, now(), now()),
    (4, 'P0004', 'Samsung Galaxy Tab S9', 'Android tablet', 799.99, true, now(), now())
ON CONFLICT (product_id) DO NOTHING;

--------------------------------------------------------------------------------
-- 4. ONLINE SALES - Test online sales with guaranteed referential integrity
--------------------------------------------------------------------------------
INSERT INTO store.sales (channel, currency, customer_id, sale_datetime, sale_number, status, store_id, 
                                  total_discount, total_gross, total_net, total_tax, payment_status, payment_method, created_at, updated_at)
SELECT 
    'online' AS channel,
    'EUR' AS currency,
    (SELECT customer_id FROM privacy.customers LIMIT 1) AS customer_id,
    now() - interval '2 days' AS sale_datetime,
    'SALE-001' AS sale_number,
    'COMPLETED' AS status,
    (SELECT store_id FROM hq.store WHERE code = 'S000' LIMIT 1) AS store_id,
    0 AS total_discount,
    1299.99 AS total_gross,
    1299.99 AS total_net,
    0 AS total_tax,
    'SUCCESS' AS payment_status,
    'card' AS payment_method,
    now() AS created_at,
    now() AS updated_at
WHERE EXISTS (SELECT 1 FROM privacy.customers LIMIT 1)
  AND EXISTS (SELECT 1 FROM hq.store WHERE code = 'S000');

--------------------------------------------------------------------------------
-- 5. SAGA LOG (public.sagalog) - SAGA orchestration test data
--------------------------------------------------------------------------------
INSERT INTO public.sagalog (id, state, orderinfo, created_at)
VALUES
    (1, 4, '{"customer":"Maria Silva","total":150.00,"items":[{"sku":"P0001","qty":2}]}', now() - interval '1 day'),
    (2, 4, '{"customer":"João Santos","total":299.99,"items":[{"sku":"P0002","qty":1}]}', now() - interval '2 hours'),
    (3, 0, '{"customer":"Ana Costa","total":75.50,"items":[{"sku":"P0003","qty":3}]}', now() - interval '30 minutes')
ON CONFLICT (id) DO NOTHING;

