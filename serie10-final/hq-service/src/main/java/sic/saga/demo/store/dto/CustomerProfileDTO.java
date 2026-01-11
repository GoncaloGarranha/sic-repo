package sic.saga.demo.store.dto;

import java.time.Instant;

public class CustomerProfileDTO {

    private Long id;
    private String address;
    private String email;
    private String nif;
    private String customerName;
    private String phone;

    public CustomerProfileDTO(Long id, String address, String email, String nif, String customerName, String phone) {
        this.id = id;
        this.address = address;
        this.email = email;
        this.nif = nif;
        this.customerName = customerName;
        this.phone = phone;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {return email;}

    public String getAddress() {
        return address;
    }

    public String getNif() {
        return nif;
    }

    public String getCustomerName() {
        return customerName;
    }

    public String getPhone() {
        return phone;
    }

}
