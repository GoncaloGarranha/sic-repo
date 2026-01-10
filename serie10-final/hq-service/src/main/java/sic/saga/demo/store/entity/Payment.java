package sic.saga.demo.store.entity;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments", schema = "store")
public class Payment {

    @Id
    @Column(name = "payment_id")
    private Long id;

    @Column(name = "sale_id", nullable = false)
    private Long saleId;

    @Column(name = "amount", precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "method", nullable = false)
    private String method;

    @Column(name = "provider_ref")
    private String providerRef;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "created_at", columnDefinition = "timestamptz")
    private Instant createdAt;

    protected Payment() {}

    public Payment(Long id, Long saleId, BigDecimal amount, String method, String providerRef,
                   String status, Instant createdAt) {
        this.id = id;
        this.saleId = saleId;
        this.amount = amount;
        this.method = method;
        this.providerRef = providerRef;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getSaleId() { return saleId; }
    public BigDecimal getAmount() { return amount; }
    public String getMethod() { return method; }
    public String getProviderRef() { return providerRef; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}

