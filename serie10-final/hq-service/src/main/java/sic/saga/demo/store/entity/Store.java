package sic.saga.demo.store.entity;

import javax.persistence.*;
import org.hibernate.annotations.Generated;
import org.hibernate.annotations.GenerationTime;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.time.Instant;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "store", schema = "hq")
public class Store {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "store_id")
    private Long id;

    @Column(name = "code", nullable = false, unique = true)
    private String code;

    @Column(name = "store_name", nullable = false)
    private String name;

    @Column(name = "city")
    private String city;

    @Column(name = "phone")
    private String phone;

    @Column(name = "timezone")
    private String timezone;

    @Column(name = "created_at", updatable = false, columnDefinition = "timestamptz")
    @Generated(GenerationTime.INSERT)
    private Instant createdAt;

    @Column(name = "updated_at", columnDefinition = "timestamptz")
    @Generated(GenerationTime.ALWAYS)
    private Instant updatedAt;

    protected Store() {}

    // Full constructor
    public Store(String code, String name, String city, String phone, String timezone) {
        this.code = code;
        this.name = name;
        this.city = city;
        this.phone = phone;
        this.timezone = timezone;
    }

    // Getters
    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getPhone() { return phone; }
    public String getTimezone() { return timezone; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }

    // Setters
    public void setCode(String code) { this.code = code; }
    public void setName(String name) { this.name = name; }
    public void setCity(String city) { this.city = city; }
    public void setPhone(String phone) { this.phone = phone; }
    public void setTimezone(String timezone) { this.timezone = timezone; }



}
