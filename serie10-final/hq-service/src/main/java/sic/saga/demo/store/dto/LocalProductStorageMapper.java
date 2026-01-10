package sic.saga.demo.store.dto;

import sic.saga.demo.store.entity.LocalProductStorage;

public class LocalProductStorageMapper {

    public static LocalProductStorageDTO toDTO(LocalProductStorage storage) {
        return new LocalProductStorageDTO(
                storage.getProduct().getSku(),
                storage.getLocationCode(),
                storage.getQuantity(),
                storage.getReservedQty()
        );
    }
}

