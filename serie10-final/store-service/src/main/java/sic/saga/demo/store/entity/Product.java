/*
MIT License

Copyright (c) 2025

...

*/
package sic.saga.demo.store.entity;

import javax.persistence.*;

import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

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

    // Column name in replicated schema is product_name
    @Column(name = "product_name", nullable = false)
    private String name;

    @Column(name = "description")
    private String description;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "created_at", updatable = false, columnDefinition = "timestamptz")
    @Generated(GenerationTime.INSERT)
    private Instant createdAt;

    @Column(name = "updated_at", updatable = false, columnDefinition = "timestamptz")
    @Generated(GenerationTime.ALWAYS)
    private Instant updatedAt;

    @Column(name = "global_price", nullable = false)
    private java.math.BigDecimal globalPrice;

    // ----------------- Constructors -----------------

    public Product() {
        this.updatedAt = Instant.now(); // igual à Store
    }

    public Product(String sku, String name, String description, boolean active) {
        this.sku = sku;
        this.name = name;
        this.description = description;
        this.active = active;
    }

    // ----------------- Getters -----------------

    public Long getId() {
        return id;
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

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public java.math.BigDecimal getGlobalPrice() {
        return globalPrice;
    }

    public void setGlobalPrice(java.math.BigDecimal globalPrice) {
        this.globalPrice = globalPrice;
    }

    // ----------------- Setters -----------------

    public void setSku(String sku) {
        this.sku = sku;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
