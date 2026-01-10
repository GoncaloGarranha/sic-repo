package sic.saga.demo.store.entity;

import javax.persistence.Embeddable;

@Embeddable
public class StorePriceOverrideID implements java.io.Serializable {
    private Long storeId;
    private Long productId;

    protected StorePriceOverrideID() {}
    public StorePriceOverrideID(Long storeId, Long productId) {
        this.storeId = storeId;
        this.productId = productId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof StorePriceOverrideID)) return false;
        StorePriceOverrideID that = (StorePriceOverrideID) o;
        return storeId.equals(that.storeId) && productId.equals(that.productId);
    }

    @Override
    public int hashCode() {
        return storeId.hashCode() + productId.hashCode();
    }


}
