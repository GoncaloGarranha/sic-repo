package sic.saga.demo.store.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class PaymentDTO {

    private Long saleId;
    private BigDecimal amount;
    private String method;
    private String providerRef;
    private String status;
    private Instant createdAt;

    public PaymentDTO(Long saleId, BigDecimal amount, String method, String providerRef,
                      String status, Instant createdAt) {
        this.saleId = saleId;
        this.amount = amount;
        this.method = method;
        this.providerRef = providerRef;
        this.status = status;
        this.createdAt = createdAt;
    }

    public Long getSaleId() {
        return saleId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getMethod() {
        return method;
    }

    public String getProviderRef() {
        return providerRef;
    }

    public String getStatus() {
        return status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}

