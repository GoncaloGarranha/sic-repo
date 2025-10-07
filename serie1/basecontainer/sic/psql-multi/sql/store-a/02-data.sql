INSERT INTO ref.store VALUES ('A','Loja A','Lisboa');

INSERT INTO ref.product VALUES
    (1,'SKU1','Bola','Desporto',19.90,true),
    (2,'SKU2','T-shirt','Têxtil',14.50,true),
    (3,'SKU3','Garrafa','Acessórios',9.90,true);

INSERT INTO sec.customer (name,email) VALUES
  ('Ana Silva','ana@example.com'),
  ('Bruno Costa','bruno@example.com');

INSERT INTO core.sale (store_code,customer_id,payment_method,total_net)
SELECT 'A', customer_id,'CARD',39.80 FROM sec.customer WHERE name='Ana Silva'
UNION ALL
SELECT 'A', customer_id,'MBWAY',24.40 FROM sec.customer WHERE name='Bruno Costa';

INSERT INTO core.sale_item
SELECT sale_id,1,1,2,39.80 FROM core.sale WHERE payment_method='CARD'
UNION ALL
SELECT sale_id,1,2,1,14.50 FROM core.sale WHERE payment_method='MBWAY'
UNION ALL
SELECT sale_id,2,3,1,9.90 FROM core.sale WHERE payment_method='MBWAY';
