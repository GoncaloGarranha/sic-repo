package sic.saga.demo.store.dto;

import sic.saga.demo.store.entity.Inventory;

public class InventoryMapper {

    public static InventoryDTO toDTO(Inventory inventory) {
        return new InventoryDTO(
                inventory.getStore().getCode(),
                inventory.getProduct().getSku(),
                inventory.getQtyOnHand(),
                inventory.getSafetyStock()
        );
    }
}
