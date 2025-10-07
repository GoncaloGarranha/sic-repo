INSERT INTO ref.store VALUES ('B','Loja B','Porto');

INSERT INTO ref.product VALUES
    (1,'SKU1','Bola','Desporto',19.90,true),
    (2,'SKU2','T-shirt','Têxtil',14.50,true),
    (4,'SKU4','Calças','Têxtil',29.90,true);

INSERT INTO sec.customer (name,email) VALUES
  ('Carla Melo','carla@example.com'),
  ('Diogo Reis','diogo@example.com');

INSERT INTO core.sale (store_code,customer_id,payment_method,total_net)
SELECT 'B', customer_id,'CASH',29.90 FROM sec.customer WHERE name='Carla Melo'
UNION ALL
SELECT 'B', customer_id,'CARD',34.40 FROM sec.customer WHERE name='Diogo Reis';

INSERT INTO core.sale_item
SELECT sale_id,1,4,1,29.90 FROM core.sale WHERE payment_method='CASH'
UNION ALL
SELECT sale_id,1,1,1,19.90 FROM core.sale WHERE payment_method='CARD'
UNION ALL
SELECT sale_id,2,2,1,14.50 FROM core.sale WHERE payment_method='CARD';
