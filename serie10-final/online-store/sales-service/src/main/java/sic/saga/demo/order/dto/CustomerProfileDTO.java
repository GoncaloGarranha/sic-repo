package sic.saga.demo.order.dto;

public class CustomerProfileDTO {

    private Long id;
    private String address;
    private String email;
    private String nif;

    public CustomerProfileDTO(Long id, String address, String email, String nif) {
        this.id = id;
        this.address = address;
        this.email = email;
        this.nif = nif;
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

}
