CREATE EXTENSION IF NOT EXISTS pgcrypto;

CREATE SCHEMA IF NOT EXISTS ref;
CREATE SCHEMA IF NOT EXISTS core;
CREATE SCHEMA IF NOT EXISTS sec;
CREATE SCHEMA IF NOT EXISTS inv;
CREATE SCHEMA IF NOT EXISTS api;

CREATE TABLE ref.store(
                          store_code text PRIMARY KEY,
                          store_name text NOT NULL,
                          city text
);

CREATE TABLE ref.product(
                            product_id integer PRIMARY KEY,
                            sku text UNIQUE NOT NULL,
                            name text NOT NULL,
                            category text,
                            list_price numeric(10,2) NOT NULL,
                            active boolean DEFAULT true
);

CREATE TABLE sec.customer(
                             customer_id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                             name text NOT NULL,
                             email text
);

CREATE TABLE core.sale(
                          sale_id uuid PRIMARY KEY DEFAULT gen_random_uuid(),
                          store_code text REFERENCES ref.store(store_code),
                          sale_ts timestamptz DEFAULT now(),
                          customer_id uuid REFERENCES sec.customer(customer_id),
                          payment_method text,
                          total_net numeric(10,2)
);

CREATE TABLE core.sale_item(
                               sale_id uuid REFERENCES core.sale(sale_id),
                               line_no smallint,
                               product_id integer REFERENCES ref.product(product_id),
                               qty numeric(10,2),
                               net_amount numeric(10,2),
                               PRIMARY KEY (sale_id,line_no)
);

-- View API segura
CREATE OR REPLACE VIEW api.v_store AS SELECT store_code,store_name,city FROM ref.store;
CREATE OR REPLACE VIEW api.v_product AS SELECT * FROM ref.product WHERE active;
CREATE OR REPLACE VIEW api.v_sales AS SELECT sale_id,store_code,sale_ts,payment_method,total_net FROM core.sale;
CREATE OR REPLACE VIEW api.v_sale_items AS SELECT sale_id,line_no,product_id,qty,net_amount FROM core.sale_item;