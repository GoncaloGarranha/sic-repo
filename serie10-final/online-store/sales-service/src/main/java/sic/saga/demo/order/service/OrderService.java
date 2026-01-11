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
package sic.saga.demo.order.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import sic.saga.demo.order.dto.InventoryDTO;
import sic.saga.demo.order.dto.ProductInventoryResponseDTO;
import sic.saga.demo.order.entity.Product;
import sic.saga.demo.order.entity.SaleStatus;
import sic.saga.demo.order.entity.Sale;
import sic.saga.demo.order.entity.Store;
import sic.saga.demo.order.entity.StorePriceOverride;
import sic.saga.demo.order.model.ItemList;
import sic.saga.demo.order.model.OrderMessage;
import sic.saga.demo.order.model.SagaLog;
import sic.saga.demo.order.repository.ProductRepository;
import sic.saga.demo.order.repository.StoreRepository;
import sic.saga.demo.order.repository.SagaLogRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import sic.saga.demo.order.repository.StorePriceOverrideRepository;

import java.math.BigDecimal;
import java.util.*;


@Service
public class OrderService {

    private Logger __logger = LoggerFactory.getLogger(getClass());

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private SagaLogRepository _repo;

    @Autowired
    private SalesService salesService;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private StoreRepository storeRepository;

    @Autowired
    private StorePriceOverrideRepository storePriceOverrideRepository;

    // Stock Service Configuration
    @Value("${services.stock.url}")
    private String stockServiceUrl;

    @Value("${services.stock.inventory-store-product-path}")
    private String stockInventoryStoreProductPath;

    @Value("${services.stock.inventory-decrease-path}")
    private String stockInventoryDecreasePath;

    // Payment Service Configuration
    @Value("${services.payment.url}")
    private String paymentServiceUrl;

    @Value("${services.payment.pay-path}")
    private String paymentPayPath;

    @Value("${services.payment.refund-path}")
    private String paymentRefundPath;

    // API Key
    @Value("${api.key}")
    private String apiKey;

