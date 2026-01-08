package sic.saga.demo.order.dto;

import java.math.BigDecimal;
import java.util.List;

public class CreateSaleRequestDTO {

    private String customerName;
    private String customerEmail;
    private String cardId;
    private String issuer;
    private List<SaleItemRequestDTO> items;

    // Constructors
    public CreateSaleRequestDTO() {
    }

    public CreateSaleRequestDTO(String customerName, String customerEmail, String cardId, String issuer, List<SaleItemRequestDTO> items) {
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.cardId = cardId;
        this.issuer = issuer;
        this.items = items;
    }

    // Getters and Setters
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

    public String getCardId() {
        return cardId;
    }

    public void setCardId(String cardId) {
        this.cardId = cardId;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public List<SaleItemRequestDTO> getItems() {
        return items;
    }

    public void setItems(List<SaleItemRequestDTO> items) {
        this.items = items;
    }

    @Override
    public String toString() {
        return "CreateSaleRequestDTO{" +
                "customerName='" + customerName + '\'' +
                ", customerEmail='" + customerEmail + '\'' +
                ", cardId='" + cardId + '\'' +
                ", issuer='" + issuer + '\'' +
                ", items=" + items +
                '}';
    }
}

