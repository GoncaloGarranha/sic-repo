/*
MIT License

Copyright (c) 2025

...
*/
/*package sic.saga.demo.store.service;

import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import sic.saga.demo.store.dto.InventoryDTO;

import java.math.BigDecimal;

@Service
public class StockClient {

    private final RestTemplate restTemplate;

    public StockClient(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }


    public InventoryDTO getStockAtStore(Long storeId, Long productId) {
        return restTemplate.getForObject(
                "http://stock-service/api/stock/{storeId}/{productId}",
                BigDecimal.class,
                storeId,
                productId
        );
    }
}*/
