package sic.saga.demo.store.entity;

import javax.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "customers", schema = "shared")
public class CustomerProfile {

    @Id
    @Column(name = "customer_id")
    private Long id;

    @Column(name="email")
    private String email;

    @Column(name = "address")
    private String address;

    @Column(name = "nif")
    private String nif;

    @Column(name = "customer_name")
    private String customerName;

    @Column(name = "phone")
    private String phone;

    @Column(name = "created_at", columnDefinition = "timestamptz")
    private Instant createdAt;

    @Column(name = "updated_at", columnDefinition = "timestamptz")
    private Instant updatedAt;

    protected CustomerProfile() {}

    public CustomerProfile(Long id, String email, String address, String nif, String customerName, String phone, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.email = email;
        this.address = address;
        this.nif = nif;
        this.customerName = customerName;
        this.phone = phone;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getNif() { return nif; }
    public String getCustomerName() { return customerName; }
    public String getPhone() { return phone; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

