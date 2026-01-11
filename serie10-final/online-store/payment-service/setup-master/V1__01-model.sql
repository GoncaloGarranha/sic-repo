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

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Create schemas
CREATE SCHEMA IF NOT EXISTS payment;
CREATE SCHEMA IF NOT EXISTS privacy;

--------------------------------------------------------------------------------
--- CUSTOMERS (privacy.customers) - Shared customer data
--- Note: This is a replica of customer data for foreign key relationships
--------------------------------------------------------------------------------
DROP TABLE IF EXISTS privacy.customers CASCADE;
CREATE TABLE IF NOT EXISTS privacy.customers (
    customer_id     BIGINT PRIMARY KEY,
    address      TEXT,
    created_at   TIMESTAMPTZ(3) NOT NULL,
    email        TEXT,
    customer_name TEXT,
    nif          TEXT,
    phone        TEXT,
    updated_at   TIMESTAMPTZ(3) NOT NULL
);

--------------------------------------------------------------------------------
--- CREDIT CARD TABLES (LOCAL IN PAYMENT SERVICE)
--------------------------------------------------------------------------------

-- Credit cards linked directly to privacy.customers
DROP TABLE IF EXISTS payment.creditcard CASCADE;
CREATE TABLE payment.creditcard (
    creditcard_id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    customer_id BIGINT NOT NULL REFERENCES privacy.customers(customer_id),
    cardnumber VARCHAR(19) UNIQUE NOT NULL,
    card_type VARCHAR(50) NOT NULL,  -- VISA, MASTERCARD, AMEX, DISCOVER, OTHER
    plafond NUMERIC(10,2) DEFAULT 1000.00 CHECK (plafond >= 0),
    is_active BOOLEAN DEFAULT true,
    created_at TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMPTZ(3) NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT check_card_type CHECK (card_type IN ('VISA', 'MASTERCARD', 'AMEX', 'DISCOVER', 'OTHER'))
);

-- Payment transactions (used by payment-service)
DROP TABLE IF EXISTS payment.payments CASCADE;
CREATE TABLE payment.payments (
    id BIGSERIAL PRIMARY KEY,
    creditcard_id UUID NOT NULL REFERENCES payment.creditcard(creditcard_id),
    amount NUMERIC(10,2) NOT NULL,
    issuer VARCHAR(256) NOT NULL,
    transaction VARCHAR(256) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ
);

--------------------------------------------------------------------------------
--- PERFORMANCE INDEXES
--------------------------------------------------------------------------------

-- Index for fast lookup by customer and credit card
CREATE INDEX idx_creditcard_customer ON payment.creditcard(customer_id);
CREATE INDEX idx_payment_creditcard ON payment.payments(creditcard_id);
CREATE INDEX idx_payment_transaction ON payment.payments(transaction);

