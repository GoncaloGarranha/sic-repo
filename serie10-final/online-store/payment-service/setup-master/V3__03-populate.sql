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
--- TEST DATA FOR PAYMENT SERVICE
--------------------------------------------------------------------------------

-- 1. CUSTOMERS (privacy.customers) - Replica for FK relationships
--------------------------------------------------------------------------------
INSERT INTO privacy.customers (customer_id, address, created_at, email, customer_name, nif, phone, updated_at)
VALUES
    (1, 'Rua da Liberdade, 123, Lisboa', now(), 'maria.silva@email.com', 'Maria Silva', '123456789', '912345678', now()),
    (2, 'Avenida da República, 456, Porto', now(), 'joao.santos@email.com', 'João Santos', '987654321', '923456789', now()),
    (3, 'Rua do Comércio, 789, Braga', now(), 'ana.costa@email.com', 'Ana Costa', '456789123', '934567890', now()),
    (4, 'Praça da Alegria, 321, Faro', now(), 'pedro.alves@email.com', 'Pedro Alves', '789123456', '945678901', now())
ON CONFLICT (customer_id) DO NOTHING;

--------------------------------------------------------------------------------
-- 2. CREDIT CARDS (payment.creditcard) - Local payment data
--------------------------------------------------------------------------------
INSERT INTO payment.creditcard (customer_id, cardnumber, card_type, plafond, is_active, created_at, updated_at)
VALUES
    -- Maria Silva's cards
    (1, '4111111111111111', 'VISA', 5000.00, true, now(), now()),
    (1, '4222222222222222', 'VISA', 3000.00, false, now(), now()), -- Inactive old card

    -- João Santos's cards
    (2, '5555555555554444', 'MASTERCARD', 8000.00, true, now(), now()),

    -- Ana Costa's cards
    (3, '378282246310005', 'AMEX', 10000.00, true, now(), now()),
    (3, '4012888888881881', 'VISA', 2000.00, true, now(), now()),

    -- Pedro Alves's cards
    (4, '6011111111111117', 'DISCOVER', 4000.00, true, now(), now())
ON CONFLICT DO NOTHING;

