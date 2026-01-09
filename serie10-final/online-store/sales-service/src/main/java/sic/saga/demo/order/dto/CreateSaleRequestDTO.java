package sic.saga.demo.order.dto;

import java.math.BigDecimal;
import java.util.List;

public class CreateSaleRequestDTO {

    private String customerName;
    private String customerEmail;
    private String cardNumber;  // Changed from cardId to cardNumber
    private String issuer;
    private List<SaleItemRequestDTO> items;

    // Constructors
    public CreateSaleRequestDTO() {
    }

    public CreateSaleRequestDTO(String customerName, String customerEmail, String cardNumber, String issuer, List<SaleItemRequestDTO> items) {
        this.customerName = customerName;
        this.customerEmail = customerEmail;
        this.cardNumber = cardNumber;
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

    public String getCardNumber() {
        return cardNumber;
    }

    public void setCardNumber(String cardNumber) {
        this.cardNumber = cardNumber;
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
                ", cardNumber='" + cardNumber + '\'' +
                ", issuer='" + issuer + '\'' +
                ", items=" + items +
                '}';
    }
}

