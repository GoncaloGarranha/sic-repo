package sic.saga.demo.order.dto;

import sic.saga.demo.order.entity.Sale;
import sic.saga.demo.order.entity.SaleStatus;

import java.math.BigDecimal;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.stream.Collectors;

public class SaleResponseDTO {

    private Long saleId;
    private String sagaId;
    private String customerName;
    private String customerEmail;
    private BigDecimal totalAmount;
    private SaleStatus status;
    private String allocatedStoreCode;
    private String paymentTransactionId;
    private ZonedDateTime createdAt;
    private ZonedDateTime completedAt;
    private List<SaleItemDTO> items;

    // Constructors
    public SaleResponseDTO() {
    }

    public SaleResponseDTO(Sale sale) {
        this.saleId = sale.getId();
        this.sagaId = sale.getSagaId();
        this.customerName = sale.getCustomerName();
        this.customerEmail = sale.getCustomerEmail();
        this.totalAmount = sale.getTotalAmount();
        this.status = sale.getStatus();
        this.allocatedStoreCode = sale.getAllocatedStoreCode();
        this.paymentTransactionId = sale.getPaymentTransactionId();
        this.createdAt = sale.getCreatedAt();
        this.completedAt = sale.getCompletedAt();
        this.items = sale.getItems().stream()
                .map(SaleItemDTO::new)
                .collect(Collectors.toList());
    }

    // Getters and Setters
    public Long getSaleId() {
        return saleId;
    }

    public void setSaleId(Long saleId) {
        this.saleId = saleId;
    }

    public String getSagaId() {
        return sagaId;
    }

    public void setSagaId(String sagaId) {
        this.sagaId = sagaId;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public void setCustomerEmail(String customerEmail) {
        this.customerEmail = customerEmail;
    }

    public BigDecimal getTotalAmount() {
        return totalAmount;
    }

    public void setTotalAmount(BigDecimal totalAmount) {
        this.totalAmount = totalAmount;
    }

    public SaleStatus getStatus() {
        return status;
    }

    public void setStatus(SaleStatus status) {
        this.status = status;
    }

    public String getAllocatedStoreCode() {
        return allocatedStoreCode;
    }

    public void setAllocatedStoreCode(String allocatedStoreCode) {
        this.allocatedStoreCode = allocatedStoreCode;
    }

    public String getPaymentTransactionId() {
        return paymentTransactionId;
    }

    public void setPaymentTransactionId(String paymentTransactionId) {
        this.paymentTransactionId = paymentTransactionId;
    }

    public ZonedDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(ZonedDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public ZonedDateTime getCompletedAt() {
        return completedAt;
    }

    public void setCompletedAt(ZonedDateTime completedAt) {
        this.completedAt = completedAt;
    }

    public List<SaleItemDTO> getItems() {
        return items;
    }

    public void setItems(List<SaleItemDTO> items) {
        this.items = items;
    }

    @Override
    public String toString() {
        return "SaleResponseDTO{" +
                "saleId=" + saleId +
                ", sagaId='" + sagaId + '\'' +
                ", customerName='" + customerName + '\'' +
                ", totalAmount=" + totalAmount +
                ", status=" + status +
                ", allocatedStoreCode='" + allocatedStoreCode + '\'' +
                ", createdAt=" + createdAt +
                '}';
    }
}

