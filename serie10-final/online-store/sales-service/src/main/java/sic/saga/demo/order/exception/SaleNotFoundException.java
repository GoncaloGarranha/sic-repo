package sic.saga.demo.order.exception;

public class SaleNotFoundException extends RuntimeException {

    public SaleNotFoundException(Long saleId) {
        super("Sale not found with ID: " + saleId);
    }

    public SaleNotFoundException(Long sagaId, boolean isSaga) {
        super("Sale not found with SAGA ID: " + sagaId);
    }
}
