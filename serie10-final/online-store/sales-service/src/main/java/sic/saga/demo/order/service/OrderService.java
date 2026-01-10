package sic.saga.demo.order.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import sic.saga.demo.order.model.ItemList;
import sic.saga.demo.order.model.OrderMessage;
import sic.saga.demo.order.model.SagaLog;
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

import java.math.BigDecimal;
import java.util.*;


@Service
public class OrderService {

    private Logger __logger = LoggerFactory.getLogger(getClass());

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private SagaLogRepository _repo;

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
        RESERVE_STOCK(2),
        PAYMENT(3),
        COMPLETE(4),
        RELEASE_STOCK(5),
        REFUND(6),
        ERROR(0);

        private final int value;
        State(int val) { this.value = val; }
        public int getValue() { return value; }
    }

    public State doSaga(OrderMessage order) {
        SagaLog saga = init(order);
        String transactionId = UUID.randomUUID().toString();

        try {
            saga = nextState(saga, State.START);

            // Step 1: Check stock availability (READ-ONLY, no decrement)
            HttpStatus stockCheckStatus = checkStockAvailability(order, saga);
            if (!stockCheckStatus.is2xxSuccessful()) {
                __logger.warn("[Saga {}] Stock not available for order", saga.getId());
                saga = nextState(saga, State.ERROR);
                return State.ERROR;
            }
            saga = nextState(saga, State.RESERVE_STOCK);
            __logger.info("[Saga {}] Stock confirmed available", saga.getId());

            // Step 2: Process payment
            HttpStatus payStatus = pay(order, transactionId, saga);
            if (!payStatus.is2xxSuccessful()) {
                __logger.warn("[Saga {}] Payment failed, no stock was reserved", saga.getId());
                saga = nextState(saga, State.ERROR);
                return State.ERROR;
            }
            saga = nextState(saga, State.PAYMENT);
            __logger.info("[Saga {}] Payment successful", saga.getId());

            // Step 3: Commit stock (DECREMENT after successful payment)
            HttpStatus commitStatus = commitStock(order, saga);
            if (!commitStatus.is2xxSuccessful()) {
                __logger.error("[Saga {}] Stock commit failed after payment! Initiating refund", saga.getId());
                // Payment succeeded but stock commit failed - MUST refund
                refund(order, transactionId, saga);
                saga = nextState(saga, State.REFUND);
                saga = nextState(saga, State.ERROR);
                return State.ERROR;
            }
            saga = nextState(saga, State.RELEASE_STOCK);
            __logger.info("[Saga {}] Stock committed (decremented) successfully", saga.getId());

            saga = nextState(saga, State.COMPLETE);
            __logger.info("[Saga {}] SAGA completed successfully!", saga.getId());
            return State.COMPLETE;

        } catch (Exception e) {
            __logger.error("[Saga {}] Unexpected error in saga: {}", saga.getId(), e.getMessage());
            compensate(order, saga, transactionId);
            return State.ERROR;
        }
    }



    public SagaLog getSaga(String sagaIdr) {
        return _repo.findById(sagaIdr).orElse(null);
    }

    @Transactional
    public SagaLog init(OrderMessage order) {
        UUID uuid = UUID.randomUUID();
        __logger.info("Initializing saga for order: {} and id: {}", order, uuid);

        String orderJson = order.toString();
        State initialState = State.START;
        SagaLog saga = new SagaLog(uuid.toString(), initialState.getValue(), orderJson);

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
    public void compensate(OrderMessage order, SagaLog saga, String tid) {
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

        // Note: No stock operations needed because:
        // - If payment failed, stock was never decremented
        // - If payment succeeded but stock commit failed, we refund (above)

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
     * Check stock availability without modifying inventory
     * Uses GET endpoint to query stock levels in the online store (S000)
     */
    public HttpStatus checkStockAvailability(OrderMessage order, SagaLog saga) {
        String storeCode = "S000"; // Online store ID
        __logger.info("[Saga {}] Checking stock availability for {} items in store {}",
                saga.getId(), order.getItemLists().size(), storeCode);

        // Check availability for each item in the online store using SKU
        for (ItemList item : order.getItemLists()) {
            String url = stockServiceUrl + stockInventoryStoreProductPath
                    .replace("{storeCode}", storeCode)
                    .replace("{sku}", item.getSku());
            __logger.info("[Saga {}] Checking stock for SKU: {} in store {} at {}",
                    saga.getId(), item.getSku(), storeCode, url);

            HttpStatus status = getJson(url);
            if (!status.is2xxSuccessful()) {
                __logger.warn("[Saga {}] Stock check failed for SKU: {} in store {}",
                        saga.getId(), item.getSku(), storeCode);
                return status;
            }
        }

        __logger.info("[Saga {}] All items have sufficient stock in store {}", saga.getId(), storeCode);
        return HttpStatus.OK;
    }

    /**
     * Commit stock after successful payment - DECREMENTS inventory
     * Uses POST /inventory/decrease endpoint for online store (S000)
     */
    public HttpStatus commitStock(OrderMessage order, SagaLog saga) {
        String storeCode = "S000"; // Online store ID
        String url = stockServiceUrl + stockInventoryDecreasePath;
        __logger.info("[Saga {}] Committing (decrementing) stock for {} items in store {} at {}",
                saga.getId(), order.getItemLists().size(), storeCode, url);

        // Decrease stock for each item in the online store
        for (ItemList item : order.getItemLists()) {
            Map<String, Object> decreaseRequest = mapOf(
                    "storeCode", storeCode,
                    "sku", item.getSku(),
                    "quantity", item.getQuantity()  // positive number = amount to decrease
            );

            __logger.info("[Saga {}] Decreasing stock: {} units of SKU: {} in store {}",
                    saga.getId(), item.getQuantity(), item.getSku(), storeCode);

            HttpStatus status = postJson(url, decreaseRequest);
            if (!status.is2xxSuccessful()) {
                __logger.error("[Saga {}] Failed to decrease stock for SKU: {} in store {}",
                        saga.getId(), item.getSku(), storeCode);
                return status;
            }
        }

        __logger.info("[Saga {}] All stock successfully committed (decremented) in store {}",
                saga.getId(), storeCode);
        return HttpStatus.OK;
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
