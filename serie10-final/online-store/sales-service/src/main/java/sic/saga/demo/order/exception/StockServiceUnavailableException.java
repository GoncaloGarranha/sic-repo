package sic.saga.demo.order.exception;

public class StockServiceUnavailableException extends RuntimeException {

    public StockServiceUnavailableException(String message) {
        super(message);
    }

    public StockServiceUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }
}

