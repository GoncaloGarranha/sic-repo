--------------------------------------------------------------------------------
--- TEST DATA FOR LOCAL TABLES (NOT SUBSCRIBERS)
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
-- 2. CREDIT CARDS (payment.creditcard) - Local payment data
--------------------------------------------------------------------------------
INSERT INTO payment.creditcard (creditcard_id, customer_id, cardnumber, card_type, plafond, is_active, created_at, updated_at)
VALUES
    -- Maria Silva's cards
    (gen_random_uuid(), 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '4111111111111111', 'VISA', 5000.00, true, now(), now()),
    (gen_random_uuid(), 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', '4222222222222222', 'VISA', 3000.00, false, now(), now()), -- Inactive old card

    -- João Santos's cards
    (gen_random_uuid(), 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', '5555555555554444', 'MASTERCARD', 8000.00, true, now(), now()),

    -- Ana Costa's cards
    (gen_random_uuid(), 'cccccccc-cccc-cccc-cccc-cccccccccccc', '378282246310005', 'AMEX', 10000.00, true, now(), now()),
    (gen_random_uuid(), 'cccccccc-cccc-cccc-cccc-cccccccccccc', '4012888888881881', 'VISA', 2000.00, true, now(), now()),

    -- Pedro Alves's cards
    (gen_random_uuid(), 'dddddddd-dddd-dddd-dddd-dddddddddddd', '6011111111111117', 'DISCOVER', 4000.00, true, now(), now());

--------------------------------------------------------------------------------
-- 3. SAGA LOG (public.sagalog) - SAGA orchestration test data
--------------------------------------------------------------------------------
-- Example: A completed SAGA
INSERT INTO public.sagalog (id, state, orderinfo, created_at)
VALUES
    ('11111111-1111-1111-1111-111111111111', 4, '{"customer":"Maria Silva","total":150.00,"items":[{"sku":"SKU-001","qty":2}]}', now() - interval '1 day'),
    ('22222222-2222-2222-2222-222222222222', 4, '{"customer":"João Santos","total":299.99,"items":[{"sku":"SKU-002","qty":1}]}', now() - interval '2 hours'),
    ('33333333-3333-3333-3333-333333333333', 0, '{"customer":"Ana Costa","total":75.50,"items":[{"sku":"SKU-003","qty":3}]}', now() - interval '30 minutes'); -- ERROR state
