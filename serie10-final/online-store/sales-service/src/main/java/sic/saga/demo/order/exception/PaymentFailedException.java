package sic.saga.demo.order.exception;

public class PaymentFailedException extends RuntimeException {

    private final String transactionId;

    public PaymentFailedException(String message, String transactionId) {
        super(message);
        this.transactionId = transactionId;
    }

    public PaymentFailedException(String message) {
        super(message);
        this.transactionId = null;
    }

    public String getTransactionId() {
        return transactionId;
    }
}

