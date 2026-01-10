package sic.saga.demo.store.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class ProductDTO {

    private String sku;
    private String name;
    private String description;
    private BigDecimal globalPrice;
    private boolean active;


    public ProductDTO(String sku, String name, String description,
                      BigDecimal globalPrice, boolean active) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.globalPrice = globalPrice;
        this.active = active;

    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public BigDecimal getGlobalPrice() {
        return globalPrice;
    }

    public boolean isActive() {
        return active;
    }

}
