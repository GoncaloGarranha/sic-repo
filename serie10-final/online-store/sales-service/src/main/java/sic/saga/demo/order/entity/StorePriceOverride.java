package sic.saga.demo.order.entity;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;
import sic.saga.demo.order.entity.Product;

import javax.persistence.Column;
import javax.persistence.EmbeddedId;
import javax.persistence.Entity;
import javax.persistence.FetchType;
import javax.persistence.JoinColumn;
import javax.persistence.ManyToOne;
import javax.persistence.MapsId;
import javax.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;


@Entity
@Table(name = "store_price_override", schema = "hq")
public class StorePriceOverride {

    @EmbeddedId
    private StorePriceOverrideID id;

    @MapsId("storeId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "store_id", nullable = false)
    private Store store;

    @MapsId("productId")
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "local_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal localPrice;

    @Column(name = "updated_at", columnDefinition = "timestamptz")
    @Generated(GenerationTime.ALWAYS)
    private Instant updatedAt;

    protected StorePriceOverride() {}

    // Full constructor
    public StorePriceOverride(Store store, Product product, BigDecimal localPrice, Instant updatedAt) {
        this.store = store;
        this.product = product;
        this.localPrice = localPrice;
        this.updatedAt = updatedAt;
        this.id = new StorePriceOverrideID(store.getStoreId(), product.getId());
    }

    // Getters
    // Getters
    public StorePriceOverrideID getId() { return id; }
    public Store getStore() { return store; }
    public Product getProduct() { return product; }
    public BigDecimal getLocalPrice() { return localPrice; }
    public Instant getUpdatedAt() { return updatedAt; }

    // Setters
    public void setStore(Store store) { this.store = store; }
    public void setProduct(Product product) { this.product = product; }
    public void setLocalPrice(BigDecimal localPrice) { this.localPrice = localPrice; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

}

