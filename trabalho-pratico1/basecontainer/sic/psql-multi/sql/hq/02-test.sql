--Lojas agregadas
SELECT * FROM hq_model.store ORDER BY store_code;

-- Total de vendas (número de registos por loja)
SELECT store_code, COUNT(*) AS vendas
FROM hq_model.sale
GROUP BY store_code
ORDER BY store_code;

-- Totais financeiros por loja
SELECT store_code, SUM(net_amount) AS total
FROM hq_model.sale_detail
GROUP BY store_code
ORDER BY store_code;

-- Totais por data e loja (análise temporal)
SELECT sale_date, store_code, SUM(net_amount) AS total
FROM hq_model.sale_detail
GROUP BY sale_date, store_code
ORDER BY sale_date, store_code;
