package sic.saga.demo.order.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import sic.saga.demo.order.dto.StockAvailabilityDTO;

import java.math.BigDecimal;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for integrating with the stock-service to query and manage inventory
 * across all physical stores for online sales.
 */
@Service
public class StockIntegrationService {

    private static final Logger logger = LoggerFactory.getLogger(StockIntegrationService.class);

    @Autowired
    private RestTemplate restTemplate;

    @Value("${services.stock.url}")
    private String stockServiceUrl;

    @Value("${services.stock.inventory-product-path:/stock-service/inventory/product}")
    private String inventoryProductPath;

    @Value("${services.stock.inventory-store-product-path:/stock-service/inventory/store}")
    private String inventoryStoreProductPath;

    @Value("${services.stock.inventory-path}")
    private String inventoryUpdatePath;

    @Value("${api.key}")
    private String apiKey;

    /**
     * Get aggregated stock availability for a product across all stores
     */
    public List<StockAvailabilityDTO> getStockAvailability(String sku) {
        try {
            String url = stockServiceUrl + inventoryProductPath + "/" + sku;
            logger.info("Fetching stock availability for SKU {} from {}", sku, url);

            HttpHeaders headers = new HttpHeaders();
            headers.set("x-API-Key", apiKey);
            HttpEntity<?> entity = new HttpEntity<>(headers);

            ResponseEntity<List<Map<String, Object>>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    new ParameterizedTypeReference<List<Map<String, Object>>>() {}
            );

            if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                return response.getBody().stream()
                        .map(this::mapToStockAvailability)
                        .filter(stock -> stock.getAvailableQuantity().compareTo(BigDecimal.ZERO) > 0)
                        .collect(Collectors.toList());
            }

            return Collections.emptyList();
        } catch (Exception e) {
            logger.error("Error fetching stock availability for SKU {}: {}", sku, e.getMessage());
            throw new StockServiceUnavailableException(
                    "Failed to fetch stock availability from stock-service for SKU: " + sku, e);
        }
    }

    /**
     * Find the best store to fulfill an order based on stock availability
     * This can be enhanced with business rules like proximity, stock levels, etc.
     */
    public String findBestStoreForOrder(Map<String, Integer> itemsRequested) {
        Map<String, Integer> storeScores = new HashMap<>();

        for (Map.Entry<String, Integer> entry : itemsRequested.entrySet()) {
            String sku = entry.getKey();
            int requiredQty = entry.getValue();

            List<StockAvailabilityDTO> stockList = getStockAvailability(sku);

            for (StockAvailabilityDTO stock : stockList) {
                if (stock.getAvailableQuantity().intValue() >= requiredQty) {
                    storeScores.put(stock.getStoreCode(),
                            storeScores.getOrDefault(stock.getStoreCode(), 0) + 1);
                }
            }
        }

        // Find store that can fulfill all items
        return storeScores.entrySet().stream()
                .filter(e -> e.getValue() == itemsRequested.size())
                .max(Map.Entry.comparingByValue())
                .map(Map.Entry::getKey)
                .orElse(null);
    }

    /**
     * Check if a store has sufficient stock for all items
     */
    public boolean hasStockInStore(String storeCode, Map<String, Integer> items) {
        for (Map.Entry<String, Integer> entry : items.entrySet()) {
            try {
                String url = stockServiceUrl + inventoryStoreProductPath + "/" + storeCode + "/product/" + entry.getKey();

                HttpHeaders headers = new HttpHeaders();
                headers.set("x-API-Key", apiKey);
                HttpEntity<?> entity = new HttpEntity<>(headers);

                ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                        url,
                        HttpMethod.GET,
                        entity,
                        new ParameterizedTypeReference<Map<String, Object>>() {}
                );

                if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
                    Map<String, Object> stockData = response.getBody();
                    BigDecimal available = new BigDecimal(stockData.get("qtyOnHand").toString());

                    if (available.compareTo(BigDecimal.valueOf(entry.getValue())) < 0) {
                        return false;
                    }
                } else {
                    return false;
                }
            } catch (Exception e) {
                logger.error("Error checking stock for SKU {} in store {}: {}", entry.getKey(), storeCode, e.getMessage());
                return false;
            }
        }
        return true;
    }

    /**
     * Get total available stock for a SKU across all stores
     */
    public int getTotalAvailableStock(String sku) {
        List<StockAvailabilityDTO> stockList = getStockAvailability(sku);
        return stockList.stream()
                .map(StockAvailabilityDTO::getAvailableQuantity)
                .map(BigDecimal::intValue)
                .reduce(0, Integer::sum);
    }

    private StockAvailabilityDTO mapToStockAvailability(Map<String, Object> data) {
        try {
            // Parse the nested structure from stock-service response
            Map<String, Object> id = (Map<String, Object>) data.get("id");
            String storeCode = getStoreCodeFromId(id);
            String sku = getSkuFromId(id);
            BigDecimal qty = new BigDecimal(data.get("qtyOnHand").toString());

            return new StockAvailabilityDTO(sku, storeCode, qty);
        } catch (Exception e) {
            logger.error("Error mapping stock data: {}", e.getMessage());
            return new StockAvailabilityDTO("", "", BigDecimal.ZERO);
        }
    }

    private String getStoreCodeFromId(Map<String, Object> id) {
        // This would need to be adjusted based on actual stock-service response structure
        // For now, assuming we need to lookup store by ID
        Object storeId = id.get("storeId");
        return "ST-" + String.format("%03d", ((Number) storeId).intValue());
    }

    private String getSkuFromId(Map<String, Object> id) {
        // Similar to getStoreCodeFromId, adjust based on actual response
        Object productId = id.get("productId");
        return "SKU-" + productId;  // Placeholder
    }
}

