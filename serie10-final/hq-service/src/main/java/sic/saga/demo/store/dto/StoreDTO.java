package sic.saga.demo.store.dto;

import java.time.Instant;

public class StoreDTO {

    private Long id;
    private String code;
    private String name;
    private String address;
    private String phone;
    private String timezone;


    public StoreDTO(Long id, String code, String name, String address, String phone,
                    String timezone) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.address = address;
        this.phone = phone;
        this.timezone = timezone;

    }

    public Long getId() { return id; }
    public String getCode() { return code; }
    public String getName() { return name; }
    public String getAddress() { return address; }
    public String getPhone() { return phone; }
    public String getTimezone() { return timezone; }


}
