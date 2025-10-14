-- Clientes com PII na loja
INSERT INTO privacy.customers (customer_id, address, created_at, email, customer_name, nif, phone, updated_at)
VALUES
    ('cccccccc-cccc-cccc-cccc-cccccccccccc', 'Rua C, 789', now(), 'cliente3@email.com', 'Cliente Tres', '123123123', '912312312', now()),
    ('dddddddd-dddd-dddd-dddd-dddddddddddd', 'Rua D, 101', now(), 'cliente4@email.com', 'Cliente Quatro', '321321321', '987987987', now());

-- Inserir uma venda na Store-B
INSERT INTO store.sales (
    sale_id, channel, currency, customer_id, sale_datetime, sale_number, status, store_id,
    total_discount, total_gross, total_net, total_tax, created_at, updated_at
) VALUES (
 gen_random_uuid(), 'loja', 'EUR', 'cccccccc-cccc-cccc-cccc-cccccccccccc', now(), 'S002', 'finalizada',
 'cccccccc-cccc-cccc-cccc-cccccccccccc', 0, 200, 200, 0, now(), now()
);

INSERT INTO store.payments (
    payment_id, amount, method, provider_ref, sale_id, status, created_at, updated_at
) VALUES (
 gen_random_uuid(), 200, 'cash', NULL,
 (SELECT sale_id FROM store.sales WHERE sale_number = 'S002'),
 'pago', now(), now()
);

-- Inserir um item de venda para a venda S002
INSERT INTO store.sale_item (
    sale_item_id, discount_amount, line_total, product_id, quantity, sale_id, tax_rate_pct, unit_price, created_at
) VALUES (
 gen_random_uuid(), 0, 200, '22222222-2222-2222-2222-222222222222', 2,
 (SELECT sale_id FROM store.sales WHERE sale_number = 'S002'), 0, 100, now()
);
