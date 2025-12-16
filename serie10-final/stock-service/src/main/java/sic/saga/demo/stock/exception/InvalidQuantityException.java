package sic.saga.demo.stock.exception;

public class InvalidQuantityException extends RuntimeException {
    public InvalidQuantityException(Integer quantity) {
        super("Invalid quantity: " + quantity);
    }
}