    private Map<String, Object> mapOf(Object... keyValues) {
        Map<String, Object> map = new HashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            map.put((String) keyValues[i], keyValues[i + 1]);
        }
        return map;
    }


    public enum State {
        START(1),
        RESERVE_STOCK(2),      // Reserve stock (mark as reserved, don't decrement yet)
        PAYMENT(3),            // Process payment
        DECREASE_STOCK(4),     // Decrease stock after payment success
        COMPLETE(5),           // SAGA completed successfully
        RELEASE_STOCK(6),      // Release reserved stock (compensation)
        REFUND(7),             // Refund payment (compensation)
        ERROR(0);              // SAGA failed

        private final int value;
        State(int val) { this.value = val; }
        public int getValue() { return value; }
    }

    public State doSaga(OrderMessage order) {
        SagaLog saga = init(order);
        String transactionId = UUID.randomUUID().toString();
        String storeId = order.getStoreId();

        try {
            saga = nextState(saga, State.START);
            __logger.info("Starting SAGA with ID: " + saga.getId());

            if (!executeStockReservation(order, storeId, saga)) {
                return State.ERROR;
            }

            __logger.info("Stock reserved, proceeding to payment...");

            if (!executePayment(order, storeId, transactionId, saga)) {
                return State.ERROR;
            }
            __logger.info("Payment successful, proceeding to decrease stock...");
            if (!executeStockDecrease(order, storeId, transactionId, saga)) {
                return State.ERROR;
            }
            __logger.info("Stock decreased successfully.");
            return completeSuccessfully(saga, order, transactionId);

        } catch (Exception e) {
            return handleSagaException(order, saga, transactionId, storeId, e);
        }
    }

    /**
     * Execute stock reservation step
     * @return true if successful, false if failed
     */
    private boolean executeStockReservation(OrderMessage order, String storeId, SagaLog saga) {
        HttpStatus reserveStatus = reserveStock(order, storeId, saga);
        if (!reserveStatus.is2xxSuccessful()) {
            __logger.warn("[Saga {}] Stock reservation failed for store {}", saga.getId(), storeId);
            nextState(saga, State.ERROR);
            return false;
        }
        nextState(saga, State.RESERVE_STOCK);
        __logger.info("[Saga {}] Stock reserved in store {}", saga.getId(), storeId);
        return true;
    }

    /**
     * Execute payment step with compensation if needed
     * @return true if successful, false if failed
     */
    private boolean executePayment(OrderMessage order, String storeId, String transactionId, SagaLog saga) {
        HttpStatus payStatus = pay(order, transactionId, saga);
        if (!payStatus.is2xxSuccessful()) {
            __logger.warn("[Saga {}] Payment failed, releasing reserved stock", saga.getId());
            compensateAfterPaymentFailure(order, storeId, saga);
            return false;
        }
        nextState(saga, State.PAYMENT);
        __logger.info("[Saga {}] Payment successful", saga.getId());
        return true;
    }

    /**
     * Execute stock decrease step with compensation if needed
     * @return true if successful, false if failed
     */
    private boolean executeStockDecrease(OrderMessage order, String storeId, String transactionId, SagaLog saga) {
        HttpStatus decreaseStatus = decreaseStock(order, storeId, saga);
        if (!decreaseStatus.is2xxSuccessful()) {
            __logger.error("[Saga {}] Stock decrease failed after payment! Initiating refund", saga.getId());
            compensateAfterDecreaseFailure(order, storeId, transactionId, saga);
            return false;
        }
        nextState(saga, State.DECREASE_STOCK);
        __logger.info("[Saga {}] Stock decreased successfully in store {}", saga.getId(), storeId);
        return true;
    }

    /**
     * Compensate after payment failure - only release stock
     */
    private void compensateAfterPaymentFailure(OrderMessage order, String storeId, SagaLog saga) {
        releaseStock(order, storeId, saga);
        nextState(saga, State.RELEASE_STOCK);
        nextState(saga, State.ERROR);
    }

    /**
     * Compensate after stock decrease failure - refund payment and release stock
     */
    private void compensateAfterDecreaseFailure(OrderMessage order, String storeId, String transactionId, SagaLog saga) {
        refund(order, transactionId, saga);
        nextState(saga, State.REFUND);
        releaseStock(order, storeId, saga);
        nextState(saga, State.RELEASE_STOCK);
        nextState(saga, State.ERROR);
    }

    /**
     * Complete saga successfully and create the Sale
     */
    private State completeSuccessfully(SagaLog saga, OrderMessage order, String transactionId) {
        nextState(saga, State.COMPLETE);
        __logger.info("[Saga {}] SAGA completed successfully!", saga.getId());
        
        // Create Sale entity
        Sale sale = new Sale();
        sale.setCustomerName(order.getCustomerName());
        __logger.info("Customer Name: {}", order.getCustomerName());
        sale.setCustomerEmail(order.getCustomerEmail());
        __logger.info("Customer Email: {}", order.getCustomerEmail());
        sale.setPaymentTransactionId(transactionId);
        __logger.info("Payment Transaction ID: {}", transactionId);
        sale.setStatus(SaleStatus.COMPLETED);
        __logger.info("Sale Status: {}", SaleStatus.COMPLETED);
        sale.setTotalAmount(getTotal(order));
        __logger.info("Total Amount: {}", getTotal(order));
        sale.setCreatedAt(java.time.ZonedDateTime.now());
        __logger.info("Sale created at: {}", java.time.ZonedDateTime.now());
        sale.setUpdatedAt(java.time.ZonedDateTime.now());
        __logger.info("Sale updated at: {}", java.time.ZonedDateTime.now());
        
        salesService.createSale(sale);
        __logger.info("[Saga {}] Sale created successfully", saga.getId());
        
        return State.COMPLETE;
    }

    /**
     * Handle unexpected exception during saga execution
     */
    private State handleSagaException(OrderMessage order, SagaLog saga, String transactionId, String storeId, Exception e) {
        __logger.error("[Saga {}] Unexpected error in saga: {}", saga.getId(), e.getMessage());
        compensate(order, saga, transactionId, storeId);
        return State.ERROR;
    }

    public SagaLog getSaga(Long sagaId) {
        return _repo.findById(sagaId).orElse(null);
    }

    @Transactional
    public SagaLog init(OrderMessage order) {
        __logger.info("Initializing saga for order: {}", order);

        String orderJson = order.toString();
        State initialState = State.START;
        SagaLog saga = new SagaLog(initialState.getValue(), orderJson);

        _repo.saveAndFlush(saga);
        return saga;
    }

    @Transactional
    public SagaLog nextState(SagaLog saga, State next) {
        saga.setState(next.getValue());
        _repo.saveAndFlush(saga);
        __logger.info("[Saga {}] Transitioned to state {}", saga.getId(), next);
        return saga;
    }

    @Transactional
    public void compensate(OrderMessage order, SagaLog saga, String tid, String storeId) {
        __logger.warn("[Saga {}] Compensating saga for order", saga.getId());

        // Check current state to determine what needs compensation
        int currentState = saga.getState();

        // If payment was successful (state >= PAYMENT), we need to refund
        if (currentState >= State.PAYMENT.getValue()) {
            __logger.info("[Saga {}] Payment was made, issuing refund", saga.getId());
            refund(order, tid, saga);
            saga = nextState(saga, State.REFUND);
        } else {
            __logger.info("[Saga {}] Payment was not made, no refund needed", saga.getId());
        }

        // If stock was reserved (state >= RESERVE_STOCK), release it
        if (currentState >= State.RESERVE_STOCK.getValue() && currentState < State.DECREASE_STOCK.getValue()) {
            __logger.info("[Saga {}] Stock was reserved, releasing it", saga.getId());
            releaseStock(order, storeId, saga);
            saga = nextState(saga, State.RELEASE_STOCK);
        }

        saga = nextState(saga, State.ERROR);
    }

    private HttpStatus postJson(String url, Object body) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("x-API-Key", apiKey);
            HttpEntity<Object> entity = new HttpEntity<>(body, headers);

            ResponseEntity<String> response = restTemplate.postForEntity(url, entity, String.class);
            return response.getStatusCode();
        } catch (Exception e) {
            __logger.error("Error calling {} with body {}: {}", url, body, e.getMessage());
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }

    private HttpStatus getJson(String url) {
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.set("x-API-Key", apiKey);
            HttpEntity<Void> entity = new HttpEntity<>(headers);

            ResponseEntity<String> response = restTemplate.exchange(url, org.springframework.http.HttpMethod.GET, entity, String.class);
            __logger.debug("GET {} returned: {}", url, response.getStatusCode());
            return response.getStatusCode();
        } catch (Exception e) {
            __logger.error("Error calling GET {}: {}", url, e.getMessage());
            return HttpStatus.INTERNAL_SERVER_ERROR;
        }
    }

    /**
     * Get product inventory across all stores with price (local_price if available, otherwise global_price)
     * For online store (S000), checks hq.store_price_override first, then falls back to hq.product.global_price
     * Also calls stock service endpoint: GET /stock-service/inventory/product/{sku}
     */
    public ProductInventoryResponseDTO getProductInventory(String sku) {
        try {
            Product product = fetchProduct(sku);
            if (product == null) {
                return null;
            }

            BigDecimal finalPrice = resolvePriceForOnlineStore(product, sku);
            List<InventoryDTO> inventoryList = fetchInventoryFromStockService(sku);

            return buildProductInventoryResponse(product, finalPrice, inventoryList);
        } catch (Exception e) {
            __logger.error("Error getting inventory for SKU {}: {}", sku, e.getMessage());
            return null;
        }
    }

    /**
     * Fetch product from database
     */
    private Product fetchProduct(String sku) {
        Optional<Product> productOpt = productRepository.findBySku(sku);
        if (!productOpt.isPresent()) {
            __logger.warn("Product not found in database for SKU: {}", sku);
            return null;
        }
        return productOpt.get();
    }

    /**
     * Resolve price for online store (S000)
     * Checks for local_price override, falls back to global_price
     */
    private BigDecimal resolvePriceForOnlineStore(Product product, String sku) {
        BigDecimal finalPrice = product.getGlobalPrice();

        Optional<Store> storeOpt = storeRepository.findByCode("S000");
        if (!storeOpt.isPresent()) {
            __logger.warn("Online store S000 not found, using global_price {} for SKU {}", finalPrice, sku);
            return finalPrice;
        }

        Long storeId = storeOpt.get().getStoreId();
        __logger.debug("Found online store with ID: {}", storeId);

        Optional<StorePriceOverride> priceOverrideOpt = storePriceOverrideRepository
                .findByStoreIdAndProductId(storeId, product.getId());

        if (priceOverrideOpt.isPresent()) {
            finalPrice = priceOverrideOpt.get().getLocalPrice();
            __logger.info("Using local_price {} for SKU {} in store S000 (overrides global_price {})",
                    finalPrice, sku, product.getGlobalPrice());
        } else {
            __logger.info("No price override found for SKU {} in store S000, using global_price {}",
                    sku, finalPrice);
        }

        return finalPrice;
    }

    /**
     * Fetch inventory from stock service
     */
    private List<InventoryDTO> fetchInventoryFromStockService(String sku) {
        String url = stockServiceUrl + "/inventory/product/" + sku;
        __logger.info("Fetching inventory for SKU: {} from {}", sku, url);

        HttpHeaders headers = new HttpHeaders();
        headers.set("x-API-Key", apiKey);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        ResponseEntity<List> response = restTemplate.exchange(url, org.springframework.http.HttpMethod.GET, entity, List.class);

        List<InventoryDTO> inventoryList = new ArrayList<>();
        if (response.getStatusCode().is2xxSuccessful() && response.getBody() != null) {
            List<Map<String, Object>> rawList = (List<Map<String, Object>>) response.getBody();
            inventoryList = rawList.stream()
                    .map(this::mapToInventoryDTO)
                    .collect(java.util.stream.Collectors.toList());
        }
        return inventoryList;
    }

    /**
     * Build the final product inventory response
     */
    private ProductInventoryResponseDTO buildProductInventoryResponse(Product product, BigDecimal finalPrice, List<InventoryDTO> inventoryList) {
        return new ProductInventoryResponseDTO(
                product.getSku(),
                product.getName(),
                finalPrice,
                inventoryList
        );
    }

    private InventoryDTO mapToInventoryDTO(Map<String, Object> map) {
        return new InventoryDTO(
                (String) map.get("storeCode"),
                (String) map.get("storeAddress"),
                (String) map.get("productSku"),
                new BigDecimal(map.get("qtyOnHand").toString()),
                new BigDecimal(map.get("safetyStock").toString())
        );
    }

    /**
     * Reserve stock - marks stock as reserved but doesn't decrement yet
     * Checks availability using the store-specific endpoint
     */
    public HttpStatus reserveStock(OrderMessage order, String storeId, SagaLog saga) {
        __logger.info("[Saga {}] Reserving stock for {} items in store {}",
                saga.getId(), order.getItemLists().size(), storeId);

        // Check availability for each item in the specified store
        for (ItemList item : order.getItemLists()) {
            String url = buildStockCheckUrl(storeId, item.getSku());
            __logger.info("[Saga {}] Checking stock for SKU: {} in store {} at {}",
                    saga.getId(), item.getSku(), storeId, url);

            HttpStatus status = getJson(url);
            if (!status.is2xxSuccessful()) {
                __logger.warn("[Saga {}] Stock check failed for SKU: {} in store {}",
                        saga.getId(), item.getSku(), storeId);
                return status;
            }
        }

        __logger.info("[Saga {}] All items available in store {}", saga.getId(), storeId);
        return HttpStatus.OK;
    }

    /**
     * Decrease stock after successful payment
     * Uses POST /stock-service/inventory/decrease endpoint
     */
    public HttpStatus decreaseStock(OrderMessage order, String storeId, SagaLog saga) {
        String url = buildStockDecreaseUrl();
        __logger.info("[Saga {}] Decreasing stock for {} items in store {} at {}",
                saga.getId(), order.getItemLists().size(), storeId, url);

        // Decrease stock for each item
        for (ItemList item : order.getItemLists()) {
            Map<String, Object> decreaseRequest = mapOf(
                    "storeCode", storeId,
                    "sku", item.getSku(),
                    "quantity", item.getQuantity()
            );

            __logger.info("[Saga {}] Decreasing stock: {} units of SKU: {} in store {}",
                    saga.getId(), item.getQuantity(), item.getSku(), storeId);

            HttpStatus status = postJson(url, decreaseRequest);
            if (!status.is2xxSuccessful()) {
                __logger.error("[Saga {}] Failed to decrease stock for SKU: {} in store {}",
                        saga.getId(), item.getSku(), storeId);
                return status;
            }
        }

        __logger.info("[Saga {}] All stock successfully decreased in store {}", saga.getId(), storeId);
        return HttpStatus.OK;
    }

    /**
     * Release reserved stock (compensation)
     * For now, we just log it since we're not actually reserving in the first step
     */
    public HttpStatus releaseStock(OrderMessage order, String storeId, SagaLog saga) {
        __logger.info("[Saga {}] Releasing reserved stock for {} items in store {}",
                saga.getId(), order.getItemLists().size(), storeId);
        // In a full implementation with actual reservations, we'd call an API here
        return HttpStatus.OK;
    }

    /**
     * Build URL by replacing placeholders with actual values
     */
    private String buildUrl(String baseUrl, String path, Map<String, String> replacements) {
        String url = baseUrl + path;
        for (Map.Entry<String, String> entry : replacements.entrySet()) {
            url = url.replace("{" + entry.getKey() + "}", entry.getValue());
        }
        return url;
    }

    /**
     * Build stock service URL for checking availability
     */
    private String buildStockCheckUrl(String storeCode, String sku) {
        return buildUrl(stockServiceUrl, stockInventoryStoreProductPath,
                new HashMap<String, String>() {{
                    put("storeCode", storeCode);
                    put("sku", sku);
                }});
    }

    /**
     * Build stock service URL for decreasing stock
     */
    private String buildStockDecreaseUrl() {
        return stockServiceUrl + stockInventoryDecreasePath;
    }

    private BigDecimal getTotal(OrderMessage order) {
        return order.getItemLists().stream()
                .map(i -> BigDecimal.valueOf(i.getQuantity()).multiply(BigDecimal.valueOf(i.getUnitPrice())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public HttpStatus pay(OrderMessage order, String tid, SagaLog saga) {
        String url = paymentServiceUrl + paymentPayPath;
        Map<String, Object> payment = buildPaymentRequest(order, tid);
        __logger.info("[Saga {}] Processing payment of {} at {}", saga.getId(), getTotal(order), url);
        return postJson(url, payment);
    }

    public HttpStatus refund(OrderMessage order, String tid, SagaLog saga) {
        String url = paymentServiceUrl + paymentRefundPath;
        Map<String, Object> refund = buildPaymentRequest(order, tid);
        __logger.info("[Saga {}] Refunding payment of {} at {}", saga.getId(), getTotal(order), url);
        return postJson(url, refund);
    }

    /**
     * Build payment request body (used for both pay and refund)
     */
    private Map<String, Object> buildPaymentRequest(OrderMessage order, String transactionId) {
        return mapOf(
                "cardNumber", order.getCardid(),
                "amount", getTotal(order),
                "issuer", order.getIssuer(),
                "transaction", transactionId
        );
    }
}
