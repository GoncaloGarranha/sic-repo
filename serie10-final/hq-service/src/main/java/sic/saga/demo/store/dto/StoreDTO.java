package sic.saga.demo.store.dto;

import java.time.Instant;

public class StoreDTO {

    private Long id;
    private String code;
    private String name;
    private String city;
    private String phone;
    private String timezone;


    public StoreDTO(Long id, String code, String name, String city, String phone,
                    String timezone) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.city = city;
        this.phone = phone;
        this.timezone = timezone;

    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getCity() { return city; }
    public String getPhone() { return phone; }
    public String getTimezone() { return timezone; }


}
