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

import static java.lang.Thread.sleep;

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

    @Value("${services.stock.inventory-path}")
    private String stockInventoryPath;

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

            HttpStatus stockStatus = reserveStock(order, saga);
            if (!stockStatus.is2xxSuccessful()) {
                saga = nextState(saga, State.ERROR);
                return State.ERROR;
            }
            saga = nextState(saga, State.RESERVE_STOCK);

            HttpStatus payStatus = pay(order, transactionId, saga);
            if (!payStatus.is2xxSuccessful()) {
                releaseStock(order, saga);
                saga = nextState(saga, State.RELEASE_STOCK);
                saga = nextState(saga, State.ERROR);
                return State.ERROR;
            }
            saga = nextState(saga, State.PAYMENT);

            saga = nextState(saga, State.COMPLETE);
            __logger.info("Saga completed successfully!");
            return State.COMPLETE;

        } catch (Exception e) {
            __logger.error("Unexpected error in saga: {}", e.getMessage());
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
        saga = compensatePayment(order, saga, tid);
        saga = compensateStock(order, saga);
        saga = nextState(saga, State.ERROR);
    }

    private SagaLog compensatePayment(OrderMessage order, SagaLog saga, String tid) {
        refund(order, tid, saga);
        return nextState(saga, State.REFUND);
    }

    private SagaLog compensateStock(OrderMessage order, SagaLog saga) {
        releaseStock(order, saga);
        return nextState(saga, State.RELEASE_STOCK);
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

    public HttpStatus reserveStock(OrderMessage order, SagaLog saga) {
        String url = stockServiceUrl + stockInventoryPath;
        List<Map<String,Object>> stockMovements = new ArrayList<>();
        for(ItemList item : order.getItemLists()) {
            stockMovements.add(mapOf(
                    "sku", item.getSku(),
                    "storeCode", "ST-001",
                    "quantity", -item.getQuantity() // negative = reserve
            ));
        }
        __logger.info("[Saga {}] Reserving stock for {} items at {}", saga.getId(), stockMovements.size(), url);
        return postJson(url, stockMovements);
    }

    public HttpStatus reserveStockInStore(OrderMessage order, String storeCode, SagaLog saga) {
        String url = stockServiceUrl + stockInventoryPath;
        List<Map<String,Object>> stockMovements = new ArrayList<>();
        for(ItemList item : order.getItemLists()) {
            stockMovements.add(mapOf(
                    "sku", item.getSku(),
                    "storeCode", storeCode,
                    "quantity", -item.getQuantity() // negative = reserve
            ));
        }
        __logger.info("[Saga {}] Reserving stock for {} items in store {} at {}",
                saga.getId(), stockMovements.size(), storeCode, url);
        return postJson(url, stockMovements);
    }

    public HttpStatus releaseStock(OrderMessage order, SagaLog saga) {
        String url = stockServiceUrl + stockInventoryPath;
        List<Map<String,Object>> stockMovements = new ArrayList<>();
        for(ItemList item : order.getItemLists()) {
            stockMovements.add(mapOf(
                    "sku", item.getSku(),
                    "storeCode", "ST-001",
                    "quantity", item.getQuantity() // positive = release
            ));
        }
        __logger.info("[Saga {}] Releasing stock for {} items at {}", saga.getId(), stockMovements.size(), url);
        return postJson(url, stockMovements);
    }

    public HttpStatus releaseStockInStore(OrderMessage order, String storeCode, SagaLog saga) {
        String url = stockServiceUrl + stockInventoryPath;
        List<Map<String,Object>> stockMovements = new ArrayList<>();
        for(ItemList item : order.getItemLists()) {
            stockMovements.add(mapOf(
                    "sku", item.getSku(),
                    "storeCode", storeCode,
                    "quantity", item.getQuantity() // positive = release
            ));
        }
        __logger.info("[Saga {}] Releasing stock for {} items in store {} at {}",
                saga.getId(), stockMovements.size(), storeCode, url);
        return postJson(url, stockMovements);
    }

    private BigDecimal getTotal(OrderMessage order) {
        return order.getItemLists().stream()
                .map(i -> BigDecimal.valueOf(i.getQuantity()).multiply(BigDecimal.valueOf(i.getUnitPrice())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public HttpStatus pay(OrderMessage order, String tid, SagaLog saga) {
        String url = paymentServiceUrl + paymentPayPath;
        Map<String,Object> payment = mapOf(
                "cardid", order.getCardid(),
                "amount", getTotal(order),
                "issuer", order.getIssuer(),
                "transaction", tid
        );
        __logger.info("[Saga {}] Processing payment of {} at {}", saga.getId(), getTotal(order), url);
        return postJson(url, payment);
    }

    public HttpStatus refund(OrderMessage order, String tid, SagaLog saga) {
        String url = paymentServiceUrl + paymentRefundPath;
        Map<String,Object> refund = mapOf(
                "cardid", order.getCardid(),
                "amount", getTotal(order),
                "issuer", order.getIssuer(),
                "transaction", tid
        );
        __logger.info("[Saga {}] Refunding payment of {} at {}", saga.getId(), getTotal(order), url);
        return postJson(url, refund);
    }
}
