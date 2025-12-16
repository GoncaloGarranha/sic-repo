package sic.saga.demo.stock.dto;

public class DecreaseStockRequestDTO {

    private String storeCode;
    private String sku;
    private int quantity;

    public String getStoreCode() {
        return storeCode;
    }

    public String getSku() {
        return sku;
    }

    public int getQuantity() {
        return quantity;
    }
}

