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
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Rua da Liberdade, 123, Lisboa', now(), 'maria.silva@email.com', 'Maria Silva', '123456789', '912345678', now()),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Avenida da República, 456, Porto', now(), 'joao.santos@email.com', 'João Santos', '987654321', '923456789', now()),
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'Rua do Comércio, 789, Braga', now(), 'ana.costa@email.com', 'Ana Costa', '456789123', '934567890', now()),
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'Praça da Alegria, 321, Faro', now(), 'pedro.alves@email.com', 'Pedro Alves', '789123456', '945678901', now());

--------------------------------------------------------------------------------
-- 2. STORES (hq.store) - Test stores for online service
--------------------------------------------------------------------------------
INSERT INTO hq.store (store_id, code, store_name, city, phone, timezone, created_at, updated_at)
VALUES
    (gen_random_uuid(), 'S000', 'Online Store', 'Lisboa', '210000000', 'Europe/Lisbon', now(), now()),
    (gen_random_uuid(), 'S001', 'Lisboa Store', 'Lisboa', '211111111', 'Europe/Lisbon', now(), now()),
    (gen_random_uuid(), 'S002', 'Porto Store', 'Porto', '222222222', 'Europe/Lisbon', now(), now());

--------------------------------------------------------------------------------
-- 3. PRODUCTS (hq.product) - Test products
--------------------------------------------------------------------------------
INSERT INTO hq.product (product_id, sku, product_name, description, global_price, is_active, created_at, updated_at)
VALUES
    (gen_random_uuid(), 'P0001', 'Laptop Dell XPS 13', 'High-performance ultrabook', 1299.99, true, now(), now()),
    (gen_random_uuid(), 'P0002', 'iPhone 15 Pro', 'Latest Apple smartphone', 1199.99, true, now(), now()),
    (gen_random_uuid(), 'P0003', 'Sony WH-1000XM5', 'Noise-cancelling headphones', 349.99, true, now(), now()),
    (gen_random_uuid(), 'P0004', 'Samsung Galaxy Tab S9', 'Android tablet', 799.99, true, now(), now());

--------------------------------------------------------------------------------
-- 4. SAGA LOG (public.sagalog) - SAGA orchestration test data
--------------------------------------------------------------------------------
-- Example: A completed SAGA
INSERT INTO public.sagalog (id, state, orderinfo, created_at)
VALUES
    ('11111111-1111-1111-1111-111111111111', 4, '{"customer":"Maria Silva","total":150.00,"items":[{"sku":"P0001","qty":2}]}', now() - interval '1 day'),
    ('22222222-2222-2222-2222-222222222222', 4, '{"customer":"João Santos","total":299.99,"items":[{"sku":"P0002","qty":1}]}', now() - interval '2 hours'),
    ('33333333-3333-3333-3333-333333333333', 0, '{"customer":"Ana Costa","total":75.50,"items":[{"sku":"P0003","qty":3}]}', now() - interval '30 minutes'); -- ERROR state

