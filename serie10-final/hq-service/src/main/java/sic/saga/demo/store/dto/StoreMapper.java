package sic.saga.demo.store.dto;

import sic.saga.demo.store.entity.Store;

public class StoreMapper {

    public static StoreDTO toDTO(Store store) {
        return new StoreDTO(
                store.getId(),
                store.getCode(),
                store.getName(),
                store.getAddress(),
                store.getPhone(),
                store.getTimezone()
        );
    }
}
