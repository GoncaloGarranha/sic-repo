package sic.saga.demo.order.dto;

import java.math.BigDecimal;

/**
 * DTO for stock availability information from stock-service
 */
public class StockAvailabilityDTO {

    private String sku;
    private String storeCode;
    private BigDecimal availableQuantity;

    // Constructors
    public StockAvailabilityDTO() {
    }

    public StockAvailabilityDTO(String sku, String storeCode, BigDecimal availableQuantity) {
        this.sku = sku;
        this.storeCode = storeCode;
        this.availableQuantity = availableQuantity;
    }

    // Getters and Setters
    public String getSku() {
        return sku;
    }

    public void setSku(String sku) {
        this.sku = sku;
    }

    public String getStoreCode() {
        return storeCode;
    }

    public void setStoreCode(String storeCode) {
        this.storeCode = storeCode;
    }

    public BigDecimal getAvailableQuantity() {
        return availableQuantity;
    }

    public void setAvailableQuantity(BigDecimal availableQuantity) {
        this.availableQuantity = availableQuantity;
    }

    @Override
    public String toString() {
        return "StockAvailabilityDTO{" +
                "sku='" + sku + '\'' +
                ", storeCode='" + storeCode + '\'' +
                ", availableQuantity=" + availableQuantity +
                '}';
    }
}

