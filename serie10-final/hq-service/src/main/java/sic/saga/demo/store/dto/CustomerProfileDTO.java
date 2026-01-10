package sic.saga.demo.store.dto;

import java.time.Instant;

public class CustomerProfileDTO {

    private Long id;
    private String address;
    private String nif;

    public CustomerProfileDTO(Long id, String address, String nif) {
        this.id = id;
        this.address = address;
        this.nif = nif;
    }

    public Long getId() {
        return id;
    }

    public String getAddress() {
        return address;
    }

    public String getNif() {
        return nif;
    }

}
