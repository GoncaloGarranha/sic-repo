package sic.saga.demo.stock.exception;

public class InventoryNotFoundException extends RuntimeException {
    public InventoryNotFoundException(String storeCode, String sku) {
        super("Inventory not found for store: " + storeCode + " and product SKU: " + sku);
    }
}

