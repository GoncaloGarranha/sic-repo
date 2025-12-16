package sic.saga.demo.stock.exception;

import java.math.BigDecimal;

public class InsufficientStockException extends RuntimeException {

    private final BigDecimal availableQuantity;

    public InsufficientStockException(
            String storeCode,
            String sku,
            BigDecimal availableQuantity) {

        super("Insufficient stock for product " + sku + " at store " + storeCode);
        this.availableQuantity = availableQuantity;
    }

    public BigDecimal getAvailableQuantity() {
        return availableQuantity;
    }
}
