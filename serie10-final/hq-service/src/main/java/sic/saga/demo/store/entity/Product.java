package sic.saga.demo.store.entity;

import javax.persistence.*;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "product", schema = "hq")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "product_id")
    private Long id;

    @Column(name = "sku", nullable = false, unique = true)
    private String sku;

    @Column(name = "product_name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "global_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal globalPrice;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", updatable = false, columnDefinition = "timestamptz")
    @Generated(GenerationTime.INSERT)
    private Instant createdAt;

    @Column(name = "updated_at", columnDefinition = "timestamptz")
    @Generated(GenerationTime.ALWAYS)
    private Instant updatedAt;

    protected Product() {}

    // Full constructor
    public Product(String sku, String name, String description, BigDecimal globalPrice, boolean active) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.globalPrice = globalPrice;
        this.active = active;
    }

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public BigDecimal getGlobalPrice() { return globalPrice; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    public void setSku(String sku) { this.sku = sku; }
    public void setName(String name) { this.name = name; }
    public void setDescription(String description) { this.description = description; }
    public void setGlobalPrice(BigDecimal globalPrice) { this.globalPrice = globalPrice; }
    public void setActive(boolean active) { this.active = active; }
}
