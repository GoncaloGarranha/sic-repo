package sic.saga.demo.stock.exception;

public class InvalidSkuFormatException extends RuntimeException {
    public InvalidSkuFormatException(String sku) {
        super("Invalid SKU format: '" + sku + "'. Expected format: PXXXX (for example, P0001)");
    }
}

