-- Clientes com PII na loja
INSERT INTO privacy.customers (customer_id, address, created_at, email, customer_name, nif, phone, updated_at)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 'Rua A, 123', now(), 'cliente1@email.com', 'Cliente Um', '123456789', '912345678', now()),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb', 'Rua B, 456', now(), 'cliente2@email.com', 'Cliente Dois', '987654321', '987654321', now());

-- Inserir uma venda na Store-A
INSERT INTO store.sales (
    sale_id, channel, currency, customer_id, sale_datetime, sale_number, status, store_id,
    total_discount, total_gross, total_net, total_tax, created_at, updated_at
) VALUES (
 gen_random_uuid(), 'loja', 'EUR', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', now(), 'S001', 'finalizada',
 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa', 0, 100, 100, 0, now(), now()
);

INSERT INTO store.payments (
    payment_id, amount, method, provider_ref, sale_id, status, created_at, updated_at
) VALUES (
 gen_random_uuid(), 100, 'cash', NULL,
 (SELECT sale_id FROM store.sales WHERE sale_number = 'S001'),
 'pago', now(), now()
);


-- Inserir um item de venda para a venda S001
INSERT INTO store.sale_item (
    sale_item_id, discount_amount, line_total, product_id, quantity, sale_id, tax_rate_pct, unit_price, created_at
) VALUES (
 gen_random_uuid(), 0, 100, '11111111-1111-1111-1111-111111111111', 1,
 (SELECT sale_id FROM store.sales WHERE sale_number = 'S001'), 0, 100, now()
);