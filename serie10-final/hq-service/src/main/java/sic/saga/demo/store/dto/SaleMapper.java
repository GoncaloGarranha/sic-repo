package sic.saga.demo.store.dto;

import sic.saga.demo.store.entity.Sale;

public class SaleMapper {

    public static SaleDTO toDTO(Sale sale) {
        return new SaleDTO(
                sale.getStoreId(),
                sale.getStoreCode(),
                sale.getSaleNumber(),
                sale.getChannel(),
                sale.getStatus(),
                sale.getSaleDatetime(),
                sale.getTotalGross(),
                sale.getTotalNet(),
                sale.getTotalTax(),
                sale.getTotalDiscount()
        );
    }
}
