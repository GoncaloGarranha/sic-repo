package sic.saga.demo.store.entity;

import javax.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "sales", schema = "store")
public class Sale {

    @Id
    @Column(name = "sale_id")
    private Long id;

    @Column(name = "store_id")
    private Long storeId;

    @Column(name = "code")
    private String storeCode;

    @Column(name = "sale_number", nullable = false)
    private String saleNumber;

    @Column(name = "channel", nullable = false)
    private String channel;

    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "sale_datetime", nullable = false)
    private Instant saleDatetime;

    @Column(name = "total_gross", precision = 12, scale = 2)
    private BigDecimal totalGross;

    @Column(name = "total_net", precision = 12, scale = 2)
    private BigDecimal totalNet;

    @Column(name = "total_tax", precision = 12, scale = 2)
    private BigDecimal totalTax;

    @Column(name = "total_discount", precision = 12, scale = 2)
    private BigDecimal totalDiscount;

    protected Sale() {}

    public Sale(Long id, Long storeId, String storeCode, String saleNumber, String channel, String status,
                Instant saleDatetime, BigDecimal totalGross, BigDecimal totalNet,
                BigDecimal totalTax, BigDecimal totalDiscount) {
        this.id = id;
        this.storeId = storeId;
        this.storeCode = storeCode;
        this.saleNumber = saleNumber;
        this.channel = channel;
        this.status = status;
        this.saleDatetime = saleDatetime;
        this.totalGross = totalGross;
        this.totalNet = totalNet;
        this.totalTax = totalTax;
        this.totalDiscount = totalDiscount;
    }

    public Long getId() { return id; }
    public Long getStoreId() { return storeId; }
    public String getStoreCode() { return storeCode; }
    public String getSaleNumber() { return saleNumber; }
    public String getChannel() { return channel; }
    public String getStatus() { return status; }
    public Instant getSaleDatetime() { return saleDatetime; }
    public BigDecimal getTotalGross() { return totalGross; }
    public BigDecimal getTotalNet() { return totalNet; }
    public BigDecimal getTotalTax() { return totalTax; }
    public BigDecimal getTotalDiscount() { return totalDiscount; }
}

