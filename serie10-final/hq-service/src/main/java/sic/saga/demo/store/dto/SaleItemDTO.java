package sic.saga.demo.store.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class SaleItemDTO {

    private Long saleId;
    private Long productId;
    private BigDecimal quantity;
    private BigDecimal unitPrice;
    private BigDecimal lineTotal;
    private BigDecimal discountAmount;
    private BigDecimal taxRatePct;
    private Instant createdAt;

    public SaleItemDTO(Long saleId, Long productId, BigDecimal quantity, BigDecimal unitPrice,
                       BigDecimal lineTotal, BigDecimal discountAmount, BigDecimal taxRatePct,
                       Instant createdAt) {
        this.saleId = saleId;
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
        this.discountAmount = discountAmount;
        this.taxRatePct = taxRatePct;
        this.createdAt = createdAt;
    }

    public Long getSaleId() { return saleId; }
    public Long getProductId() { return productId; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getTaxRatePct() { return taxRatePct; }
    public Instant getCreatedAt() { return createdAt; }
}

