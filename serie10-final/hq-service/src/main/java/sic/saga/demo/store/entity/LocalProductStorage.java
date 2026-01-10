package sic.saga.demo.store.entity;

import javax.persistence.*;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "local_product_storage", schema = "hq",
        uniqueConstraints = @UniqueConstraint(columnNames = {"product_id", "location_code"}))
public class LocalProductStorage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "storage_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "quantity", nullable = false, precision = 14, scale = 3)
    private BigDecimal quantity = BigDecimal.ZERO;

    @Column(name = "reserved_qty", nullable = false, precision = 14, scale = 3)
    private BigDecimal reservedQty = BigDecimal.ZERO;

    @Column(name = "location_code", nullable = false)
    private String locationCode;

    @Column(name = "created_at", updatable = false, columnDefinition = "timestamptz")
    @Generated(GenerationTime.INSERT)
    private Instant createdAt;

    @Column(name = "updated_at", columnDefinition = "timestamptz")
    @Generated(GenerationTime.ALWAYS)
    private Instant updatedAt;

    protected LocalProductStorage() {}

    // Full constructor
    public LocalProductStorage(Product product, String locationCode, BigDecimal quantity, BigDecimal reservedQty) {
        this.product = product;
        this.locationCode = locationCode;
        this.quantity = quantity;
        this.reservedQty = reservedQty;
    }

    // Getters
    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getReservedQty() { return reservedQty; }
    public String getLocationCode() { return locationCode; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    // Setters
    public void setProduct(Product product) { this.product = product; }
    public void setQuantity(BigDecimal quantity) { this.quantity = quantity; }
    public void setReservedQty(BigDecimal reservedQty) { this.reservedQty = reservedQty; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }

}
