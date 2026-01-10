package sic.saga.demo.order.exception;

public class SaleNotFoundException extends RuntimeException {

    public SaleNotFoundException(Long saleId) {
        super("Sale not found with ID: " + saleId);
    }

    public SaleNotFoundException(String sagaId) {
        super("Sale not found with SAGA ID: " + sagaId);
    }
}
