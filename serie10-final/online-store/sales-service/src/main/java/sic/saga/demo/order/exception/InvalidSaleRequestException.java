package sic.saga.demo.order.exception;

public class InvalidSaleRequestException extends RuntimeException {

    public InvalidSaleRequestException(String message) {
        super(message);
    }

    public InvalidSaleRequestException(String message, Throwable cause) {
        super(message, cause);
    }
}

