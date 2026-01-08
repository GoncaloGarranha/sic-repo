package sic.saga.demo.order.exception;

import java.util.List;

public class InsufficientStockException extends RuntimeException {

    private final List<String> unavailableItems;

    public InsufficientStockException(String message, List<String> unavailableItems) {
        super(message);
        this.unavailableItems = unavailableItems;
    }

    public InsufficientStockException(List<String> unavailableItems) {
        super("Insufficient stock for items: " + String.join(", ", unavailableItems));
        this.unavailableItems = unavailableItems;
    }

    public List<String> getUnavailableItems() {
        return unavailableItems;
    }
}

