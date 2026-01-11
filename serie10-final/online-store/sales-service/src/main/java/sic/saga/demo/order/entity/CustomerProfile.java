package sic.saga.demo.order.entity;

import javax.persistence.Column;
import javax.persistence.Entity;
import javax.persistence.Id;
import javax.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "customer_profile", schema = "shared")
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

    @Column(name = "created_at", columnDefinition = "timestamptz")
    private Instant createdAt;

    @Column(name = "updated_at", columnDefinition = "timestamptz")
    private Instant updatedAt;

    protected CustomerProfile() {}

    public CustomerProfile(Long id, String email, String address, String nif, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.email = email;
        this.address = address;
        this.nif = nif;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() { return id; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getNif() { return nif; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

