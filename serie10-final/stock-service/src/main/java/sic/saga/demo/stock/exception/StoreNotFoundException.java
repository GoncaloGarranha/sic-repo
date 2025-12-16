package sic.saga.demo.stock.exception;

public class StoreNotFoundException extends RuntimeException {
    public StoreNotFoundException(String storeCode) {
        super("Store not found: " + storeCode);
    }
}
