package sic.saga.demo.stock.exception;

public class InvalidStoreCodeFormatException extends RuntimeException {
    public InvalidStoreCodeFormatException(String storeCode) {
        super("Invalid store code format: '" + storeCode + "'. Expected format: ST-XXX (for example, ST-001)");
    }
}

