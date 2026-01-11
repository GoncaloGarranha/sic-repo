package sic.saga.demo.store.dto;

import sic.saga.demo.store.entity.CustomerProfile;

public class CustomerProfileMapper {

    public static CustomerProfileDTO toDTO(CustomerProfile customer) {
        return new CustomerProfileDTO(
                customer.getId(),
                customer.getAddress(),
                customer.getEmail(),
                customer.getNif(),
                customer.getCustomerName(),
                customer.getPhone()
        );
    }
}
