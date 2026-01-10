package sic.saga.demo.store.entity;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sale_item", schema = "store")
public class SaleItem {

    @Id
    @Column(name = "sale_item_id")
    private Long id;

    @Column(name = "sale_id", nullable = false)
    private Long saleId;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "quantity", precision = 12, scale = 3)
    private BigDecimal quantity;

    @Column(name = "unit_price", precision = 12, scale = 2)
    private BigDecimal unitPrice;

    @Column(name = "line_total", precision = 12, scale = 2)
    private BigDecimal lineTotal;

    @Column(name = "discount_amount", precision = 12, scale = 2)
    private BigDecimal discountAmount;

    @Column(name = "tax_rate_pct", precision = 5, scale = 2)
    private BigDecimal taxRatePct;

    @Column(name = "created_at", columnDefinition = "timestamptz")
    private Instant createdAt;

    protected SaleItem() {}

    public SaleItem(Long id, Long saleId, Long productId, BigDecimal quantity, BigDecimal unitPrice,
                    BigDecimal lineTotal, BigDecimal discountAmount, BigDecimal taxRatePct, Instant createdAt) {
        this.id = id;
        this.saleId = saleId;
        this.productId = productId;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.lineTotal = lineTotal;
        this.discountAmount = discountAmount;
        this.taxRatePct = taxRatePct;
        this.createdAt = createdAt;
    }

    public Long getId() { return id; }
    public Long getSaleId() { return saleId; }
    public Long getProductId() { return productId; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getLineTotal() { return lineTotal; }
    public BigDecimal getDiscountAmount() { return discountAmount; }
    public BigDecimal getTaxRatePct() { return taxRatePct; }
    public Instant getCreatedAt() { return createdAt; }

    public void setId(Long id) {
        this.id = id;
    }


}
