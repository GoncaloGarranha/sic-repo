package sic.saga.demo.order.exception;

public class StockReservationFailedException extends RuntimeException {

    private final String storeCode;

    public StockReservationFailedException(String message, String storeCode) {
        super(message);
        this.storeCode = storeCode;
    }

    public StockReservationFailedException(String message) {
        super(message);
        this.storeCode = null;
    }

    public String getStoreCode() {
        return storeCode;
    }
}

