package sic.saga.demo.store.dto;

import sic.saga.demo.store.entity.SaleItem;

public class SaleItemMapper {

    public static SaleItemDTO toDTO(SaleItem saleItem) {
        return new SaleItemDTO(
                saleItem.getSaleId(),
                saleItem.getProductId(),
                saleItem.getQuantity(),
                saleItem.getUnitPrice(),
                saleItem.getLineTotal(),
                saleItem.getDiscountAmount(),
                saleItem.getTaxRatePct(),
                saleItem.getCreatedAt()
        );
    }
}
