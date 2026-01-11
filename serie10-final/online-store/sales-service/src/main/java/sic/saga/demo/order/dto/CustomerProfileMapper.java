package sic.saga.demo.order.dto;

import sic.saga.demo.order.entity.CustomerProfile;

public class CustomerProfileMapper {

    public static CustomerProfileDTO toDTO(CustomerProfile customer) {
        return new CustomerProfileDTO(
                customer.getId(),
                customer.getAddress(),
                customer.getEmail(),
                customer.getNif()
        );
    }
}
