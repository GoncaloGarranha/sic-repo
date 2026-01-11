package sic.saga.demo.store.dto;

import java.math.BigDecimal;
import java.time.Instant;

public class SaleDTO {

    private Long storeId;
    private String storeCode;
    private String saleNumber;
    private String channel;
    private String status;
    private Instant saleDatetime;
    private BigDecimal totalGross;
    private BigDecimal totalNet;
    private BigDecimal totalTax;
    private BigDecimal totalDiscount;

    public SaleDTO(Long storeId, String storeCode, String saleNumber, String channel, String status,
                   Instant saleDatetime, BigDecimal totalGross, BigDecimal totalNet,
                   BigDecimal totalTax, BigDecimal totalDiscount) {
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

    public Long getStoreId() {
        return storeId;
    }

    public String getStoreCode() {
        return storeCode;
    }

    public String getSaleNumber() {
        return saleNumber;
    }

    public String getChannel() {
        return channel;
    }

    public String getStatus() {
        return status;
    }

    public Instant getSaleDatetime() {
        return saleDatetime;
    }

    public BigDecimal getTotalGross() {
        return totalGross;
    }

    public BigDecimal getTotalNet() {
        return totalNet;
    }

    public BigDecimal getTotalTax() {
        return totalTax;
    }

    public BigDecimal getTotalDiscount() {
        return totalDiscount;
    }
}
