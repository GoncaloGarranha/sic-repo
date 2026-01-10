package sic.saga.demo.store.dto;

import sic.saga.demo.store.entity.Product;

public class ProductMapper {

    public static ProductDTO toDTO(Product product) {
        return new ProductDTO(
                product.getSku(),
                product.getName(),
                product.getDescription(),
                product.getGlobalPrice(),
                product.isActive()
        );
    }
}
