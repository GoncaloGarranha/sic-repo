CREATE EXTENSION IF NOT EXISTS postgres_fdw;


CREATE SCHEMA IF NOT EXISTS hq_model;

CREATE TABLE hq.product (
                product_id UUID PRIMARY KEY DEFAULT ,
                store_id INT,
                sku TEXT UNIQUE NOT NULL,
                product_name TEXT NOT NULL,
                description TEXT,
                global_price NUMERIC(10,2) NOT NULL,
                store_price NUMERIC(10,2),
                is_active BOOLEAN DEFAULT TRUE,
                created_at TIMESTAMPTZ DEFAULT now(),
                updated_at TIMESTAMPTZ DEFAULT now()
);


CREATE PUBLICATION pub_product FOR TABLE hq.product;

CREATE TABLE hq.customers (LIKE privacy.customers INCLUDING ALL);

ALTER TABLE hq.customers
    DROP COLUMN email,
    DROP COLUMN customer_name,
    DROP COLUMN phone;

-- CRIAR O SUB PARA AMBAS AS LOJAS

CREATE TABLE hq.sale (LIKE sales.sale INCLUDING ALL)

-- CRIAR O SUB PARA AMBAS AS LOJAS

CREATE TABLE hq

