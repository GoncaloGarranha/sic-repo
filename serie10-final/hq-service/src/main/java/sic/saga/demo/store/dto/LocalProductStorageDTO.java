package sic.saga.demo.store.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class LocalProductStorageDTO {

    private String productSku;
    private String locationCode;
    private BigDecimal quantity;
    private BigDecimal reservedQty;


    public LocalProductStorageDTO(
            String productSku,
            String locationCode,
            BigDecimal quantity,
            BigDecimal reservedQty
    ) {
        this.productSku = productSku;
        this.locationCode = locationCode;
        this.quantity = quantity;
        this.reservedQty = reservedQty;

    }

    public String getProductSku() {
        return productSku;
    }

    public String getLocationCode() {
        return locationCode;
    }

    public BigDecimal getQuantity() {
        return quantity;
    }

    public BigDecimal getReservedQty() {
        return reservedQty;
    }

}

