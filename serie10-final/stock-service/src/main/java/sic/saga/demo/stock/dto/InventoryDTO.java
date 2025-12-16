package sic.saga.demo.stock.dto;

import java.math.BigDecimal;

public class InventoryDTO {

    private String storeCode;
    private String productSku;
    private BigDecimal qtyOnHand;
    private BigDecimal safetyStock;

    public InventoryDTO(
            String storeCode,
            String productSku,
            BigDecimal qtyOnHand,
            BigDecimal safetyStock) {

        this.storeCode = storeCode;
        this.productSku = productSku;
        this.qtyOnHand = qtyOnHand;
        this.safetyStock = safetyStock;
    }

    public String getStoreCode() {
        return storeCode;
    }

    public String getProductSku() {
        return productSku;
    }

    public BigDecimal getQtyOnHand() {
        return qtyOnHand;
    }

    public BigDecimal getSafetyStock() {
        return safetyStock;
    }
}
