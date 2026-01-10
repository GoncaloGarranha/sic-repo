package sic.saga.demo.stock.dto;

import sic.saga.demo.stock.entity.Inventory;

public class InventoryMapper {

    public static InventoryDTO toDTO(Inventory inventory) {
        return new InventoryDTO(
                inventory.getStore().getCode(),
                inventory.getStore().getAddress(),
                inventory.getProduct().getSku(),
                inventory.getQtyOnHand(),
                inventory.getSafetyStock()
        );
    }
}
